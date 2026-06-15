package com.lostfound.security;

import io.jsonwebtoken.Claims;

/**
 * 用户上下文 —— 基于 ThreadLocal 的当前请求用户信息持有者。
 * 
 * 在每个 HTTP 请求的生命周期内，JwtFilter 在认证成功后调用 #set(Claims) 写入当前用户信息，
 * 业务代码（Controller、Service 等）通过 #get()、#getUserId()、#getUsername()、
 * #getRole()、#isAdmin() 获取当前用户信息，无需层层传参。
 * 请求结束时，JwtFilter 在 finally 块中调用 #clear() 移除数据，
 * 利用 ThreadLocal 的线程隔离特性确保并发请求之间不会串数据。
 * 
 */
public class UserContext {

    /**
     * 存储当前请求用户 Claims 的 ThreadLocal。
     * 
     * 使用 ThreadLocal 确保每个请求线程拥有独立副本，避免并发场景下的数据交叉污染。
     * 未登录请求时该值为 null。
     * 
     */
    private static final ThreadLocal<Claims> currentUser = new ThreadLocal<>();

    /**
     * 将当前请求的用户身份信息写入 ThreadLocal。
     * 
     * 由 JwtFilter 在 Token 校验通过后调用。
     * 
     *
     * @param claims 从 JWT 解析出的 Claims 对象，包含 userId、username、role
     */
    public static void set(Claims claims) {
        currentUser.set(claims);
    }

    /**
     * 获取当前请求用户的完整 Claims 对象。
     *
     * @return Claims 对象，未登录时为 null
     */
    public static Claims get() {
        return currentUser.get();
    }

    /**
     * 获取当前登录用户的 ID。
     *
     * @return 用户 ID，未登录时为 null
     */
    public static Long getUserId() {
        Claims c = get();
        return c != null ? c.get("userId", Long.class) : null;
    }

    /**
     * 获取当前登录用户的用户名。
     *
     * @return 用户名字符串，未登录时为 null
     */
    public static String getUsername() {
        Claims c = get();
        return c != null ? c.get("username", String.class) : null;
    }

    /**
     * 获取当前登录用户的角色。
     *
     * @return 角色值（1=管理员，0=普通用户），未登录时为 null
     */
    public static Integer getRole() {
        Claims c = get();
        return c != null ? c.get("role", Integer.class) : null;
    }

    /**
     * 判断当前用户是否为管理员。
     *
     * @return true 表示管理员（role == 1），false 表示普通用户或未登录
     */
    public static boolean isAdmin() {
        Integer r = getRole();
        return r != null && r == 1;
    }

    /**
     * 清除当前线程的 ThreadLocal 数据。
     * 
     * 必须在每个请求结束时调用，否则会导致内存泄漏（在线程池环境下尤为明显）。
     * 由 JwtFilter#doFilterInternal 的 finally 块保证执行。
     * 
     */
    public static void clear() {
        currentUser.remove();
    }
}
