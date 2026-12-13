package com.learning.carsearchagent.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Comparator;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CarSearchResponse(
        Boolean status,
        String message,
        Data data) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Data(List<Vehicle> vehicles) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Vehicle(
            String name,
            String example,
            List<String> categoryCodes,
            Partner partner,
            PickupLocation pickupLocation,
            List<Rate> rate) {

        public Double lowestTotalPrice() {
            if (rate == null || rate.isEmpty()) {
                return Double.MAX_VALUE;
            }
            return rate.stream()
                    .map(Rate::totalPrice)
                    .filter(price -> price != null)
                    .min(Double::compareTo)
                    .orElse(Double.MAX_VALUE);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Partner(String name, String code) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PickupLocation(String airportCode, String counterDisplayName, String city) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Rate(
            String currencyCode,
            Double totalPrice,
            Double dailyPrice,
            Boolean isFreeCancellation) {
    }

    public CarSearchResponse withTopVehicles(int limit) {
        if (data == null || data.vehicles() == null) {
            return this;
        }
        List<Vehicle> sorted = data.vehicles().stream()
                .sorted(Comparator.comparingDouble(Vehicle::lowestTotalPrice))
                .limit(limit)
                .toList();
        return new CarSearchResponse(status, message, new Data(sorted));
    }
}
