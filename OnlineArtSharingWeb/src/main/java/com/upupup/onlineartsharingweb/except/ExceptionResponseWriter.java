package com.upupup.onlineartsharingweb.except;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.upupup.onlineartsharingweb.utils.Result;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class ExceptionResponseWriter {

    private final ObjectMapper objectMapper;

/**
 * 作用：处理ExceptionResponseWriter相关逻辑。
 * 输入：objectMapper。
 * 输出：public 类型结果。
 */
    public ExceptionResponseWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

/**
 * 作用：处理write相关逻辑。
 * 输入：response；httpStatus；code；message。
 * 输出：无返回值。
 */
    public void write(HttpServletResponse response, int httpStatus, int code, String message) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.setStatus(httpStatus);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(Result.error(code, message)));
    }
}
