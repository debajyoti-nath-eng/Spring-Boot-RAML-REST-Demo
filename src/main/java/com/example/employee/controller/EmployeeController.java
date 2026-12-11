package com.example.employee.controller;

import com.example.employee.dto.EmployeePatchRequest;
import com.example.employee.dto.EmployeeRequest;
import com.example.employee.dto.EmployeeResponse;
import com.example.employee.dto.PageResponse;
import com.example.employee.entity.Department;
import com.example.employee.entity.EmployeeStatus;
import com.example.employee.service.EmployeeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Implements the RAML resources {@code /employees} and {@code /employees/{id}} of
 * {@code raml/employee-api.raml}, with every HTTP method the contract declares:
 *
 * <ul>
 *   <li>{@code GET /api/v1/employees} - list with paging, sorting and filters (200)</li>
 *   <li>{@code POST /api/v1/employees} - create (201 + Location + ETag)</li>
 *   <li>{@code OPTIONS /api/v1/employees} - the supported methods (200 + Allow)</li>
 *   <li>{@code GET /api/v1/employees/{id}} - read (200 + ETag, or 304 with If-None-Match)</li>
 *   <li>{@code HEAD /api/v1/employees/{id}} - exists? and current ETag, no body</li>
 *   <li>{@code PUT /api/v1/employees/{id}} - replace (200), optional If-Match (412)</li>
 *   <li>{@code PATCH /api/v1/employees/{id}} - partial update (200), optional If-Match (412)</li>
 *   <li>{@code DELETE /api/v1/employees/{id}} - delete (204)</li>
 *   <li>{@code OPTIONS /api/v1/employees/{id}} - the supported methods (200 + Allow)</li>
 * </ul>
 *
 * <p>Constraints on path variables and query parameters ({@code @Min}, {@code @Pattern}...) use Spring MVC's
 * built-in method validation (no {@code @Validated} on the class), which reports failures as
 * {@code HandlerMethodValidationException}, a 400 ProblemDetail.
 *
 * <p>The controller only translates HTTP to service calls; errors become ProblemDetail responses in
 * {@link com.example.employee.exception.GlobalExceptionHandler}.
 */
@RestController
@RequestMapping(EmployeeController.BASE_PATH)
public class EmployeeController {

    /** Base path: the RAML {@code baseUri} path ({@code /api/{version}}) plus {@code /employees}. */
    public static final String BASE_PATH = "/api/v1/employees";

    /** RFC 7396 JSON Merge Patch media type, accepted by PATCH as well as plain JSON. */
    public static final String MERGE_PATCH_JSON = "application/merge-patch+json";

    private final EmployeeService service;

    public EmployeeController(EmployeeService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<EmployeeResponse> list(
            @RequestParam(required = false) Department department,
            @RequestParam(required = false) EmployeeStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "id") @Pattern(regexp = "id|lastName|hireDate|salary") String sort,
            @RequestParam(defaultValue = "asc") @Pattern(regexp = "asc|desc") String direction) {
        return service.search(department, status, page, size, sort, direction);
    }

    @PostMapping
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request) {
        EmployeeResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).eTag(created.etag()).body(created);
    }

    @RequestMapping(method = RequestMethod.OPTIONS)
    public ResponseEntity<Void> collectionOptions() {
        return ResponseEntity.ok()
                .allow(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.POST, HttpMethod.OPTIONS)
                .build();
    }

    /**
     * Returns the employee with its ETag. When the request has a matching If-None-Match header, Spring
     * MVC turns the response into {@code 304 Not Modified} with no body.
     */
    @GetMapping("/{id}")
    public ResponseEntity<EmployeeResponse> get(@PathVariable @Min(1) Long id) {
        EmployeeResponse employee = service.findById(id);
        return ResponseEntity.ok().eTag(employee.etag()).body(employee);
    }

    /** Like GET but without a body: a cheap existence check that also returns the current ETag. */
    @RequestMapping(value = "/{id}", method = RequestMethod.HEAD)
    public ResponseEntity<Void> head(@PathVariable @Min(1) Long id) {
        return ResponseEntity.ok().eTag(service.findById(id).etag()).build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmployeeResponse> replace(
            @PathVariable @Min(1) Long id,
            @RequestHeader(value = "If-Match", required = false) String ifMatch,
            @Valid @RequestBody EmployeeRequest request) {
        EmployeeResponse updated = service.replace(id, request, ifMatch);
        return ResponseEntity.ok().eTag(updated.etag()).body(updated);
    }

    @PatchMapping(value = "/{id}", consumes = {"application/json", MERGE_PATCH_JSON})
    public ResponseEntity<EmployeeResponse> patch(
            @PathVariable @Min(1) Long id,
            @RequestHeader(value = "If-Match", required = false) String ifMatch,
            @Valid @RequestBody EmployeePatchRequest patch) {
        EmployeeResponse updated = service.patch(id, patch, ifMatch);
        return ResponseEntity.ok().eTag(updated.etag()).body(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Min(1) Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @RequestMapping(value = "/{id}", method = RequestMethod.OPTIONS)
    public ResponseEntity<Void> itemOptions() {
        return ResponseEntity.ok()
                .allow(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.PUT, HttpMethod.PATCH,
                        HttpMethod.DELETE, HttpMethod.OPTIONS)
                .build();
    }
}
