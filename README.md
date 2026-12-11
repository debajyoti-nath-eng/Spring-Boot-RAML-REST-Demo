# Spring Boot RAML REST Demo

An **Employee Management** REST API built with Spring Boot 3.5 and Java 17, whose contract is written in
**RAML 1.0** (RESTful API Modeling Language). The RAML file is the single source of truth:

- it lives in [`src/main/resources/raml/`](src/main/resources/raml) with a type library and examples,
- the running service publishes it at `/raml/employee-api.raml`,
- **contract tests** parse it with `raml-parser-2` and fail the build if the Spring code drifts from it
  (missing or extra operations, query parameters, DTO fields, enum values), and
- the integration test sends the **RAML examples** to the real API.

Companion project: [Spring-Boot-Swagger-REST-Demo](https://github.com/debajyoti-nath-eng/Spring-Boot-Swagger-REST-Demo)
shows the same ideas with OpenAPI 3 / Swagger.

## Features

- Every REST HTTP method: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `HEAD` and `OPTIONS`
- Correct status codes: `200`, `201` + `Location`, `204`, `304`, `400`, `404`, `405`, `409`, `412`, `415`
- `ETag` from the JPA `@Version`, conditional `GET` (`If-None-Match` -> `304`) and optimistic locking (`If-Match` -> `412`)
- `PATCH` with `application/json` or `application/merge-patch+json` (only the fields sent are changed)
- Paging, whitelisted sorting and filtering on the list endpoint
- Bean Validation on bodies, path variables and query parameters
- RFC 9457 `ProblemDetail` errors (`application/problem+json`) with a per-field `errors` map
- Spring Data JPA with a JPQL search query, H2 in-memory database with demo data
- JUnit 5 + Mockito unit tests, `@WebMvcTest` and `@DataJpaTest` slice tests, RAML contract tests and an
  end-to-end test (57 tests), JaCoCo coverage report

## Package structure

```
src/main/java/com/example/employee
├── EmployeeRamlApplication.java     Spring Boot entry point
├── config/RamlSpecConfig.java       serves the RAML contract at /raml/**
├── controller/EmployeeController    HTTP layer: the RAML resources and methods
├── service/EmployeeService(Impl)    business rules, transactions, ETag checks
├── repository/EmployeeRepository    Spring Data JPA + JPQL
├── entity/                          Employee (JPA), Department, EmployeeStatus
├── dto/                             EmployeeRequest, EmployeePatchRequest, EmployeeResponse, PageResponse
├── mapper/EmployeeMapper            entity <-> DTO
└── exception/                       domain exceptions + GlobalExceptionHandler (ProblemDetail)

src/main/resources
├── raml/employee-api.raml           the RAML 1.0 contract (resource types, traits)
├── raml/types/employee-types.raml   RAML library: data types
├── raml/examples/*.json             examples included by the contract
├── application.properties
└── data.sql                         5 demo employees

src/test/java/com/example/employee
├── service/EmployeeServiceImplTest        Mockito: @Mock, @Spy, @InjectMocks, @Captor, BDD given/then
├── controller/EmployeeControllerTest      @WebMvcTest + @MockitoBean, every HTTP method and error
├── repository/EmployeeRepositoryTest      @DataJpaTest on H2
├── mapper/EmployeeMapperTest              plain JUnit 5
├── contract/EmployeeRamlContractTest      RAML <-> Spring mappings, DTOs and enums
└── integration/EmployeeApiIntegrationTest @SpringBootTest, full lifecycle with the RAML examples
```

## Endpoints

| Method | Path | Result |
|---|---|---|
| `GET` | `/api/v1/employees?department=&status=&page=&size=&sort=&direction=` | 200 page of employees |
| `POST` | `/api/v1/employees` | 201 + `Location` + `ETag`; 400; 409 duplicate e-mail |
| `OPTIONS` | `/api/v1/employees` | 200 + `Allow` |
| `GET` | `/api/v1/employees/{id}` | 200 + `ETag`; 304 with `If-None-Match`; 404 |
| `HEAD` | `/api/v1/employees/{id}` | 200 + `ETag`, no body; 404 |
| `PUT` | `/api/v1/employees/{id}` | 200; 400; 404; 409; 412 with a stale `If-Match` |
| `PATCH` | `/api/v1/employees/{id}` | 200; 400; 404; 409; 412 |
| `DELETE` | `/api/v1/employees/{id}` | 204; 404 |
| `OPTIONS` | `/api/v1/employees/{id}` | 200 + `Allow` |
| `GET` | `/raml/employee-api.raml` | the RAML contract (`application/raml+yaml`) |

## Quick start

Requires JDK 17 or later. The Maven wrapper downloads Maven 3.9.11.

```bash
./mvnw verify                      # build, run the 57 tests, coverage in target/site/jacoco
./mvnw spring-boot:run             # http://localhost:8081
```

On Windows use `mvnw.cmd`.

## curl examples

```bash
curl -i localhost:8081/api/v1/employees?department=ENGINEERING&sort=salary&direction=desc
curl -i -X POST localhost:8081/api/v1/employees -H 'Content-Type: application/json' \
     -d @src/main/resources/raml/examples/employee-request.json
curl -i localhost:8081/api/v1/employees/6 -H 'If-None-Match: "0"'          # 304
curl -I localhost:8081/api/v1/employees/6                                     # HEAD
curl -i -X PATCH localhost:8081/api/v1/employees/6 -H 'If-Match: "0"' \
     -H 'Content-Type: application/merge-patch+json' -d '{"jobTitle":"Lead"}'
curl -i -X OPTIONS localhost:8081/api/v1/employees/6
curl -i -X DELETE localhost:8081/api/v1/employees/6
curl localhost:8081/raml/employee-api.raml
```

## How the RAML contract is enforced

`EmployeeRamlContractTest` parses `employee-api.raml` (which also validates every example against its type) and
checks that:

1. the set of `METHOD path` pairs in the RAML equals the set Spring MVC registered under `/api/v1/employees`,
2. the list endpoint's RAML query parameters equal the controller's `@RequestParam`s,
3. the RAML types `EmployeeRequest`, `EmployeePatch` and `Employee` have exactly the fields of the Java records,
   with all `EmployeeRequest` properties required and all `EmployeePatch` properties optional, and
4. the RAML enums equal the Java enums.

To change the API, edit the RAML first; the failing test then shows what the code must change.

## License

Apache License 2.0, see [LICENSE](LICENSE).
