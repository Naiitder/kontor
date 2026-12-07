package io.github.naiitder.kontor.transfer;

import io.github.naiitder.kontor.account.AccountNotFoundException;
import io.github.naiitder.kontor.ledger.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static io.github.naiitder.kontor.ledger.Leg.credit;
import static io.github.naiitder.kontor.ledger.Leg.debit;

@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final JournalEntryRepository journalEntryRepository;

    public TransferService(AccountRepository accountRepository,
                           JournalEntryRepository journalEntryRepository){
        this.accountRepository = accountRepository;
        this.journalEntryRepository = journalEntryRepository;
    }

    @Transactional
    public JournalEntry transfer(UUID fromAccountId, UUID toAccountId, long amountMinor){
        if(fromAccountId.equals(toAccountId)){
            throw new InvalidTransferException("Cannot transfer to the same account");
        }

        Map<UUID, Account> locked = lockCustomerAccountsInOrder(fromAccountId,toAccountId);
        Account from = locked.get(fromAccountId);
        Account to = locked.get(toAccountId);

        JournalEntry entry = JournalEntry.post(JournalEntryType.TRANSFER, "Transfer",
                List.of(debit(from, amountMinor), credit(to, amountMinor)));

        return journalEntryRepository.save(entry);
    }

    private Account lockCustomerAccount(UUID accountId){
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
        if(account.getType() != AccountType.CUSTOMER){
            throw new AccountNotFoundException(accountId);
        }
        return account;
    }

    private Map<UUID, Account> lockCustomerAccountsInOrder(UUID... accountIds){
        Map<UUID, Account> locked = new HashMap<>();
        for (UUID accountId : Stream.of(accountIds).sorted().toList()){
            locked.put(accountId, lockCustomerAccount(accountId));
        }
        return locked;
    }
}
