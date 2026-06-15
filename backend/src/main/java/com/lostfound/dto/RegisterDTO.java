package com.lostfound.dto;

import lombok.Data;
import javax.validation.constraints.*;

/**
 * 注册请求 DTO —— 封装用户注册时提交的完整信息
 * 
 * 包含用户名、密码、确认密码、真实姓名和手机号。
 * 密码需要二次确认（confirmPassword），Service 层会校验两次输入是否一致。
 * 手机号通过正则校验确保为 11 位中国大陆手机号格式。
 * 
 */
@Data
public class RegisterDTO {

    /** 用户名，长度 4-20 位 */
    @NotBlank @Size(min=4, max=20, message="用户名4-20位")
    private String username;

    /** 密码，长度 6-20 位 */
    @NotBlank @Size(min=6, max=20, message="密码6-20位")
    private String password;

    /** 确认密码，Service 层比对与 password 是否一致 */
    @NotBlank(message="请确认密码")
    private String confirmPassword;

    /** 真实姓名，不能为空 */
    @NotBlank(message="真实姓名不能为空")
    private String realName;

    /** 手机号，11 位中国大陆手机号格式（1 开头） */
    @Pattern(regexp="^1\\d{10}$", message="手机号格式不正确")
    private String phone;
}
