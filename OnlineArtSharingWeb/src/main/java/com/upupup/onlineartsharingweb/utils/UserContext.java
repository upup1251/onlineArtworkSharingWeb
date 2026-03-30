package com.upupup.onlineartsharingweb.utils;

import com.upupup.onlineartsharingweb.security.SecurityUtils;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class UserContext {
    public static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();

/**
 * 作用：处理setUserId相关逻辑。
 * 输入：id（主键ID）。
 * 输出：无返回值。
 */
    public static void setUserId(Long id){
        USER_ID.set(id);
    }
/**
 * 作用：获取用户ID。
 * 输入：无。
 * 输出：Long 类型结果。
 */
    public static Long getUserID(){
        Long userId = USER_ID.get();
        if (userId != null) {
            return userId;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof com.upupup.onlineartsharingweb.security.AuthenticatedUser authenticatedUser) {
            return authenticatedUser.getId();
        }
        if (principal instanceof Long principalUserId) {
            return principalUserId;
        }
        return null;
    }

/**
 * 作用：清空相关业务逻辑。
 * 输入：无。
 * 输出：无返回值。
 */
    public static void clear(){
        USER_ID.remove();;
    }
}
