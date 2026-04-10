package com.erp.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.Components;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        String securitySchemeName = "bearerAuth";
        
        return new OpenAPI()
                .info(new Info()
                        .title("ERP Management System API")
                        .version("1.0.0")
                        .description("Comprehensive REST API for the ERP Management System. This API provides endpoints for managing:" +
                                "\n- **Authentication & User Management**: Login, registration, OTP verification" +
                                "\n- **Courses**: Create, manage, and sync courses" +
                                "\n- **Students & Faculty**: User management and role-based access" +
                                "\n- **Assignments**: Create, submit, and grade assignments" +
                                "\n- **Grades & Assessments**: Manage student grades and evaluations" +
                                "\n- **Attendance**: Track and manage attendance records" +
                                "\n- **Dashboard**: Analytics and system overview")
                        .contact(new Contact()
                                .name("ERP Support Team")
                                .email("support@erp-system.com")
                                .url("https://erp-system.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0.html")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .name(securitySchemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("JWT Bearer token for API authentication")));
    }
}
