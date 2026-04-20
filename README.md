# Employee Management System

A Spring Boot REST API for managing employee records with full CRUD operations, Excel import/export, and PDF report generation.

## Tech Stack

- Java 21
- Spring Boot 3.5.13
- Spring Data JPA
- Spring Validation
- H2 In-Memory Database
- Apache POI (Excel)
- iTextPDF (PDF)
- Lombok
- OpenAPI/Swagger Documentation
- Maven

## Getting Started

### Prerequisites

- Java 21 or higher
- Maven 3.8+

### Build and Run

```bash
mvn clean install
mvn spring-boot:run
```

The application starts on port 8080 (default Spring Boot port).

### Access Points

- API: http://localhost:8080/api/v1/employees
- H2 Console: http://localhost:8080/h2-console
- Swagger Docs: http://localhost:8080/docs
- OpenAPI JSON: http://localhost:8080/v3/docs

For H2 Console: JDBC URL = `jdbc:h2:mem:employeedb`, Username = `sa`, Password = (empty)

## Features

### CRUD Operations

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/employees` | Create new employee |
| GET | `/api/v1/employees` | List all (paginated, filterable) |
| GET | `/api/v1/employees/{id}` | Get employee by ID |
| PUT | `/api/v1/employees/{id}` | Full update |
| PATCH | `/api/v1/employees/{id}` | Partial update (salary, department, active) |
| DELETE | `/api/v1/employees/{id}` | Soft delete (sets active=false) |
| DELETE | `/api/v1/employees/{id}/hard` | Hard delete (permanent) |

### Query Parameters

- `page` - Page number (default: 0)
- `size` - Page size (default: 10)
- `sort` - Sort direction ASC/DESC (default: ASC)
- `department` - Filter by department
- `active` - Filter by active status

### Additional Endpoints

- `GET /api/v1/employees/salary-range?min=X&max=Y` - Filter by salary range
- `POST /api/v1/employees/import` - Import employees from Excel (.xlsx)
- `GET /api/v1/employees/export/excel` - Export to Excel
- `GET /api/v1/employees/export/pdf` - Export to PDF

## Business Rules

- **Minimum Salary**: Interns require minimum ₦15,000, all other departments require ₦30,000
- **Email**: Must be unique across all employees
- **Hard Delete**: Only inactive employees can be permanently deleted

## Data Model

### Employee Entity

| Field | Type | Constraints |
|-------|------|-------------|
| id | Long | Auto-generated |
| firstName | String | Required, max 50 chars |
| lastName | String | Required, max 50 chars |
| email | String | Required, unique, valid email |
| department | String | Required, max 100 chars |
| salary | BigDecimal | Required, positive |
| dateOfJoining | LocalDate | Required, not future |
| active | Boolean | Required, default true |
| createdAt | LocalDateTime | Auto-set on create |
| updatedAt | LocalDateTime | Auto-set on update |

## Validation

All endpoints validate input using Jakarta Bean Validation. Invalid requests return 400 with field-level error details.

Custom validation includes:
- Salary floor based on department
- Duplicate email check
- File format validation for imports

## Error Handling

Global exception handler returns consistent error responses:

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Employee not found with id: 999"
}
```

## Import/Export

### Excel Import

Upload a .xlsx file with columns in order:
1. First Name
2. Last Name
3. Email
4. Department
5. Salary
6. Date of Joining (YYYY-MM-DD)
7. Active (true/false)

Returns import summary with success/failure counts and error details per row.

### Excel Export

Generates styled Excel file with:
- Formatted headers
- Alternating row colors
- Proper number formatting
- Auto-sized columns

### PDF Export

Generates PDF report with:
- Title and metadata
- Formatted table
- Gray text for inactive employees
- Row alternation

## Project Structure

```
src/
├── main/
│   ├── java/com/fortune/naijajug/
│   │   ├── controller/      # REST endpoints
│   │   ├── service/         # Business logic
│   │   ├── repository/      # Data access
│   │   ├── entity/          # JPA entities
│   │   ├── dto/             # Data transfer objects
│   │   ├── exception/       # Custom exceptions
│   │   └── config/          # Configuration
│   └── resources/
│       └── application.properties
└── test/
    └── java/                # Unit tests
```

## Testing

Run tests with:

```bash
mvn test
```

The project includes three test suites:
- **Unit tests** (`EmployeeControllerTest`) - Pure unit tests with @Mock
- **WebMvc tests** (`EmployeeControllerWebMvcTest`) - @WebMvcTest slice tests for controller layer
- **Integration tests** (`EmployeeServiceIntegrationTest`) - @SpringBootTest with full context

## Configuration

Key settings in `application.properties`:

```properties
server.port=8080
spring.h2.console.enabled=true
spring.jpa.hibernate.ddl-auto=create-drop
```

## License

MIT License
