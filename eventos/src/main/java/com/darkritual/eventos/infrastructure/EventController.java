package com.darkritual.eventos.infrastructure;

import com.darkritual.eventos.application.EventService;
import com.darkritual.eventos.domain.Event;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/events")
public class EventController {
    private final EventService events;

    public EventController(EventService events) {
        this.events = events;
    }

    @PostMapping
    public ResponseEntity<Event> register(@Valid @RequestBody RegisterEvent request) {
        Event event = events.register(
                request.title(), request.startsAt(), request.venueId(), request.requestedCapacity()
        );
        return ResponseEntity.created(URI.create("/api/v1/events/" + event.id())).body(event);
    }

    @GetMapping("/{id}")
    public Event find(@PathVariable UUID id) {
        return events.find(id);
    }

    public record RegisterEvent(
            @NotBlank @Size(max = 150) String title,
            @NotNull OffsetDateTime startsAt,
            @NotBlank @Pattern(regexp = "[A-Za-z0-9-]{1,40}") String venueId,
            @NotNull @Positive Integer requestedCapacity
    ) {
    }
}
