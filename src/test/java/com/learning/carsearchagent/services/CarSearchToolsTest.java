package com.learning.carsearchagent.services;

import com.learning.carsearchagent.domain.CarSearchRequest;
import com.learning.carsearchagent.domain.CarSearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParamCount;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CarSearchToolsTest {

    private static final String BASE_URL = "https://priceline-com2.p.rapidapi.com/cars/search";
    private static final String RAPIDAPI_HOST = "priceline-com2.p.rapidapi.com";

    private MockRestServiceServer server;
    private CarSearchTools carSearchTools;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        carSearchTools = new CarSearchTools(builder.build());
        ReflectionTestUtils.setField(carSearchTools, "apiKey", "test-rapidapi-key");
        ReflectionTestUtils.setField(carSearchTools, "rapidApiHost", RAPIDAPI_HOST);
        ReflectionTestUtils.setField(carSearchTools, "baseUrl", BASE_URL);
    }

    @Test
    void searchCarsSendsExpectedHeadersQueryParamsAndSortsByPrice() {
        String jsonBody = """
                {
                  "status": true,
                  "message": "OK",
                  "data": {
                    "vehicles": [
                      {
                        "name": "Standard-Size Car",
                        "example": "Volkswagen Passat",
                        "categoryCodes": ["Standard"],
                        "partner": {"name": "ACE", "code": "AC"},
                        "pickupLocation": {"airportCode": "ORD", "counterDisplayName": "Airport Shuttle", "city": "Schiller Park"},
                        "rate": [{"currencyCode": "USD", "totalPrice": 237.0, "dailyPrice": 86.0, "isFreeCancellation": false}]
                      },
                      {
                        "name": "Economy Car",
                        "example": "Toyota Yaris",
                        "categoryCodes": ["Economy"],
                        "partner": {"name": "Alamo", "code": "AL"},
                        "pickupLocation": {"airportCode": "ORD", "counterDisplayName": "In Terminal", "city": "Chicago"},
                        "rate": [{"currencyCode": "USD", "totalPrice": 150.0, "dailyPrice": 55.0, "isFreeCancellation": true}]
                      },
                      {
                        "name": "No Rate Car",
                        "example": "Unknown",
                        "categoryCodes": ["Compact"],
                        "partner": {"name": "Test", "code": "TS"},
                        "pickupLocation": {"airportCode": "ORD", "counterDisplayName": "Shuttle", "city": "Chicago"},
                        "rate": []
                      }
                    ]
                  }
                }
                """;

        server.expect(once(), requestTo(startsWith(BASE_URL)))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-RapidAPI-Key", "test-rapidapi-key"))
                .andExpect(header("X-RapidAPI-Host", RAPIDAPI_HOST))
                .andExpect(queryParam("pickUpLocation", "DFW"))
                .andExpect(queryParam("pickUpDate", "2026-12-20"))
                .andExpect(queryParam("pickUpTime", "10:00"))
                .andExpect(queryParam("dropOffLocation", "ORD"))
                .andExpect(queryParam("dropOffDate", "2026-12-23"))
                .andExpect(queryParam("dropOffTime", "14:30"))
                .andExpect(queryParamCount(6))
                .andRespond(withSuccess(jsonBody, MediaType.APPLICATION_JSON));

        CarSearchResponse response = carSearchTools.searchCars(new CarSearchRequest(
                "DFW", "2026-12-20", "10:00", "ORD", "2026-12-23", "14:30"));

        server.verify();
        assertThat(response).isNotNull();
        assertThat(response.status()).isTrue();
        assertThat(response.data().vehicles()).hasSize(3);
        assertThat(response.data().vehicles().get(0).example()).isEqualTo("Toyota Yaris");
        assertThat(response.data().vehicles().get(0).lowestTotalPrice()).isEqualTo(150.0);
        assertThat(response.data().vehicles().get(1).example()).isEqualTo("Volkswagen Passat");
        assertThat(response.data().vehicles().get(2).lowestTotalPrice()).isEqualTo(Double.MAX_VALUE);
    }

    @Test
    void emptyResponseBodyReturnsNull() {
        server.expect(once(), requestTo(startsWith(BASE_URL)))
                .andExpect(header("X-RapidAPI-Key", "test-rapidapi-key"))
                .andExpect(header("X-RapidAPI-Host", RAPIDAPI_HOST))
                .andRespond(withSuccess());

        CarSearchResponse response = carSearchTools.searchCars(new CarSearchRequest(
                "DFW", "2026-12-20", "10:00", "DFW", "2026-12-23", "10:00"));

        server.verify();
        assertThat(response).isNull();
    }

    @Test
    void responseWithoutDataReturnsUnchanged() {
        server.expect(once(), requestTo(startsWith(BASE_URL)))
                .andExpect(header("X-RapidAPI-Key", "test-rapidapi-key"))
                .andExpect(header("X-RapidAPI-Host", RAPIDAPI_HOST))
                .andRespond(withSuccess("{\"status\":false,\"message\":\"No results\"}", MediaType.APPLICATION_JSON));

        CarSearchResponse response = carSearchTools.searchCars(new CarSearchRequest(
                "DFW", "2026-12-20", "10:00", "DFW", "2026-12-23", "10:00"));

        server.verify();
        assertThat(response).isNotNull();
        assertThat(response.data()).isNull();
    }

    @Test
    void serverErrorIsRethrown() {
        server.expect(once(), requestTo(startsWith(BASE_URL)))
                .andRespond(withServerError());

        assertThatThrownBy(() -> carSearchTools.searchCars(new CarSearchRequest(
                "DFW", "2026-12-20", "10:00", "DFW", "2026-12-23", "10:00")))
                .isInstanceOf(HttpServerErrorException.class);

        server.verify();
    }
}
