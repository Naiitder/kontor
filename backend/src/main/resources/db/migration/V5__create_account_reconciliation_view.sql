CREATE VIEW account_reconciliation AS
SELECT a.id AS account_id,
       a.name,
       a.type,
       a.iban,
       a.currency,
       a.balance_minor AS cached_balance_minor,
       COALESCE(SUM(CASE WHEN p.direction = a.normal_balance
                         THEN p.amount_minor
                         ELSE -p.amount_minor END), 0) AS ledger_balance_minor
FROM accounts a
LEFT JOIN postings p ON p.account_id = a.id
GROUP BY a.id;