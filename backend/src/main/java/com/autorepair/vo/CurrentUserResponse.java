package com.autorepair.vo;

import com.autorepair.security.LoginUser;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Set;

@Data
@AllArgsConstructor
public class CurrentUserResponse {
    private Long id;
    private String username;
    private String realName;
    private Set<String> roles;
    private Set<String> permissions;

    public static CurrentUserResponse from(LoginUser user) {
        return new CurrentUserResponse(user.getUserId(), user.getUsername(), user.getRealName(),
                user.getRoles(), user.getPermissions());
    }
}
