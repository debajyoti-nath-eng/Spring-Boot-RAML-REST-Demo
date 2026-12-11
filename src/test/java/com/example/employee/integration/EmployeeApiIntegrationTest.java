package com.example.employee.integration;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.employee.config.RamlSpecConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End-to-end test with the whole application and the H2 database (no mocks). The request bodies are the
 * examples from the RAML contract, so the test also proves the documented examples really work.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class EmployeeApiIntegrationTest {

    private static final String BASE = "/api/v1/employees";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Test
    void fullLifecycleUsingTheRamlExamples() throws Exception {
        String createExample = Files.readString(Path.of("src/main/resources/raml/examples/employee-request.json"));
        String patchExample = Files.readString(Path.of("src/main/resources/raml/examples/employee-patch.json"));

        // POST: 201 + Location + ETag "0"
        MvcResult created = mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(createExample))
                .andExpect(status().isCreated())
                .andExpect(header().string("ETag", "\"0\""))
                .andExpect(jsonPath("$.email").value("asha.rao@example.com"))
                .andReturn();
        String location = created.getResponse().getHeader("Location");
        long id = json.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        String item = BASE + "/" + id;

        // POST again: same e-mail -> 409
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(createExample))
                .andExpect(status().isConflict());

        // GET by Location, then a conditional GET -> 304
        mvc.perform(get(location)).andExpect(status().isOk()).andExpect(jsonPath("$.lastName").value("Rao"));
        mvc.perform(get(item).header("If-None-Match", "\"0\"")).andExpect(status().isNotModified());

        // PATCH with If-Match "0" -> version 1
        mvc.perform(patch(item).header("If-Match", "\"0\"").contentType(MediaType.APPLICATION_JSON).content(patchExample))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", "\"1\""))
                .andExpect(jsonPath("$.jobTitle").value("Senior Software Engineer"))
                .andExpect(jsonPath("$.salary").value(98000.00))
                .andExpect(jsonPath("$.firstName").value("Asha"));

        // PUT with the stale ETag -> 412, then with the current one -> 200, version 2
        JsonNode replacement = json.readTree(createExample);
        ((com.fasterxml.jackson.databind.node.ObjectNode) replacement).put("status", "ON_LEAVE");
        mvc.perform(put(item).header("If-Match", "\"0\"").contentType(MediaType.APPLICATION_JSON)
                        .content(replacement.toString()))
                .andExpect(status().isPreconditionFailed());
        mvc.perform(put(item).header("If-Match", "\"1\"").contentType(MediaType.APPLICATION_JSON)
                        .content(replacement.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ON_LEAVE"))
                .andExpect(jsonPath("$.jobTitle").value("Software Engineer"))
                .andExpect(jsonPath("$.version").value(2));

        // HEAD, DELETE, then everything about the item is 404
        mvc.perform(head(item)).andExpect(status().isOk()).andExpect(header().string("ETag", "\"2\""));
        mvc.perform(delete(item)).andExpect(status().isNoContent());
        mvc.perform(get(item)).andExpect(status().isNotFound());
        mvc.perform(delete(item)).andExpect(status().isNotFound());
    }

    @Test
    void listFiltersTheSeedData() throws Exception {
        mvc.perform(get(BASE).param("department", "ENGINEERING").param("sort", "salary").param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].lastName").value("Kumar"))
                .andExpect(jsonPath("$.content[1].lastName").value("Sen"));
    }

    @Test
    void theRunningServicePublishesItsRamlContract() throws Exception {
        mvc.perform(get("/raml/employee-api.raml"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(RamlSpecConfig.RAML))
                .andExpect(content().string(startsWith("#%RAML 1.0")));
        mvc.perform(get("/raml/types/employee-types.raml"))
                .andExpect(status().isOk())
                .andExpect(content().string(startsWith("#%RAML 1.0 Library")));
    }
}
