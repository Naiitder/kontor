package io.github.naiitder.kontor.ledger;

import org.junit.jupiter.api.Test;

import java.util.List;

import static io.github.naiitder.kontor.ledger.JournalEntryType.*;
import static io.github.naiitder.kontor.ledger.Leg.credit;
import static io.github.naiitder.kontor.ledger.Leg.debit;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class JournalEntryTest {

    private final Account cash= Account.openInternalAccount("Bank Cash CHF", Direction.DEBIT, "CHF");
    private final Account ana = Account.openCustomerAccount("CH9300762011623852957", "Ana", "CHF");
    private final Account ben = Account.openCustomerAccount("CH5604835012345678009", "Ben", "CHF");

    @Test
    void depositIncreasesCashAndCustomerBalance(){
        JournalEntry entry = JournalEntry.post(DEPOSIT, "Cash deposit",
                List.of(debit(cash, 500_00),credit(ana, 500_00)));

        assertThat(cash.getBalanceMinor()).isEqualTo(500_00);
        assertThat(ana.getBalanceMinor()).isEqualTo(500_00);
        assertThat(entry.getPostings()).hasSize(2);
    }

    @Test
    void fullExampleFromTheLessonBalances() {
        JournalEntry.post(DEPOSIT, "Ana deposits", List.of(debit(cash, 500_00),credit(ana, 500_00)));
        JournalEntry.post(TRANSFER, "Ana -> Ben", List.of(debit(ana, 100_00), credit(ben, 100_00)));
        JournalEntry.post(WITHDRAWAL, "Ben withdrawal", List.of(debit(ben, 30_00), credit(cash, 30_00)));

        assertThat(cash.getBalanceMinor()).isEqualTo(470_00);
        assertThat(ana.getBalanceMinor()).isEqualTo(400_00);
        assertThat(ben.getBalanceMinor()).isEqualTo(70_00);

        assertThat(ana.getBalanceMinor() + ben.getBalanceMinor()).isEqualTo(cash.getBalanceMinor());
    }

    @Test
    void rejectsUnbalancedEntryWithoutTouchingBalances(){
        assertThatThrownBy(() -> JournalEntry.post(DEPOSIT, "Broken",
                List.of(debit(cash, 500_00), credit(ana, 400_00))))
                .isInstanceOf(InvalidJournalEntryException.class)
                .hasMessageContaining("Unbalanced");

        assertThat(cash.getBalanceMinor()).isZero();
        assertThat(ana.getBalanceMinor()).isZero();
    }

    @Test
    void rejectsEntryWithSingleLeg() {
        assertThatThrownBy(() -> JournalEntry.post(DEPOSIT, "Single", List.of(credit(ana, 100_00))))
                .isInstanceOf(InvalidJournalEntryException.class);
    }

    @Test
    void rejectNonPositiveAmounts(){
        assertThatThrownBy(() -> JournalEntry.post(DEPOSIT, "Zero",
                List.of(debit(cash, 0), credit(ana, 0))))
                .isInstanceOf(InvalidJournalEntryException.class)
                .hasMessageContaining("positive");
    }

    @Test
    void rejectsMixedCurrencies(){
        Account eurAccount = Account.openCustomerAccount(null, "Eve", "EUR");

        assertThatThrownBy(() -> JournalEntry.post(DEPOSIT, "Mixed",
                List.of(debit(cash, 100_00), credit(eurAccount, 100_00))))
                .isInstanceOf(InvalidJournalEntryException.class)
                .hasMessageContaining("currency");
    }

    @Test
    void rejectsTransferWithInsufficientFunds(){
        assertThatThrownBy(() -> JournalEntry.post(TRANSFER, "Ana -> Ben",
                List.of(debit(ana, 100_00), credit(ben, 100_00))))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(ana.getBalanceMinor()).isZero();
        assertThat(ben.getBalanceMinor()).isZero();
    }
}
