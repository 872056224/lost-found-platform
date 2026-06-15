package com.lostfound.entity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 用户实体 —— 系统用户的基本信息与状态
 * 
 * 角色分普通用户（0）和管理员（1），管理员可审核失物/拾物发布、管理公告等。
 * 状态用于控制账号是否被禁用，禁用后无法登录。
 * 
 */
@Data
public class User {

    /** 用户唯一主键 */
    private Long id;

    /** 登录用户名（唯一） */
    private String username;

    /** 加密后的登录密码（BCrypt） */
    private String password;

    /** 用户真实姓名 */
    private String realName;

    /** 手机号码（用于认领联系） */
    private String phone;

    /**
     * 用户角色 —— 0：普通用户；1：管理员
     */
    private Integer role;

    /**
     * 账号状态 —— 0：正常；1：禁用（禁用后不可登录）
     */
    private Integer status;

    /** 账号注册时间 */
    private LocalDateTime createTime;
}
