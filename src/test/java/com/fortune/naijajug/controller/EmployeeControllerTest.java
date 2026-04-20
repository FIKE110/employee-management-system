package com.fortune.naijajug.controller;

import com.fortune.naijajug.dto.EmployeeRequestDto;
import com.fortune.naijajug.dto.EmployeeResponseDto;
import com.fortune.naijajug.exception.EmployeeNotFoundException;
import com.fortune.naijajug.exception.GlobalExceptionHandler;
import com.fortune.naijajug.service.EmployeeService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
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
class EmployeeControllerTest {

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
    void createEmployee_ShouldReturn201_WhenValidInput() throws Exception {
        EmployeeRequestDto request = new EmployeeRequestDto();
        request.setFirstName("John");
        request.setLastName("Doe");
        request.setEmail("john@test.com");
        request.setDepartment("Engineering");
        request.setSalary(BigDecimal.valueOf(50000));
        request.setDateOfJoining(LocalDate.of(2024, 1, 15));
        request.setActive(true);

        EmployeeResponseDto response = new EmployeeResponseDto();
        response.setId(1L);
        response.setFirstName("John");
        response.setLastName("Doe");
        response.setEmail("john@test.com");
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
                .andExpect(jsonPath("$.email").value("john@test.com"));
    }

    @Test
    void getEmployeeById_ShouldReturn200_WhenEmployeeExists() throws Exception {
        EmployeeResponseDto response = new EmployeeResponseDto();
        response.setId(1L);
        response.setFirstName("John");
        response.setEmail("john@test.com");

        when(employeeService.getEmployeeById(1L)).thenReturn(Optional.of(response));

        mockMvc.perform(get("/api/v1/employees/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("john@test.com"));
    }

    @Test
    void getEmployeeById_ShouldReturn404_WhenEmployeeNotFound() throws Exception {
        when(employeeService.getEmployeeById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/employees/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAllEmployees_ShouldReturn200_WithEmployeeList() throws Exception {
        EmployeeResponseDto emp1 = new EmployeeResponseDto();
        emp1.setId(1L);
        emp1.setFirstName("John");
        emp1.setEmail("john@test.com");

        EmployeeResponseDto emp2 = new EmployeeResponseDto();
        emp2.setId(2L);
        emp2.setFirstName("Jane");
        emp2.setEmail("jane@test.com");

        when(employeeService.getAllEmployees(eq(0), eq(10), eq("ASC"), any(), any()))
                .thenReturn(List.of(emp1, emp2));

        mockMvc.perform(get("/api/v1/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[1].id").value(2));
    }
}