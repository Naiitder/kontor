package io.github.naiitder.kontor.ledger;

public record Leg(Account account, Direction direction, long amountMinor) {

    public static Leg debit(Account account, long amountMinor){
        return new Leg(account, Direction.DEBIT, amountMinor);
    }

    public static Leg credit(Account account, long amountMinor){
        return new Leg(account, Direction.CREDIT, amountMinor);
    }
}
