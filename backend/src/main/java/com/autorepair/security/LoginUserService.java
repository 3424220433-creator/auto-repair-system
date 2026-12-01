package com.autorepair.security;

import com.autorepair.common.BusinessException;
import com.autorepair.entity.User;
import com.autorepair.mapper.PermissionMapper;
import com.autorepair.mapper.RoleMapper;
import com.autorepair.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LoginUserService {
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;

    public LoginUser loadByUserId(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw BusinessException.unauthorized("用户不存在或已注销");
        }
        return new LoginUser(user, roleMapper.findByUserId(userId), permissionMapper.findByUserId(userId));
    }
}
