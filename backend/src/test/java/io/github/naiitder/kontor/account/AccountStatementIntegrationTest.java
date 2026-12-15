package io.github.naiitder.kontor.account;


import io.github.naiitder.kontor.ledger.Account;
import io.github.naiitder.kontor.ledger.InternalAccounts;
import io.github.naiitder.kontor.ledger.JournalEntryType;
import io.github.naiitder.kontor.ledger.StatementLine;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class AccountStatementIntegrationTest {

    @Autowired AccountService accountService;

    @Test
    void listsMovementsNewestFirstWithSignedAmounts(){
        Account ana = accountService.openCustomerAccount("Ana", "CHF");
        accountService.deposit(ana.getId(), 500_00);
        accountService.withdraw(ana.getId(), 120_00);

        List<StatementLine> lines = statementOf(ana, 0, 20).lines().getContent();

        assertThat(lines).hasSize(2);
        assertThat(lines.get(0).type()).isEqualTo(JournalEntryType.WITHDRAWAL);
        assertThat(lines.get(0).signedAmountFor(ana.getNormalBalance())).isEqualTo(-120_00);
        assertThat(lines.get(1).type()).isEqualTo(JournalEntryType.DEPOSIT);
        assertThat(lines.get(1).signedAmountFor(ana.getNormalBalance())).isEqualTo(500_00);
    }

    @Test
    void isPaginated(){
        Account ana = accountService.openCustomerAccount("Ana", "CHF");
        for (int i = 0; i<25; i++){
            accountService.deposit(ana.getId(), 1_00);
        }

        AccountStatement firstPage = statementOf(ana,0,10);
        AccountStatement lastPage = statementOf(ana,2,10);

        assertThat(firstPage.lines().getContent()).hasSize(10);
        assertThat(firstPage.lines().getTotalElements()).isEqualTo(25);
        assertThat(firstPage.lines().getTotalPages()).isEqualTo(3);
        assertThat(lastPage.lines().getContent()).hasSize(5);
    }

    @Test
    void onlyIncludesMovementsInsideTheRange(){
        Account ana = accountService.openCustomerAccount("Ana", "CHF");
        accountService.deposit(ana.getId(),500_00);
        Instant tomorrow = Instant.now().plus(1, ChronoUnit.DAYS);

        AccountStatement statement = accountService.getStatement(
                ana.getId(), tomorrow, tomorrow.plus(7, ChronoUnit.DAYS), PageRequest.of(0,20)
        );

        assertThat(statement.lines().getContent()).isEmpty();
    }

    @Test
    void rejectsInvertedDateRange(){
        Account ana = accountService.openCustomerAccount("Ana", "CHF");
        Instant now = Instant.now();

        assertThatThrownBy(() -> accountService.getStatement(
                ana.getId(), now, now.minus(1, ChronoUnit.DAYS), PageRequest.of(0,20)))
                .isInstanceOf(InvalidDateRangeException.class);
    }

    @Test
    void internalAccountsAreNotVisible(){
        assertThatThrownBy(() -> accountService.getAccount(InternalAccounts.CASH_CHF))
                .isInstanceOf(AccountNotFoundException.class);
    }


    private AccountStatement statementOf(Account account, int page, int size) {
        return accountService.getStatement(account.getId(), null, null, PageRequest.of(page, size));
    }
}
