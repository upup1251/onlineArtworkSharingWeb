package com.upupup.onlineartsharingweb.except;

public class BusinessException extends RuntimeException {

    private int code;

/**
 * 作用：处理BusinessException相关逻辑。
 * 输入：code；message。
 * 输出：public 类型结果。
 */
    public BusinessException(int code,String message){
        super(message);
        this.code = code;
    }

/**
 * 作用：获取code。
 * 输入：无。
 * 输出：int 类型结果。
 */
    public int getCode(){
        return code;
    }
}
