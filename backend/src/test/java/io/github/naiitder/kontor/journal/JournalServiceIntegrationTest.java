package io.github.naiitder.kontor.journal;

import io.github.naiitder.kontor.IntegrationTest;
import io.github.naiitder.kontor.account.AccountService;
import io.github.naiitder.kontor.account.InvalidDateRangeException;
import io.github.naiitder.kontor.ledger.Account;
import io.github.naiitder.kontor.ledger.Direction;
import io.github.naiitder.kontor.ledger.JournalEntryType;
import io.github.naiitder.kontor.transfer.Transfer;
import io.github.naiitder.kontor.transfer.TransferResult;
import io.github.naiitder.kontor.transfer.TransferService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@IntegrationTest
@Transactional
class JournalServiceIntegrationTest {

    @Autowired JournalService journalService;
    @Autowired AccountService accountService;
    @Autowired TransferService transferService;
    @Autowired EntityManager entityManager;

    private final String tag = UUID.randomUUID().toString().substring(0,8);
    private Account ana;
    private Account ben;
    private TransferResult transfer;

    @BeforeEach
    void createMovements() {
        ana = accountService.openCustomerAccount("Ana " + tag, "CHF");
        ben = accountService.openCustomerAccount("Ben " + tag, "CHF");
        accountService.deposit(ana.getId(), 500_00);
        transfer = transferService.transfer(UUID.randomUUID().toString(), ana.getId(), ben.getId(), 120_00);
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void listsEntriesOfAnAccountNewestFirstWithBothSides() {
        List<JournalEntryRow> rows = search(new JournalEntryFilter(null, null, null, ana.getId())).getContent();

        assertThat(rows).hasSize(2);
        JournalEntryRow transferRow = rows.get(0);
        assertThat(transferRow.type()).isEqualTo(JournalEntryType.TRANSFER);
        assertThat(transferRow.amountMinor()).isEqualTo(120_00);
        assertThat(transferRow.debitAccounts()).isEqualTo("Ana " + tag);
        assertThat(transferRow.creditAccounts()).isEqualTo("Ben " + tag);

        JournalEntryRow depositRow = rows.get(1);
        assertThat(depositRow.type()).isEqualTo(JournalEntryType.DEPOSIT);
        assertThat(depositRow.debitAccounts()).isEqualTo("Bank Cash CHF");
        assertThat(depositRow.creditAccounts()).isEqualTo("Ana " + tag);
    }

    @Test
    void filtersByType() {
        Page<JournalEntryRow> page = search(new JournalEntryFilter(JournalEntryType.TRANSFER, null, null, ana.getId()));

        assertThat(page.getContent()).extracting(JournalEntryRow::type).containsOnly(JournalEntryType.TRANSFER);
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    @Test
    void filtersByDateRange() {
        Instant tomorrow = Instant.now().plus(1, ChronoUnit.DAYS);

        Page<JournalEntryRow> page = search(new JournalEntryFilter(null, tomorrow, null, ana.getId()));

        assertThat(page.getContent()).isEmpty();
    }

    @Test
    void isPaginated() {
        Page<JournalEntryRow> firstPage = journalService.search(
                new JournalEntryFilter(null, null, null, ana.getId()), 0, 1);

        assertThat(firstPage.getContent()).hasSize(1);
        assertThat(firstPage.getTotalElements()).isEqualTo(2);
        assertThat(firstPage.getTotalPages()).isEqualTo(2);
    }

    @Test
    void returnsEntryDetailWithBothLines() {
        JournalEntryDetail detail = journalService.getEntry(transfer.transfer().getJournalEntryId());

        assertThat(detail.balanced()).isTrue();
        assertThat(detail.lines()).hasSize(2);
        assertThat(detail.lines())
                .filteredOn(line -> line.direction() == Direction.DEBIT)
                .singleElement()
                .satisfies(line -> {
                    assertThat(line.accountId()).isEqualTo(ana.getId());
                    assertThat(line.amountMinor()).isEqualTo(120_00);
                });
    }

    @Test
    void unknownEntryIsNotFound() {
        assertThatThrownBy(() -> journalService.getEntry(UUID.randomUUID()))
                .isInstanceOf(JournalEntryNotFoundException.class);
    }

    @Test
    void rejectsInvertedDateRange() {
        Instant now = Instant.now();

        assertThatThrownBy(() -> search(new JournalEntryFilter(null, now, now.minus(1, ChronoUnit.DAYS), null)))
                .isInstanceOf(InvalidDateRangeException.class);
    }


    private Page<JournalEntryRow> search(JournalEntryFilter filter) {
        return journalService.search(filter, 0, 20);
    }
}
