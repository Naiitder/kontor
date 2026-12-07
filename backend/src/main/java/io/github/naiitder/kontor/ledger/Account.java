package io.github.naiitder.kontor.ledger;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account implements Persistable<UUID> {

    @Id
    private UUID id;

    private String iban;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "normal_balance", nullable = false)
    private Direction normalBalance;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountStatus status;

    @Column(name = "balance_minor", nullable = false)
    private long balanceMinor;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Transient
    private boolean isNew = true;

    protected Account(){

    }

    private Account(String iban, String name, AccountType type, Direction normalBalance, String currency){
        this.id = UUID.randomUUID();
        this.iban = iban;
        this.name = name;
        this.type = type;
        this.normalBalance = normalBalance;
        this.currency = currency;
        this.status = AccountStatus.ACTIVE;
        this.balanceMinor = 0;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public static Account openCustomerAccount(String iban, String name, String currency) {
        return new Account(iban, name, AccountType.CUSTOMER, Direction.CREDIT, currency);
    }

    public static Account openInternalAccount(String name, Direction normalBalance, String currency){
        return new Account(null, name, AccountType.INTERNAL, normalBalance, currency);
    }

    void apply(Direction direction, long amountMinor){
        long newBalance = (direction == normalBalance)
                ? Math.addExact(balanceMinor,amountMinor)
                : Math.subtractExact(balanceMinor, amountMinor);
        if (type == AccountType.CUSTOMER && newBalance < 0){
            throw new InsufficientFundsException(id, balanceMinor, amountMinor);
        }
        this.balanceMinor = newBalance;
    }

    @PreUpdate
    void onUpdate(){
        this.updatedAt = Instant.now();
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

    @Override
    public UUID getId() {
        return id;
    }

    public String getIban() {
        return iban;
    }

    public String getName() {
        return name;
    }

    public AccountType getType() {
        return type;
    }

    public Direction getNormalBalance() {
        return normalBalance;
    }

    public String getCurrency() {
        return currency;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public long getBalanceMinor() {
        return balanceMinor;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
