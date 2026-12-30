package com.learning.carsearchagent.evaluation;

import com.learning.carsearchagent.domain.CarSearchRequest;
import com.learning.carsearchagent.domain.CarSearchResponse;
import com.learning.carsearchagent.services.CarSearchTools;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.EvaluationResponse;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.ollama.OllamaContainer;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Live LLM evaluation tests using Spring AI evaluators against a local Ollama model managed by Testcontainers.
 * Runs automatically when Docker is available (no OpenAI tokens consumed) and skips cleanly otherwise.
 */
@SpringBootTest(properties = {
        "app.security.oauth2.enabled=false",
        "spring.ai.model.chat=ollama",
        "spring.ai.ollama.chat.model=${OLLAMA_MODEL:llama3.2}",
        "spring.ai.ollama.chat.temperature=0.0",
        "spring.ai.ollama.init.pull-model-strategy=when_missing",
        "spring.ai.ollama.init.timeout=10m",
        "spring.ai.openai.api-key=test-key"
})
@Testcontainers(disabledWithoutDocker = true)
class CarSearchLlmEvaluatorTest {

    private static final String OLLAMA_IMAGE = System.getProperty("ollama.image", "ollama/ollama:0.6.2");
    private static final String USER_QUERY =
            "Find rental cars at DFW picking up 2026-12-20 at 10:00 and dropping off at DFW on 2026-12-23 at 10:00";

    @Container
    @ServiceConnection
    static final OllamaContainer OLLAMA = new OllamaContainer(OLLAMA_IMAGE);

    private static final CarSearchResponse FIXTURE_RESPONSE = new CarSearchResponse(
            true,
            "Success",
            new CarSearchResponse.Data(List.of(
                    new CarSearchResponse.Vehicle(
                            "Economy",
                            "Toyota Corolla or similar",
                            List.of("ECAR"),
                            new CarSearchResponse.Partner("Alamo", "AL"),
                            new CarSearchResponse.PickupLocation("DFW", "DFW Terminal", "Dallas"),
                            List.of(new CarSearchResponse.Rate("USD", 142.5, 47.5, true))),
                    new CarSearchResponse.Vehicle(
                            "Midsize SUV",
                            "Toyota RAV4 or similar",
                            List.of("IFAR"),
                            new CarSearchResponse.Partner("Hertz", "HZ"),
                            new CarSearchResponse.PickupLocation("DFW", "DFW Terminal", "Dallas"),
                            List.of(new CarSearchResponse.Rate("USD", 210.0, 70.0, false))))));

    private static final String CAR_SEARCH_CONTEXT_JSON =
            JsonMapper.builder().build().writeValueAsString(FIXTURE_RESPONSE);

    @MockitoBean
    private VectorStore vectorStore;

    @MockitoBean
    private CarSearchTools carSearchTools;

    @Autowired
    private ChatClient chatClient;

    @Autowired
    private ChatModel chatModel;

    @Test
    void carSearchResponseIsRelevantAndFactuallyGrounded() {
        when(carSearchTools.searchCars(any(CarSearchRequest.class))).thenReturn(FIXTURE_RESPONSE);

        String response = chatClient.prompt()
                .user(USER_QUERY)
                .call()
                .content();

        assertThat(response).isNotBlank();

        ArgumentCaptor<CarSearchRequest> requestCaptor = ArgumentCaptor.forClass(CarSearchRequest.class);
        verify(carSearchTools, atLeastOnce()).searchCars(requestCaptor.capture());
        CarSearchRequest toolRequest = requestCaptor.getValue();
        assertThat(toolRequest.pickUpLocation()).isEqualToIgnoringCase("DFW");
        assertThat(toolRequest.pickUpDate()).isEqualTo("2026-12-20");
        assertThat(toolRequest.dropOffDate()).isEqualTo("2026-12-23");

        EvaluationRequest evaluationRequest = new EvaluationRequest(
                USER_QUERY,
                List.of(
                        new Document("Search request: " + USER_QUERY),
                        new Document(CAR_SEARCH_CONTEXT_JSON)),
                response);

        RelevancyEvaluator relevancyEvaluator = new RelevancyEvaluator(ChatClient.builder(chatModel));
        EvaluationResponse relevancyResult = relevancyEvaluator.evaluate(evaluationRequest);
        assertThat(relevancyResult.isPass())
                .as("Expected LLM response to be relevant to query '%s', response was: %s", USER_QUERY, response)
                .isTrue();
        assertThat(relevancyResult.getScore()).isEqualTo(1.0f);

        FactCheckingEvaluator factCheckingEvaluator = FactCheckingEvaluator.builder(ChatClient.builder(chatModel)).build();
        EvaluationResponse factCheckResult = factCheckingEvaluator.evaluate(evaluationRequest);
        assertThat(factCheckResult.isPass())
                .as("Expected LLM response to be factually grounded in car search results, response was: %s", response)
                .isTrue();
    }

    @Test
    void relevancyEvaluatorRejectsOffTopicResponse() {
        RelevancyEvaluator relevancyEvaluator = new RelevancyEvaluator(ChatClient.builder(chatModel));

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(CAR_SEARCH_CONTEXT_JSON)),
                "The Great Barrier Reef is the world's largest coral reef system.");

        EvaluationResponse result = relevancyEvaluator.evaluate(request);

        assertThat(result.isPass()).isFalse();
        assertThat(result.getScore()).isEqualTo(0.0f);
    }

    @Test
    void factCheckingEvaluatorRejectsHallucinatedCarDetails() {
        FactCheckingEvaluator factCheckingEvaluator = FactCheckingEvaluator.builder(ChatClient.builder(chatModel)).build();

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(CAR_SEARCH_CONTEXT_JSON)),
                "Enterprise offers a Ferrari 488 convertible at DFW for $25 USD total with free cancellation.");

        EvaluationResponse result = factCheckingEvaluator.evaluate(request);

        assertThat(result.isPass()).isFalse();
    }
}
