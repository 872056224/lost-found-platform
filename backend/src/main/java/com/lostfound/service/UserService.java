package com.lostfound.service;

import com.lostfound.dto.LoginDTO;
import com.lostfound.dto.RegisterDTO;
import com.lostfound.entity.User;

/**
 * 用户服务接口 —— 定义用户注册、登录、个人信息管理、密码修改等核心操作
 */
public interface UserService {

    /**
     * 用户注册
     * @param dto 注册信息（用户名、密码、确认密码、姓名、手机号）
     * @return 注册成功后的用户实体
     * @throws IllegalArgumentException 当用户名已存在或两次密码不一致时抛出
     */
    User register(RegisterDTO dto);

    /**
     * 用户登录
     * @param dto 登录信息（用户名、密码）
     * @return JWT Token 字符串
     * @throws IllegalArgumentException 当用户名/密码错误或账号已被禁用时抛出
     */
    String login(LoginDTO dto);

    /**
     * 获取当前登录用户信息
     * @return 当前用户的完整实体信息
     */
    User getCurrentUser();

    /**
     * 修改个人信息（用户名、姓名、手机号等）
     * @param user 包含要修改字段的用户对象（null字段不更新）
     * @throws IllegalArgumentException 当用户名已被其他用户占用时抛出
     */
    void updateProfile(User user);

    /**
     * 修改登录密码
     * @param oldPassword 原密码（用于验证身份）
     * @param newPassword 新密码
     * @throws IllegalArgumentException 当原密码错误时抛出
     */
    void changePassword(String oldPassword, String newPassword);

    /**
     * 判断当前用户是否为管理员
     * @return true=管理员，false=普通用户
     */
    boolean isAdmin();
}
