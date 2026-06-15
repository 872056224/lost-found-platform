package com.lostfound.security;

import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * JWT 认证过滤器 —— 拦截所有 HTTP 请求，校验 JWT Token 并设置用户上下文。
 * 
 * 继承 OncePerRequestFilter 确保每个请求仅执行一次过滤逻辑。
 * 请求处理分为两条路径：
 * <ol>
 *   - <b>公开接口</b>（登录、注册、分类/公告/物品查询等）不强制要求 Token，但若携带 Token 则尝试解析并存入 UserContext。
 *   - <b>受保护接口</b>（其他所有接口）强制要求 Authorization 头携带合法 Token，否则返回 401。
 * </ol>
 * 请求处理完毕后，在 finally 块中清除 ThreadLocal，避免内存泄漏。
 * 
 */
@Component
public class JwtFilter extends OncePerRequestFilter {

    /** JWT 工具，负责 Token 的解析与校验 */
    private final JwtUtil jwtUtil;

    /**
     * 构造注入 JwtUtil。
     *
     * @param jwtUtil JWT 工具实例
     */
    public JwtFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    /**
     * 拦截每个 HTTP 请求，执行 JWT 认证逻辑。
     * 
     * 过滤逻辑分为两步：
     * <ol>
     *   - 判断请求路径是否为公开接口，公开接口放行（但仍尝试解析 Token 写入上下文）。
     *   - 非公开接口检查 Authorization 头，Token 非法或缺失则返回 401。
     * </ol>
     * 无论放行还是拒绝，最终都会在 finally 中清除 UserContext。
     * 
     *
     * @param request  HTTP 请求对象
     * @param response HTTP 响应对象
     * @param chain    过滤器链
     * @throws ServletException Servlet 异常
     * @throws IOException      IO 异常
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String header = request.getHeader("Authorization");

        // ========== 公开接口：无需认证即可访问 ==========
        // 包括：登录注册、分类查询、已发布公告查询、物品搜索/列表（不含敏感端点）、OSS URL 获取
        if (path.startsWith("/api/auth/")
                || (path.equals("/api/categories") && "GET".equals(request.getMethod()))
                || (path.equals("/api/notices/published") && "GET".equals(request.getMethod()))
                || (path.startsWith("/api/items") && "GET".equals(request.getMethod())
                    && !path.contains("/secret")        // 排除涉密接口
                    && !path.contains("/detail-images") // 排除详情图接口
                    && !path.equals("/api/items/my"))   // 排除"我的物品"
                || (path.startsWith("/api/oss/url") && "GET".equals(request.getMethod()))) {

            // 即使公开接口也尝试解析 Token：如果前端携带了 Token，将其写入上下文，
            // 这样公开接口内部也能通过 UserContext 获取当前用户信息（如前端展示登录状态）
            if (header != null && header.startsWith("Bearer ")) {
                try {
                    UserContext.set(jwtUtil.parseToken(header.substring(7)));
                } catch (Exception ignored) {
                    // Token 解析失败忽略，不影响公开接口的正常访问
                }
            }
            chain.doFilter(request, response);
            // 公开接口请求结束后清除上下文
            UserContext.clear();
            return;
        }

        // ========== 受保护接口：强制校验 Token ==========
        if (header == null || !header.startsWith("Bearer ")) {
            // 未携带 Token 或格式不正确，直接返回 401
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"未登录\"}");
            return;
        }

        try {
            // 去掉 "Bearer " 前缀，拿到纯 Token 字符串
            String token = header.substring(7);
            Claims claims = jwtUtil.parseToken(token);
            // 将解析出的用户信息存入 ThreadLocal，后续 Controller 可通过 UserContext 获取
            UserContext.set(claims);
            // Token 合法，继续执行后续过滤器及 Controller
            chain.doFilter(request, response);
        } catch (Exception e) {
            // Token 过期或非法，返回 401，并将具体错误信息传给前端
            response.setStatus(401);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"" + e.getMessage() + "\"}");
        } finally {
            // 无论请求成功还是失败，务必清除 ThreadLocal，防止内存泄漏和串用户问题
            UserContext.clear();
        }
    }
}
