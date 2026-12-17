package io.github.naiitder.kontor.account;

import io.github.naiitder.kontor.IntegrationTest;
import io.github.naiitder.kontor.ledger.Account;
import io.github.naiitder.kontor.ledger.AccountType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
@Transactional
class AccountSearchIntegrationTest {

    @Autowired AccountService accountService;

    private final String tag = UUID.randomUUID().toString().substring(0,8);

    @Test
    void findsAccountsByNameIgnoringCase() {
        Account alpha = accountService.openCustomerAccount("Alpha " + tag, "CHF");
        accountService.openCustomerAccount("Beta " + tag, "CHF");

        Page<Account> result = search("ALPHA " + tag, null);

        assertThat(result.getContent()).extracting(Account::getId).containsExactly(alpha.getId());
    }

    @Test
    void findsAccountByIbanTypedWithSpaces() {
        Account alpha = accountService.openCustomerAccount("Alpha " + tag, "CHF");
        String iban = alpha.getIban();
        String withSpaces = iban.substring(0, 4) + " " + iban.substring(4, 8) + " " + iban.substring(8);

        Page<Account> result = search(withSpaces, null);

        assertThat(result.getContent()).extracting(Account::getId).containsExactly(alpha.getId());
    }

    @Test
    void filtersByCurrency() {
        accountService.openCustomerAccount("Franc " + tag, "CHF");
        Account euro = accountService.openCustomerAccount("Euro " + tag, "EUR");

        Page<Account> result = search(tag, "EUR");

        assertThat(result.getContent()).extracting(Account::getId).containsExactly(euro.getId());
    }

    @Test
    void neverListsInternalAccounts() {
        Page<Account> result = search("Bank Cash", null);

        assertThat(result.getContent()).noneMatch(account -> account.getType() == AccountType.INTERNAL);
    }

    @Test
    void treatsLikeWildcardsAsLiteralText() {
        accountService.openCustomerAccount("Alpha " + tag, "CHF");

        assertThat(search("%", null).getContent()).isEmpty();
    }


    @Test
    void isPaginated() {
        for (int i = 0; i < 3; i++) {
            accountService.openCustomerAccount("Paged " + i + " " + tag, "CHF");
        }

        Page<Account> firstPage = accountService.searchAccounts(tag, null, null, PageRequest.of(0, 2));

        assertThat(firstPage.getContent()).hasSize(2);
        assertThat(firstPage.getTotalElements()).isEqualTo(3);
    }

    private Page<Account> search(String text, String currency) {
        return accountService.searchAccounts(text, null, currency, PageRequest.of(0, 20));
    }
}
