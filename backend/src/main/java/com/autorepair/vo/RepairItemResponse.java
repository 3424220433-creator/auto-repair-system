package com.autorepair.vo;

import com.autorepair.entity.RepairItem;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RepairItemResponse {
    private Long id;
    private Long orderId;
    private String itemName;
    private String description;
    private Integer quantity;
    private Long unitPriceCents;
    private Long amountCents;

    public static RepairItemResponse from(RepairItem item) {
        return new RepairItemResponse(item.getId(), item.getOrderId(), item.getItemName(), item.getDescription(),
                item.getQuantity(), item.getUnitPriceCents(), item.getAmountCents());
    }
}
