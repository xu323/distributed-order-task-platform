package com.xu.taskplatform.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI taskPlatformOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Distributed Order Task Platform API")
                        .description("分散式訂單事件與任務處理平台 - REST API 文件")
                        .version("0.1.0")
                        .contact(new Contact().name("xu").url("https://github.com/xu323"))
                        .license(new License().name("MIT")));
    }
}
