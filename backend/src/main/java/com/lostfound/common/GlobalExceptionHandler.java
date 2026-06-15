package com.lostfound.common;

import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器 —— 统一拦截 Controller 层抛出的异常，将其转换为标准 Result 格式返回
 * 
 * 使用 Spring 的 RestControllerAdvice 注解对所有 Controller 生效，
 * 避免在每个方法中写 try-catch，保证前端始终收到一致的 JSON 响应结构。
 * 
 * 
 * 异常处理优先级：Spring 会按异常类型精确匹配，由具体到宽泛依次尝试。
 * 例如 BindException 会先匹配到 #handleBindException，
 * 不会落入更宽泛的 #handleException。
 * 
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理参数校验失败的异常 —— 由 @Valid 触发
     * 
     * 当请求体中的字段不符合 DTO 上定义的校验规则时抛出，
     * 取第一条校验错误信息返回给前端，方便用户逐条修正。
     * 
     *
     * @param e BindException（继承自 Spring 的验证异常）
     * @return 400 错误码 + 第一条校验失败提示
     */
    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result handleBindException(BindException e) {
        // 取 BindingResult 中的第一条校验错误消息，避免一次抛出一大堆让用户困惑
        String msg = e.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        return Result.error(400, msg);
    }

    /**
     * 处理非法参数异常 —— 大多是业务校验中主动抛出的参数不合法
     *
     * @param e IllegalArgumentException
     * @return 400 错误码 + 异常消息
     */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result handleIllegalArgument(IllegalArgumentException e) {
        return Result.error(400, e.getMessage());
    }

    /**
     * 处理运行时异常 —— 业务逻辑中未预期的错误
     *
     * @param e RuntimeException
     * @return 500 错误码 + 异常消息
     */
    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result handleRuntime(RuntimeException e) {
        return Result.error(500, e.getMessage());
    }

    /**
     * 处理数据库数据完整性异常 —— 如外键约束冲突、唯一键重复等
     * 
     * 针对外键冲突场景给出中文友好提示（提示用户重新登录），
     * 其他完整性错误则暴露底层数据库消息便于排查。
     * 
     *
     * @param e DataIntegrityViolationException
     * @return 500 错误码 + 友好或原始错误消息
     */
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result handleDataIntegrity(org.springframework.dao.DataIntegrityViolationException e) {
        // getMostSpecificCause() 可以穿透 Spring 包装层，拿到最底层的数据库错误消息
        String msg = e.getMostSpecificCause().getMessage();
        // 外键约束冲突通常意味着关联数据已被删除或会话过期，引导用户重新登录
        if (msg.contains("foreign key")) {
            return Result.error(500, "数据关联错误，请重新登录后再试");
        }
        return Result.error(500, "数据完整性错误: " + msg);
    }

    /**
     * 兜底异常处理器 —— 捕获所有未被上面精确处理器匹配的异常
     * 
     * 作为最后一道防线，防止未预料的异常以 Spring Boot 默认错误页形式返回，
     * 确保前端始终收到统一的 Result JSON 结构。
     * 
     *
     * @param e Exception（所有异常的父类）
     * @return 500 错误码 + 异常消息
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result handleException(Exception e) {
        return Result.error(500, "服务器内部错误: " + e.getMessage());
    }
}
