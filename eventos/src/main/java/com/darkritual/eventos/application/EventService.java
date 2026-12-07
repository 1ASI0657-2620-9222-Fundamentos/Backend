package com.darkritual.eventos.application;

import com.darkritual.eventos.domain.Event;
import com.darkritual.eventos.domain.EventRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class EventService {
    private final EventRepository events;
    private final VenueCapacityProvider venues;

    public EventService(EventRepository events, VenueCapacityProvider venues) {
        this.events = events;
        this.venues = venues;
    }

    public Event register(String title, OffsetDateTime startsAt, String venueId, int requestedCapacity) {
        int venueCapacity = venues.findCapacity(venueId)
                .orElseThrow(() -> new VenueNotFound(venueId));

        Event event = Event.schedule(title, startsAt, venueId, requestedCapacity, venueCapacity);
        events.save(event);
        return event;
    }

    public Event find(UUID id) {
        return events.findById(id).orElseThrow(() -> new EventNotFound(id));
    }

    public static final class VenueNotFound extends RuntimeException {
        public VenueNotFound(String venueId) {
            super("El recinto %s no existe.".formatted(venueId));
        }
    }

    public static final class EventNotFound extends RuntimeException {
        public EventNotFound(UUID id) {
            super("El evento %s no existe.".formatted(id));
        }
    }
}
