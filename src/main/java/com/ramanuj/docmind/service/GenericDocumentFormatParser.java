package com.ramanuj.docmind.service;

import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

@Component
public class GenericDocumentFormatParser implements DocumentFormatParser {

	@Override
	public boolean supports(String lowerFilename, String contentType) {
		return lowerFilename.endsWith(".docx") || lowerFilename.endsWith(".doc") || lowerFilename.endsWith(".txt")
				|| lowerFilename.endsWith(".md") || lowerFilename.endsWith(".csv")
				|| contentType.startsWith("text/");
	}

	@Override
	public List<Document> parse(Resource resource) {
		return new TikaDocumentReader(resource).read();
	}
}
