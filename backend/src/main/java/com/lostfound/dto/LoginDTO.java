package com.lostfound.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;

/**
 * 登录请求 DTO —— 封装用户登录时提交的用户名和密码
 * 
 * 使用 Bean Validation 对必填字段进行校验，确保请求参数不为空。
 * 校验失败时 Spring MVC 会自动返回 400 错误及对应的 message 提示。
 * 
 */
@Data
public class LoginDTO {

    /** 用户名，不能为空 */
    @NotBlank(message = "用户名不能为空")
    private String username;

    /** 密码，不能为空 */
    @NotBlank(message = "密码不能为空")
    private String password;
}
