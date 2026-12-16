package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.autorepair.common.BusinessNumbers;
import com.autorepair.common.PageResult;
import com.autorepair.dto.PartRequest;
import com.autorepair.dto.StockInRequest;
import com.autorepair.entity.InventoryTransaction;
import com.autorepair.entity.Part;
import com.autorepair.enums.InventoryTransactionType;
import com.autorepair.mapper.InventoryTransactionMapper;
import com.autorepair.mapper.PartMapper;
import com.autorepair.security.SecurityUtils;
import com.autorepair.vo.InventoryTransactionResponse;
import com.autorepair.vo.PartResponse;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PartService {
    private final PartMapper partMapper;
    private final InventoryTransactionMapper inventoryTransactionMapper;
    private final ReferenceLookupService referenceLookupService;
    private final DashboardCacheService dashboardCacheService;

    public PageResult<PartResponse> list(long page, long size, String keyword, Boolean enabled) {
        QueryWrapper<Part> wrapper = new QueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like("part_no", keyword).or().like("name", keyword));
        }
        if (enabled != null) {
            wrapper.eq("enabled", enabled);
        }
        wrapper.orderByDesc("id");
        Page<Part> result = partMapper.selectPage(new Page<>(page, size), wrapper);
        List<PartResponse> records = result.getRecords().stream().map(PartResponse::from).collect(Collectors.toList());
        return new PageResult<>(records, result.getTotal(), page, size);
    }

    public PartResponse get(Long id) {
        return PartResponse.from(requirePart(id));
    }

    public PartResponse create(PartRequest request) {
        Part part = new Part();
        apply(part, request);
        part.setStockQuantity(0);
        part.setVersion(0);
        part.setEnabled(request.getEnabled() == null || request.getEnabled());
        partMapper.insert(part);
        dashboardCacheService.evict();
        return PartResponse.from(part);
    }

    public PartResponse update(Long id, PartRequest request) {
        Part part = requirePart(id);
        Integer stock = part.getStockQuantity();
        apply(part, request);
        part.setStockQuantity(stock);
        if (request.getEnabled() != null) {
            part.setEnabled(request.getEnabled());
        }
        if (partMapper.updateById(part) == 0) {
            throw BusinessException.conflict("配件已被其他操作修改");
        }
        dashboardCacheService.evict();
        return PartResponse.from(part);
    }

    public void delete(Long id) {
        requirePart(id);
        partMapper.deleteById(id);
        dashboardCacheService.evict();
    }

    @Transactional
    public PartResponse stockIn(Long id, StockInRequest request) {
        Part before = requirePart(id);
        if (!Boolean.TRUE.equals(before.getEnabled())) {
            throw BusinessException.conflict("配件已停用，不能入库");
        }
        if (partMapper.increaseStock(id, request.getQuantity(), LocalDateTime.now()) == 0) {
            throw BusinessException.conflict("配件入库失败");
        }
        Part after = requirePart(id);
        saveTransaction(after.getId(), null, InventoryTransactionType.STOCK_IN, request.getQuantity(),
                before.getStockQuantity(), after.getStockQuantity(), request.getRemark());
        dashboardCacheService.evict();
        return PartResponse.from(after);
    }

    public PageResult<InventoryTransactionResponse> transactions(long page, long size, Long partId) {
        QueryWrapper<InventoryTransaction> wrapper = new QueryWrapper<>();
        if (partId != null) {
            requirePart(partId);
            wrapper.eq("part_id", partId);
        }
        wrapper.orderByDesc("id");
        Page<InventoryTransaction> result = inventoryTransactionMapper.selectPage(new Page<>(page, size), wrapper);
        List<InventoryTransactionResponse> records = referenceLookupService.enrichInventoryTransactions(result.getRecords());
        return new PageResult<>(records, result.getTotal(), page, size);
    }

    public int deductStock(Long partId, int quantity) {
        int updated = partMapper.deductStock(partId, quantity, LocalDateTime.now());
        if (updated > 0) {
            dashboardCacheService.evict();
        }
        return updated;
    }

    public int increaseStock(Long partId, int quantity) {
        int updated = partMapper.increaseStock(partId, quantity, LocalDateTime.now());
        if (updated > 0) {
            dashboardCacheService.evict();
        }
        return updated;
    }

    public Part requirePart(Long id) {
        Part part = partMapper.selectById(id);
        if (part == null) {
            throw BusinessException.notFound("配件不存在");
        }
        return part;
    }

    public void saveTransaction(Long partId, Long itemId, InventoryTransactionType type, int change,
                                int before, int after, String remark) {
        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setTransactionNo(BusinessNumbers.next("INV-"));
        transaction.setPartId(partId);
        transaction.setRequisitionItemId(itemId);
        transaction.setTransactionType(type.name());
        transaction.setChangeQuantity(change);
        transaction.setBeforeQuantity(before);
        transaction.setAfterQuantity(after);
        transaction.setOperatorId(SecurityUtils.currentUserId());
        transaction.setRemark(remark);
        inventoryTransactionMapper.insert(transaction);
    }

    private void apply(Part part, PartRequest request) {
        part.setPartNo(request.getPartNo());
        part.setName(request.getName());
        part.setSpecification(request.getSpecification());
        part.setUnit(request.getUnit());
        part.setSalePriceCents(request.getSalePriceCents());
        part.setMinStock(request.getMinStock());
    }
}
