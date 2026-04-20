package com.fortune.naijajug.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fortune.naijajug.dto.EmployeeRequestDto;
import com.fortune.naijajug.dto.EmployeeResponseDto;
import com.fortune.naijajug.exception.GlobalExceptionHandler;
import com.fortune.naijajug.service.EmployeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class EmployeeControllerWebMvcTest {

    private MockMvc mockMvc;

    @Mock
    private EmployeeService employeeService;

    @InjectMocks
    private EmployeeController employeeController;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(employeeController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    @Test
    void createEmployee_Returns201_WhenValidRequest() throws Exception {
        EmployeeRequestDto request = new EmployeeRequestDto();
        request.setFirstName("John");
        request.setLastName("Doe");
        request.setEmail("john.doe@company.com");
        request.setDepartment("Engineering");
        request.setSalary(BigDecimal.valueOf(50000));
        request.setDateOfJoining(LocalDate.of(2024, 1, 15));
        request.setActive(true);

        EmployeeResponseDto response = new EmployeeResponseDto();
        response.setId(1L);
        response.setFirstName("John");
        response.setLastName("Doe");
        response.setEmail("john.doe@company.com");
        response.setDepartment("Engineering");
        response.setSalary(BigDecimal.valueOf(50000));
        response.setDateOfJoining(LocalDate.of(2024, 1, 15));
        response.setActive(true);

        when(employeeService.createEmployee(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.email").value("john.doe@company.com"));
    }

    @Test
    void createEmployee_Returns400_WhenMissingRequiredFields() throws Exception {
        EmployeeRequestDto request = new EmployeeRequestDto();
        request.setFirstName("");

        mockMvc.perform(post("/api/v1/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getEmployeeById_Returns200_WhenFound() throws Exception {
        EmployeeResponseDto response = new EmployeeResponseDto();
        response.setId(1L);
        response.setFirstName("John");
        response.setLastName("Doe");
        response.setEmail("john@test.com");
        response.setDepartment("Engineering");
        response.setSalary(BigDecimal.valueOf(50000));
        response.setDateOfJoining(LocalDate.of(2024, 1, 15));
        response.setActive(true);

        when(employeeService.getEmployeeById(1L)).thenReturn(Optional.of(response));

        mockMvc.perform(get("/api/v1/employees/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstName").value("John"));
    }

    @Test
    void getEmployeeById_Returns404_WhenNotFound() throws Exception {
        when(employeeService.getEmployeeById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/employees/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAllEmployees_Returns200_WithEmptyList() throws Exception {
        when(employeeService.getAllEmployees(eq(0), eq(10), eq("ASC"), any(), any()))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/v1/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void getAllEmployees_Returns200_WithEmployeeList() throws Exception {
        EmployeeResponseDto emp1 = new EmployeeResponseDto();
        emp1.setId(1L);
        emp1.setFirstName("John");
        emp1.setLastName("Doe");
        emp1.setEmail("john@test.com");
        emp1.setDepartment("Engineering");
        emp1.setSalary(BigDecimal.valueOf(50000));
        emp1.setActive(true);

        EmployeeResponseDto emp2 = new EmployeeResponseDto();
        emp2.setId(2L);
        emp2.setFirstName("Jane");
        emp2.setLastName("Smith");
        emp2.setEmail("jane@test.com");
        emp2.setDepartment("Marketing");
        emp2.setSalary(BigDecimal.valueOf(45000));
        emp2.setActive(true);

        when(employeeService.getAllEmployees(eq(0), eq(10), eq("ASC"), any(), any()))
                .thenReturn(List.of(emp1, emp2));

        mockMvc.perform(get("/api/v1/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].id").value(2));
    }

    @Test
    void updateEmployee_Returns200_WhenValidUpdate() throws Exception {
        EmployeeRequestDto request = new EmployeeRequestDto();
        request.setFirstName("John");
        request.setLastName("Doe");
        request.setEmail("john.updated@company.com");
        request.setDepartment("Engineering");
        request.setSalary(BigDecimal.valueOf(60000));
        request.setDateOfJoining(LocalDate.of(2024, 1, 15));
        request.setActive(true);

        EmployeeResponseDto response = new EmployeeResponseDto();
        response.setId(1L);
        response.setFirstName("John");
        response.setLastName("Doe");
        response.setEmail("john.updated@company.com");
        response.setDepartment("Engineering");
        response.setSalary(BigDecimal.valueOf(60000));
        response.setActive(true);

        when(employeeService.updateEmployee(eq(1L), any())).thenReturn(response);

        mockMvc.perform(put("/api/v1/employees/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("john.updated@company.com"))
                .andExpect(jsonPath("$.salary").value(60000));
    }

    @Test
    void patchEmployee_Returns200_WhenValidPatch() throws Exception {
        EmployeeResponseDto response = new EmployeeResponseDto();
        response.setId(1L);
        response.setFirstName("John");
        response.setDepartment("Sales");
        response.setSalary(BigDecimal.valueOf(55000));
        response.setActive(true);

        when(employeeService.patchEmployee(eq(1L), any(), any(), any())).thenReturn(response);

        String patchJson = """
            {
              "salary": 55000,
              "department": "Sales",
              "active": true
            }
            """;

        mockMvc.perform(patch("/api/v1/employees/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.department").value("Sales"));
    }

    @Test
    void deleteEmployee_Returns204_WhenSoftDelete() throws Exception {
        mockMvc.perform(delete("/api/v1/employees/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void getEmployeesBySalaryRange_Returns200_WhenValidRange() throws Exception {
        EmployeeResponseDto response = new EmployeeResponseDto();
        response.setId(1L);
        response.setFirstName("John");
        response.setSalary(BigDecimal.valueOf(45000));

        when(employeeService.getEmployeesBySalaryRange(eq(BigDecimal.valueOf(40000)), eq(BigDecimal.valueOf(60000))))
                .thenReturn(List.of(response));

        mockMvc.perform(get("/api/v1/employees/salary-range")
                        .param("min", "40000")
                        .param("max", "60000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].salary").value(45000));
    }
}