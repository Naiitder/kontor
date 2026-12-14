package io.github.naiitder.kontor.transfer;

import io.github.naiitder.kontor.account.AccountService;
import io.github.naiitder.kontor.ledger.Account;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ConcurrentTransfersTest {
    private static final int TRANSFERS_PER_DIRECTION = 20;
    private static final long INITIAL_BALANCE = 1000_00;
    private static final long AMOUNT = 1_00;

    @Autowired
    AccountService accountService;
    @Autowired
    TransferService transferService;

    @Test
    void opposingTransfersDoNotDeadlock() throws Exception {
        Account ana = fundedAccount("Ana concurrency");
        Account ben = fundedAccount("Ben concurrency");

        ExecutorService pool = Executors.newFixedThreadPool(TRANSFERS_PER_DIRECTION *2);
        CountDownLatch startSignal = new CountDownLatch(1);
        List<Future<?>> results = new ArrayList<>();

        for (int i = 0; i<TRANSFERS_PER_DIRECTION; i++){
            results.add(pool.submit(() -> {
                startSignal.await();
                transferService.transfer(UUID.randomUUID().toString(), ana.getId(),ben.getId(),AMOUNT);
                return null;
            }));
            results.add(pool.submit(() -> {
                startSignal.await();
                transferService.transfer(UUID.randomUUID().toString(), ben.getId(),ana.getId(),AMOUNT);
                return null;
            }));
        }

        startSignal.countDown();
        for (Future<?> result : results){
            result.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertThat(accountService.getAccount(ana.getId()).getBalanceMinor()).isEqualTo(INITIAL_BALANCE);
        assertThat(accountService.getAccount(ben.getId()).getBalanceMinor()).isEqualTo(INITIAL_BALANCE);
    }

    @Test
    void concurrentRetriesWithSameKeyTransferOnlyOnce() throws Exception{
        Account ana = fundedAccount("Ana Idempotency");
        Account ben = fundedAccount("Ben Idempotency");
        String key = UUID.randomUUID().toString();
        int retries = 10;

        ExecutorService pool = Executors.newFixedThreadPool(retries);
        CountDownLatch startSignal = new CountDownLatch(1);
        List<Future<TransferResult>> futures = new ArrayList<>();

        for (int i = 0; i< retries; i++){
            futures.add(pool.submit(() -> {
                startSignal.await();
                return transferService.transfer(key, ana.getId(), ben.getId(), 50_00);
            }));
        }

        startSignal.countDown();
        List<TransferResult> outcomes = new ArrayList<>();
        for (Future<TransferResult> future : futures){
            outcomes.add(future.get(30, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(outcomes).filteredOn(result -> !result.replayed()).hasSize(1);
        assertThat(outcomes).extracting(result -> result.transfer().getId()).containsOnly(
                outcomes.getFirst().transfer().getId());
        assertThat(accountService.getAccount(ana.getId()).getBalanceMinor()).isEqualTo(INITIAL_BALANCE-50_00);
        assertThat(accountService.getAccount(ben.getId()).getBalanceMinor()).isEqualTo(INITIAL_BALANCE+50_00);
    }

    private Account fundedAccount(String name) {
        Account account = accountService.openCustomerAccount(name, "CHF");
        accountService.deposit(account.getId(), INITIAL_BALANCE);
        return account;
    }
}
