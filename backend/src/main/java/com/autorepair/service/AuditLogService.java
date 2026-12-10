package com.autorepair.service;

import com.autorepair.common.PageResult;
import com.autorepair.entity.SysAuditLog;
import com.autorepair.mapper.AuditLogMapper;
import com.autorepair.vo.AuditLogResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Persists and queries security and business operation audit logs.
 */
@Service
@RequiredArgsConstructor
public class AuditLogService {
    private final AuditLogMapper auditLogMapper;

    public void record(SysAuditLog entry) {
        auditLogMapper.insert(entry);
    }

    public PageResult<AuditLogResponse> list(long page, long size, String module,
                                             String operatorUsername, Boolean success) {
        QueryWrapper<SysAuditLog> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(module)) {
            wrapper.eq("module", module.trim());
        }
        if (StringUtils.hasText(operatorUsername)) {
            wrapper.like("operator_username", operatorUsername.trim());
        }
        if (success != null) {
            wrapper.eq("success", success);
        }
        wrapper.orderByDesc("id");
        Page<SysAuditLog> result = auditLogMapper.selectPage(new Page<>(page, size), wrapper);
        List<AuditLogResponse> records = result.getRecords().stream()
                .map(AuditLogResponse::from)
                .collect(Collectors.toList());
        return new PageResult<>(records, result.getTotal(), page, size);
    }
}
