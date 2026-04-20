package com.fortune.naijajug.controller;

import com.fortune.naijajug.dto.*;
import com.fortune.naijajug.exception.EmployeeNotFoundException;
import com.fortune.naijajug.exception.InvalidFileFormatException;
import com.fortune.naijajug.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/employees")
@Tag(name = "Employee Management", description = "APIs for managing employee records")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @PostMapping
    @Operation(summary = "Create new employee", description = "Creates a new employee record with the provided details")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Employee created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content(schema = @Schema(hidden = true))),
            @ApiResponse(responseCode = "409", description = "Duplicate email", content = @Content(schema = @Schema(hidden = true)))
    })
    public ResponseEntity<EmployeeResponseDto> createEmployee(@Valid @RequestBody EmployeeRequestDto employeeRequestDto) {
        EmployeeResponseDto created = employeeService.createEmployee(employeeRequestDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "Get all employees", description = "Retrieves a paginated list of employees with optional filtering")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Employees retrieved successfully")
    })
    public ResponseEntity<List<EmployeeResponseDto>> getAllEmployees(
            @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Sort direction (ASC/DESC)") @RequestParam(defaultValue = "ASC") String sort,
            @Parameter(description = "Filter by department") @RequestParam(required = false) String department,
            @Parameter(description = "Filter by active status") @RequestParam(required = false) Boolean active) {
        List<EmployeeResponseDto> employees = employeeService.getAllEmployees(page, size, sort, department, active);
        return ResponseEntity.ok(employees);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get employee by ID", description = "Retrieves an employee by their ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Employee found"),
            @ApiResponse(responseCode = "404", description = "Employee not found", content = @Content(schema = @Schema(hidden = true)))
    })
    public ResponseEntity<EmployeeResponseDto> getEmployeeById(@PathVariable Long id) {
        Optional<EmployeeResponseDto> employee = employeeService.getEmployeeById(id);
        return employee.map(ResponseEntity::ok)
            .orElseThrow(()->new EmployeeNotFoundException(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update employee", description = "Full update of an existing employee")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Employee updated successfully"),
            @ApiResponse(responseCode = "404", description = "Employee not found")
    })
    public ResponseEntity<EmployeeResponseDto> updateEmployee(@PathVariable Long id, @Valid @RequestBody EmployeeRequestDto dto) {
        EmployeeResponseDto updated = employeeService.updateEmployee(id, dto);
        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Patch employee", description = "Partial update - salary, department, or active only")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Employee updated successfully"),
            @ApiResponse(responseCode = "404", description = "Employee not found")
    })
    public ResponseEntity<EmployeeResponseDto> patchEmployee(
            @PathVariable Long id,
            @Valid @RequestBody EmployeePatchRequestDto dto ){
        EmployeeResponseDto updated = employeeService.patchEmployee(id, dto.salary(), dto.department(), dto.active());
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft delete employee", description = "Sets active = false (soft delete)")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Employee soft deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Employee not found")
    })
    public ResponseEntity<Void> deleteEmployee(@PathVariable Long id) {
        employeeService.softDeleteEmployee(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/hard")
    @Operation(summary = "Hard delete employee", description = "Permanently deletes an inactive employee")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Employee deleted permanently"),
            @ApiResponse(responseCode = "400", description = "Cannot hard delete active employee"),
            @ApiResponse(responseCode = "404", description = "Employee not found")
    })
    public ResponseEntity<Void> hardDeleteEmployee(@PathVariable Long id) {
        employeeService.hardDeleteEmployee(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/salary-range")
    @Operation(summary = "Get employees by salary range", description = "Filter employees by min and max salary")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Employees retrieved successfully")
    })
    public ResponseEntity<List<EmployeeResponseDto>> getEmployeesBySalaryRange(
            @Parameter(description = "Minimum salary", required = true) @RequestParam BigDecimal min,
            @Parameter(description = "Maximum salary", required = true) @RequestParam BigDecimal max) {
        List<EmployeeResponseDto> employees = employeeService.getEmployeesBySalaryRange(min, max);
        return ResponseEntity.ok(employees);
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Import employees from Excel", description = "Bulk import employees from .xlsx file")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Import completed with results"),
            @ApiResponse(responseCode = "400", description = "Invalid file format")
    })
    public ResponseEntity<ImportResultDto> importEmployees( @ModelAttribute EmployeeImportRequest request) {
        MultipartFile file=request.file();
        if (file == null || file.isEmpty()) {
            throw new InvalidFileFormatException("File is required");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".xlsx")) {
            throw new InvalidFileFormatException("Only .xlsx files are accepted");
        }

        ImportResultDto result = employeeService.importEmployees(file);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/export/excel")
    @Operation(summary = "Export employees to Excel", description = "Downloads employee data as .xlsx file")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Excel file generated successfully")
    })
    public ResponseEntity<byte[]> exportExcel(
            @Parameter(description = "Filter by department") @RequestParam(required = false) String department,
            @Parameter(description = "Filter by active status") @RequestParam(required = false) Boolean active) {
        byte[] excelData = employeeService.exportToExcel(department, active);

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String filename = "employees_" + timestamp + ".xlsx";

        return ResponseEntity.ok()
            .header("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
            .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
            .body(excelData);
    }

    @GetMapping("/export/pdf")
    @Operation(summary = "Export employees to PDF", description = "Downloads employee report as PDF")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "PDF generated successfully")
    })
    public ResponseEntity<byte[]> exportPdf(
            @Parameter(description = "Filter by department") @RequestParam(required = false) String department,
            @Parameter(description = "Filter by active status") @RequestParam(required = false) Boolean active) {
        byte[] pdfData = employeeService.exportToPdf(department, active);

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String filename = "employee_report_" + timestamp + ".pdf";

        return ResponseEntity.ok()
            .header("Content-Type", "application/pdf")
            .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
            .body(pdfData);
    }
}