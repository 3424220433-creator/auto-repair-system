package com.autorepair.vo;

import com.autorepair.entity.Role;
import com.autorepair.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
public class UserResponse {
    private Long id;
    private String username;
    private String realName;
    private String phone;
    private Boolean enabled;
    private List<Long> roleIds;
    private List<String> roleCodes;

    public static UserResponse from(User user, List<Role> roles) {
        return new UserResponse(user.getId(), user.getUsername(), user.getRealName(), user.getPhone(),
                user.getEnabled(), roles.stream().map(Role::getId).collect(Collectors.toList()),
                roles.stream().map(Role::getCode).collect(Collectors.toList()));
    }
}
