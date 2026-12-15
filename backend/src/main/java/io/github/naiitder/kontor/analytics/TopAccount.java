package io.github.naiitder.kontor.analytics;

import java.util.UUID;

public record TopAccount (UUID accountId, String iban, String name, long movements, long volumeMinor) {
}
