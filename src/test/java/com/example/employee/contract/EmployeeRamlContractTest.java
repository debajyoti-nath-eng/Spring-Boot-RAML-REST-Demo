package com.example.employee.contract;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.employee.controller.EmployeeController;
import com.example.employee.dto.EmployeePatchRequest;
import com.example.employee.dto.EmployeeRequest;
import com.example.employee.dto.EmployeeResponse;
import com.example.employee.entity.Department;
import com.example.employee.entity.EmployeeStatus;
import com.example.employee.service.EmployeeService;
import java.io.File;
import java.lang.reflect.RecordComponent;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.raml.v2.api.RamlModelBuilder;
import org.raml.v2.api.RamlModelResult;
import org.raml.v2.api.model.common.ValidationResult;
import org.raml.v2.api.model.v10.api.Api;
import org.raml.v2.api.model.v10.datamodel.ObjectTypeDeclaration;
import org.raml.v2.api.model.v10.datamodel.StringTypeDeclaration;
import org.raml.v2.api.model.v10.datamodel.TypeDeclaration;
import org.raml.v2.api.model.v10.methods.Method;
import org.raml.v2.api.model.v10.resources.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.MethodParameter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Contract tests: the RAML 1.0 file is the source of truth, and the build fails when the Spring Boot code
 * drifts from it. The file is parsed with raml-parser-2 (which also validates every example against its type),
 * then compared with the request mappings Spring MVC actually registered and with the Java DTOs and enums.
 */
@WebMvcTest(EmployeeController.class)
class EmployeeRamlContractTest {

    static final String RAML_FILE = "src/main/resources/raml/employee-api.raml";

    static Api raml;
    static String basePath;

    @Autowired
    private RequestMappingHandlerMapping handlerMapping;

    @MockitoBean
    private EmployeeService service;

    @BeforeAll
    static void parseTheContract() {
        RamlModelResult result = new RamlModelBuilder().buildApi(new File(RAML_FILE));
        assertThat(result.getValidationResults())
                .as("RAML validation errors (syntax, types and examples)")
                .extracting(ValidationResult::toString)
                .isEmpty();
        raml = result.getApiV10();
        String baseUri = raml.baseUri().value().replace("{version}", raml.version().value());
        basePath = URI.create(baseUri).getPath();
    }

    @Test
    void theContractDeclaresTheExpectedTitleVersionAndBasePath() {
        assertThat(raml.title().value()).isEqualTo("Employee Management API");
        assertThat(raml.version().value()).isEqualTo("v1");
        assertThat(basePath).isEqualTo("/api/v1");
    }

    @Test
    void everyRamlOperationIsImplementedAndNoUndocumentedOperationExists() {
        Set<String> contract = new TreeSet<>();
        raml.resources().forEach(r -> collectOperations(r, contract));

        Set<String> implemented = new TreeSet<>();
        handlerMapping.getHandlerMethods().forEach((info, handler) -> info.getPatternValues().stream()
                .filter(p -> p.startsWith(EmployeeController.BASE_PATH))
                .forEach(p -> info.getMethodsCondition().getMethods()
                        .forEach(m -> implemented.add(m.name() + " " + p))));

        assertThat(contract).containsExactly(
                "DELETE /api/v1/employees/{id}", "GET /api/v1/employees", "GET /api/v1/employees/{id}",
                "HEAD /api/v1/employees/{id}", "OPTIONS /api/v1/employees", "OPTIONS /api/v1/employees/{id}",
                "PATCH /api/v1/employees/{id}", "POST /api/v1/employees", "PUT /api/v1/employees/{id}");
        assertThat(implemented).isEqualTo(contract);
    }

    @Test
    void theListQueryParametersMatchTheControllerRequestParams() {
        Method ramlGet = method("/employees", "get");
        Set<String> ramlParams = ramlGet.queryParameters().stream().map(TypeDeclaration::name)
                .collect(Collectors.toCollection(TreeSet::new));

        HandlerMethod list = handler("GET", EmployeeController.BASE_PATH);
        Set<String> springParams = Arrays.stream(list.getMethodParameters())
                .filter(p -> p.hasParameterAnnotation(RequestParam.class))
                .peek(p -> p.initParameterNameDiscovery(new DefaultParameterNameDiscoverer()))
                .map(MethodParameter::getParameterName)
                .collect(Collectors.toCollection(TreeSet::new));

        assertThat(springParams).isEqualTo(ramlParams)
                .containsExactlyInAnyOrder("department", "status", "page", "size", "sort", "direction");
    }

    @Test
    void theRamlTypesHaveExactlyTheFieldsOfTheJavaRecords() {
        assertThat(propertyNames("EmployeeRequest")).isEqualTo(componentNames(EmployeeRequest.class));
        assertThat(propertyNames("EmployeePatch")).isEqualTo(componentNames(EmployeePatchRequest.class));
        assertThat(propertyNames("Employee")).isEqualTo(componentNames(EmployeeResponse.class));
    }

    @Test
    void requiredAndOptionalPropertiesMatchPostAndPatchSemantics() {
        assertThat(((ObjectTypeDeclaration) type("EmployeeRequest")).properties())
                .allMatch(TypeDeclaration::required);
        assertThat(((ObjectTypeDeclaration) type("EmployeePatch")).properties())
                .noneMatch(TypeDeclaration::required);
    }

    @Test
    void theRamlEnumsMatchTheJavaEnums() {
        assertThat(enumValues("Department"))
                .containsExactlyElementsOf(Arrays.stream(Department.values()).map(Enum::name).toList());
        assertThat(enumValues("EmployeeStatus"))
                .containsExactlyElementsOf(Arrays.stream(EmployeeStatus.values()).map(Enum::name).toList());
    }

    // ---------- helpers ----------

    private static void collectOperations(Resource resource, Set<String> out) {
        resource.methods().forEach(m -> out.add(m.method().toUpperCase() + " " + basePath + resource.resourcePath()));
        resource.resources().forEach(child -> collectOperations(child, out));
    }

    private static Method method(String path, String verb) {
        return findResource(raml.resources(), path).methods().stream()
                .filter(m -> m.method().equals(verb)).findFirst().orElseThrow();
    }

    private static Resource findResource(List<Resource> resources, String path) {
        for (Resource r : resources) {
            if (r.resourcePath().equals(path)) {
                return r;
            }
            Resource child = findResource(r.resources(), path);
            if (child != null) {
                return child;
            }
        }
        return null;
    }

    private HandlerMethod handler(String verb, String path) {
        return handlerMapping.getHandlerMethods().entrySet().stream()
                .filter(e -> matches(e.getKey(), verb, path))
                .map(java.util.Map.Entry::getValue).findFirst().orElseThrow();
    }

    private static boolean matches(RequestMappingInfo info, String verb, String path) {
        return info.getPatternValues().contains(path)
                && info.getMethodsCondition().getMethods().stream().anyMatch(m -> m.name().equals(verb));
    }

    private static TypeDeclaration type(String name) {
        return raml.uses().get(0).types().stream().filter(t -> t.name().equals(name)).findFirst().orElseThrow();
    }

    private static Set<String> propertyNames(String typeName) {
        return ((ObjectTypeDeclaration) type(typeName)).properties().stream().map(TypeDeclaration::name)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> componentNames(Class<? extends Record> recordClass) {
        return Arrays.stream(recordClass.getRecordComponents()).map(RecordComponent::getName)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static List<String> enumValues(String typeName) {
        return ((StringTypeDeclaration) type(typeName)).enumValues();
    }
}
