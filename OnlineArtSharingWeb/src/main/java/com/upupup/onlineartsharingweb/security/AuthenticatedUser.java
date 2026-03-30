package com.upupup.onlineartsharingweb.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;

public class AuthenticatedUser implements UserDetails {
    private final Long id;
    private final String username;
    private final Byte role;
    private final Byte status;
    private final Collection<? extends GrantedAuthority> authorities;

    public AuthenticatedUser(Long id,
                             String username,
                             Byte role,
                             Byte status,
                             Collection<? extends GrantedAuthority> authorities) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.status = status;
        this.authorities = authorities;
    }

/**
 * 作用：获取ID。
 * 输入：无。
 * 输出：Long 类型结果。
 */
    public Long getId() {
        return id;
    }

/**
 * 作用：获取角色。
 * 输入：无。
 * 输出：Byte 类型结果。
 */
    public Byte getRole() {
        return role;
    }

/**
 * 作用：获取状态value。
 * 输入：无。
 * 输出：Byte 类型结果。
 */
    public Byte getStatusValue() {
        return status;
    }

/**
 * 作用：获取authorities。
 * 输入：无。
 * 输出：Collection<? extends GrantedAuthority> 类型结果。
 */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

/**
 * 作用：获取password。
 * 输入：无。
 * 输出：String 类型结果。
 */
    @Override
    public String getPassword() {
        return null;
    }

/**
 * 作用：获取username。
 * 输入：无。
 * 输出：String 类型结果。
 */
    @Override
    public String getUsername() {
        return username == null ? String.valueOf(id) : username;
    }
}
