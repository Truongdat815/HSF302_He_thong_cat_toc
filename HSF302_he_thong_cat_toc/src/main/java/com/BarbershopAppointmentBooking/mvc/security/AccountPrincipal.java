package com.BarbershopAppointmentBooking.mvc.security;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** Người dùng đã xác thực, giữ trong SecurityContext (session). */
@Getter
public class AccountPrincipal implements UserDetails {

    private final Long accountId;
    private final String phone;
    private final String passwordHash;
    private final String fullName;
    private final String role;
    private final boolean active;

    public AccountPrincipal(Long accountId, String phone, String passwordHash, String fullName,
                            String role, boolean active) {
        this.accountId = accountId;
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.active = active;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return phone;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }

    /** SessionRegistry gom session theo principal: cùng một tài khoản là cùng một principal. */
    @Override
    public boolean equals(Object other) {
        return other instanceof AccountPrincipal that && java.util.Objects.equals(accountId, that.accountId);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hashCode(accountId);
    }
}
