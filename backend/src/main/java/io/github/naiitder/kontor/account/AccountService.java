package io.github.naiitder.kontor.account;

import io.github.naiitder.kontor.ledger.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static io.github.naiitder.kontor.ledger.Leg.credit;
import static io.github.naiitder.kontor.ledger.Leg.debit;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final SwissIbanGenerator ibanGenerator;

    public AccountService(AccountRepository accountRepository,
                          JournalEntryRepository journalEntryRepository,
                          SwissIbanGenerator ibanGenerator){
        this.accountRepository = accountRepository;
        this.journalEntryRepository = journalEntryRepository;
        this.ibanGenerator = ibanGenerator;
    }

    @Transactional
    public Account openCustomerAccount(String name, String currency){
        Account account = Account.openCustomerAccount(ibanGenerator.generate(), name, currency);
        return accountRepository.save(account);
    }

    @Transactional(readOnly = true)
    public Account getAccount(UUID accountId){
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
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
