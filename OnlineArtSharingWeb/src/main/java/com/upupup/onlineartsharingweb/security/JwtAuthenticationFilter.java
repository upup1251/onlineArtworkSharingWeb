package com.upupup.onlineartsharingweb.security;

import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.mapper.UserMapper;
import com.upupup.onlineartsharingweb.pojo.User;
import com.upupup.onlineartsharingweb.utils.JwtUtil;
import com.upupup.onlineartsharingweb.utils.Result;
import com.upupup.onlineartsharingweb.utils.UserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final UserMapper userMapper;
    private final ObjectMapper objectMapper;

/**
 * 作用：处理JwtAuthenticationFilter相关逻辑。
 * 输入：userMapper；objectMapper。
 * 输出：public 类型结果。
 */
    public JwtAuthenticationFilter(UserMapper userMapper, ObjectMapper objectMapper) {
        this.userMapper = userMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authorization == null || authorization.isBlank()) {
                filterChain.doFilter(request, response);
                return;
            }

            String token = authorization.startsWith("Bearer ")
                    ? authorization.substring(7).trim()
                    : authorization.trim();
            if (token.isBlank()) {
                writeError(response, HttpServletResponse.SC_UNAUTHORIZED, ResultCode.NOT_LOGIN, "当前未登录");
                return;
            }

            Long userId = JwtUtil.getUserId(token);
            User user = userMapper.selectById(userId);
            if (user == null) {
                writeError(response, HttpServletResponse.SC_UNAUTHORIZED, ResultCode.NOT_LOGIN, "登录信息已失效");
                return;
            }

            if (!"GET".equalsIgnoreCase(request.getMethod())
                    && user.getStatus() != null
                    && user.getStatus() == 1) {
                writeError(response, HttpServletResponse.SC_FORBIDDEN, ResultCode.PARAM_ERROR, "账号已被封禁，当前仅支持登录和查看内容");
                return;
            }

            List<SimpleGrantedAuthority> authorities = new ArrayList<>();
            authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
            if (user.getRole() != null && user.getRole() == 1) {
                authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
            }

            AuthenticatedUser authenticatedUser = new AuthenticatedUser(
                    user.getId(),
                    user.getUsername(),
                    user.getRole(),
                    user.getStatus(),
                    authorities
            );

            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    authenticatedUser,
                    null,
                    authenticatedUser.getAuthorities()
            );
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            UserContext.setUserId(user.getId());
            filterChain.doFilter(request, response);
        } catch (Exception e) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, ResultCode.NOT_LOGIN, "登录信息已失效");
        } finally {
            SecurityContextHolder.clearContext();
            UserContext.clear();
        }
    }

/**
 * 作用：处理writeError相关逻辑。
 * 输入：response；httpStatus；code；message。
 * 输出：无返回值。
 */
    private void writeError(HttpServletResponse response, int httpStatus, int code, String message) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.setStatus(httpStatus);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(Result.error(code, message)));
    }
}
