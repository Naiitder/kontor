package io.github.naiitder.kontor.account;

import io.github.naiitder.kontor.ledger.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static io.github.naiitder.kontor.ledger.Leg.credit;
import static io.github.naiitder.kontor.ledger.Leg.debit;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final SwissIbanGenerator ibanGenerator;
    private final PostingRepository postingRepository;
    private static final Duration DEFAULT_STATEMENT_PERIOD = Duration.ofDays(30);

    public AccountService(AccountRepository accountRepository,
                          JournalEntryRepository journalEntryRepository,
                          SwissIbanGenerator ibanGenerator,
                          PostingRepository postingRepository){
        this.accountRepository = accountRepository;
        this.journalEntryRepository = journalEntryRepository;
        this.ibanGenerator = ibanGenerator;
        this.postingRepository = postingRepository;
    }

    @Transactional(readOnly = true)
    public AccountStatement getStatement(UUID accountId, Instant from, Instant to, Pageable pageable){
        Account account = getAccount(accountId);

        Instant effectiveTo = (to != null) ? to : Instant.now();
        Instant effectiveFrom = (from != null) ? from : effectiveTo.minus(DEFAULT_STATEMENT_PERIOD);
        if (effectiveFrom.isAfter(effectiveTo)){
            throw new InvalidDateRangeException(effectiveFrom,effectiveTo);
        }

        Page<StatementLine> lines = postingRepository.findStatementLines(accountId, effectiveFrom, effectiveTo, pageable);
        return new AccountStatement(account, effectiveFrom, effectiveTo, lines);
    }

    @Transactional
    public Account openCustomerAccount(String name, String currency){
        Account account = Account.openCustomerAccount(ibanGenerator.generate(), name, currency);
        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public Account getAccount(UUID accountId){
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
        if (account.getType() != AccountType.CUSTOMER) {
            throw new AccountNotFoundException(accountId);
        }
        return account;
    }

    @Transactional
    public JournalEntry deposit(UUID accountId, long amountMinor){
        Account customer = getCustomerAccountForUpdate(accountId);
        Account cash = getCashAccountForUpdate();

        JournalEntry entry = JournalEntry.post(JournalEntryType.DEPOSIT, "Cash deposit",
                List.of(debit(cash, amountMinor), credit(customer, amountMinor)));

        return journalEntryRepository.save(entry);
    }

    @Transactional
    public JournalEntry withdraw(UUID accountId, long amountMinor){
        Account customer = getCustomerAccountForUpdate(accountId);
        Account cash = getCashAccountForUpdate();

        JournalEntry entry = JournalEntry.post(JournalEntryType.WITHDRAWAL, "Cash withdrawal",
                List.of(debit(customer, amountMinor), credit(cash, amountMinor)));

        return journalEntryRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public Page<Account> searchAccounts(String text, AccountStatus status, String currency, Pageable pageable){
        Specification<Account> spec = AccountSpecifications.isCustomer();
        if(text != null && !text.isBlank()){
            spec = spec.and(AccountSpecifications.matchesText(text));
        }
        if(status != null){
            spec = spec.and(AccountSpecifications.hasStatus(status));
        }
        if(currency != null){
            spec = spec.and(AccountSpecifications.hasCurrency(currency));
        }
        return accountRepository.findAll(spec, pageable);
    }


    private Account getCustomerAccountForUpdate(UUID accountId){
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
        if(account.getType() != AccountType.CUSTOMER){
            throw new AccountNotFoundException(accountId);
        }
        return account;
    }

    private Account getCashAccountForUpdate(){
        return accountRepository.findByIdForUpdate(InternalAccounts.CASH_CHF)
                .orElseThrow(() -> new IllegalStateException("Cash Account missing: check migration V2"));
    }
}
