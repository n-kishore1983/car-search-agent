package com.learning.carsearchagent.services;

import com.learning.carsearchagent.domain.CarSearchRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

@Service
public class CarSearchTools {

    private static final Logger log = LoggerFactory.getLogger(CarSearchTools.class);
    private static final String RAPIDAPI_KEY_HEADER = "X-RapidAPI-Key";

    @Value("${rapidapi.api-key:}")
    private String apiKey;

    @Value("${rapidapi.cars.base-url:https://rapidapi.com/cars/search}")
    private String baseUrl;

    private final RestClient restClient;

    public CarSearchTools() {
        this(RestClient.create());
    }

    CarSearchTools(RestClient restClient) {
        this.restClient = restClient;
    }

    @Tool(description = "Search for rental cars using the RapidAPI car search endpoint", name = "search_cars")
    public String searchCars(CarSearchRequest request) {
        log.info("Starting car search: {} ({} {}) -> {} ({} {})",
                request.pickUpLocation(),
                request.pickUpDate(),
                request.pickUpTime(),
                request.dropOffLocation(),
                request.dropOffDate(),
                request.dropOffTime());

        try {
            URI uri = UriComponentsBuilder.fromUriString(baseUrl)
                    .queryParam("pickUpLocation", request.pickUpLocation())
                    .queryParam("pickUpDate", request.pickUpDate())
                    .queryParam("pickUpTime", request.pickUpTime())
                    .queryParam("dropOffLocation", request.dropOffLocation())
                    .queryParam("dropOffDate", request.dropOffDate())
                    .queryParam("dropOffTime", request.dropOffTime())
                    .build()
                    .encode()
                    .toUri();

            String response = restClient.get()
                    .uri(uri)
                    .header(RAPIDAPI_KEY_HEADER, apiKey)
                    .retrieve()
                    .body(String.class);

            log.info("Car search completed for {} -> {} (responseLength={})",
                    request.pickUpLocation(),
                    request.dropOffLocation(),
                    response != null ? response.length() : 0);

            return response;
        } catch (Exception e) {
            log.error("Car search failed for {} -> {} on {}",
                    request.pickUpLocation(),
                    request.dropOffLocation(),
                    request.pickUpDate(),
                    e);
            throw e;
        }
    }
}
