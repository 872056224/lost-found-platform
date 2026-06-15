package com.lostfound.service.impl;

import com.lostfound.dto.LoginDTO;
import com.lostfound.dto.RegisterDTO;
import com.lostfound.entity.User;
import com.lostfound.mapper.UserMapper;
import com.lostfound.security.JwtUtil;
import com.lostfound.security.UserContext;
import com.lostfound.service.UserService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 用户服务实现 —— 处理用户注册、登录、个人信息管理、密码修改等核心业务逻辑
 *
 * 依赖 BCrypt 对密码进行哈希存储和校验，确保密码不落盘明文；
 * 通过 JwtUtil 生成和解析 JWT Token 实现无状态认证。
 */
@Service
public class UserServiceImpl implements UserService {

    /** 用户数据持久层 */
    private final UserMapper userMapper;
    /** JWT 令牌工具 */
    private final JwtUtil jwtUtil;
    /** BCrypt 密码编码器，用于密码哈希和校验 */
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserServiceImpl(UserMapper userMapper, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    /**
     * 用户注册
     *
     * 校验两次密码一致性、用户名唯一性，对密码进行 BCrypt 哈希后入库。
     * 新用户默认角色为普通用户(0)、状态为正常(0)。
     *
     * @param dto 注册信息（用户名、密码、确认密码、姓名、手机号）
     * @return 注册成功返回用户实体
     * @throws IllegalArgumentException 用户名已存在或两次密码不一致时抛出
     */
    @Override
    public User register(RegisterDTO dto) {
        // 两次密码一致性校验，防止用户输入错误
        if (!dto.getPassword().equals(dto.getConfirmPassword()))
            throw new IllegalArgumentException("两次密码不一致");
        // 检查用户名是否已被注册，确保全局唯一
        User exist = userMapper.selectByUsername(dto.getUsername());
        if (exist != null) throw new IllegalArgumentException("用户名已存在");
        User user = new User();
        user.setUsername(dto.getUsername());
        // 使用 BCrypt 哈希存储密码，杜绝明文落库
        user.setPassword(encoder.encode(dto.getPassword()));
        user.setRealName(dto.getRealName());
        user.setPhone(dto.getPhone());
        user.setRole(0);   // 0=普通用户
        user.setStatus(0); // 0=正常
        userMapper.insert(user);
        return user;
    }

    /**
     * 用户登录
     *
     * 依次校验用户是否存在、账号是否被禁用、密码是否正确，
     * 全部通过后生成并返回 JWT Token。
     *
     * @param dto 登录信息（用户名、密码）
     * @return JWT Token 字符串
     * @throws IllegalArgumentException 用户名/密码错误或账号被禁用时抛出
     */
    @Override
    public String login(LoginDTO dto) {
        User user = userMapper.selectByUsername(dto.getUsername());
        if (user == null) throw new IllegalArgumentException("用户名或密码错误");
        // 被禁用的账号不允许登录
        if (user.getStatus() == 1) throw new IllegalArgumentException("账号已被禁用");
        // BCrypt 慢哈希校验，防止暴力破解
        if (!encoder.matches(dto.getPassword(), user.getPassword()))
            throw new IllegalArgumentException("用户名或密码错误");
        // 生成 JWT，将 userId、username、role 写入载荷
        return jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
    }

    /**
     * 获取当前登录用户信息
     *
     * 通过 ThreadLocal（UserContext）获取当前请求上下文中绑定的用户 ID，再查库返回。
     *
     * @return 当前用户实体，若未登录则返回 null
     */
    @Override
    public User getCurrentUser() {
        return userMapper.selectById(UserContext.getUserId());
    }

    /**
     * 修改个人信息（用户名、姓名、手机号等）
     *
     * 仅更新用户传入的非 null 字段；若传入用户名，需校验其唯一性（排除自身）。
     * 若传入了密码字段，则同时更新密码。
     *
     * @param user 包含要更新的字段（null 字段不更新），id 由系统根据当前登录用户自动填充
     * @throws IllegalArgumentException 未登录或用户名已被他人占用时抛出
     */
    @Override
    public void updateProfile(User user) {
        Long userId = UserContext.getUserId();
        if (userId == null) throw new IllegalArgumentException("未登录");
        user.setId(userId);

        // 用户名唯一性检查：排除当前用户自身，避免误判"占用"
        if (user.getUsername() != null && !user.getUsername().isEmpty()) {
            User exist = userMapper.selectByUsername(user.getUsername());
            if (exist != null && !exist.getId().equals(userId))
                throw new IllegalArgumentException("用户名已被占用");
        }

        // 密码：只在前端传了新密码的情况下才更新，否则置 null 避免覆盖
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            user.setPassword(encoder.encode(user.getPassword()));
        } else {
            user.setPassword(null); // MyBatis-Plus 会跳过 null 字段
        }

        userMapper.updateById(user);
    }

    /**
     * 修改密码（需验证原密码）
     *
     * 先校验原密码是否正确，再将新密码 BCrypt 哈希后入库。
     * 这样可防止他人冒用已登录 session 修改密码。
     *
     * @param oldPassword 原密码（明文）
     * @param newPassword 新密码（明文）
     * @throws IllegalArgumentException 未登录、用户不存在或原密码错误时抛出
     */
    @Override
    public void changePassword(String oldPassword, String newPassword) {
        Long userId = UserContext.getUserId();
        if (userId == null) throw new IllegalArgumentException("未登录");
        User user = userMapper.selectById(userId);
        if (user == null) throw new IllegalArgumentException("用户不存在");
        // 必须先验证原密码正确，才能更新为新密码
        if (!encoder.matches(oldPassword, user.getPassword()))
            throw new IllegalArgumentException("原密码错误");
        user.setPassword(encoder.encode(newPassword));
        userMapper.updateById(user);
    }

    /**
     * 判断当前登录用户是否为管理员
     *
     * @return true 表示当前用户角色为管理员
     */
    @Override
    public boolean isAdmin() {
        return UserContext.isAdmin();
    }
}
