package com.autorepair.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AiOrderSummaryResponse {
    private Long orderId;
    private String orderNo;
    private String status;
    private String summary;
    private String costBreakdown;
    private String nextStepAdvice;
    private String provider;
}
