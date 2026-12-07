package com.darkritual.eventos.domain;

import java.util.Optional;
import java.util.UUID;

public interface EventRepository {
    void save(Event event);

    Optional<Event> findById(UUID id);
}
