package io.github.naiitder.kontor.transfer;

import io.github.naiitder.kontor.account.AccountService;
import io.github.naiitder.kontor.ledger.Account;
import io.github.naiitder.kontor.ledger.InsufficientFundsException;
import io.github.naiitder.kontor.ledger.InvalidJournalEntryException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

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

        TransferResult result = transferService.transfer(newKey(), ana.getId(), ben.getId(), 120_00);

        assertThat(result.replayed()).isFalse();
        assertThat(balanceOf(ana)).isEqualTo(380_00);
        assertThat(balanceOf(ben)).isEqualTo(120_00);
    }

    @Test
    void retryWithSameKeyDoesNotTransferTwice(){
        Account ana = fundedAccount("Ana", 500_00);
        Account ben = accountService.openCustomerAccount("Ben", "CHF");
        String key = newKey();

        TransferResult first = transferService.transfer(key,ana.getId(),ben.getId(),120_00);
        TransferResult retry = transferService.transfer(key,ana.getId(),ben.getId(),120_00);

        assertThat(retry.replayed()).isTrue();
        assertThat(retry.transfer().getId()).isEqualTo(first.transfer().getId());
        assertThat(balanceOf(ana)).isEqualTo(380_00);
        assertThat(balanceOf(ben)).isEqualTo(120_00);
    }

    @Test
    void reusingKeyForDifferentRequestIsRejected(){
        Account ana = fundedAccount("Ana", 500_00);
        Account ben = accountService.openCustomerAccount("Ben", "CHF");
        String key = newKey();
        transferService.transfer(key,ana.getId(),ben.getId(),120_00);

        assertThatThrownBy(() -> transferService.transfer(key,ana.getId(),ben.getId(),50_00))
                .isInstanceOf(IdempotencyKeyConflictException.class);
    }

    @Test
    void rejectsTransferToSameAccount(){
        Account ana = fundedAccount("Ana", 500_00);

        assertThatThrownBy(() -> transferService.transfer(newKey(), ana.getId(), ana.getId(), 100_00))
                .isInstanceOf(InvalidTransferException.class);

    }

    @Test
    void rejectsTransferWithInsufficientFunds(){
        Account ana = fundedAccount("Ana", 100_00);
        Account ben = accountService.openCustomerAccount("Ben", "CHF");

        assertThatThrownBy(() -> transferService.transfer(newKey(), ana.getId(), ben.getId(), 200_00))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void rejectsTransferBetweenDifferentCurrencies(){
        Account ana = fundedAccount("Ana", 100_00);
        Account eve = accountService.openCustomerAccount("Eve", "EUR");

        assertThatThrownBy(() -> transferService.transfer(newKey(), ana.getId(),eve.getId(), 50_00))
                .isInstanceOf(InvalidJournalEntryException.class);
    }

    private Account fundedAccount(String name, long amountMinor){
        Account account = accountService.openCustomerAccount(name, "CHF");
        accountService.deposit(account.getId(), amountMinor);
        return account;
    }

    private long balanceOf(Account account) {
        return accountService.getAccount(account.getId()).getBalanceMinor();
    }

    private static String newKey() {
        return UUID.randomUUID().toString();
    }
}
