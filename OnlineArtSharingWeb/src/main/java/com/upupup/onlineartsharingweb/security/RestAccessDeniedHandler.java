package com.upupup.onlineartsharingweb.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upupup.onlineartsharingweb.except.ExceptionResponseWriter;
import com.upupup.onlineartsharingweb.enums.ResultCode;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ExceptionResponseWriter exceptionResponseWriter;

/**
 * 作用：处理RestAccessDeniedHandler相关逻辑。
 * 输入：exceptionResponseWriter。
 * 输出：public 类型结果。
 */
    public RestAccessDeniedHandler(ExceptionResponseWriter exceptionResponseWriter) {
        this.exceptionResponseWriter = exceptionResponseWriter;
    }

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException, ServletException {
        exceptionResponseWriter.write(response, HttpServletResponse.SC_FORBIDDEN, ResultCode.PARAM_ERROR, "无访问权限");
    }
}
