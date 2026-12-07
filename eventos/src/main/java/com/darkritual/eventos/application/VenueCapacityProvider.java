package com.darkritual.eventos.application;

import java.util.OptionalInt;

public interface VenueCapacityProvider {
    OptionalInt findCapacity(String venueId);

    final class Unavailable extends RuntimeException {
        public Unavailable(Throwable cause) {
            super("No se pudo consultar la capacidad del recinto a través del gateway.", cause);
        }
    }
}
