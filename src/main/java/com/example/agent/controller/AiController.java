package com.example.agent.controller;

import com.example.agent.agent.YuManus;
import com.example.agent.app.LoveApp;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/ai")
public class AiController {
    @Resource
    private LoveApp loveApp;

    @Resource
    private ToolCallback[] allTools;

    @Autowired
    @Qualifier("dashscopeChatModel")
    private ChatModel chatModel;

    /**
     * 同步调用 AI 恋爱大师应用
     *
     * @param message
     * @param chatId
     * @return
     */
    @GetMapping("/love-app/chat/sync")
    public String doChatWithLoveAppSync(String message, String chatId) {
        return loveApp.doChat(message, chatId);
    }

    /**
     * SSE 流式调用 AI 恋爱大师应用
     *
     * @param message
     * @param chatId
     * @return
     */
    @GetMapping(value = "/love-app/chat/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> doChatWithLoveAppSse(String message, String chatId) {
        return loveApp.doChatByStream(message, chatId);
    }

    /**
     * SSE 流式调用 AI 恋爱大师应用
     *
     * @param message
     * @param chatId
     * @return
     */
    @GetMapping("/love-app/chat/server-sent-event")
    public Flux<ServerSentEvent<String>> doChatWithLoveAppServerSentEvent(String message, String chatId) {
        return loveApp.doChatByStream(message, chatId)
            .map(chunk -> ServerSentEvent.<String>builder()
                .data(chunk)
                .build());
    }

    @GetMapping("/love-app/chat/sse_emitter")
    public SseEmitter doChatWithLoveAppSseEmitter(String message, String chatId) {
        SseEmitter emitter = new SseEmitter(180000L); // 3分钟超时
        loveApp.doChatByStream(chatId, message)
            .subscribe(chunk -> {
                try {
                    emitter.send(chunk);
                } catch (Exception e) {
                    emitter.completeWithError(e);
                }
            }, emitter::completeWithError, emitter::complete);
        return emitter;
    }

    @GetMapping("/love-app/chat/rag")
    public String doChatWithLoveAppRag(String message, String chatId) {
        return loveApp.doChatWithRag(message, chatId);
    }

    @GetMapping("/love-app/chat/mcp")
    public String doChatWithLoveAppMcp(String message, String chatId) {
        return loveApp.doChatWithMcp(message, chatId);
    }

    @GetMapping("/manus/chat-by-stream")
    public SseEmitter doChatWithManusStream(String message, String chatId) {
        YuManus yuManus = new YuManus(allTools, chatModel);
        return yuManus.runStream(message);
    }

    @GetMapping("/manus/chat")
    public String doChatWithManus(String message, String chatId) {
        YuManus yuManus = new YuManus(allTools, chatModel);
        return yuManus.run(message);
    }
}
