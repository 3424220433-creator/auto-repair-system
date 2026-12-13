package com.autorepair.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class RealtimeNoticeMessage {
    private String type;
    private String title;
    private String content;
    private Long orderId;
    private String orderNo;
    private String status;
    private Instant timestamp;
}
