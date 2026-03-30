package com.upupup.onlineartsharingweb.except;

import com.upupup.onlineartsharingweb.enums.ResultCode;
import com.upupup.onlineartsharingweb.utils.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 业务异常
/**
 * 作用：处理handleBusinessException相关逻辑。
 * 输入：e。
 * 输出：ResponseEntity<Result<String>> 类型结果。
 */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<String>> handleBusinessException(BusinessException e){
        HttpStatus status = ExceptionStatusResolver.resolve(e.getCode());
        if (status.is5xxServerError()) {
            log.error("business exception", e);
        } else {
            log.warn("business exception: code={}, message={}", e.getCode(), e.getMessage());
        }
        return ResponseEntity.status(status).body(Result.error(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            HttpMessageNotReadableException.class,
            IllegalArgumentException.class
    })
    public ResponseEntity<Result<String>> handleBadRequestException(Exception e) {
        log.warn("bad request: {}", e.getMessage());
        return ResponseEntity.badRequest().body(Result.error(ResultCode.PARAM_ERROR, "请求参数不合法"));
    }

/**
 * 作用：处理handleException相关逻辑。
 * 输入：e。
 * 输出：ResponseEntity<Result<String>> 类型结果。
 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<String>> handleException(Exception e){
        log.error("unhandled exception", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.error(ResultCode.SERVER_ERROR, "系统异常"));
    }
}
