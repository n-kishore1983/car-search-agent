package com.learning.carsearchagent.tools;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TimingToolCallbackTest {

    private ToolCallback delegate;
    private TimingToolCallback timingToolCallback;

    @BeforeEach
    void setUp() {
        delegate = mock(ToolCallback.class);
        ToolDefinition toolDefinition = mock(ToolDefinition.class);
        when(toolDefinition.name()).thenReturn("search_cars");
        when(delegate.getToolDefinition()).thenReturn(toolDefinition);
        timingToolCallback = new TimingToolCallback(delegate);
    }

    @Test
    void delegatesToolDefinitionAndMetadata() {
        ToolMetadata metadata = mock(ToolMetadata.class);
        when(delegate.getToolMetadata()).thenReturn(metadata);

        assertThat(timingToolCallback.getToolDefinition().name()).isEqualTo("search_cars");
        assertThat(timingToolCallback.getToolMetadata()).isSameAs(metadata);
    }

    @Test
    void callReturnsDelegateResult() {
        when(delegate.call("{\"pickUpLocation\":\"DFW\"}")).thenReturn("result");

        assertThat(timingToolCallback.call("{\"pickUpLocation\":\"DFW\"}")).isEqualTo("result");
        verify(delegate).call("{\"pickUpLocation\":\"DFW\"}");
    }

    @Test
    void callWithToolContextReturnsDelegateResult() {
        ToolContext toolContext = mock(ToolContext.class);
        when(delegate.call("input", toolContext)).thenReturn("contextual-result");

        assertThat(timingToolCallback.call("input", toolContext)).isEqualTo("contextual-result");
        verify(delegate).call("input", toolContext);
    }

    @Test
    void callRethrowsDelegateException() {
        when(delegate.call("input")).thenThrow(new IllegalStateException("tool failed"));

        assertThatThrownBy(() -> timingToolCallback.call("input"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("tool failed");
    }

    @Test
    void callWithToolContextRethrowsDelegateException() {
        ToolContext toolContext = mock(ToolContext.class);
        when(delegate.call("input", toolContext)).thenThrow(new IllegalStateException("tool failed"));

        assertThatThrownBy(() -> timingToolCallback.call("input", toolContext))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("tool failed");
    }
}
