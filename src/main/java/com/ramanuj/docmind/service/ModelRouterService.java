package com.ramanuj.docmind.service;

import org.springframework.stereotype.Service;

@Service
public class ModelRouterService implements ModelRouter {

    @Override
    public String selectModelTier(String question, int retrievedChunkCount) {
        if (question != null && (question.length() > 200 || retrievedChunkCount >= 4 || question.toLowerCase()
        		.contains("compare") || question.toLowerCase().contains("analyze"))) 
        	// e.g., openai/gpt-oss-120b or gemini-3.5-flash-lite
        	return "reasoning";
     // e.g., openai/gpt-oss-20b or qwen2.5:3b
        return "fast"; 
    }
}