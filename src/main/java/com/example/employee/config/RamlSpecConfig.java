package com.example.employee.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.config.annotation.ContentNegotiationConfigurer;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Publishes the RAML contract from the running service, so consumers and tools (API Designer, API Console,
 * mock servers, code generators) always read the version the service was built from:
 *
 * <ul>
 *   <li>{@code GET /raml/employee-api.raml} - the root document</li>
 *   <li>{@code GET /raml/types/employee-types.raml} - the type library it uses</li>
 *   <li>{@code GET /raml/examples/*.json} - the included examples</li>
 * </ul>
 *
 * <p>RAML files are served as {@code application/raml+yaml}.
 */
@Configuration
public class RamlSpecConfig implements WebMvcConfigurer {

    /** The media type registered for RAML documents. */
    public static final MediaType RAML = MediaType.valueOf("application/raml+yaml");

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/raml/**").addResourceLocations("classpath:/raml/");
    }

    @Override
    public void configureContentNegotiation(ContentNegotiationConfigurer configurer) {
        configurer.mediaType("raml", RAML);
    }
}
