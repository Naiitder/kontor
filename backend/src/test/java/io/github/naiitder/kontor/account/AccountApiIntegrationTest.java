package io.github.naiitder.kontor.account;

import io.github.naiitder.kontor.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@Transactional
class AccountApiIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired AccountService accountService;

    @Test
    void returnsAccountsAsPage() throws Exception {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        accountService.openCustomerAccount("Ana " + tag, "CHF");

        mockMvc.perform(get("/api/v1/accounts").param("search", tag))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Ana " + tag))
                .andExpect(jsonPath("$.page").value(0));
    }

    @Test
    void rejectsInvalidStatus() throws Exception {
        mockMvc.perform(get("/api/v1/accounts").param("status", "FOO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsPageSizeAboveLimit() throws Exception {
        mockMvc.perform(get("/api/v1/accounts").param("size", "1000"))
                .andExpect(status().isBadRequest());
    }
}
