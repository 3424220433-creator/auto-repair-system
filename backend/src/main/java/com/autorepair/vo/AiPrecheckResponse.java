package com.autorepair.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class AiPrecheckResponse {
    private String category;
    private String severity;
    private List<String> suggestedChecks;
    private List<String> recommendedParts;
    private String estimatedNote;
    private String provider;
}
