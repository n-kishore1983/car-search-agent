package com.learning.carsearchagent.services;

import com.learning.carsearchagent.domain.CarSearchRequest;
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

    private MockRestServiceServer server;
    private CarSearchTools carSearchTools;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        carSearchTools = new CarSearchTools(builder.build());
        ReflectionTestUtils.setField(carSearchTools, "apiKey", "test-rapidapi-key");
        ReflectionTestUtils.setField(carSearchTools, "baseUrl", "https://rapidapi.com/cars/search");
    }

    @Test
    void searchCarsSendsExpectedHeadersQueryParamsAndReturnsResponse() {
        String expectedBody = "{\"cars\":[{\"model\":\"Toyota Camry\",\"price\":55}]}";

        server.expect(once(), requestTo(startsWith("https://rapidapi.com/cars/search")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-RapidAPI-Key", "test-rapidapi-key"))
                .andExpect(queryParam("pickUpLocation", "DFW"))
                .andExpect(queryParam("pickUpDate", "2026-12-20"))
                .andExpect(queryParam("pickUpTime", "10:00"))
                .andExpect(queryParam("dropOffLocation", "ORD"))
                .andExpect(queryParam("dropOffDate", "2026-12-23"))
                .andExpect(queryParam("dropOffTime", "14:30"))
                .andExpect(queryParamCount(6))
                .andRespond(withSuccess(expectedBody, MediaType.APPLICATION_JSON));

        String response = carSearchTools.searchCars(new CarSearchRequest(
                "DFW", "2026-12-20", "10:00", "ORD", "2026-12-23", "14:30"));

        server.verify();
        assertThat(response).isEqualTo(expectedBody);
    }

    @Test
    void emptyResponseBodyReturnsNull() {
        server.expect(once(), requestTo(startsWith("https://rapidapi.com/cars/search")))
                .andExpect(header("X-RapidAPI-Key", "test-rapidapi-key"))
                .andRespond(withSuccess());

        String response = carSearchTools.searchCars(new CarSearchRequest(
                "DFW", "2026-12-20", "10:00", "DFW", "2026-12-23", "10:00"));

        server.verify();
        assertThat(response).isNull();
    }

    @Test
    void serverErrorIsRethrown() {
        server.expect(once(), requestTo(startsWith("https://rapidapi.com/cars/search")))
                .andRespond(withServerError());

        assertThatThrownBy(() -> carSearchTools.searchCars(new CarSearchRequest(
                "DFW", "2026-12-20", "10:00", "DFW", "2026-12-23", "10:00")))
                .isInstanceOf(HttpServerErrorException.class);

        server.verify();
    }
}
