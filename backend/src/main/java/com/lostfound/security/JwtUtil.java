package com.lostfound.security;

import io.jsonwebtoken.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类 —— 负责 Token 的生成、解析与校验。
 * 
 * 使用 HS256 对称签名算法，密钥和过期时间从配置文件中读取。
 * Token 中携带的载荷字段包括：userId（用户ID）、username（用户名）、role（角色，1=管理员 0=普通用户）。
 * 
 */
@Component
public class JwtUtil {

    /** JWT 签名密钥，从配置文件 jwt.secret 注入 */
    @Value("${jwt.secret}")
    private String secret;

    /** Token 有效时长（毫秒），从配置文件 jwt.expiration 注入 */
    @Value("${jwt.expiration}")
    private Long expiration;

    /**
     * 为用户生成 JWT Token。
     * 
     * 将 userId、username、role 写入载荷，以 userId 作为 subject，
     * 签发时间为当前时刻，过期时间为当前时刻 + expiration。
     * 
     *
     * @param userId   用户唯一标识
     * @param username 用户名
     * @param role     角色（1=管理员，0=普通用户）
     * @return 签发的 JWT 字符串
     */
    public String generateToken(Long userId, String username, Integer role) {
        // 构造载荷，携带业务所需的用户身份信息
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("role", role);
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(String.valueOf(userId))       // subject 设为 userId，便于审计
                .setIssuedAt(new Date())                   // 签发时间
                .setExpiration(new Date(System.currentTimeMillis() + expiration)) // 过期时间
                .signWith(SignatureAlgorithm.HS256, secret) // HS256 对称签名
                .compact();
    }

    /**
     * 解析 JWT Token，返回载荷声明。
     *
     * @param token JWT 字符串
     * @return 解析后的 Claims 对象，包含 userId、username、role 等字段
     * @throws RuntimeException 当 Token 已过期时抛出"Token已过期"，当 Token 格式非法时抛出"无效的Token"
     */
    public Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .setSigningKey(secret)       // 使用相同密钥验签
                    .parseClaimsJws(token)
                    .getBody();
        } catch (ExpiredJwtException e) {
            // 过期异常单独捕获，给前端明确的过期提示
            throw new RuntimeException("Token已过期");
        } catch (Exception e) {
            // 其他异常（签名不匹配、格式错误等）统一视为无效 Token
            throw new RuntimeException("无效的Token");
        }
    }

    /**
     * 校验 Token 是否合法（未过期且签名正确）。
     *
     * @param token JWT 字符串
     * @return true 表示 Token 合法，false 表示非法或已过期
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser().setSigningKey(secret).parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            // 不关心具体异常类型，任何异常都意味着 Token 不可用
            return false;
        }
    }
}
