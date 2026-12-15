package io.github.naiitder.kontor.web;

import io.github.naiitder.kontor.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@IntegrationTest
class OpenApiDocumentationTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void exposesTheOpenApiContract() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Kontor Core API"))
                .andExpect(jsonPath("$.paths['/api/v1/transfers'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/accounts/{accountId}/statement'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/analytics/overview'].get").exists());
    }
}
