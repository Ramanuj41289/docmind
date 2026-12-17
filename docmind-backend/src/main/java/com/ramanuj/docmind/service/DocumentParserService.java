package com.ramanuj.docmind.service;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ramanuj.docmind.exception.DocumentProcessingException;
@Service
public class DocumentParserService {

	private static final Logger logger = LoggerFactory.getLogger(DocumentParserService.class);

	private final List<DocumentFormatParser> formatParsers;

	public List<Document> parse(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new DocumentProcessingException("Uploaded file is empty");
		}

		String fileName = file.getOriginalFilename() == null ? "document" : file.getOriginalFilename();
		String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
		String lowerName = fileName.toLowerCase(Locale.ROOT);

		try {
			logger.info("Starting document parsing for fileName={}", fileName);
			Resource resource = new ByteArrayResource(file.getBytes()) {
				@Override
				public @Nullable String getFilename() {
					return fileName;
				}
			};

			DocumentFormatParser parser = formatParsers.stream()
					.filter(p -> p.supports(lowerName, contentType))
					.findFirst()
					.orElseThrow(() -> new DocumentProcessingException(
							"Unsupported file type. Supported formats: PDF, DOC, DOCX, TXT, MD and CSV"));

			List<Document> parsedDocuments = parser.parse(resource);
			logger.info("Document parsing completed for fileName={}, parsedDocuments={}", fileName,
					parsedDocuments.size());
			return parsedDocuments;
		} catch (DocumentProcessingException ex) {
			throw ex;
		} catch (IOException ex) {
			logger.error("Unable to read uploaded file: {}", fileName, ex);
			throw new DocumentProcessingException("Could not read uploaded file", ex);
		} catch (Exception ex) {
			logger.error("Document parsing failed for fileName={}", fileName, ex);
			throw new DocumentProcessingException("Could not parse uploaded file", ex);
		}
	}


	public DocumentParserService(List<DocumentFormatParser> formatParsers) {
		this.formatParsers = formatParsers;
	}
}
