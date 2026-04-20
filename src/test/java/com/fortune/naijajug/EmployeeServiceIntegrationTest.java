package com.fortune.naijajug;

import com.fortune.naijajug.dto.EmployeeRequestDto;
import com.fortune.naijajug.dto.EmployeeResponseDto;
import com.fortune.naijajug.repository.EmployeeRepository;
import com.fortune.naijajug.service.EmployeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Transactional
class EmployeeServiceIntegrationTest {

    @Autowired
    private EmployeeService employeeService;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private TestRestTemplate restTemplate;

    @BeforeEach
    void setUp() {
        employeeRepository.deleteAll();
    }

    @Test
    void contextLoads() {
        assertThat(employeeService).isNotNull();
        assertThat(employeeRepository).isNotNull();
    }

    @Test
    void createAndRetrieveEmployee() {
        EmployeeRequestDto request = new EmployeeRequestDto();
        request.setFirstName("Integration");
        request.setLastName("Test");
        request.setEmail("integration-" + UUID.randomUUID() + "@test.com");
        request.setDepartment("QA");
        request.setSalary(BigDecimal.valueOf(40000));
        request.setDateOfJoining(LocalDate.now());
        request.setActive(true);

        EmployeeResponseDto created = employeeService.createEmployee(request);

        assertThat(created.getId()).isNotNull();
        assertThat(created.getEmail()).contains("integration-");

        Optional<EmployeeResponseDto> found = employeeService.getEmployeeById(created.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getFirstName()).isEqualTo("Integration");
    }

    @Test
    void createEmployee_ThrowsException_WhenSalaryBelowMinimum() {
        EmployeeRequestDto request = new EmployeeRequestDto();
        request.setFirstName("Intern");
        request.setLastName("Test");
        request.setEmail("intern-" + UUID.randomUUID() + "@test.com");
        request.setDepartment("Intern");
        request.setSalary(BigDecimal.valueOf(10000));
        request.setDateOfJoining(LocalDate.now());
        request.setActive(true);

        assertThatThrownBy(() -> employeeService.createEmployee(request))
                .hasMessageContaining("Salary below");
    }

    @Test
    void createEmployee_ThrowsException_WhenDuplicateEmail() {
        String uniqueEmail = "duplicate-" + UUID.randomUUID() + "@test.com";

        EmployeeRequestDto request = new EmployeeRequestDto();
        request.setFirstName("First");
        request.setLastName("User");
        request.setEmail(uniqueEmail);
        request.setDepartment("Engineering");
        request.setSalary(BigDecimal.valueOf(50000));
        request.setDateOfJoining(LocalDate.now());
        request.setActive(true);

        employeeService.createEmployee(request);

        EmployeeRequestDto duplicate = new EmployeeRequestDto();
        duplicate.setFirstName("Second");
        duplicate.setLastName("User");
        duplicate.setEmail(uniqueEmail);
        duplicate.setDepartment("Engineering");
        duplicate.setSalary(BigDecimal.valueOf(50000));
        duplicate.setDateOfJoining(LocalDate.now());
        duplicate.setActive(true);

        assertThatThrownBy(() -> employeeService.createEmployee(duplicate))
                .hasMessageContaining("Email already exists");
    }

    @Test
    void updateEmployee_Success() {
        EmployeeRequestDto createRequest = new EmployeeRequestDto();
        createRequest.setFirstName("Original");
        createRequest.setLastName("Name");
        createRequest.setEmail("original-" + UUID.randomUUID() + "@test.com");
        createRequest.setDepartment("Engineering");
        createRequest.setSalary(BigDecimal.valueOf(50000));
        createRequest.setDateOfJoining(LocalDate.now());
        createRequest.setActive(true);

        EmployeeResponseDto created = employeeService.createEmployee(createRequest);

        EmployeeRequestDto updateRequest = new EmployeeRequestDto();
        updateRequest.setFirstName("Updated");
        updateRequest.setLastName("Name");
        updateRequest.setEmail("updated-" + UUID.randomUUID() + "@test.com");
        updateRequest.setDepartment("Sales");
        updateRequest.setSalary(BigDecimal.valueOf(55000));
        updateRequest.setDateOfJoining(LocalDate.now());
        updateRequest.setActive(true);

        EmployeeResponseDto updated = employeeService.updateEmployee(created.getId(), updateRequest);

        assertThat(updated.getFirstName()).isEqualTo("Updated");
        assertThat(updated.getEmail()).contains("updated-");
    }

