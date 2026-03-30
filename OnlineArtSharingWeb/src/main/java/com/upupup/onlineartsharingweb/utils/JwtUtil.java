package com.upupup.onlineartsharingweb.utils;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import lombok.Setter;

public class JwtUtil {

    public static final String SECRET = "upupup-secret";
    public static final long EXPIRE = 100 * 60 * 60 * 24;

/**
 * 作用：创建token。
 * 输入：userId（用户ID）。
 * 输出：String 类型结果。
 */
    public static String createToken(long userId){
        return JWT.create()
                .withClaim("userID",userId)
                .sign(Algorithm.HMAC256(SECRET));
    }

/**
 * 作用：获取用户ID。
 * 输入：token。
 * 输出：Long 类型结果。
 */
    public static Long getUserId(String token){
        // 验证签名（防止token被伪造）同时解析token
        DecodedJWT jwt = JWT.require(Algorithm.HMAC256(SECRET))
                .build()
                .verify(token);
        return jwt.getClaim("userID").asLong();
    }
}
