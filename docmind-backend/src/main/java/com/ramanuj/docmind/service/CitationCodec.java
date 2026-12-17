package com.ramanuj.docmind.service;

import java.util.List;

import org.springframework.stereotype.Component;

import com.ramanuj.docmind.dto.CitationDto;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Serializes and deserializes {@link CitationDto} lists to/from JSON.
 */
@Component
public class CitationCodec {

	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(CitationCodec.class);

	private final ObjectMapper objectMapper;

	public String serialize(List<CitationDto> citations) {
		if (citations == null || citations.isEmpty() || objectMapper == null) {
			return null;
		}
		try {
			return objectMapper.writeValueAsString(citations);
		} catch (Exception ex) {
			log.warn("Failed to serialize citations", ex);
			return null;
		}
	}

	public List<CitationDto> deserialize(String citationsJson) {
		if (citationsJson == null || citationsJson.isBlank() || objectMapper == null) {
			return List.of();
		}
		try {
			return objectMapper.readValue(citationsJson, new TypeReference<List<CitationDto>>() {
			});
		} catch (Exception ex) {
			log.warn("Failed to deserialize citations", ex);
			return List.of();
		}
	}


	public CitationCodec(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}
}
