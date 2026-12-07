package io.github.naiitder.kontor.transfer;

import io.github.naiitder.kontor.account.AccountService;
import io.github.naiitder.kontor.ledger.Account;
import io.github.naiitder.kontor.ledger.InsufficientFundsException;
import io.github.naiitder.kontor.ledger.InvalidJournalEntryException;
import io.github.naiitder.kontor.ledger.JournalEntry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
public class TransferServiceIntegrationTest {

    @Autowired
    AccountService accountService;
    @Autowired
    TransferService transferService;

    @Test
    void transferMovesMoneyBetweenCustomers(){
        Account ana = fundedAccount("Ana", 500_00);
        Account ben = accountService.openCustomerAccount("Ben", "CHF");

        JournalEntry entry = transferService.transfer(ana.getId(), ben.getId(), 120_00);

        assertThat(entry.getPostings()).hasSize(2);
        assertThat(accountService.getAccount(ana.getId()).getBalanceMinor()).isEqualTo(380_00);
        assertThat(accountService.getAccount(ben.getId()).getBalanceMinor()).isEqualTo(120_00);
    }

    @Test
    void rejectsTransferToSameAccount(){
        Account ana = fundedAccount("Ana", 500_00);

        assertThatThrownBy(() -> transferService.transfer(ana.getId(), ana.getId(), 100_00))
                .isInstanceOf(InvalidTransferException.class);

    }

    @Test
    void rejectsTransferWithInsufficientFunds(){
        Account ana = fundedAccount("Ana", 100_00);
        Account ben = accountService.openCustomerAccount("Ben", "CHF");

        assertThatThrownBy(() -> transferService.transfer(ana.getId(), ben.getId(), 200_00))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void rejectsTransferBetweenDifferentCurrencies(){
        Account ana = fundedAccount("Ana", 100_00);
        Account eve = accountService.openCustomerAccount("Eve", "EUR");

        assertThatThrownBy(() -> transferService.transfer(ana.getId(),eve.getId(), 50_00))
                .isInstanceOf(InvalidJournalEntryException.class);
    }

    private Account fundedAccount(String name, long amountMinor){
        Account account = accountService.openCustomerAccount(name, "CHF");
        accountService.deposit(account.getId(), amountMinor);
        return account;
    }
}
