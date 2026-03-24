package com.upupup.onlineartsharingweb.enums;

public class ResultCode {

    // 成功返回
    public static final int SUCCESS = 20000;
    public static final int CREATED = 20001;

    // 失败返回
    public static final int DUPLICATE_RECORD = 21000;

    public static final int USER_ID_NOT_EXSIT = 21001;
    public static final int PASSWORD_ERROR = 21002;
    public static final int NOT_LOGIN = 21003;
    public static final int PARAM_ERROR = 22000;
    public static final int SQL_ERROR = 22001;
    public static final int FILE_ERROR = 22002;
    public static final int NO_RECORD_FOUND = 22003;

    // 服务器错误
    public static final int SERVER_ERROR = 50000;
}
