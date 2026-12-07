package io.github.naiitder.kontor.ledger;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.*;

@Entity
@Immutable
@Table(name = "journal_entries")
public class JournalEntry implements Persistable<UUID> {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JournalEntryType type;

    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "journalEntry", cascade = CascadeType.PERSIST)
    private List<Posting> postings = new ArrayList<>();

    @Transient
    private boolean isNew = true;

    protected JournalEntry(){

    }

    private JournalEntry(JournalEntryType type, String description){
        this.id = UUID.randomUUID();
        this.type = type;
        this.description = description;
        this.createdAt = Instant.now();
    }

    public static JournalEntry post(JournalEntryType type, String description, List<Leg> legs){
        validate(legs);

        JournalEntry entry = new JournalEntry(type, description);
        for (Leg leg: legs){
            leg.account().apply(leg.direction(),leg.amountMinor());
            entry.postings.add(new Posting(entry, leg.account(), leg.direction(), leg.amountMinor()));
        }

        return entry;
    }

    private static void validate(List<Leg> legs){
        if(legs == null || legs.size() < 2){
            throw new InvalidJournalEntryException("A journal entry needs at least two legs");
        }

        String currency = legs.getFirst().account().getCurrency();
        long debits = 0;
        long credits = 0;

        for(Leg leg : legs){
            if(leg.amountMinor() <= 0){
                throw new InvalidJournalEntryException("Amounts must be positive");
            }
            if(!leg.account().getCurrency().equals(currency)){
                throw new InvalidJournalEntryException("All legs must use the same currency");
            }
            if(leg.direction() == Direction.DEBIT){
                debits = Math.addExact(debits, leg.amountMinor());
            }
            else {
                credits = Math.addExact(credits, leg.amountMinor());
            }
        }

        if(debits != credits){
            throw new InvalidJournalEntryException(
                    "Unbalanced entry: debits=%d, credits=%d".formatted(debits,credits));
        }
    }

    @Override
    public boolean isNew(){
        return isNew;
    }

    @PostLoad
    @PostPersist
    void markNotNew(){
        this.isNew = false;
    }

    public List<Posting> getPostings(){
        return Collections.unmodifiableList(postings);
    }

    @Override
    public UUID getId() {
        return id;
    }

    public JournalEntryType getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
