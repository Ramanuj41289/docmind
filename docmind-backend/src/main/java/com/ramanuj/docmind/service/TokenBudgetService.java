package com.ramanuj.docmind.service;

import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.Encoding;
import com.knuddels.jtokkit.api.EncodingRegistry;
import com.knuddels.jtokkit.api.EncodingType;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TokenBudgetService implements TokenBudgetManager {
	private final Encoding encoding;
    
	public TokenBudgetService() {
        EncodingRegistry registry = Encodings.newDefaultEncodingRegistry();
        this.encoding = registry.getEncoding(EncodingType.CL100K_BASE);
    }

    @Override
    public int countTokens(String text) {
        return text == null ? 0 : encoding.countTokens(text);
    }

    @Override
    public List<Document> fitWithinBudget(List<Document> docs, int maxContextTokens) {
        List<Document> selected = new ArrayList<>();
        int used = 0;
        for (Document doc : docs) {
            int tokens = countTokens(doc.getText());
            if (used + tokens > maxContextTokens) 
                break;
            selected.add(doc);
            used += tokens;
        }
        return selected;
    }
}