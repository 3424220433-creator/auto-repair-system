package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

@Data
public class RequisitionCreateRequest {
    @NotNull
    private Long orderId;
    @Size(max = 500)
    private String remark;
    @NotEmpty @Size(max = 100)
    private List<@Valid RequisitionItemRequest> items;
}
