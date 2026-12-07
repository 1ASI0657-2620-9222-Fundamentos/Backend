package com.darkritual.eventos.infrastructure;

import com.darkritual.eventos.domain.Event;
import com.darkritual.eventos.domain.EventRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public class PostgresEventRepository implements EventRepository {
    private final JdbcClient jdbc;

    public PostgresEventRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(Event event) {
        jdbc.sql("""
                INSERT INTO eventos (id, title, starts_at, venue_id, requested_capacity, venue_capacity)
                VALUES (:id, :title, :startsAt, :venueId, :requestedCapacity, :venueCapacity)
                """)
                .param("id", event.id())
                .param("title", event.title())
                .param("startsAt", event.startsAt())
                .param("venueId", event.venueId())
                .param("requestedCapacity", event.requestedCapacity())
                .param("venueCapacity", event.venueCapacity())
                .update();
    }

    @Override
    public Optional<Event> findById(UUID id) {
        return jdbc.sql("""
                SELECT id, title, starts_at, venue_id, requested_capacity, venue_capacity
                FROM eventos WHERE id = :id
                """)
                .param("id", id)
                .query((row, rowNumber) -> new Event(
                        row.getObject("id", UUID.class),
                        row.getString("title"),
                        row.getObject("starts_at", OffsetDateTime.class),
                        row.getString("venue_id"),
                        row.getInt("requested_capacity"),
                        row.getInt("venue_capacity")
                ))
                .optional();
    }
}
