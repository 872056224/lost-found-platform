package com.lostfound.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一响应结果类 —— 封装所有接口返回的标准 JSON 结构
 * 
 * 所有 Controller 方法都通过此类返回统一的 { code, message, data } 格式，
 * 前端可根据 code 判断请求是否成功（200 为成功，其他为错误码），
 * 无需关心具体业务逻辑的返回值类型。
 * 
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result {

    /** 状态码（200 表示成功，400 表示客户端参数错误，500 表示服务器内部错误） */
    private Integer code;

    /** 提示信息（成功时为 "操作成功"，失败时携带具体错误原因） */
    private String message;

    /** 响应数据（可以为 null，可存放任意类型的业务数据） */
    private Object data;

    // ======================== 成功响应（静态工厂方法） ========================

    /**
     * 返回无数据的成功响应
     *
     * @return code=200, message="操作成功", data=null
     */
    public static Result ok() {
        return new Result(200, "操作成功", null);
    }

    /**
     * 返回带数据的成功响应
     *
     * @param data 业务数据
     * @return code=200, message="操作成功" 的成功结果
     */
    public static Result ok(Object data) {
        return new Result(200, "操作成功", data);
    }

    /**
     * 返回自定义消息和数据的成功响应
     *
     * @param message 自定义提示信息
     * @param data    业务数据
     * @return code=200 的成功结果
     */
    public static Result ok(String message, Object data) {
        return new Result(200, message, data);
    }

    // ======================== 失败响应（静态工厂方法） ========================

    /**
     * 返回默认 500 服务器错误响应（无数据）
     *
     * @param message 错误提示信息
     * @return code=500 的错误结果
     */
    public static Result error(String message) {
        return new Result(500, message, null);
    }

    /**
     * 返回指定状态码的错误响应（无数据）
     *
     * @param code    错误状态码
     * @param message 错误提示信息
     * @return 指定 code 的错误结果
     */
    public static Result error(Integer code, String message) {
        return new Result(code, message, null);
    }

    /**
     * 返回指定状态码和数据的错误响应
     *
     * @param code    错误状态码
     * @param message 错误提示信息
     * @param data    附加的错误数据（如校验失败的字段信息）
     * @return 指定 code 和 data 的错误结果
     */
    public static Result error(Integer code, String message, Object data) {
        return new Result(code, message, data);
    }
}
