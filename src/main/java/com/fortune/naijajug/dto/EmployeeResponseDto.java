package com.fortune.naijajug.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;


@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Schema(description = "Employee Response DTO", example = "{\"id\":1,\"firstName\":\"John\",\"lastName\":\"Doe\",\"email\":\"john.doe@example.com\",\"department\":\"Engineering\",\"salary\":50000.00,\"dateOfJoining\":\"2024-01-15\",\"active\":true,\"createdAt\":\"2024-01-15T10:00:00\",\"updatedAt\":\"2024-01-15T10:00:00\"}")
public class EmployeeResponseDto {
    
    @Schema(description = "Employee ID", example = "1")
    private Long id;
    
    @Schema(description = "Employee first name", example = "John")
    private String firstName;
    
    @Schema(description = "Employee last name", example = "Doe")
    private String lastName;
    
    @Schema(description = "Employee email address", example = "john.doe@example.com")
    private String email;
    
    @Schema(description = "Department name", example = "Engineering")
    private String department;
    
    @Schema(description = "Salary amount", example = "50000.00")
    private BigDecimal salary;
    
    @Schema(description = "Date of joining", example = "2024-01-15")
    private LocalDate dateOfJoining;
    
    @Schema(description = "Active status", example = "true")
    private Boolean active;
    
    @Schema(description = "Record created timestamp", example = "2024-01-15T10:00:00")
    private LocalDateTime createdAt;
    
    @Schema(description = "Record updated timestamp", example = "2024-01-15T10:00:00")
    private LocalDateTime updatedAt;

    public static EmployeeResponseDto fromEntity(com.fortune.naijajug.entity.Employee e) {
        EmployeeResponseDto dto = new EmployeeResponseDto();
        dto.id = e.getId();
        dto.firstName = e.getFirstName();
        dto.lastName = e.getLastName();
        dto.email = e.getEmail();
        dto.department = e.getDepartment();
        dto.salary = e.getSalary();
        dto.dateOfJoining = e.getDateOfJoining();
        dto.active = e.getActive();
        dto.createdAt = e.getCreatedAt();
        dto.updatedAt = e.getUpdatedAt();
        return dto;
    }

}