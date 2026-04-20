package com.fortune.naijajug.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record EmployeePatchRequestDto(
        @DecimalMin(value = "0.00", message = "Salary must be positive")
        BigDecimal salary,

        @Size(max = 100, message = "Department must not exceed 100 characters")
        String department,

        boolean active
) {
}
