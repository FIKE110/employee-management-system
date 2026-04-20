package com.fortune.naijajug.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Schema(description = "Import Result DTO", example = "{\"successCount\":5,\"failureCount\":1,\"errors\":[\"Row 3: email - Invalid email format\"]}")
public class ImportResultDto {
    
    @Schema(description = "Number of successfully imported records", example = "5")
    private int successCount;
    
    @Schema(description = "Number of failed records", example = "1")
    private int failureCount;
    
    @Schema(description = "List of error messages", example = "[\"Row 3: email - Invalid email format\"]")
    private List<String> errors;
}