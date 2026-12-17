package io.github.naiitder.kontor.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, UUID> {
    @Query("""
            select je from JournalEntry je
            join fetch je.postings p
            join fetch p.account
            where je.id = :id
            """)
    Optional<JournalEntry> findWithPostingsById(@Param("id") UUID id);
}
