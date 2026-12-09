package com.ramanuj.docmind.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

@Service
public class DocumentRerankerService implements DocumentReranker {

	// Fast zero-cost hybrid Reranker combining existing vector/RRF order with exact
	// query-term overlap before sending top-K chunks to the LLM.

	@Override
	public List<Document> rerank(String query, List<Document> candidates, int topK) {
		if (candidates == null || candidates.size() <= 1)
			return candidates == null ? List.of() : candidates;
		Set<String> queryTerms = tokenize(query);
		List<Map.Entry<Document, Double>> scored = new ArrayList<>();
		for (int i = 0; i < candidates.size(); i++) {
			Document doc = candidates.get(i);
			double rrfPrior = 1.0 / (i + 1);
			double lexicalOverlap = computeOverlap(queryTerms, doc.getText());
			double finalScore = 0.65 * rrfPrior + 0.35 * lexicalOverlap;
			scored.add(Map.entry(doc, finalScore));
		}
		return scored.stream().sorted(Map.Entry.<Document, Double>comparingByValue().reversed()).limit(topK)
				.map(e -> e.getKey()).toList();
	}

	private Set<String> tokenize(String text) {
		if (text == null)
			return Set.of();
		return new HashSet<>(Arrays.asList(text.toLowerCase().split("\\W+")));
	}

	private double computeOverlap(Set<String> queryTerms, String content) {
		if (queryTerms.isEmpty() || content == null || content.isBlank())
			return 0.0;
		Set<String> docTerms = tokenize(content);
		long matches = queryTerms.stream().filter(t -> t.length() > 2 && docTerms.contains(t)).count();
		return (double) matches / queryTerms.size();
	}
}