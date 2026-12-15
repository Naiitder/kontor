package io.github.naiitder.kontor.ledger;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface PostingRepository extends JpaRepository<Posting, UUID> {

    @Query(value = """
            select new io.github.naiitder.kontor.ledger.StatementLine(
                p.id, je.id, je.type, je.description, p.direction, p.amountMinor, p.createdAt)
            from Posting p
            join p.journalEntry je
            where p.account.id = :accountId
              and p.createdAt between :from and :to
            order by p.createdAt desc, p.id desc
            """,
            countQuery = """
            select count(p)
            from Posting p
            where p.account.id = :accountId
              and p.createdAt between :from and :to
            """)
    Page<StatementLine> findStatementLines(@Param("accountId") UUID accountId,
                                           @Param("from")Instant from,
                                           @Param("to") Instant to,
                                           Pageable pageable);
}
