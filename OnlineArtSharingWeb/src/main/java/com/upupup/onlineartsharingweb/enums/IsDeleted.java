package com.upupup.onlineartsharingweb.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

public enum IsDeleted {
    NO_DELETED(0),IS_DELETED(1);


    @EnumValue
    private final int value;
    IsDeleted(int value){
        this.value = value;
    }

    public int getValue(){
        return value;
    }
}
