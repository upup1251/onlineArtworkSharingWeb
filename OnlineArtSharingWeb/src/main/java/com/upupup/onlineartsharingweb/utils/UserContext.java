package com.upupup.onlineartsharingweb.utils;

public class UserContext {
    public static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();

    public static void setUserId(Long id){
        USER_ID.set(id);
    }
    public static Long getUserID(){
        return USER_ID.get();
    }

    public static void clear(){
        USER_ID.remove();;
    }
}
