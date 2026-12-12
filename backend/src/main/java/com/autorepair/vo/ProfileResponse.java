package com.autorepair.vo;

import com.autorepair.entity.User;
import com.autorepair.security.LoginUser;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Set;

@Data
@AllArgsConstructor
public class ProfileResponse {
    private Long id;
    private String username;
    private String realName;
    private String phone;
    private Boolean enabled;
    private Set<String> roles;
    private Set<String> permissions;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ProfileResponse from(User user, LoginUser loginUser) {
        return new ProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getPhone(),
                user.getEnabled(),
                loginUser.getRoles(),
                loginUser.getPermissions(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
