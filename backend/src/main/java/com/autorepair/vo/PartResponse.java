package com.autorepair.vo;

import com.autorepair.entity.Part;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class PartResponse {
    private Long id;
    private String partNo;
    private String name;
    private String specification;
    private String unit;
    private Long salePriceCents;
    private Integer stockQuantity;
    private Integer minStock;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static PartResponse from(Part p) {
        return new PartResponse(p.getId(), p.getPartNo(), p.getName(), p.getSpecification(), p.getUnit(),
                p.getSalePriceCents(), p.getStockQuantity(), p.getMinStock(), p.getEnabled(),
                p.getCreatedAt(), p.getUpdatedAt());
    }
}
