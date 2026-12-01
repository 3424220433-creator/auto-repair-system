package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Data
public class PaymentRequest {
    @NotBlank
    @Pattern(regexp = "CASH|CARD|WECHAT|ALIPAY", message = "支付方式须为CASH、CARD、WECHAT或ALIPAY")
    private String paymentMethod;
}
