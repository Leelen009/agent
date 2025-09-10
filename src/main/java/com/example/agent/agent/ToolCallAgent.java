package com.example.agent.agent;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.ToolCallback;

import java.util.List;
import java.util.stream.Collectors;

@EqualsAndHashCode(callSuper = true)
@Slf4j
@Data
public class ToolCallAgent extends ReActAgent {
    private final ToolCallback[] availableTools;

    // 保存工具调用信息的响应结果（要调用那些工具）
    private ChatResponse toolCallResponse;

    // 工具调用管理者
    private final ToolCallingManager toolCallingManager;

    // 禁用 Spring AI 内置的工具调用机制，自己维护选项和消息上下文
    private final ChatOptions chatOptions;

    public ToolCallAgent(ToolCallback[] availableTools) {
        super();
        this.availableTools = availableTools;
        this.toolCallingManager = ToolCallingManager.builder().build();

        // 禁用 Spring AI 内置的工具调用机制，自己维护选项和消息上下文
        this.chatOptions = DashScopeChatOptions.builder()
            .withInternalToolExecutionEnabled(false)
            .build();
    }

    @Override
    public boolean think() {
        // 1.校验提示词，拼接用户提示词
        if (StringUtils.isNotBlank(super.getNextStepPrompt())) {
            UserMessage userMessage = new UserMessage(super.getNextStepPrompt());
            super.getMessages().add(userMessage);
        }

        // 2.调用AI大模型，获取工具调用结果
        Prompt prompt = new Prompt(super.getMessages(), this.chatOptions);
        try {
            ChatResponse chatResponse = super.getChatClient()
                .prompt(prompt)
                .system(super.getSystemPrompt())
                .toolCallbacks(availableTools)
                .call()
                .chatResponse();

            // 记录响应，供 Act 使用
            this.toolCallResponse = chatResponse;

            // 3.解析工具调用结果，获取要调用的工具
            // 助手信息
            AssistantMessage assistantMessage = chatResponse.getResult().getOutput();

            // 获取要调用的工具列表
            List<AssistantMessage.ToolCall> toolCalls = assistantMessage.getToolCalls();

            // 输出提示信息
            String result = assistantMessage.getText();
            log.info(super.getName() + "的思考：" + result);
            log.info(super.getName() + "选择了 " + toolCalls.size() + " 个工具来使用");

            // 如果不需要调用工具，返回false
            if (toolCalls.isEmpty()) {
                // 只有不调用工具时，才需要手动记录助手信息
                super.getMessages().add(assistantMessage);
                return false;
            } else {
                String toolCallInfo = toolCalls.stream()
                    .map(toolCall -> String.format("工具名称：%s，参数：%s", toolCall.name(), toolCall.arguments()))
                    .collect(Collectors.joining("\n"));
                log.info(toolCallInfo);
                return true;
            }
        } catch (Exception e) {
            log.error(super.getName() + "的思考遇到了问题：" + e.getMessage());
            super.getMessages().add(new AssistantMessage("处理时遇到了错误：" + e.getMessage()));
            return false;
        }
    }

    @Override
    public String act() {
        if (!this.toolCallResponse.hasToolCalls()) {
//            super.setState(AgentState.FINISHED);
            return "No tool call found";
        }

        // 调用工具
        Prompt prompt = new Prompt(super.getMessages(), this.chatOptions);
        ToolExecutionResult toolExecutionResult = toolCallingManager.executeToolCalls(prompt, this.toolCallResponse);

        // 记录消息上下文，conversationHistory 已经包含了助手信息和工具调用返回的结果
        List<Message> messages = toolExecutionResult.conversationHistory();
        super.setMessages(messages);
        ToolResponseMessage toolResponseMessage = (ToolResponseMessage) messages.get(messages.size() - 1);

        // 判断是否调用了终止工具
        boolean terminateToolCalled = toolResponseMessage.getResponses().stream()
            .anyMatch(response -> response.name().equals("doTerminate"));
        if (terminateToolCalled) {
            // 任务结束，更改状态
            super.setState(AgentState.FINISHED);
        }
        String results = toolResponseMessage.getResponses().stream()
            .map(response -> "工具 " + response.name() + " 返回的结果：" + response.responseData())
            .collect(Collectors.joining("\n"));
        log.info(results);
        return results;
    }
}
