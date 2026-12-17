package io.github.naiitder.kontor.journal.api;

import io.github.naiitder.kontor.journal.*;
import io.github.naiitder.kontor.ledger.JournalEntry;
import io.github.naiitder.kontor.ledger.JournalEntryType;
import io.github.naiitder.kontor.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@Tag(name = "Journal",description = "Journal entries of the double-entry ledger")
@RestController
@RequestMapping("/api/v1/journal-entries")
public class JournalEntryController {

    private final JournalService journalService;

    public JournalEntryController(JournalService journalService) {
        this.journalService = journalService;
    }

    @Operation(summary = "Search journal entries")
    @GetMapping
    public PageResponse<JournalEntryRow> search(
            @RequestParam(required = false)JournalEntryType type,
            @RequestParam(required = false)Instant from,
            @RequestParam(required = false)Instant to,
            @RequestParam(required = false)UUID accountId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
            ){
        JournalEntryFilter filter = new JournalEntryFilter(type,from,to,accountId);
        return PageResponse.from(journalService.search(filter,page,size));
    }

    @Operation(summary = "Get a journal entry with all its lines")
    @GetMapping("/{entryId}")
    public JournalEntryDetail getEntry(@PathVariable UUID entryId){
        return journalService.getEntry(entryId);
    }
}
