package com.example.employee;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Employee Management API.
 *
 * <p>The API contract is the RAML 1.0 file {@code src/main/resources/raml/employee-api.raml}. The running
 * application serves it at {@code /raml/employee-api.raml}, and the contract tests check that every RAML
 * resource and method is implemented here (and nothing more).
 */
@SpringBootApplication
public class EmployeeRamlApplication {

    public static void main(String[] args) {
        SpringApplication.run(EmployeeRamlApplication.class, args);
    }
}
