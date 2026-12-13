package com.learning.carsearchagent.configs;

import com.learning.carsearchagent.services.CarSearchTools;
import com.learning.carsearchagent.tools.TimingToolCallback;
import io.a2a.server.agentexecution.AgentExecutor;
import org.springaicommunity.a2a.server.executor.DefaultAgentExecutor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientBuilderCustomizer;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;

@Configuration
public class AppConfig {

    @Bean
    public EmbeddingModel embeddingModelOpenAi(
            @Value("${spring.ai.openai.api-key:}") String apiKey,
            @Value("${spring.ai.openai.model-name:text-embedding-3-small}") String modelName) {
        return new OpenAiEmbeddingModel(
                OpenAiEmbeddingOptions.builder()
                        .apiKey(apiKey)
                        .model(modelName)
                        .build()
        );
    }

    @Bean
    public ChatClient chatClient(ChatClient.Builder chatClientBuilder) {
        return chatClientBuilder.build();
    }

    @Bean
    ChatClientBuilderCustomizer addSearchTools(CarSearchTools carSearchTools) {
        String systemPrompt = """
                The response should be in a meaningful format.
                """;
        ToolCallback[] timedToolCallbacks = Arrays.stream(ToolCallbacks.from(carSearchTools))
                .map(TimingToolCallback::new)
                .toArray(ToolCallback[]::new);
        return builder -> builder.defaultSystem(systemPrompt).defaultToolCallbacks(timedToolCallbacks);
    }

    @Bean
    public AgentExecutor agentExecutor(ChatClient chatClient) {
        return new DefaultAgentExecutor(chatClient, (chat, ctx) -> {
            String userMessage = DefaultAgentExecutor
                    .extractTextFromMessage(ctx.getMessage());
            return chat.prompt().user(userMessage).call().content();
        });
    }
}
