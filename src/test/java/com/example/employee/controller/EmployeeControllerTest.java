package com.example.employee.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.employee.TestData;
import com.example.employee.dto.EmployeePatchRequest;
import com.example.employee.dto.EmployeeRequest;
import com.example.employee.dto.PageResponse;
import com.example.employee.entity.Department;
import com.example.employee.entity.EmployeeStatus;
import com.example.employee.exception.DuplicateEmailException;
import com.example.employee.exception.EmployeeNotFoundException;
import com.example.employee.exception.PreconditionFailedException;
import com.example.employee.service.EmployeeService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Web-layer slice test: {@link WebMvcTest} starts only Spring MVC (controller, advice, Jackson, validation),
 * and {@link MockitoBean} puts a Mockito mock of the service into the context. Each test sends a real HTTP
 * request through MockMvc and checks the status, headers and JSON.
 */
@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {

    private static final String BASE = "/api/v1/employees";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @MockitoBean
    private EmployeeService service;

    // ---------- GET collection ----------

    @Test
    void listReturnsAPageAndPassesTheQueryParameters() throws Exception {
        given(service.search(Department.ENGINEERING, EmployeeStatus.ACTIVE, 1, 5, "salary", "desc"))
                .willReturn(new PageResponse<>(List.of(TestData.response(1, 0)), 1, 5, 6, 2));

        mvc.perform(get(BASE).param("department", "ENGINEERING").param("status", "ACTIVE")
                        .param("page", "1").param("size", "5").param("sort", "salary").param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value("asha.rao@example.com"))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void listUsesTheDefaultsFromTheContract() throws Exception {
        given(service.search(null, null, 0, 20, "id", "asc")).willReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

        mvc.perform(get(BASE)).andExpect(status().isOk()).andExpect(jsonPath("$.size").value(20));
    }

    @Test
    void listRejectsInvalidPagingAndSortingWith400() throws Exception {
        mvc.perform(get(BASE).param("size", "500").param("sort", "email"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.size").exists())
                .andExpect(jsonPath("$.errors.sort").exists());
        then(service).shouldHaveNoInteractions();
    }

    @Test
    void listRejectsAnUnknownEnumValueWith400() throws Exception {
        mvc.perform(get(BASE).param("department", "LEGAL")).andExpect(status().isBadRequest());
    }

    // ---------- POST ----------

    @Test
    void createReturns201WithLocationAndEtag() throws Exception {
        given(service.create(TestData.request())).willReturn(TestData.response(9, 0));

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(TestData.request())))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/employees/9")))
                .andExpect(header().string("ETag", "\"0\""))
                .andExpect(jsonPath("$.id").value(9));
    }

    @Test
    void createRejectsAnInvalidBodyWithFieldErrors() throws Exception {
        EmployeeRequest bad = new EmployeeRequest("", "Rao", "not-an-email", null, "Dev", null, null, null);

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.firstName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.department").exists())
                .andExpect(jsonPath("$.errors.salary").exists());
        then(service).shouldHaveNoInteractions();
    }

    @Test
    void createReturns409ForADuplicateEmail() throws Exception {
        given(service.create(any())).willThrow(new DuplicateEmailException("asha.rao@example.com"));

        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(TestData.request())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("https://example.com/problems/duplicate-email"));
    }

    @Test
    void createRejectsMalformedJsonAndUnsupportedMediaTypes() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{ not json"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(BASE).contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType());
    }

    // ---------- GET / HEAD item ----------

    @Test
    void getReturnsTheEmployeeWithAnEtag() throws Exception {
        given(service.findById(1L)).willReturn(TestData.response(1, 3));

        mvc.perform(get(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"3\""))
                .andExpect(jsonPath("$.firstName").value("Asha"))
                .andExpect(jsonPath("$.hireDate").value("2024-04-01"));
    }

    @Test
    void getReturns304WhenIfNoneMatchHasTheCurrentEtag() throws Exception {
        given(service.findById(1L)).willReturn(TestData.response(1, 3));

        mvc.perform(get(BASE + "/1").header("If-None-Match", "\"3\""))
                .andExpect(status().isNotModified())
                .andExpect(content().string(""));
    }

    @Test
    void getReturns404AsProblemDetail() throws Exception {
        given(service.findById(42L)).willThrow(new EmployeeNotFoundException(42L));

        mvc.perform(get(BASE + "/42"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("No employee with id 42"))
                .andExpect(jsonPath("$.instance").value(BASE + "/42"));
    }

    @Test
    void getRejectsAnIdBelowOne() throws Exception {
        mvc.perform(get(BASE + "/0")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.id").exists());
    }

    @Test
    void headReturnsTheEtagWithoutABody() throws Exception {
        given(service.findById(1L)).willReturn(TestData.response(1, 2));

        mvc.perform(head(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"2\""))
                .andExpect(content().string(""));
    }

    @Test
    void headReturns404ForAnUnknownId() throws Exception {
        given(service.findById(8L)).willThrow(new EmployeeNotFoundException(8L));

        mvc.perform(head(BASE + "/8")).andExpect(status().isNotFound());
    }

    // ---------- PUT ----------

    @Test
    void putReplacesAndPassesIfMatchToTheService() throws Exception {
        given(service.replace(eq(1L), eq(TestData.request()), eq("\"0\""))).willReturn(TestData.response(1, 1));

        mvc.perform(put(BASE + "/1").header("If-Match", "\"0\"")
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(TestData.request())))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"1\""))
                .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void putReturns412ForAStaleIfMatch() throws Exception {
        given(service.replace(eq(1L), any(), eq("\"0\""))).willThrow(new PreconditionFailedException("\"0\"", "\"2\""));

        mvc.perform(put(BASE + "/1").header("If-Match", "\"0\"")
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(TestData.request())))
                .andExpect(status().isPreconditionFailed())
                .andExpect(jsonPath("$.title").value("Precondition failed"));
    }

    // ---------- PATCH ----------

    @Test
    void patchAcceptsMergePatchJsonAndSendsOnlyTheGivenFields() throws Exception {
        EmployeePatchRequest expected = new EmployeePatchRequest(null, null, null, null, "Lead", null, null);
        given(service.patch(eq(1L), eq(expected), isNull())).willReturn(TestData.response(1, 1));

        mvc.perform(patch(BASE + "/1").contentType("application/merge-patch+json").content("{\"jobTitle\":\"Lead\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"1\""));
        then(service).should().patch(1L, expected, null);
    }

    @Test
    void patchRejectsABlankValueAndAnUnsupportedMediaType() throws Exception {
        mvc.perform(patch(BASE + "/1").contentType(MediaType.APPLICATION_JSON).content("{\"firstName\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").value("must not be blank"));
        mvc.perform(patch(BASE + "/1").contentType(MediaType.APPLICATION_XML).content("<x/>"))
                .andExpect(status().isUnsupportedMediaType());
    }

    // ---------- DELETE ----------

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete(BASE + "/4")).andExpect(status().isNoContent());
        then(service).should().delete(4L);
    }

    @Test
    void deleteReturns404ForAnUnknownId() throws Exception {
        willThrow(new EmployeeNotFoundException(4L)).given(service).delete(4L);

        mvc.perform(delete(BASE + "/4")).andExpect(status().isNotFound());
    }

    // ---------- OPTIONS and unsupported methods ----------

    @Test
    void optionsListsTheSupportedMethods() throws Exception {
        mvc.perform(options(BASE))
                .andExpect(status().isOk())
                .andExpect(header().string("Allow", containsString("POST")));
        mvc.perform(options(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(header().string("Allow", containsString("PATCH")))
                .andExpect(header().string("Allow", containsString("DELETE")));
    }

    @Test
    void anUnsupportedMethodReturns405WithAnAllowHeader() throws Exception {
        mvc.perform(delete(BASE))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"));
    }
}
