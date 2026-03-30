package com.upupup.onlineartsharingweb.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upupup.onlineartsharingweb.except.ExceptionResponseWriter;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ExceptionResponseWriter exceptionResponseWriter;

/**
 * 作用：处理RestAuthenticationEntryPoint相关逻辑。
 * 输入：exceptionResponseWriter。
 * 输出：public 类型结果。
 */
    public RestAuthenticationEntryPoint(ExceptionResponseWriter exceptionResponseWriter) {
        this.exceptionResponseWriter = exceptionResponseWriter;
    }

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException, ServletException {
        exceptionResponseWriter.write(response, HttpServletResponse.SC_UNAUTHORIZED, ResultCode.NOT_LOGIN, "请先登录");
    }
}
