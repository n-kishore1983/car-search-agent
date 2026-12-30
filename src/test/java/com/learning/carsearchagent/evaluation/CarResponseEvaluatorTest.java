package com.learning.carsearchagent.evaluation;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.evaluation.FactCheckingEvaluator;
import org.springframework.ai.chat.evaluation.RelevancyEvaluator;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.ai.evaluation.EvaluationResponse;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CarResponseEvaluatorTest {

    private static final String USER_QUERY =
            "Find rental cars at DFW picking up 2026-12-20 at 10:00 and dropping off at DFW on 2026-12-23 at 10:00";

    private static final String CAR_SEARCH_CONTEXT_JSON = """
            {
              "status": true,
              "message": "Success",
              "data": {
                "vehicles": [
                  {
                    "name": "Economy",
                    "example": "Toyota Corolla or similar",
                    "categoryCodes": ["ECAR"],
                    "partner": {"name": "Alamo", "code": "AL"},
                    "pickupLocation": {"airportCode": "DFW", "counterDisplayName": "DFW Terminal", "city": "Dallas"},
                    "rate": [{"currencyCode": "USD", "totalPrice": 142.5, "dailyPrice": 47.5, "isFreeCancellation": true}]
                  },
                  {
                    "name": "Midsize SUV",
                    "example": "Toyota RAV4 or similar",
                    "categoryCodes": ["IFAR"],
                    "partner": {"name": "Hertz", "code": "HZ"},
                    "pickupLocation": {"airportCode": "DFW", "counterDisplayName": "DFW Terminal", "city": "Dallas"},
                    "rate": [{"currencyCode": "USD", "totalPrice": 210.0, "dailyPrice": 70.0, "isFreeCancellation": false}]
                  }
                ]
              }
            }
            """;

    @Test
    void relevancyEvaluatorPassesForRelevantCarResponse() {
        ChatModel judgeModel = stubJudgeModel("YES");
        RelevancyEvaluator evaluator = new RelevancyEvaluator(ChatClient.builder(judgeModel));

        String llmResponse = """
                Here are rental car options at DFW from 2026-12-20 to 2026-12-23:
                1. Economy (Toyota Corolla or similar) via Alamo: $142.50 USD total ($47.50/day), free cancellation.
                2. Midsize SUV (Toyota RAV4 or similar) via Hertz: $210.00 USD total ($70.00/day).
                """;

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(CAR_SEARCH_CONTEXT_JSON)),
                llmResponse);

        EvaluationResponse result = evaluator.evaluate(request);

        assertThat(result.isPass()).isTrue();
        assertThat(result.getScore()).isEqualTo(1.0f);

        ArgumentCaptor<Prompt> promptCaptor = ArgumentCaptor.forClass(Prompt.class);
        verify(judgeModel).call(promptCaptor.capture());
        assertThat(promptCaptor.getValue().getContents())
                .contains(USER_QUERY)
                .contains("Toyota Corolla")
                .contains("Alamo");
    }

    @Test
    void relevancyEvaluatorFailsForIrrelevantResponse() {
        ChatModel judgeModel = stubJudgeModel("NO");
        RelevancyEvaluator evaluator = new RelevancyEvaluator(ChatClient.builder(judgeModel));

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(CAR_SEARCH_CONTEXT_JSON)),
                "Dallas is famous for barbecue and the Arts District.");

        EvaluationResponse result = evaluator.evaluate(request);

        assertThat(result.isPass()).isFalse();
        assertThat(result.getScore()).isEqualTo(0.0f);
    }

    @Test
    void relevancyEvaluatorSupportsCustomCarPromptTemplate() {
        ChatModel judgeModel = stubJudgeModel("YES");
        PromptTemplate customTemplate = new PromptTemplate("""
                Verify that the rental car search response answers the user query using only the provided vehicle data.
                Respond YES or NO.
                Query: {query}
                Response: {response}
                Context: {context}
                """);

        RelevancyEvaluator evaluator = RelevancyEvaluator.builder()
                .chatClientBuilder(ChatClient.builder(judgeModel))
                .promptTemplate(customTemplate)
                .build();

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(CAR_SEARCH_CONTEXT_JSON)),
                "Alamo offers an Economy Toyota Corolla at DFW for $142.50 total with free cancellation.");

        EvaluationResponse result = evaluator.evaluate(request);

        assertThat(result.isPass()).isTrue();
        assertThat(result.getScore()).isEqualTo(1.0f);

        ArgumentCaptor<Prompt> promptCaptor = ArgumentCaptor.forClass(Prompt.class);
        verify(judgeModel).call(promptCaptor.capture());
        assertThat(promptCaptor.getValue().getContents())
                .contains("Verify that the rental car search response answers the user query");
    }

    @Test
    void factCheckingEvaluatorPassesForGroundedCarClaims() {
        ChatModel judgeModel = stubJudgeModel("yes");
        FactCheckingEvaluator evaluator = FactCheckingEvaluator.builder(ChatClient.builder(judgeModel)).build();

        String groundedResponse = "Alamo offers an Economy car (Toyota Corolla or similar) at DFW "
                + "for $142.50 USD total ($47.50 daily) with free cancellation.";

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(CAR_SEARCH_CONTEXT_JSON)),
                groundedResponse);

        EvaluationResponse result = evaluator.evaluate(request);

        assertThat(result.isPass()).isTrue();

        ArgumentCaptor<Prompt> promptCaptor = ArgumentCaptor.forClass(Prompt.class);
        verify(judgeModel).call(promptCaptor.capture());
        assertThat(promptCaptor.getValue().getContents())
                .contains("Toyota Corolla")
                .contains("\"totalPrice\": 142.5");
    }

    @Test
    void factCheckingEvaluatorFailsForHallucinatedCarDetails() {
        ChatModel judgeModel = stubJudgeModel("no");
        FactCheckingEvaluator evaluator = FactCheckingEvaluator.builder(ChatClient.builder(judgeModel)).build();

        String hallucinatedResponse = "Enterprise offers a Ferrari 488 convertible at DFW for $25 total.";

        EvaluationRequest request = new EvaluationRequest(
                USER_QUERY,
                List.of(new Document(CAR_SEARCH_CONTEXT_JSON)),
                hallucinatedResponse);

        EvaluationResponse result = evaluator.evaluate(request);

        assertThat(result.isPass()).isFalse();
    }

    private static ChatModel stubJudgeModel(String verdict) {
        ChatModel chatModel = mock(ChatModel.class);
        when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(verdict)))));
        return chatModel;
    }
}
