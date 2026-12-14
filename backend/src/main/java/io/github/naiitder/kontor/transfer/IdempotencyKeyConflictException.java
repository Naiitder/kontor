package io.github.naiitder.kontor.transfer;

public class IdempotencyKeyConflictException extends RuntimeException{
    public IdempotencyKeyConflictException(String idempotencyKey){
        super("Idempotency key already used with a different request: "+idempotencyKey);
    }
}
