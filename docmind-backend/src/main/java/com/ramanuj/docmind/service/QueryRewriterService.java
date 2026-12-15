package com.ramanuj.docmind.service;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class QueryRewriterService implements QueryRewriter {

    private final ChatClient chatClient;

    @Override
    public String rewriteForRetrieval(String question, String recentSummary) {
        if (recentSummary == null || recentSummary.isBlank() || question.length() > 120) {
            return question;
        }
        String rewritten = chatClient.prompt()
                .system("""
                        Rewrite the user's follow-up question into a standalone search query
                        using the conversation summary for context.
                        Return ONLY the rewritten search query, nothing else.
                        """)
                .user("Summary:\n" + recentSummary + "\n\nFollow-up question: " + question)
                .call()
                .content();
        return (rewritten != null && !rewritten.isBlank()) ? rewritten.trim() : question;
    }


	public QueryRewriterService(ChatClient chatClient) {
		this.chatClient = chatClient;
	}
}