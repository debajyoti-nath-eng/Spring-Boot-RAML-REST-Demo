package com.example.employee.service;

import com.example.employee.dto.EmployeePatchRequest;
import com.example.employee.dto.EmployeeRequest;
import com.example.employee.dto.EmployeeResponse;
import com.example.employee.dto.PageResponse;
import com.example.employee.entity.Department;
import com.example.employee.entity.Employee;
import com.example.employee.entity.EmployeeStatus;
import com.example.employee.exception.DuplicateEmailException;
import com.example.employee.exception.EmployeeNotFoundException;
import com.example.employee.exception.PreconditionFailedException;
import com.example.employee.mapper.EmployeeMapper;
import com.example.employee.repository.EmployeeRepository;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Default {@link EmployeeService}: validation of business rules, then the repository. */
@Service
@Transactional
public class EmployeeServiceImpl implements EmployeeService {

    /** Properties a client may sort by (the RAML {@code sort} enum); anything else is rejected. */
    static final Set<String> SORTABLE = Set.of("id", "lastName", "hireDate", "salary");

    private final EmployeeRepository repository;
    private final EmployeeMapper mapper;

    public EmployeeServiceImpl(EmployeeRepository repository, EmployeeMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> search(Department department, EmployeeStatus status,
                                                 int page, int size, String sort, String direction) {
        if (!SORTABLE.contains(sort)) {
            throw new IllegalArgumentException("Cannot sort by " + sort);
        }
        Sort order = Sort.by(Sort.Direction.fromString(direction), sort);
        return PageResponse.from(repository.search(department, status, PageRequest.of(page, size, order)),
                mapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse findById(Long id) {
        return mapper.toResponse(load(id));
    }

    @Override
    public EmployeeResponse create(EmployeeRequest request) {
        if (repository.existsByEmailIgnoreCase(request.email().trim())) {
            throw new DuplicateEmailException(request.email().trim().toLowerCase());
        }
        return mapper.toResponse(repository.save(mapper.toEntity(request)));
    }

    @Override
    public EmployeeResponse replace(Long id, EmployeeRequest request, String ifMatch) {
        Employee employee = load(id);
        checkIfMatch(ifMatch, employee);
        checkEmailFree(request.email(), id);
        mapper.copy(request, employee);
        return mapper.toResponse(repository.saveAndFlush(employee));
    }

    @Override
    public EmployeeResponse patch(Long id, EmployeePatchRequest patch, String ifMatch) {
        Employee employee = load(id);
        checkIfMatch(ifMatch, employee);
        if (patch.email() != null) {
            checkEmailFree(patch.email(), id);
        }
        mapper.applyPatch(patch, employee);
        return mapper.toResponse(repository.saveAndFlush(employee));
    }

    @Override
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new EmployeeNotFoundException(id);
        }
        repository.deleteById(id);
    }

    private Employee load(Long id) {
        return repository.findById(id).orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    private void checkEmailFree(String email, Long id) {
        if (repository.existsByEmailIgnoreCaseAndIdNot(email.trim(), id)) {
            throw new DuplicateEmailException(email.trim().toLowerCase());
        }
    }

    /** If-Match is optional; when sent it must be {@code *} or the current ETag (weak prefix ignored). */
    private static void checkIfMatch(String ifMatch, Employee employee) {
        if (ifMatch == null || ifMatch.isBlank() || ifMatch.trim().equals("*")) {
            return;
        }
        String current = "\"" + employee.getVersion() + "\"";
        String given = ifMatch.trim().replaceFirst("^W/", "");
        if (!given.equals(current)) {
            throw new PreconditionFailedException(ifMatch.trim(), current);
        }
    }
}
