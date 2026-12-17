package io.github.naiitder.kontor.journal;

import java.util.UUID;

public class JournalEntryNotFoundException extends RuntimeException{
    public JournalEntryNotFoundException(UUID entryId){
        super("Journal Entry not found: "+entryId);
    }
}
