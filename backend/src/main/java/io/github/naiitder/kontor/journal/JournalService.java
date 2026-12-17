package io.github.naiitder.kontor.journal;

import io.github.naiitder.kontor.account.InvalidDateRangeException;
import io.github.naiitder.kontor.ledger.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class JournalService {

    private final JdbcClient jdbcClient;
    private final JournalEntryRepository journalEntryRepository;

    public JournalService(JdbcClient jdbcClient, JournalEntryRepository journalEntryRepository) {
        this.jdbcClient = jdbcClient;
        this.journalEntryRepository = journalEntryRepository;
    }

    public Page<JournalEntryRow> search(JournalEntryFilter filter, int page, int size){
        if(filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())){
            throw new InvalidDateRangeException(filter.from(), filter.to());
        }

        StringBuilder where = new StringBuilder("WHERE 1 = 1");
        Map<String, Object> params = new HashMap<>();
        if(filter.type() != null){
            where.append(" AND je.type = :type");
            params.put("type",filter.type().name());
        }
        if (filter.from() != null) {
            where.append(" AND je.created_at >= :from");
            params.put("from", filter.from().atOffset(ZoneOffset.UTC));
        }
        if (filter.to() != null) {
            where.append(" AND je.created_at < :to");
            params.put("to", filter.to().atOffset(ZoneOffset.UTC));
        }
        if (filter.accountId() != null) {
            where.append(" AND EXISTS (SELECT 1 FROM postings x"
                    + " WHERE x.journal_entry_id = je.id AND x.account_id = :accountId)");
            params.put("accountId", filter.accountId());
        }

        long total = jdbcClient.sql("SELECT COUNT(*) FROM journal_entries je " + where)
                .params(params)
                .query(Long.class)
                .single();
        List<JournalEntryRow> rows = jdbcClient.sql("""
                SELECT je.id, je.type, je.description, je.created_at,
                       MIN(a.currency) AS currency,
                       SUM(p.amount_minor) FILTER (WHERE p.direction = 'DEBIT') AS amount_minor,
                       string_agg(a.name, ', ' ORDER BY a.name) FILTER (WHERE p.direction = 'DEBIT')  AS debit_accounts,
                       string_agg(a.name, ', ' ORDER BY a.name) FILTER (WHERE p.direction = 'CREDIT') AS credit_accounts
                FROM journal_entries je
                JOIN postings p ON p.journal_entry_id = je.id
                JOIN accounts a ON a.id = p.account_id
                """ + where + """

                GROUP BY je.id
                ORDER BY je.created_at DESC, je.id DESC
                LIMIT :limit OFFSET :offset
                """)
                .params(params)
                .param("limit", size)
                .param("offset", (long) page * size)
                .query((rs, rowNum) -> new JournalEntryRow(
                        rs.getObject("id", UUID.class),
                        JournalEntryType.valueOf(rs.getString("type")),
                        rs.getString("description"),
                        rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                        rs.getString("currency"),
                        rs.getLong("amount_minor"),
                        rs.getString("debit_accounts"),
                        rs.getString("credit_accounts")))
                .list();
        return new PageImpl<>(rows, PageRequest.of(page, size), total);
    }

    public JournalEntryDetail getEntry(UUID entryId){
        JournalEntry entry = journalEntryRepository.findWithPostingsById(entryId)
                .orElseThrow(() -> new JournalEntryNotFoundException(entryId));

        long debits = 0;
        long credits = 0;
        List<JournalEntryDetail.Line> lines = new java.util.ArrayList<>();
        for (Posting posting : entry.getPostings()){
            Account account = posting.getAccount();
            lines.add(new JournalEntryDetail.Line(
                    account.getId(), account.getName(), account.getIban(),
                    posting.getDirection(),posting.getAmountMinor()
            ));
            if(posting.getDirection() == Direction.DEBIT){
                debits+= posting.getAmountMinor();
            }else {
                credits+= posting.getAmountMinor();
            }
        }

        return new JournalEntryDetail(entry.getId(),entry.getType(), entry.getDescription(),
                entry.getCreatedAt(), debits == credits, lines);
    }
}
