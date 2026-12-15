package io.github.naiitder.kontor.web;

import io.github.naiitder.kontor.account.AccountService;
import io.github.naiitder.kontor.ledger.Account;
import io.github.naiitder.kontor.ledger.InternalAccounts;
import io.github.naiitder.kontor.transfer.TransferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ErrorHandlingIntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    AccountService accountService;
    @Autowired
    TransferService transferService;

    @Test
    void unknownAccountReturns404Problem() throws Exception{
        mockMvc.perform(get("/api/v1/accounts/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(endsWith("/not-found")))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void internalAccountIsNotVisible() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/{id}", InternalAccounts.CASH_CHF))
                .andExpect(status().isNotFound());
    }

    @Test
    void malformedUuidReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void invalidBodyReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "currency": "chf"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value(endsWith("/validation-error")))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.currency").exists());
    }

    @Test
    void insufficientFundsReturns422() throws Exception {
        Account ana = accountService.openCustomerAccount("Ana", "CHF");

        mockMvc.perform(post("/api/v1/accounts/{id}/withdrawals", ana.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amountMinor": 10000}
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.type").value(endsWith("/insufficient-funds")));
    }

    @Test
    void transferWithoutIdempotencyKeyReturns400() throws Exception {
        mockMvc.perform(post("/api/v1/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson(UUID.randomUUID(), UUID.randomUUID(), 100)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void transferToSameAccountReturns422() throws Exception {
        Account ana = fundedAccount("Ana");

        mockMvc.perform(post("/api/v1/transfers")
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson(ana.getId(), ana.getId(), 100)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.type").value(endsWith("/invalid-operation")));
    }

    @Test
    void reusedIdempotencyKeyWithDifferentRequestReturns422() throws Exception {
        Account ana = fundedAccount("Ana");
        Account ben = accountService.openCustomerAccount("Ben", "CHF");
        String key = UUID.randomUUID().toString();
        transferService.transfer(key, ana.getId(), ben.getId(), 100_00);

        mockMvc.perform(post("/api/v1/transfers")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson(ana.getId(), ben.getId(), 50_00)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.type").value(endsWith("/idempotency-key-reused")));
    }

    @Test
    void invertedDateRangeReturns400() throws Exception {
        Account ana = accountService.openCustomerAccount("Ana", "CHF");

        mockMvc.perform(get("/api/v1/accounts/{id}/statement", ana.getId())
                        .param("from", "2026-12-31T00:00:00Z")
                        .param("to", "2026-01-01T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value(endsWith("/invalid-date-range")));
    }


    @Test
    void pageSizeAboveLimitReturns400() throws Exception {
        Account ana = accountService.openCustomerAccount("Ana", "CHF");

        mockMvc.perform(get("/api/v1/accounts/{id}/statement", ana.getId())
                        .param("size", "1000"))
                .andExpect(status().isBadRequest());
    }

    private Account fundedAccount(String name) {
        Account account = accountService.openCustomerAccount(name, "CHF");
        accountService.deposit(account.getId(), 500_00);
        return account;
    }

    private static String transferJson(UUID from, UUID to, long amountMinor) {
        return """
                {"fromAccountId": "%s", "toAccountId": "%s", "amountMinor": %d}
                """.formatted(from, to, amountMinor);
    }

}
