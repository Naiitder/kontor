package io.github.naiitder.kontor.account;


import io.github.naiitder.kontor.ledger.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class AccountServiceIntegrationTest {

    @Autowired
    AccountService accountService;
    @Autowired
    AccountRepository accountRepository;
    @Autowired
    JournalEntryRepository journalEntryRepository;
    @Autowired
    EntityManager entityManager;

    @Test
    void depositIsPersistedWithBothPostings(){
        Account ana = accountService.openCustomerAccount("Ana", "CHF");
        long cashBefore = cashBalance();

        JournalEntry entry = accountService.deposit(ana.getId(), 500_00);
        flushAndClear();

        JournalEntry saved = journalEntryRepository.findById(entry.getId()).orElseThrow();
        assertThat(saved.getPostings()).hasSize(2);
        assertThat(balanceOf(ana.getId())).isEqualTo(500_00);
        assertThat(cashBalance()).isEqualTo(cashBefore + 500_00);
    }

    @Test
    void withdrawDecreaseBalance(){
        Account ana = accountService.openCustomerAccount("Ana", "CHF");
        accountService.deposit(ana.getId(), 500_00);

        accountService.withdraw(ana.getId(), 120_00);
        flushAndClear();

        assertThat(balanceOf(ana.getId())).isEqualTo(380_00);
    }

    @Test
    void withdrawMoreThanBalanceIsRejected() {
        Account ana = accountService.openCustomerAccount("Ana", "CHF");
        accountService.deposit(ana.getId(), 100_00);

        assertThatThrownBy(() -> accountService.withdraw(ana.getId(), 200_00))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void depositToUnknownAccountFails(){
        assertThatThrownBy(() -> accountService.deposit(UUID.randomUUID(), 100_00))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void cannotDepositIntoInternalAccount() {
        assertThatThrownBy(() -> accountService.deposit(InternalAccounts.CASH_CHF, 100_00))
                .isInstanceOf(AccountNotFoundException.class);
    }

    private void flushAndClear(){
        entityManager.flush();
        entityManager.clear();
    }

    private long balanceOf(UUID accountId){
        return accountRepository.findById(accountId).orElseThrow().getBalanceMinor();
    }

    private long cashBalance(){
        return balanceOf(InternalAccounts.CASH_CHF);
    }
}
