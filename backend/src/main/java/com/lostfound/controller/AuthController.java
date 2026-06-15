package com.lostfound.controller;

import com.lostfound.common.Result;
import com.lostfound.dto.LoginDTO;
import com.lostfound.dto.RegisterDTO;
import com.lostfound.entity.User;
import com.lostfound.security.JwtUtil;
import com.lostfound.service.UserService;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.Map;

/**
 * 认证控制器 —— 处理用户注册、登录、个人信息管理
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    public AuthController(UserService userService, JwtUtil jwtUtil) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
    }

    /**
     * 用户注册
     * @param dto 注册信息（用户名、密码、确认密码、姓名、手机号）
     * @return 注册结果
     */
    @PostMapping("/register")
    public Result register(@Valid @RequestBody RegisterDTO dto) {
        userService.register(dto);
        return Result.ok("注册成功");
    }

    /**
     * 用户登录
     * @param dto 登录信息（用户名、密码）
     * @return JWT Token + 用户基本信息
     */
    @PostMapping("/login")
    public Result login(@Valid @RequestBody LoginDTO dto) {
        String token = userService.login(dto);
        var claims = jwtUtil.parseToken(token);
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("userId", claims.get("userId"));
        data.put("username", claims.get("username"));
        data.put("role", claims.get("role"));
        return Result.ok(data);
    }

    /**
     * 获取当前登录用户信息
     * @return 用户详情（id、用户名、姓名、手机号、角色）
     */
    @GetMapping("/me")
    public Result me() {
        User user = userService.getCurrentUser();
        Map<String, Object> data = new HashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("realName", user.getRealName());
        data.put("phone", user.getPhone());
        data.put("role", user.getRole());
        return Result.ok(data);
    }

    /**
     * 修改个人信息（用户名、姓名、手机号）
     * @param user 要修改的字段（null字段不更新）
     * @return 更新结果
     */
    @PutMapping("/profile")
    public Result updateProfile(@RequestBody User user) {
        userService.updateProfile(user);
        return Result.ok("更新成功");
    }

    /**
     * 修改密码（需验证原密码）
     * @param body 包含 oldPassword 和 newPassword
     * @return 修改结果
     */
    @PutMapping("/password")
    public Result changePassword(@RequestBody Map<String,String> body) {
        String oldPwd = body.get("oldPassword");
        String newPwd = body.get("newPassword");
        if (oldPwd == null || newPwd == null || oldPwd.isEmpty() || newPwd.isEmpty())
            return Result.error(400, "密码不能为空");
        if (newPwd.length() < 6) return Result.error(400, "新密码至少6位");
        userService.changePassword(oldPwd, newPwd);
        return Result.ok("密码修改成功");
    }
}
