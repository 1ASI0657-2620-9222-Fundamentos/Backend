package com.darkritual.eventos.infrastructure;

import com.darkritual.eventos.application.VenueCapacityProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.OptionalInt;

@Component
public class KongVenueClient implements VenueCapacityProvider {
    private static final Logger log = LoggerFactory.getLogger(KongVenueClient.class);
    private final RestClient client;

    public KongVenueClient(RestClient.Builder builder, @Value("${darkritual.venues.base-url}") String baseUrl) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(3));
        this.client = builder.baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    @Override
    public OptionalInt findCapacity(String venueId) {
        try {
            VenueResponse venue = client.get()
                    .uri("/venues/{id}", venueId)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(VenueResponse.class);

            if (venue == null || !venueId.equals(venue.id()) || venue.capacidadMaxima() < 1) {
                throw new RestClientException("Respuesta de recinto incompleta o inválida.");
            }

            log.info("Aforo consultado via Kong. Recinto={} capacidadMaxima={}", venueId, venue.capacidadMaxima());
            return OptionalInt.of(venue.capacidadMaxima());
        } catch (HttpClientErrorException.NotFound exception) {
            return OptionalInt.empty();
        } catch (RestClientException exception) {
            log.warn("Error consultando el recinto {} via Kong: {}", venueId, exception.getMessage());
            throw new Unavailable(exception);
        }
    }

    private record VenueResponse(String id, int capacidadMaxima) {
    }
}
