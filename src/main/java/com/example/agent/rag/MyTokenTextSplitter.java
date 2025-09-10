package com.example.agent.rag;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 自定义基于 Token 的切词器
 */
@Component
public class MyTokenTextSplitter {
    public List<Document> splitDocuments(List<Document> documents) {
        TokenTextSplitter tokenTextSplitter = new TokenTextSplitter();
        return tokenTextSplitter.split(documents);
    }

    public List<Document> splitCustomized(List<Document> documents) {
        // 1.将每个文档内容分割成大约200个令牌的块
        // 2.相邻块之间有100个令牌的重叠，确保上下文连续性
        // 3.不会生成少于10个令牌的块（太短的块可能信息不足）
        // 4.不会生成超过5000个令牌的块（避免块过大）
        // 5.分割时会保留分隔符（如段落标记、标题等）
        TokenTextSplitter tokenTextSplitter = new TokenTextSplitter(200, 100, 10, 5000, true);
        return tokenTextSplitter.split(documents);
    }
}
