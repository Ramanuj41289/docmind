package com.ramanuj.docmind.service;

import java.util.List;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.pdf.config.PdfDocumentReaderConfig;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

@Component
public class PdfDocumentFormatParser implements DocumentFormatParser {

	@Override
	public boolean supports(String lowerFilename, String contentType) {
		return lowerFilename.endsWith(".pdf") || "application/pdf".equals(contentType);
	}

	@Override
	public List<Document> parse(Resource resource) {
		PdfDocumentReaderConfig config = PdfDocumentReaderConfig.builder().withPageBottomMargin(0)
				.withPageTopMargin(0).build();
		return new PagePdfDocumentReader(resource, config).read();
	}
}
