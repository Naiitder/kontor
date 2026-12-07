package io.github.naiitder.kontor.account;

import io.github.naiitder.kontor.ledger.Account;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public class ConcurrentDepositsTest {

    private static final int THREADS = 20;
    private static final long AMOUNT = 10_00;

    @Autowired
    AccountService accountService;

    @Test
    void concurrentDepositsAreNotLost() throws Exception {
        Account account = accountService.openCustomerAccount("Concurrency Test", "CHF");

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch startSignal = new CountDownLatch(1);
        List<Future<?>> results = new ArrayList<>();

        for (int i = 0; i < THREADS; i++){
            results.add(pool.submit(() -> {
                startSignal.await();
                accountService.deposit(account.getId(), AMOUNT);
                return null;
                    }));
        }

        startSignal.countDown();

        for (Future<?> result : results){
            result.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        long balance = accountService.getAccount(account.getId()).getBalanceMinor();
        assertThat(balance).isEqualTo(THREADS*AMOUNT);
    }
}
