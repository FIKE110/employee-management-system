package com.fortune.naijajug.service;

import com.fortune.naijajug.dto.EmployeeRequestDto;
import com.fortune.naijajug.dto.EmployeeResponseDto;
import com.fortune.naijajug.dto.ImportResultDto;
import com.fortune.naijajug.entity.Employee;
import com.fortune.naijajug.exception.DuplicateEmailException;
import com.fortune.naijajug.exception.EmployeeNotFoundException;
import com.fortune.naijajug.exception.ExcelProcessingException;
import com.fortune.naijajug.repository.EmployeeRepository;
import jakarta.validation.Valid;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Validated
@Transactional
public class EmployeeServiceImpl implements EmployeeService {

    private static final BigDecimal MIN_SALARY_INTERN = new BigDecimal("15000");
    private static final BigDecimal MIN_SALARY_OTHER = new BigDecimal("30000");

    private final EmployeeRepository employeeRepository;

    public EmployeeServiceImpl(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Override
    public EmployeeResponseDto createEmployee(@Valid EmployeeRequestDto dto) {
        validateSalaryFloor(dto.getDepartment(), dto.getSalary());
        checkDuplicateEmail(null, dto.getEmail());

        Employee employee = mapDtoToEntity(dto);
        Employee saved = employeeRepository.save(employee);
        return EmployeeResponseDto.fromEntity(saved);
    }

    @Override
    public List<EmployeeResponseDto> getAllEmployees(int page, int size, String sort, String department, Boolean active) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(sort != null ? sort : "ASC"), "id"));

        Page<Employee> employeePage;
        if (department != null && active != null) {
            employeePage = employeeRepository.findAll(pageable);
            List<Employee> filtered = employeeRepository.findByDepartment(department).stream()
                .filter(e -> e.getActive().equals(active))
                .toList();
            return filtered.stream().map(EmployeeResponseDto::fromEntity).collect(Collectors.toList());
        } else if (department != null) {
            return employeeRepository.findByDepartment(department).stream()
                .map(EmployeeResponseDto::fromEntity).collect(Collectors.toList());
        } else if (active != null && active) {
            return employeeRepository.findByActiveTrue().stream()
                .map(EmployeeResponseDto::fromEntity).collect(Collectors.toList());
        }
        Page<Employee> all = employeeRepository.findAll(pageable);
        return all.getContent().stream().map(EmployeeResponseDto::fromEntity).collect(Collectors.toList());
    }

    @Override
    public Optional<EmployeeResponseDto> getEmployeeById(Long id) {
        return employeeRepository.findById(id).map(EmployeeResponseDto::fromEntity);
    }

    @Override
    public EmployeeResponseDto updateEmployee(Long id, @Valid EmployeeRequestDto dto) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new EmployeeNotFoundException(id));

        validateSalaryFloor(dto.getDepartment(), dto.getSalary());
        checkDuplicateEmail(id, dto.getEmail());

        employee.setFirstName(dto.getFirstName());
        employee.setLastName(dto.getLastName());
        employee.setEmail(dto.getEmail());
        employee.setDepartment(dto.getDepartment());
        employee.setSalary(dto.getSalary());
        employee.setDateOfJoining(dto.getDateOfJoining());
        employee.setActive(dto.getActive());

        Employee updated = employeeRepository.save(employee);
        return EmployeeResponseDto.fromEntity(updated);
    }

    @Override
    public EmployeeResponseDto patchEmployee(Long id, BigDecimal salary, String department, Boolean active) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new EmployeeNotFoundException(id));

        if (salary != null) {
            validateSalaryFloor(employee.getDepartment(), salary);
            employee.setSalary(salary);
        }
        if (department != null) {
            if (salary != null) {
                validateSalaryFloor(department, salary);
            }
            employee.setDepartment(department);
        }
        if (active != null) {
            employee.setActive(active);
        }

        Employee updated = employeeRepository.save(employee);
        return EmployeeResponseDto.fromEntity(updated);
    }

    @Override
    public void softDeleteEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new EmployeeNotFoundException(id));
        employee.setActive(false);
        employeeRepository.save(employee);
    }

    @Override
    public void hardDeleteEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
            .orElseThrow(() -> new EmployeeNotFoundException(id));
        if (employee.getActive()) {
            throw new IllegalStateException("Cannot hard delete an active employee");
        }
        employeeRepository.delete(employee);
    }

    @Override
    public List<EmployeeResponseDto> getEmployeesBySalaryRange(BigDecimal min, BigDecimal max) {
        return employeeRepository.findBySalaryRange(min, max).stream()
            .map(EmployeeResponseDto::fromEntity)
            .collect(Collectors.toList());
    }

    @Override
    public List<Employee> findByDepartment(String department) {
        return employeeRepository.findByDepartment(department);
    }

    @Override
    public List<Employee> findByActiveTrue() {
        return employeeRepository.findByActiveTrue();
    }

    private void validateSalaryFloor(String department, BigDecimal salary) {
        BigDecimal minSalary = department.equalsIgnoreCase("Intern") ? MIN_SALARY_INTERN : MIN_SALARY_OTHER;
        if (salary.compareTo(minSalary) < 0) {
            throw new IllegalArgumentException("Salary below " + minSalary + " is not allowed for department: " + department);
        }
    }

    private void checkDuplicateEmail(Long id, String email) {
        Optional<Employee> existing = employeeRepository.findByEmail(email);
        if (existing.isPresent() && (id == null || !existing.get().getId().equals(id))) {
            throw new DuplicateEmailException("Email already exists: " + email);
        }
    }

    private Employee mapDtoToEntity(EmployeeRequestDto dto) {
        Employee employee = new Employee();
        employee.setFirstName(dto.getFirstName());
        employee.setLastName(dto.getLastName());
        employee.setEmail(dto.getEmail());
        employee.setDepartment(dto.getDepartment());
        employee.setSalary(dto.getSalary());
        employee.setDateOfJoining(dto.getDateOfJoining());
        employee.setActive(dto.getActive() != null ? dto.getActive() : true);
        return employee;
    }

    @Override
    public ImportResultDto importEmployees(MultipartFile file) {
        List<String> errors = new ArrayList<>();
        int successCount = 0;
        int failureCount = 0;

try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

            Map<String, Integer> headerMap = parseHeaderRow(sheet.getRow(0));

            int firstNameIdx = headerMap.getOrDefault("first name", 0);
            int lastNameIdx = headerMap.getOrDefault("last name", 1);
            int emailIdx = headerMap.getOrDefault("email", 2);
            int departmentIdx = headerMap.getOrDefault("department", 3);
            int salaryIdx = headerMap.getOrDefault("salary", 4);
            int dateIdx = headerMap.getOrDefault("date of joining", 5);
            int activeIdx = headerMap.getOrDefault("active", 6);

            for (int rowNum = 1; rowNum <= sheet.getLastRowNum(); rowNum++) {
                Row row = sheet.getRow(rowNum);
                if (row == null || isEmptyRow(row)) continue;

                try {
                    EmployeeRequestDto dto = new EmployeeRequestDto();
                    dto.setFirstName(getCellValueAsString(row.getCell(firstNameIdx)));
                    dto.setLastName(getCellValueAsString(row.getCell(lastNameIdx)));
                    dto.setEmail(getCellValueAsString(row.getCell(emailIdx)));
                    dto.setDepartment(getCellValueAsString(row.getCell(departmentIdx)));

                    Cell salaryCell = row.getCell(salaryIdx);
                    if (salaryCell != null && !isCellEmpty(salaryCell)) {
                        dto.setSalary(parseSalaryCell(salaryCell));
                    }

                    Cell dateCell = row.getCell(dateIdx);
                    if (dateCell != null && !isCellEmpty(dateCell)) {
                        dto.setDateOfJoining(parseDateCell(dateCell));
                    }

                    Cell activeCell = row.getCell(activeIdx);
                    if (activeCell != null && !isCellEmpty(activeCell)) {
                        dto.setActive(parseBooleanCell(activeCell));
                    } else {
                        dto.setActive(true);
                    }

                    Set<ConstraintViolation<EmployeeRequestDto>> violations = validator.validate(dto);

                    if (!violations.isEmpty()) {
                        for (ConstraintViolation<EmployeeRequestDto> v : violations) {
                            errors.add("Row " + (rowNum + 1) + ": " + v.getPropertyPath() + " - " + v.getMessage());
                        }
                        failureCount++;
                        continue;
                    }

                    validateSalaryFloor(dto.getDepartment(), dto.getSalary());
                    checkDuplicateEmail(null, dto.getEmail());

                    Employee employee = mapDtoToEntity(dto);
                    employeeRepository.save(employee);
                    successCount++;
                } catch (Exception e) {
                    errors.add("Row " + (rowNum + 1) + ": " + e.getMessage());
                    failureCount++;
                }
            }
        } catch (Exception e) {
            throw new ExcelProcessingException("Failed to process Excel file: " + e.getMessage());
        }

        return new ImportResultDto(successCount, failureCount, errors);
    }

    private Map<String, Integer> parseHeaderRow(Row headerRow) {
        Map<String, Integer> headerMap = new HashMap<>();
        if (headerRow == null) {
            headerMap.put("first name", 0);
            headerMap.put("last name", 1);
            headerMap.put("email", 2);
            headerMap.put("department", 3);
            headerMap.put("salary", 4);
            headerMap.put("date of joining", 5);
            headerMap.put("active", 6);
            return headerMap;
        }

        for (int i = 0; i < headerRow.getLastCellNum(); i++) {
            Cell cell = headerRow.getCell(i);
            if (cell != null) {
                String header = getCellValueAsString(cell).toLowerCase().trim();
                headerMap.put(header, i);
            }
        }
        return headerMap;
    }

    private boolean isEmptyRow(Row row) {
        if (row == null) return true;
        for (int i = 0; i < row.getLastCellNum(); i++) {
            Cell cell = row.getCell(i);
            if (cell != null && !isCellEmpty(cell)) {
                return false;
            }
        }
        return true;
    }

    private boolean isCellEmpty(Cell cell) {
        if (cell == null) return true;
        CellType type = cell.getCellType();
        if (type == CellType.BLANK) return true;
        if (type == CellType.STRING) return cell.getStringCellValue().trim().isEmpty();
        return false;
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) return "";
        CellType type = cell.getCellType();
        if (type == CellType.STRING) return cell.getStringCellValue();
        if (type == CellType.NUMERIC) return String.valueOf(cell.getNumericCellValue());
        if (type == CellType.BOOLEAN) return String.valueOf(cell.getBooleanCellValue());
        return "";
    }

    private boolean isHeaderRow(Row row) {
        if (row == null || row.getCell(0) == null) return false;
        String firstCell = getCellValueAsString(row.getCell(0)).toLowerCase();
        return firstCell.equals("id") || firstCell.equals("first name");
    }

    private BigDecimal parseSalaryCell(Cell cell) {
        try {
            CellType type = cell.getCellType();
            if (type == CellType.STRING) {
                return new BigDecimal(cell.getStringCellValue().trim());
            } else if (type == CellType.NUMERIC) {
                return BigDecimal.valueOf(cell.getNumericCellValue());
            } else if (type == CellType.FORMULA) {
                CellType formulaType = cell.getCachedFormulaResultType();
                if (formulaType == CellType.STRING) {
                    return new BigDecimal(cell.getStringCellValue().trim());
                } else if (formulaType == CellType.NUMERIC) {
                    return BigDecimal.valueOf(cell.getNumericCellValue());
                }
            }
            throw new IllegalArgumentException("Cannot parse salary from cell");
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid salary value: " + getCellValueAsString(cell));
        }
    }

    private LocalDate parseDateCell(Cell cell) {
        try {
            CellType type = cell.getCellType();
            if (type == CellType.STRING) {
                return LocalDate.parse(cell.getStringCellValue().trim());
            } else if (type == CellType.NUMERIC) {
                return cell.getLocalDateTimeCellValue().toLocalDate();
            } else if (type == CellType.FORMULA) {
                CellType formulaType = cell.getCachedFormulaResultType();
                if (formulaType == CellType.STRING) {
                    return LocalDate.parse(cell.getStringCellValue().trim());
                } else if (formulaType == CellType.NUMERIC) {
                    return cell.getLocalDateTimeCellValue().toLocalDate();
                }
            }
            throw new IllegalArgumentException("Cannot parse date from cell");
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid date value: " + getCellValueAsString(cell));
        }
    }

    private Boolean parseBooleanCell(Cell cell) {
        try {
            CellType type = cell.getCellType();
            if (type == CellType.STRING) {
                return Boolean.parseBoolean(cell.getStringCellValue().trim());
            } else if (type == CellType.BOOLEAN) {
                return cell.getBooleanCellValue();
            } else if (type == CellType.NUMERIC) {
                return cell.getNumericCellValue() != 0;
            } else if (type == CellType.FORMULA) {
                CellType formulaType = cell.getCachedFormulaResultType();
                if (formulaType == CellType.STRING) {
                    return Boolean.parseBoolean(cell.getStringCellValue().trim());
                } else if (formulaType == CellType.BOOLEAN) {
                    return cell.getBooleanCellValue();
                } else if (formulaType == CellType.NUMERIC) {
                    return cell.getNumericCellValue() != 0;
                }
            }
            return true;
        } catch (Exception e) {
            return true;
        }
    }

    @Override
    public byte[] exportToExcel(String department, Boolean active) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Employees");

            CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);

            String[] headers = {"ID", "First Name", "Last Name", "Email", "Department", "Salary", "Date of Joining", "Active", "Created At", "Updated At"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            List<Employee> employees = getFilteredEmployees(department, active);
            CellStyle evenRowStyle = workbook.createCellStyle();
            evenRowStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
            evenRowStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            CellStyle numericStyle = workbook.createCellStyle();
            DataFormat format = workbook.createDataFormat();
            numericStyle.setDataFormat(format.getFormat("#,##0.00"));

            for (int i = 0; i < employees.size(); i++) {
                Employee emp = employees.get(i);
                Row row = sheet.createRow(i + 1);
                if (i % 2 == 1) {
                    row.setRowStyle(evenRowStyle);
                }

                row.createCell(0).setCellValue(emp.getId());
                row.createCell(1).setCellValue(emp.getFirstName());
                row.createCell(2).setCellValue(emp.getLastName());
                row.createCell(3).setCellValue(emp.getEmail());
                row.createCell(4).setCellValue(emp.getDepartment());

                Cell salaryCell = row.createCell(5);
                salaryCell.setCellStyle(numericStyle);
                salaryCell.setCellValue(emp.getSalary().doubleValue());

                row.createCell(6).setCellValue(emp.getDateOfJoining().toString());
                row.createCell(7).setCellValue(emp.getActive());
                row.createCell(8).setCellValue(emp.getCreatedAt() != null ? emp.getCreatedAt().toString() : "");
                row.createCell(9).setCellValue(emp.getUpdatedAt() != null ? emp.getUpdatedAt().toString() : "");
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            return writeWorkbookToByteArray(workbook);
        } catch (Exception e) {
            throw new ExcelProcessingException("Failed to export Excel: " + e.getMessage());
        }
    }

    @Override
    public byte[] exportToPdf(String department, Boolean active) {
        List<Employee> employees = getFilteredEmployees(department, active);

        try {
            com.itextpdf.text.Document document = new com.itextpdf.text.Document();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            com.itextpdf.text.pdf.PdfWriter.getInstance(document, baos);
            document.open();

            com.itextpdf.text.Font titleFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 16, com.itextpdf.text.Font.BOLD);
            com.itextpdf.text.Font headerFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10, com.itextpdf.text.Font.BOLD);
            com.itextpdf.text.Font normalFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10);
            com.itextpdf.text.Font smallFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 8);

            com.itextpdf.text.Paragraph title = new com.itextpdf.text.Paragraph("Employee Report", titleFont);
            title.setAlignment(com.itextpdf.text.Element.ALIGN_CENTER);
            document.add(title);

            document.add(new com.itextpdf.text.Paragraph("Generated: " + LocalDateTime.now(), normalFont));
            document.add(new com.itextpdf.text.Paragraph("Total Records: " + employees.size(), normalFont));
            document.add(new com.itextpdf.text.Paragraph(" "));

            float[] columnWidths = {40f, 70f, 90f, 70f, 60f, 60f, 40f};
            com.itextpdf.text.pdf.PdfPTable table = new com.itextpdf.text.pdf.PdfPTable(7);
            table.setWidths(columnWidths);
            table.setTotalWidth(430f);
            table.setLockedWidth(true);
            table.setPaddingTop(3);

            String[] headers = {"ID", "Full Name", "Email", "Department", "Salary", "Date of Joining", "Status"};
            for (String header : headers) {
                com.itextpdf.text.pdf.PdfPCell headerCell = new com.itextpdf.text.pdf.PdfPCell(new com.itextpdf.text.Phrase(header, headerFont));
                headerCell.setBackgroundColor(new com.itextpdf.text.BaseColor(200, 200, 200));
                headerCell.setHorizontalAlignment(com.itextpdf.text.Element.ALIGN_CENTER);
                headerCell.setPaddingTop(5);
                headerCell.setPaddingBottom(5);
                table.addCell(headerCell);
            }

            boolean alternate = false;
            for (Employee emp : employees) {
                com.itextpdf.text.BaseColor rowColor = alternate ?
                    new com.itextpdf.text.BaseColor(245, 245, 245) :
                    new com.itextpdf.text.BaseColor(255, 255, 255);
                com.itextpdf.text.BaseColor textColor = emp.getActive() ?
                    new com.itextpdf.text.BaseColor(0, 0, 0) :
                    new com.itextpdf.text.BaseColor(128, 128, 128);
                alternate = !alternate;

                addPdfCell(table, emp.getId().toString(), rowColor, textColor);
                addPdfCell(table, emp.getFirstName() + " " + emp.getLastName(), rowColor, textColor);
                addPdfCell(table, emp.getEmail(), rowColor, textColor);
                addPdfCell(table, emp.getDepartment(), rowColor, textColor);
                addPdfCell(table, "$" + emp.getSalary(), rowColor, textColor, com.itextpdf.text.Element.ALIGN_RIGHT);
                addPdfCell(table, emp.getDateOfJoining().toString(), rowColor, textColor);
                addPdfCell(table, emp.getActive() ? "Active" : "Inactive", rowColor, textColor);
            }

            document.add(table);

            int totalPages = 1;
            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new ExcelProcessingException("Failed to generate PDF: " + e.getMessage());
        }
    }

    private void addPdfCell(com.itextpdf.text.pdf.PdfPTable table, String text, com.itextpdf.text.BaseColor bgColor, com.itextpdf.text.BaseColor textColor) {
        addPdfCell(table, text, bgColor, textColor, com.itextpdf.text.Element.ALIGN_LEFT);
    }

    private void addPdfCell(com.itextpdf.text.pdf.PdfPTable table, String text, com.itextpdf.text.BaseColor bgColor, com.itextpdf.text.BaseColor textColor, int alignment) {
        com.itextpdf.text.Font font = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 9);
        com.itextpdf.text.Phrase phrase = new com.itextpdf.text.Phrase(text, font);
        phrase.getFont().setColor(textColor);
        com.itextpdf.text.pdf.PdfPCell cell = new com.itextpdf.text.pdf.PdfPCell(phrase);
        cell.setBackgroundColor(bgColor);
        cell.setHorizontalAlignment(alignment);
        cell.setPaddingTop(3);
        cell.setPaddingBottom(3);
        table.addCell(cell);
    }

    private List<Employee> getFilteredEmployees(String department, Boolean active) {
        if (department != null && active != null) {
            return employeeRepository.findByDepartment(department).stream()
                .filter(e -> e.getActive().equals(active))
                .collect(Collectors.toList());
        } else if (department != null) {
            return employeeRepository.findByDepartment(department);
        } else if (active != null && active) {
            return employeeRepository.findByActiveTrue();
        }
        return employeeRepository.findAll();
    }

    private byte[] writeWorkbookToByteArray(Workbook workbook) throws java.io.IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        workbook.write(baos);
        return baos.toByteArray();
    }
}