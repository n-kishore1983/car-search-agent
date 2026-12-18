package com.learning.carsearchagent.services;

import com.learning.carsearchagent.domain.CarSearchRequest;
import com.learning.carsearchagent.domain.CarSearchResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.annotation.McpTool;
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
    private static final String RAPIDAPI_HOST_HEADER = "X-RapidAPI-Host";
    private static final int MAX_VEHICLES = 20;

    @Value("${rapidapi.api-key:}")
    private String apiKey;

    @Value("${rapidapi.host:priceline-com2.p.rapidapi.com}")
    private String rapidApiHost;

    @Value("${rapidapi.cars.base-url:https://priceline-com2.p.rapidapi.com/cars/search}")
    private String baseUrl;

    private final RestClient restClient;

    public CarSearchTools() {
        this(RestClient.create());
    }

    CarSearchTools(RestClient restClient) {
        this.restClient = restClient;
    }

    @Tool(description = "Search for rental cars using the RapidAPI car search endpoint", name = "search_cars")
    @McpTool(description = "Search for rental cars using the RapidAPI car search endpoint", name = "search_cars")
    public CarSearchResponse searchCars(CarSearchRequest request) {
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

            CarSearchResponse response = restClient.get()
                    .uri(uri)
                    .header(RAPIDAPI_KEY_HEADER, apiKey)
                    .header(RAPIDAPI_HOST_HEADER, rapidApiHost)
                    .retrieve()
                    .body(CarSearchResponse.class);

            CarSearchResponse trimmed = response != null ? response.withTopVehicles(MAX_VEHICLES) : null;
            int totalCount = response != null && response.data() != null && response.data().vehicles() != null
                    ? response.data().vehicles().size()
                    : 0;

            log.info("Car search completed for {} -> {} (totalVehicles={}, returned={})",
                    request.pickUpLocation(),
                    request.dropOffLocation(),
                    totalCount,
                    trimmed != null && trimmed.data() != null && trimmed.data().vehicles() != null
                            ? trimmed.data().vehicles().size()
                            : 0);

            return trimmed;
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
