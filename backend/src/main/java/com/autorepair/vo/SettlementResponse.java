package com.autorepair.vo;

import com.autorepair.entity.Settlement;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class SettlementResponse {
    private Long id;
    private String settlementNo;
    private Long orderId;
    private Long laborAmountCents;
    private Long partsAmountCents;
    private Long totalAmountCents;
    private String status;
    private String paymentMethod;
    private LocalDateTime paidAt;
    private Long cashierId;
    private LocalDateTime createdAt;

    public static SettlementResponse from(Settlement s) {
        return new SettlementResponse(s.getId(), s.getSettlementNo(), s.getOrderId(), s.getLaborAmountCents(),
                s.getPartsAmountCents(), s.getTotalAmountCents(), s.getStatus(), s.getPaymentMethod(),
                s.getPaidAt(), s.getCashierId(), s.getCreatedAt());
    }
}
