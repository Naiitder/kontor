package io.github.naiitder.kontor.transfer;

import io.github.naiitder.kontor.account.AccountNotFoundException;
import io.github.naiitder.kontor.ledger.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Stream;

import static io.github.naiitder.kontor.ledger.Leg.credit;
import static io.github.naiitder.kontor.ledger.Leg.debit;

@Service
public class TransferService {

    private final AccountRepository accountRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final TransferRepository transferRepository;

    public TransferService(AccountRepository accountRepository,
                           JournalEntryRepository journalEntryRepository,
                           TransferRepository transferRepository){
        this.accountRepository = accountRepository;
        this.journalEntryRepository = journalEntryRepository;
        this.transferRepository = transferRepository;
    }

    @Transactional
    public TransferResult transfer(String idempotencyKey, UUID fromAccountId,
                                   UUID toAccountId, long amountMinor){
        if(fromAccountId.equals(toAccountId)){
            throw new InvalidTransferException("Cannot transfer to the same account");
        }

        Map<UUID, Account> locked = lockCustomerAccountsInOrder(fromAccountId,toAccountId);

        Optional<Transfer> previous = transferRepository.findByIdempotencyKey(idempotencyKey);
        if(previous.isPresent()){
            if(!previous.get().matches(fromAccountId,toAccountId,amountMinor)){
                throw new IdempotencyKeyConflictException(idempotencyKey);
            }
            return new TransferResult(previous.get(),true);
        }

        Account from = locked.get(fromAccountId);
        Account to = locked.get(toAccountId);

        JournalEntry entry = JournalEntry.post(JournalEntryType.TRANSFER, "Transfer",
                List.of(debit(from, amountMinor), credit(to, amountMinor)));
        journalEntryRepository.save(entry);

        Transfer transfer = transferRepository.save(
                new Transfer(idempotencyKey, fromAccountId, toAccountId, amountMinor, entry.getId())
        );
        return new TransferResult(transfer,false);
    }

    @Transactional(readOnly = true)
    public Transfer getTransfer(UUID transferId){
        return transferRepository.findById(transferId)
                .orElseThrow(() -> new TransferNotFoundException(transferId));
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
