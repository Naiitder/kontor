package io.github.naiitder.kontor.analytics;

import io.github.naiitder.kontor.ledger.InternalAccounts;
import io.github.naiitder.kontor.ledger.JournalEntryType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final JdbcClient jdbcClient;

    public AnalyticsService(JdbcClient jdbcClient){
        this.jdbcClient = jdbcClient;
    }

    public OverviewMetrics overview(){
        return jdbcClient.sql("""
                SELECT
                    (SELECT COUNT(*) FROM accounts WHERE type = 'CUSTOMER')
                        AS customer_accounts,
                    (SELECT COALESCE(SUM(balance_minor), 0) FROM accounts
                        WHERE type = 'CUSTOMER' AND currency = 'CHF')
                        AS customer_balance_minor,
                    (SELECT balance_minor FROM accounts WHERE id = :cashId)
                        AS cash_balance_minor,
                    (SELECT COALESCE(SUM(amount_minor), 0) FROM postings WHERE direction = 'DEBIT')
                        AS total_debits_minor,
                    (SELECT COALESCE(SUM(amount_minor), 0) FROM postings WHERE direction = 'CREDIT')
                        AS total_credits_minor,
                    (SELECT COUNT(*) FROM account_reconciliation
                        WHERE cached_balance_minor <> ledger_balance_minor)
                        AS accounts_out_of_sync
                """)
                .param("cashId", InternalAccounts.CASH_CHF)
                .query((rs, rowNum) -> new OverviewMetrics(
                        rs.getLong("customer_accounts"),
                        rs.getLong("customer_balance_minor"),
                        rs.getLong("cash_balance_minor"),
                        rs.getLong("total_debits_minor"),
                        rs.getLong("total_credits_minor"),
                        rs.getLong("accounts_out_of_sync")))
                .single();
    }

    public List<VolumePoint> volume(Granularity granularity, Instant from, Instant to){
        return jdbcClient.sql("""
                SELECT date_trunc(:unit, je.created_at AT TIME ZONE 'Europe/Zurich')::date AS bucket,
                       je.type,
                       COUNT(DISTINCT je.id)  AS operations,
                       SUM(p.amount_minor)    AS volume_minor
                FROM journal_entries je
                JOIN postings p ON p.journal_entry_id = je.id AND p.direction = 'DEBIT'
                WHERE je.created_at >= :from AND je.created_at < :to
                GROUP BY bucket, je.type
                ORDER BY bucket, je.type
                """)
                .param("unit",granularity.sqlUnit())
                .param("from", utc(from))
                .param("to", utc(to))
                .query((rs, rowNum) -> new VolumePoint(
                        rs.getObject("bucket", LocalDate.class),
                        JournalEntryType.valueOf(rs.getString("type")),
                        rs.getLong("operations"),
                        rs.getLong("volume_minor")))
                .list();
    }

    public List<TopAccount> topAccounts(Instant from, Instant to,int limit){
        return jdbcClient.sql("""
                SELECT a.id, a.iban, a.name,
                       COUNT(*)            AS movements,
                       SUM(p.amount_minor) AS volume_minor
                FROM postings p
                JOIN accounts a ON a.id = p.account_id
                WHERE a.type = 'CUSTOMER'
                  AND p.created_at >= :from AND p.created_at < :to
                GROUP BY a.id, a.iban, a.name
                ORDER BY volume_minor DESC, a.id
                LIMIT :limit
                """)
                .param("from", utc(from))
                .param("to",utc(to))
                .param("limit", limit)
                .query((rs, rowNum) -> new TopAccount(
                        rs.getObject("id", UUID.class),
                        rs.getString("iban"),
                        rs.getString("name"),
                        rs.getLong("movements"),
                        rs.getLong("volume_minor")))
                .list();
    }

    public List<OutOfSyncAccount> outOfSyncAccounts(){
        return jdbcClient.sql("""
                SELECT account_id, name, type, iban, currency,
                       cached_balance_minor, ledger_balance_minor,
                       cached_balance_minor - ledger_balance_minor AS difference_minor
                FROM account_reconciliation
                WHERE cached_balance_minor <> ledger_balance_minor
                ORDER BY ABS(cached_balance_minor - ledger_balance_minor) DESC, name
                """)
                .query((rs, rowNum) -> new OutOfSyncAccount(
                        rs.getObject("account_id", UUID.class),
                        rs.getString("name"),
                        rs.getString("type"),
                        rs.getString("iban"),
                        rs.getString("currency"),
                        rs.getLong("cached_balance_minor"),
                        rs.getLong("ledger_balance_minor"),
                        rs.getLong("difference_minor")
                )).list();
    }

    private static OffsetDateTime utc(Instant instant){
        return instant.atOffset(ZoneOffset.UTC);
    }
}
