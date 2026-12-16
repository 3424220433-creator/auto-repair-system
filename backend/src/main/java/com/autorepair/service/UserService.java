package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.common.PageResult;
import com.autorepair.dto.RoleIdsRequest;
import com.autorepair.dto.UserCreateRequest;
import com.autorepair.dto.UserStatusRequest;
import com.autorepair.dto.UserUpdateRequest;
import com.autorepair.entity.Role;
import com.autorepair.entity.User;
import com.autorepair.entity.UserRole;
import com.autorepair.mapper.RoleMapper;
import com.autorepair.mapper.UserMapper;
import com.autorepair.mapper.UserRoleMapper;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.UserResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    public PageResult<UserResponse> list(long page, long size, String keyword, Boolean enabled) {
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like("username", keyword).or().like("real_name", keyword));
        }
        if (enabled != null) {
            wrapper.eq("enabled", enabled);
        }
        wrapper.orderByDesc("id");
        Page<User> result = userMapper.selectPage(new Page<>(page, size), wrapper);
        List<UserResponse> records = result.getRecords().stream().map(this::toResponse).collect(Collectors.toList());
        return new PageResult<>(records, result.getTotal(), page, size);
    }

    public UserResponse get(Long id) {
        return toResponse(requireUser(id));
    }

    @Transactional
    public UserResponse create(UserCreateRequest request) {
        authService.validatePassword(request.getPassword());
        validateRoles(request.getRoleIds());
        if (userMapper.findByUsername(request.getUsername()) != null) {
            throw BusinessException.conflict("用户名已存在");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setEnabled(true);
        user.setTokenVersion(0);
        user.setDeleted(0);
        userMapper.insert(user);
        replaceRoles(user.getId(), request.getRoleIds());
        return toResponse(user);
    }

    public UserResponse update(Long id, UserUpdateRequest request) {
        User user = requireUser(id);
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        userMapper.updateById(user);
        return toResponse(user);
    }

    @Transactional
    public void delete(Long id) {
        if (SecurityUtils.currentUserId().equals(id)) {
            throw BusinessException.conflict("不能删除当前登录用户");
        }
        User user = requireUser(id);
        user.setEnabled(false);
        userMapper.updateById(user);
        userMapper.incrementTokenVersion(id, LocalDateTime.now());
        userMapper.deleteById(id);
    }

    @Transactional
    public UserResponse assignRoles(Long id, RoleIdsRequest request) {
        requireUser(id);
        validateRoles(request.getRoleIds());
        replaceRoles(id, request.getRoleIds());
        userMapper.incrementTokenVersion(id, LocalDateTime.now());
        return toResponse(requireUser(id));
    }

    @Transactional
    public UserResponse changeStatus(Long id, UserStatusRequest request) {
        if (!request.getEnabled() && SecurityUtils.currentUserId().equals(id)) {
            throw BusinessException.conflict("不能禁用当前登录用户");
        }
        User user = requireUser(id);
        user.setEnabled(request.getEnabled());
        userMapper.updateById(user);
        userMapper.incrementTokenVersion(id, LocalDateTime.now());
        return toResponse(user);
    }

    public User requireUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        return user;
    }

    private UserResponse toResponse(User user) {
        return UserResponse.from(user, roleMapper.findByUserId(user.getId()));
    }

    private void validateRoles(Set<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty() || roleMapper.selectBatchIds(roleIds).size() != roleIds.size()) {
            throw BusinessException.badRequest("角色列表无效");
        }
    }

    private void replaceRoles(Long userId, Set<Long> roleIds) {
        userRoleMapper.delete(new QueryWrapper<UserRole>().eq("user_id", userId));
        for (Long roleId : roleIds) {
            userRoleMapper.insert(new UserRole(userId, roleId));
        }
    }
}
