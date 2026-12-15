package io.github.naiitder.kontor.account;

import java.time.Instant;

public class InvalidDateRangeException extends RuntimeException{
    public InvalidDateRangeException(Instant from, Instant to){
        super("Invalid date range: 'from' (%s) must be before 'to' (%s)".formatted(from,to));
    }
}
