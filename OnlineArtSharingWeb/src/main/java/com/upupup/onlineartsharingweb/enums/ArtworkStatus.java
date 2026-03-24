package com.upupup.onlineartsharingweb.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;

public enum ArtworkStatus {


    DRAFT(0,"草稿"),

    PENDING(1,"待审核"),

    APPROVED(2,"审核通过"),

    REJECTED(3,"审核驳回");

    @EnumValue
    private final int code;
    private final String desc;

    ArtworkStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

}
