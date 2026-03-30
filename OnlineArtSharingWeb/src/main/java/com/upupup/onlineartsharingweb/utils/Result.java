package com.upupup.onlineartsharingweb.utils;

import lombok.Data;

@Data
public class Result<T> {

    private int code;
    private String message;
    private T data;
    private long timestamp = System.currentTimeMillis();

    // 成功
/**
 * 作用：处理success相关逻辑。
 * 输入：data。
 * 输出：<T> Result<T> 类型结果。
 */
    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.setCode(200);
        r.setMessage("操作成功");
        r.setData(data);
        return r;
    }

    // 失败
/**
 * 作用：处理error相关逻辑。
 * 输入：code；message。
 * 输出：<T> Result<T> 类型结果。
 */
    public static <T> Result<T> error(int code, String message) {
        Result<T> r = new Result<>();
        r.setCode(code);
        r.setMessage(message);
        r.setData(null);
        return r;
    }

}