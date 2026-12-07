package com.darkritual.eventos.domain;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

public record Event(
        UUID id,
        String title,
        OffsetDateTime startsAt,
        String venueId,
        int requestedCapacity,
        int venueCapacity
) {
    public Event {
        if (requestedCapacity < 1 || venueCapacity < 1) {
            throw new IllegalArgumentException("El aforo debe ser mayor que cero.");
        }
        if (requestedCapacity > venueCapacity) {
            throw new CapacityExceeded(requestedCapacity, venueCapacity);
        }
        title = title.strip();
        startsAt = startsAt.withOffsetSameInstant(ZoneOffset.UTC);
    }

    public static Event schedule(
            String title, OffsetDateTime startsAt, String venueId,
            int requestedCapacity, int venueCapacity
    ) {
        return new Event(UUID.randomUUID(), title, startsAt, venueId, requestedCapacity, venueCapacity);
    }

    public static final class CapacityExceeded extends RuntimeException {
        public CapacityExceeded(int requested, int maximum) {
            super("El aforo solicitado (%d) supera la capacidad del recinto (%d)."
                    .formatted(requested, maximum));
        }
    }
}
