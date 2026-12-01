package com.autorepair.dto;

import lombok.Data;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

@Data
public class QuoteRequest {
    @NotBlank @Size(max = 2000)
    private String inspectionResult;
    @NotEmpty @Size(max = 100)
    private List<@Valid RepairItemRequest> items;
}
