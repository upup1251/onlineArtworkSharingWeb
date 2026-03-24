package com.upupup.onlineartsharingweb.except;

import com.upupup.onlineartsharingweb.utils.Result;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // 业务异常
    @ExceptionHandler(BusinessException.class)
    public Result<String> handleBusinessException(BusinessException e){
        return Result.error(e.getCode(),e.getMessage());
    }

    // 运行时异常
    @ExceptionHandler(RuntimeException.class)
    public Result<String> handleRuntimeException(RuntimeException e){
        e.printStackTrace();
        return Result.error(500,e.getMessage());
    }

    // 其他异常
    @ExceptionHandler(Exception.class)
    public Result<String> handleException(Exception e){
        e.printStackTrace();
        return Result.error(500,"系统异常");
    }
}
