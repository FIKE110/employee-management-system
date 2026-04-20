package com.fortune.naijajug.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.web.multipart.MultipartFile;

public record EmployeeImportRequest (
    @Schema(type = "string", format = "binary")
     MultipartFile file
){}
