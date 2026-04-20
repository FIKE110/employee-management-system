package com.fortune.naijajug.service;

import com.fortune.naijajug.dto.EmployeeRequestDto;
import com.fortune.naijajug.dto.EmployeeResponseDto;
import com.fortune.naijajug.dto.ImportResultDto;
import com.fortune.naijajug.entity.Employee;
import jakarta.validation.Valid;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Service interface for Employee CRUD operations and exports.
 * Provides methods for managing employee records including create, read, update, delete,
 * import from Excel, export to Excel/PDF.
 */
public interface EmployeeService {

    /**
     * Creates a new employee record with validation.
     * @param dto the employee request data
     * @return the created employee response
     */
    EmployeeResponseDto createEmployee(@Valid EmployeeRequestDto dto);

    /**
     * Retrieves all employees with pagination and filtering.
     * @param page page number
     * @param size page size
     * @param sort sort direction
     * @param department optional department filter
     * @param active optional active status filter
     * @return list of employee responses
     */
    List<EmployeeResponseDto> getAllEmployees(int page, int size, String sort, String department, Boolean active);

    /**
     * Retrieves an employee by ID.
     * @param id the employee ID
     * @return optional containing employee if found
     */
    Optional<EmployeeResponseDto> getEmployeeById(Long id);

    /**
     * Updates an existing employee record.
     * @param id the employee ID
     * @param dto the employee request data
     * @return the updated employee response
     */
    EmployeeResponseDto updateEmployee(Long id, @Valid EmployeeRequestDto dto);

    /**
     * Partially updates an employee (salary, department, or active status).
     * @param id the employee ID
     * @param salary optional salary update
     * @param department optional department update
     * @param active optional active status update
     * @return the patched employee response
     */
    EmployeeResponseDto patchEmployee(Long id, BigDecimal salary, String department, Boolean active);

    /**
     * Soft deletes an employee (sets active = false).
     * @param id the employee ID
     */
    void softDeleteEmployee(Long id);

    /**
     * Permanently deletes an inactive employee.
     * @param id the employee ID
     */
    void hardDeleteEmployee(Long id);

    /**
     * Retrieves employees within a salary range.
     * @param min minimum salary
     * @param max maximum salary
     * @return list of employee responses
     */
    List<EmployeeResponseDto> getEmployeesBySalaryRange(BigDecimal min, BigDecimal max);

    /**
     * Finds employees by department.
     * @param department the department name
     * @return list of employees
     */
    List<Employee> findByDepartment(String department);

    /**
     * Finds all active employees.
     * @return list of active employees
     */
    List<Employee> findByActiveTrue();

    /**
     * Imports employees from an Excel file.
     * @param file the Excel file to import
     * @return import result with success/failure counts
     */
    ImportResultDto importEmployees(MultipartFile file);

    /**
     * Exports employees to Excel format.
     * @param department optional department filter
     * @param active optional active status filter
     * @return byte array containing Excel file
     */
    byte[] exportToExcel(String department, Boolean active);

    /**
     * Exports employees to PDF format.
     * @param department optional department filter
     * @param active optional active status filter
     * @return byte array containing PDF file
     */
    byte[] exportToPdf(String department, Boolean active);
}