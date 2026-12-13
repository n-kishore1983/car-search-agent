package com.learning.carsearchagent.configs;

import io.a2a.spec.AgentCapabilities;
import io.a2a.spec.AgentCard;
import io.a2a.spec.AgentSkill;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class AgentCardConfig {

    @Bean
    public AgentCard agentCard(@Value("${server.port:8080}") int port,
                               @Value("${server.servlet.context-path:}") String contextPath,
                               @Value("${app.agent.url:}") String configuredUrl) {
        String url = configuredUrl.isBlank() ? "http://localhost:" + port + contextPath : configuredUrl;

        AgentSkill carSearchSkill = new AgentSkill.Builder()
                .id("search_cars")
                .name("Search Cars")
                .description("Searches for rental cars by pick-up location, pick-up date and time, drop-off location, and drop-off date and time.")
                .tags(List.of("cars", "car-rental", "car-search", "travel"))
                .examples(List.of(
                        "Find rental cars at DFW from 2026-12-20 10:00 to 2026-12-23 10:00",
                        "Search one-way car rentals picking up at SFO on 2026-12-15 at 09:00 and dropping off at LAX on 2026-12-18 at 17:00"))
                .inputModes(List.of("text"))
                .outputModes(List.of("text"))
                .build();

        return new AgentCard.Builder()
                .name("Car Search Agent")
                .description("Finds rental car options using RapidAPI car search results, including vehicles, prices, and rental details.")
                .url(url)
                .version("0.0.1")
                .protocolVersion("0.3.0")
                .preferredTransport("JSONRPC")
                .capabilities(new AgentCapabilities.Builder()
                        .streaming(false)
                        .pushNotifications(false)
                        .stateTransitionHistory(false)
                        .build())
                .defaultInputModes(List.of("text"))
                .defaultOutputModes(List.of("application/json"))
                .skills(List.of(carSearchSkill))
                .build();
    }
}
