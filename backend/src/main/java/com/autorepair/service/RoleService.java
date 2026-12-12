package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.dto.PermissionIdsRequest;
import com.autorepair.dto.RoleRequest;
import com.autorepair.entity.Permission;
import com.autorepair.entity.Role;
import com.autorepair.entity.RolePermission;
import com.autorepair.entity.UserRole;
import com.autorepair.mapper.PermissionMapper;
import com.autorepair.mapper.RoleMapper;
import com.autorepair.mapper.RolePermissionMapper;
import com.autorepair.mapper.UserRoleMapper;
import com.autorepair.vo.PermissionResponse;
import com.autorepair.vo.RoleResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleService {
    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final UserRoleMapper userRoleMapper;

    public List<RoleResponse> list() {
        return roleMapper.selectList(new QueryWrapper<Role>().orderByAsc("id")).stream()
                .map(this::toResponse).collect(Collectors.toList());
    }

    public RoleResponse get(Long id) {
        return toResponse(requireRole(id));
    }

    public RoleResponse create(RoleRequest request) {
        Role existing = roleMapper.selectOne(new QueryWrapper<Role>().eq("code", request.getCode()));
        if (existing != null) {
            throw BusinessException.conflict("角色代码已存在");
        }
        Role role = new Role();
        role.setCode(request.getCode());
        role.setName(request.getName());
        role.setDescription(request.getDescription());
        roleMapper.insert(role);
        return toResponse(role);
    }

    public RoleResponse update(Long id, RoleRequest request) {
        Role role = requireRole(id);
        Role sameCode = roleMapper.selectOne(new QueryWrapper<Role>().eq("code", request.getCode()));
        if (sameCode != null && !sameCode.getId().equals(id)) {
            throw BusinessException.conflict("角色代码已存在");
        }
        role.setCode(request.getCode());
        role.setName(request.getName());
        role.setDescription(request.getDescription());
        roleMapper.updateById(role);
        return toResponse(role);
    }

    @Transactional
    public void delete(Long id) {
        Role role = requireRole(id);
        Long assigned = userRoleMapper.selectCount(new QueryWrapper<UserRole>().eq("role_id", id));
        if (assigned > 0) {
            throw BusinessException.conflict("角色仍分配给用户，不能删除");
        }
        rolePermissionMapper.delete(new QueryWrapper<RolePermission>().eq("role_id", id));
        roleMapper.deleteById(role.getId());
    }

    @Transactional
    public RoleResponse assignPermissions(Long id, PermissionIdsRequest request) {
        requireRole(id);
        validatePermissions(request.getPermissionIds());
        rolePermissionMapper.delete(new QueryWrapper<RolePermission>().eq("role_id", id));
        for (Long permissionId : request.getPermissionIds()) {
            rolePermissionMapper.insert(new RolePermission(id, permissionId));
        }
        return toResponse(requireRole(id));
    }

    public List<PermissionResponse> listPermissions() {
        return permissionMapper.selectList(new QueryWrapper<Permission>().orderByAsc("code"))
                .stream().map(PermissionResponse::from).collect(Collectors.toList());
    }

    private Role requireRole(Long id) {
        Role role = roleMapper.selectById(id);
        if (role == null) {
            throw BusinessException.notFound("角色不存在");
        }
        return role;
    }

    private RoleResponse toResponse(Role role) {
        List<Long> permissionIds = rolePermissionMapper.selectList(
                        new QueryWrapper<RolePermission>().eq("role_id", role.getId()))
                .stream().map(RolePermission::getPermissionId).collect(Collectors.toList());
        List<Permission> permissions = permissionIds.isEmpty() ? List.of()
                : permissionMapper.selectList(new QueryWrapper<Permission>()
                        .in("id", permissionIds).orderByAsc("code"));
        return RoleResponse.from(role, permissions);
    }

    private void validatePermissions(Set<Long> permissionIds) {
        if (permissionIds == null
                || (!permissionIds.isEmpty() && permissionMapper.selectBatchIds(permissionIds).size() != permissionIds.size())) {
            throw BusinessException.badRequest("权限列表无效");
        }
    }
}
