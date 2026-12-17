package io.github.naiitder.kontor.journal;

import io.github.naiitder.kontor.IntegrationTest;
import io.github.naiitder.kontor.account.AccountService;
import io.github.naiitder.kontor.ledger.Account;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@Transactional
class JournalApiIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired AccountService accountService;
    @Autowired
    EntityManager entityManager;

    @Test
    void returnsEntriesOfAnAccountAsPage() throws Exception {
        Account ana = accountService.openCustomerAccount("Ana", "CHF");
        accountService.deposit(ana.getId(), 500_00);
        entityManager.flush();

        mockMvc.perform(get("/api/v1/journal-entries").param("accountId", ana.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value("DEPOSIT"))
                .andExpect(jsonPath("$.content[0].amountMinor").value(500_00));
    }

    @Test
    void unknownEntryReturns404Problem() throws Exception {
        mockMvc.perform(get("/api/v1/journal-entries/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value(endsWith("/not-found")));
    }

    @Test
    void invalidTypeReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/journal-entries").param("type", "FOO"))
                .andExpect(status().isBadRequest());
    }
}
