package io.github.naiitder.kontor.analytics;

import io.github.naiitder.kontor.account.AccountService;
import io.github.naiitder.kontor.ledger.Account;
import io.github.naiitder.kontor.ledger.JournalEntryType;
import io.github.naiitder.kontor.transfer.TransferService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class AnalyticsServiceIntegrationTest {

    @Autowired
    AnalyticsService analyticsService;
    @Autowired
    AccountService accountService;
    @Autowired
    TransferService transferService;
    @Autowired
    EntityManager entityManager;

    @Test
    void overviewReflectsNewMoneyAndStaysBalanced(){
        OverviewMetrics before = analyticsService.overview();

        Account ana = accountService.openCustomerAccount("Ana", "CHF");
        accountService.deposit(ana.getId(), 500_00);
        flush();

        OverviewMetrics after = analyticsService.overview();

        assertThat(after.customerAccounts()).isEqualTo(before.customerAccounts()+1);
        assertThat(after.customerBalanceMinor()).isEqualTo(before.customerBalanceMinor()+500_00);
        assertThat(after.cashBalanceMinor()).isEqualTo(before.cashBalanceMinor()+500_00);
        assertThat(after.ledgerBalanced()).isTrue();
        assertThat(after.accountsOutOfSync()).isEqualTo(before.accountsOutOfSync());
    }


    @Test
    void volumeGroupsOperationsByTypeWithoutDoubleCounting(){
        Instant from = Instant.now().minus(1, ChronoUnit.HOURS);
        Instant to = Instant.now().plus(1, ChronoUnit.HOURS);
        List<VolumePoint> before = analyticsService.volume(Granularity.DAY, from, to);

        Account ana = accountService.openCustomerAccount("Ana", "CHF");
        Account ben = accountService.openCustomerAccount("Ben", "CHF");
        accountService.deposit(ana.getId(), 500_00);
        transferService.transfer(UUID.randomUUID().toString(), ana.getId(), ben.getId(), 120_00);
        flush();

        List<VolumePoint> after = analyticsService.volume(Granularity.DAY, from, to);

        assertThat(volumeOf(after, JournalEntryType.DEPOSIT)-volumeOf(before,JournalEntryType.DEPOSIT))
                .isEqualTo(500_00);
        assertThat(volumeOf(after, JournalEntryType.TRANSFER)-volumeOf(before, JournalEntryType.TRANSFER))
                .isEqualTo(120_00);

    }

    @Test
    void topAccountsRanksByVolume(){
        Account whale = accountService.openCustomerAccount("Whale", "CHF");
        accountService.deposit(whale.getId(),1_000_000_00);
        flush();

        List<TopAccount> top = analyticsService.topAccounts(
                Instant.now().minus(1, ChronoUnit.MINUTES),Instant.now().plus(1, ChronoUnit.MINUTES), 1);
        assertThat(top).hasSize(1);
        assertThat(top.getFirst().accountId()).isEqualTo(whale.getId());
    }


    private void flush() {
        entityManager.flush();
    }

    private static long volumeOf(List<VolumePoint> points, JournalEntryType type) {
        return points.stream()
                .filter(point -> point.type() == type)
                .mapToLong(VolumePoint::volumeMinor)
                .sum();
    }

}