    @Test
    void softDeleteAndHardDelete_Success() {
        EmployeeRequestDto request = new EmployeeRequestDto();
        request.setFirstName("ToDelete");
        request.setLastName("Test");
        request.setEmail("delete-" + UUID.randomUUID() + "@test.com");
        request.setDepartment("Engineering");
        request.setSalary(BigDecimal.valueOf(50000));
        request.setDateOfJoining(LocalDate.now());
        request.setActive(true);

        EmployeeResponseDto created = employeeService.createEmployee(request);

        employeeService.softDeleteEmployee(created.getId());

        Optional<EmployeeResponseDto> afterSoftDelete = employeeService.getEmployeeById(created.getId());
        assertThat(afterSoftDelete.get().getActive()).isFalse();

        employeeService.hardDeleteEmployee(created.getId());

        Optional<EmployeeResponseDto> afterHardDelete = employeeService.getEmployeeById(created.getId());
        assertThat(afterHardDelete).isEmpty();
    }

    @Test
    void hardDelete_ThrowsException_WhenEmployeeActive() {
        EmployeeRequestDto request = new EmployeeRequestDto();
        request.setFirstName("Active");
        request.setLastName("User");
        request.setEmail("active-" + UUID.randomUUID() + "@test.com");
        request.setDepartment("Engineering");
        request.setSalary(BigDecimal.valueOf(50000));
        request.setDateOfJoining(LocalDate.now());
        request.setActive(true);

        EmployeeResponseDto created = employeeService.createEmployee(request);

        assertThatThrownBy(() -> employeeService.hardDeleteEmployee(created.getId()))
                .hasMessageContaining("Cannot hard delete an active employee");
    }

    @Test
    void getAllEmployees_WithPagination() {
        for (int i = 1; i <= 5; i++) {
            EmployeeRequestDto request = new EmployeeRequestDto();
            request.setFirstName("Employee" + i);
            request.setLastName("Test");
            request.setEmail("emp" + i + "-" + UUID.randomUUID() + "@test.com");
            request.setDepartment("Engineering");
            request.setSalary(BigDecimal.valueOf(50000));
            request.setDateOfJoining(LocalDate.now());
            request.setActive(true);
            employeeService.createEmployee(request);
        }

        var page0 = employeeService.getAllEmployees(0, 3, "ASC", null, null);
        assertThat(page0).hasSize(3);

        var page1 = employeeService.getAllEmployees(1, 3, "ASC", null, null);
        assertThat(page1).hasSize(2);
    }

    @Test
    void getAllEmployees_FilterByActive() {
        EmployeeRequestDto active = new EmployeeRequestDto();
        active.setFirstName("Active");
        active.setLastName("User");
        active.setEmail("active-" + UUID.randomUUID() + "@test.com");
        active.setDepartment("Engineering");
        active.setSalary(BigDecimal.valueOf(50000));
        active.setDateOfJoining(LocalDate.now());
        active.setActive(true);
        employeeService.createEmployee(active);

        EmployeeRequestDto inactive = new EmployeeRequestDto();
        inactive.setFirstName("Inactive");
        inactive.setLastName("User");
        inactive.setEmail("inactive-" + UUID.randomUUID() + "@test.com");
        inactive.setDepartment("Engineering");
        inactive.setSalary(BigDecimal.valueOf(50000));
        inactive.setDateOfJoining(LocalDate.now());
        inactive.setActive(false);
        employeeService.createEmployee(inactive);

        var activeOnly = employeeService.getAllEmployees(0, 10, "ASC", null, true);
        assertThat(activeOnly).hasSize(1);
        assertThat(activeOnly.get(0).getActive()).isTrue();
    }

    @Test
    void restTemplate_GetAllEmployees_Returns200() {
        for (int i = 1; i <= 3; i++) {
            EmployeeRequestDto request = new EmployeeRequestDto();
            request.setFirstName("Emp" + i);
            request.setLastName("Test");
            request.setEmail("emp" + i + "-" + UUID.randomUUID() + "@test.com");
            request.setDepartment("Engineering");
            request.setSalary(BigDecimal.valueOf(50000));
            request.setDateOfJoining(LocalDate.now());
            request.setActive(true);
            employeeService.createEmployee(request);
        }

        ResponseEntity<String> response = restTemplate.getForEntity(
                "/api/v1/employees",
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void restTemplate_Returns404_WhenNotFound() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/api/v1/employees/99999",
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}