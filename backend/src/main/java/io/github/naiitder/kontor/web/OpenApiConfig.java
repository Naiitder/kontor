package io.github.naiitder.kontor.web;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI kontorOpenApi(){
        return new OpenAPI()
                .info(new Info()
                        .title("Kontor Core API")
                        .version("v1")
                        .description("""
                                Double-entry banking transaction system.

                                - All amounts are in **minor units** (1 CHF = 100 Rappen): `amountMinor: 1250` = 12.50 CHF.
                                - Transfers require an `Idempotency-Key` header: retries with the same key never move money twice.
                                - Errors follow **RFC 9457** (`application/problem+json`).
                                """));
    }
}
