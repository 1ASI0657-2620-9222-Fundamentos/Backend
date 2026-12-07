package com.darkritual.eventos.infrastructure;

import com.darkritual.eventos.application.EventService.EventNotFound;
import com.darkritual.eventos.application.EventService.VenueNotFound;
import com.darkritual.eventos.application.VenueCapacityProvider.Unavailable;
import com.darkritual.eventos.domain.Event.CapacityExceeded;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class EventErrorHandler {
    @ExceptionHandler(CapacityExceeded.class)
    ProblemDetail capacityExceeded(CapacityExceeded exception) {
        return problem(HttpStatus.UNPROCESSABLE_ENTITY, "Aforo excedido", exception);
    }

    @ExceptionHandler({EventNotFound.class, VenueNotFound.class})
    ProblemDetail notFound(RuntimeException exception) {
        return problem(HttpStatus.NOT_FOUND, "Recurso no encontrado", exception);
    }

    @ExceptionHandler(Unavailable.class)
    ProblemDetail unavailable(Unavailable exception) {
        return problem(HttpStatus.BAD_GATEWAY, "Consulta de recinto fallida", exception);
    }

    private ProblemDetail problem(HttpStatus status, String title, RuntimeException exception) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, exception.getMessage());
        detail.setTitle(title);
        return detail;
    }
}
