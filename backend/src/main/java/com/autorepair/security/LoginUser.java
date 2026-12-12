package com.autorepair.security;

import com.autorepair.entity.Permission;
import com.autorepair.entity.Role;
import com.autorepair.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

public class LoginUser implements UserDetails {
    private final Long userId;
    private final String username;
    private final String realName;
    private final boolean enabled;
    private final Integer tokenVersion;
    private final Set<String> roles;
    private final Set<String> permissions;

    public LoginUser(User user, Collection<Role> roles, Collection<Permission> permissions) {
        this.userId = user.getId();
        this.username = user.getUsername();
        this.realName = user.getRealName();
        this.enabled = Boolean.TRUE.equals(user.getEnabled());
        this.tokenVersion = user.getTokenVersion();
        this.roles = roles.stream().map(Role::getCode).collect(Collectors.toSet());
        this.permissions = permissions.stream().map(Permission::getCode).collect(Collectors.toSet());
    }

    public Long getUserId() { return userId; }
    public String getRealName() { return realName; }
    public Integer getTokenVersion() { return tokenVersion; }
    public Set<String> getRoles() { return roles; }
    public Set<String> getPermissions() { return permissions; }
    public boolean hasRole(String role) { return roles.contains(role); }

    public boolean hasAnyRole(String... roleCodes) {
        for (String roleCode : roleCodes) {
            if (roles.contains(roleCode)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<GrantedAuthority> authorities = new HashSet<>();
        permissions.forEach(code -> authorities.add(new SimpleGrantedAuthority(code)));
        roles.forEach(code -> authorities.add(new SimpleGrantedAuthority("ROLE_" + code)));
        return authorities;
    }

    @Override public String getPassword() { return null; }
    @Override public String getUsername() { return username; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return enabled; }
}
