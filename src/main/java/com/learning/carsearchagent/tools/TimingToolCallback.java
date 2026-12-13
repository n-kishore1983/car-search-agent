package com.learning.carsearchagent.tools;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;

/**
 * ToolCallback decorator that logs the elapsed time of each tool invocation.
 */
public class TimingToolCallback implements ToolCallback {

    private static final Logger log = LoggerFactory.getLogger(TimingToolCallback.class);

    private final ToolCallback delegate;

    public TimingToolCallback(ToolCallback delegate) {
        this.delegate = delegate;
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return delegate.getToolDefinition();
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return delegate.getToolMetadata();
    }

    @Override
    public String call(String toolInput) {
        long startNanos = System.nanoTime();
        try {
            String result = delegate.call(toolInput);
            log.info("Tool '{}' completed in {} ms", toolName(), elapsedMs(startNanos));
            return result;
        } catch (RuntimeException e) {
            log.warn("Tool '{}' failed after {} ms", toolName(), elapsedMs(startNanos), e);
            throw e;
        }
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        long startNanos = System.nanoTime();
        try {
            String result = delegate.call(toolInput, toolContext);
            log.info("Tool '{}' completed in {} ms", toolName(), elapsedMs(startNanos));
            return result;
        } catch (RuntimeException e) {
            log.warn("Tool '{}' failed after {} ms", toolName(), elapsedMs(startNanos), e);
            throw e;
        }
    }

    private String toolName() {
        return delegate.getToolDefinition().name();
    }

    private static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
