//package com.example.agent.rag;
//
//import org.springframework.ai.document.Document;
//import org.springframework.ai.embedding.EmbeddingModel;
//import org.springframework.ai.vectorstore.SimpleVectorStore;
//import org.springframework.ai.vectorstore.VectorStore;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import java.util.List;
//
///**
// * 恋爱大师向量数据库配置（初始化基于内存的向量数据库 Bean）
// */
//@Configuration
//public class LoveAppVectorStoreConfig {
//    @Autowired
//    private LoveAppDocumentLoader loveAppDocumentLoader;
//
//    @Autowired
//    private MyKeywordEnricher myKeywordEnricher;
//
//    @Bean
//    VectorStore loveAppVectorStore(EmbeddingModel dashscopeEmbeddingModel) {
//        SimpleVectorStore simpleVectorStore = SimpleVectorStore.builder(dashscopeEmbeddingModel).build();
//        List<Document> documents = loveAppDocumentLoader.loadMarkdowns();
//        List<Document> enrichedDocuments = myKeywordEnricher.enrichDocuments(documents);
//        simpleVectorStore.add(enrichedDocuments);
//        return simpleVectorStore;
//
//    }
//}
