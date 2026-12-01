package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

@Data
public class RequisitionReturnRequest {
    @NotEmpty
    private List<@Valid ReturnItemRequest> items;
}
