package com.learning.carsearchagent.configs;

import io.a2a.spec.AgentCard;
import io.a2a.spec.AgentSkill;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AgentCardConfigTest {

    private final AgentCardConfig config = new AgentCardConfig();

    @Test
    void buildsUrlFromPortAndContextPathWhenNoUrlConfigured() {
        AgentCard card = config.agentCard(8085, "/car-search-agent/a2a/", "");

        assertThat(card.url()).isEqualTo("http://localhost:8085/car-search-agent/a2a/");
    }

    @Test
    void usesConfiguredUrlWhenPresent() {
        AgentCard card = config.agentCard(8085, "/car-search-agent/a2a/", "https://agents.example.com/cars/");

        assertThat(card.url()).isEqualTo("https://agents.example.com/cars/");
    }

    @Test
    void describesCarSearchSkill() {
        AgentCard card = config.agentCard(8080, "", "");

        assertThat(card.name()).isEqualTo("Car Search Agent");
        assertThat(card.version()).isEqualTo("0.0.1");
        assertThat(card.protocolVersion()).isEqualTo("0.3.0");
        assertThat(card.preferredTransport()).isEqualTo("JSONRPC");
        assertThat(card.capabilities().streaming()).isFalse();
        assertThat(card.capabilities().pushNotifications()).isFalse();
        assertThat(card.capabilities().stateTransitionHistory()).isFalse();
        assertThat(card.defaultInputModes()).containsExactly("text");
        assertThat(card.defaultOutputModes()).containsExactly("application/json");

        assertThat(card.skills()).hasSize(1);
        AgentSkill skill = card.skills().get(0);
        assertThat(skill.id()).isEqualTo("search_cars");
        assertThat(skill.name()).isEqualTo("Search Cars");
        assertThat(skill.tags()).containsExactly("cars", "car-rental", "car-search", "travel");
        assertThat(skill.examples()).hasSize(2);
    }
}
