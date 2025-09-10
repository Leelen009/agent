package com.example.agent.agent;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Data
public abstract class BaseAgent {
    // 核心属性
    private String name;

    // 提示词
    private String systemPrompt;
    private String nextStepPrompt;

    // 代理状态
    private AgentState state = AgentState.IDLE;

    // 执行步骤控制
    private int currentStep = 0;
    private int maxSteps = 10;

    private ChatClient chatClient;

    private List<Message> messages = new ArrayList<>();

    public String run(String userPrompt) {
        // 1.基础校验
        if (this.state != AgentState.IDLE) {
            throw new RuntimeException("Cannot run agent from state " + this.state);
        }
        if (StringUtils.isBlank(userPrompt)) {
            throw new RuntimeException("Cannot run agent from empty user prompt");
        }

        // 2.执行，更改状态
        this.state = AgentState.RUNNING;

        messages.add(new UserMessage(userPrompt));

        List<String> results = new ArrayList<>();
        try {
            for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {
                this.currentStep = i + 1;
                log.info("Executing step {}/{}", this.currentStep, maxSteps);

                String stepResult = step();
                String result = "Step " + this.currentStep + ": " + stepResult;
                results.add(result);
            }

            // 检查是否超出步骤限制
            if (currentStep >= maxSteps) {
                this.state = AgentState.FINISHED;
                log.info("Terminated: Reached max steps (" + maxSteps + ")");
                results.add("Terminated: Reached max steps (" + maxSteps + ")");
            }
            return String.join("\n", results);
        } catch (Exception e) {
            this.state = AgentState.ERROR;
            log.error("Error executing agent", e);
            return "Error executing: " + e.getMessage();
        } finally {
            // 清理资源
            cleanup();
        }
    }

    public SseEmitter runStream(String userPrompt) {
        SseEmitter sseEmitter = new SseEmitter(300000L); // 5分钟超时
        CompletableFuture.runAsync(() -> {
            // 1.基础校验
            try {
                if (this.state != AgentState.IDLE) {
                    sseEmitter.send("Cannot run agent from state " + this.state);
                    sseEmitter.complete();
                    return;
                }
                if (StringUtils.isBlank(userPrompt)) {
                    sseEmitter.send("Cannot run agent from empty user prompt");
                    sseEmitter.complete();
                    return;
                }
            } catch (Exception ex) {
                sseEmitter.completeWithError(ex);
            }

            // 2.执行，更改状态
            this.state = AgentState.RUNNING;
            messages.add(new UserMessage(userPrompt));
            List<String> results = new ArrayList<>();
            try {
                for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {
                    this.currentStep = i + 1;
                    log.info("Executing step {}/{}", this.currentStep, maxSteps);

                    String stepResult = step();
                    String result = "Step " + this.currentStep + ": " + stepResult;
                    results.add(result);

                    sseEmitter.send(result);
                }

                // 检查是否超出步骤限制
                if (currentStep >= maxSteps) {
                    this.state = AgentState.FINISHED;
                    String result = "Terminated: Reached max steps (" + maxSteps + ")";
                    results.add(result);
                    sseEmitter.send(result);
                }

                // 正常完成
                sseEmitter.complete();
            } catch (Exception e) {
                this.state = AgentState.ERROR;
                log.error("Error executing agent", e);
                try {
                    sseEmitter.send("Error executing: " + e.getMessage());
                    sseEmitter.complete();
                } catch (IOException ex) {
                    sseEmitter.completeWithError(ex);
                }
            } finally {
                // 3.清理资源
                cleanup();
            }
        });

        sseEmitter.onTimeout(() -> {
            this.state = AgentState.ERROR;
            this.cleanup();
            log.warn("SSE connection timeout");
        });

        sseEmitter.onCompletion(() -> {
            if (this.state == AgentState.RUNNING) {
                this.state = AgentState.FINISHED;
            }
            this.cleanup();
            log.info("SSE connection completed");
        });
        return sseEmitter;
    }

    public abstract String step();

    protected void cleanup() {}
}
