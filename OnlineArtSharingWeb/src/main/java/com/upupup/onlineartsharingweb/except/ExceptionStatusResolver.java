package com.upupup.onlineartsharingweb.except;

import com.upupup.onlineartsharingweb.enums.ResultCode;
import org.springframework.http.HttpStatus;

public final class ExceptionStatusResolver {

/**
 * 作用：处理ExceptionStatusResolver相关逻辑。
 * 输入：无。
 * 输出：private 类型结果。
 */
    private ExceptionStatusResolver() {
    }

/**
 * 作用：解析并获取相关业务逻辑。
 * 输入：code。
 * 输出：HttpStatus 类型结果。
 */
    public static HttpStatus resolve(int code) {
        return switch (code) {
            case ResultCode.NOT_LOGIN -> HttpStatus.UNAUTHORIZED;
            case ResultCode.NO_RECORD_FOUND, ResultCode.USER_ID_NOT_EXSIT -> HttpStatus.NOT_FOUND;
            case ResultCode.DUPLICATE_RECORD -> HttpStatus.CONFLICT;
            case ResultCode.PARAM_ERROR, ResultCode.PASSWORD_ERROR -> HttpStatus.BAD_REQUEST;
            case ResultCode.FILE_ERROR -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
