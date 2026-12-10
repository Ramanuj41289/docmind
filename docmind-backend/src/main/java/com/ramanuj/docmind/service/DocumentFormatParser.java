package com.ramanuj.docmind.service;

import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.core.io.Resource;

/**
 * Strategy interface for parsing an uploaded document format into Spring AI {@link Document}s.
 */
public interface DocumentFormatParser {

	boolean supports(String lowerFilename, String contentType);

	List<Document> parse(Resource resource);
}
