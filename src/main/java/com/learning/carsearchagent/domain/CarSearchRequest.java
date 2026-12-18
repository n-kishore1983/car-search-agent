package com.learning.carsearchagent.domain;

import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.tool.annotation.ToolParam;

public record CarSearchRequest(
        @ToolParam(description = "Pick-up location (city, airport code, or location identifier)", required = true) @McpToolParam(description = "Pick-up location (city, airport code, or location identifier)", required = true) String pickUpLocation,
        @ToolParam(description = "Pick-up date in YYYY-MM-DD format", required = true) @McpToolParam(description = "Pick-up date in YYYY-MM-DD format", required = true) String pickUpDate,
        @ToolParam(description = "Pick-up time in HH:MM format", required = true) @McpToolParam(description = "Pick-up time in HH:MM format", required = true) String pickUpTime,
        @ToolParam(description = "Drop-off location (city, airport code, or location identifier)", required = true) @McpToolParam(description = "Drop-off location (city, airport code, or location identifier)", required = true) String dropOffLocation,
        @ToolParam(description = "Drop-off date in YYYY-MM-DD format", required = true) @McpToolParam(description = "Drop-off date in YYYY-MM-DD format", required = true) String dropOffDate,
        @ToolParam(description = "Drop-off time in HH:MM format", required = true) @McpToolParam(description = "Drop-off time in HH:MM format", required = true) String dropOffTime) {
}
