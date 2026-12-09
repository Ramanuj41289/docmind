package com.ramanuj.docmind.service;

import java.util.List;

import org.springframework.stereotype.Component;

import com.ramanuj.docmind.dto.CitationDto;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Serializes and deserializes {@link CitationDto} lists to/from JSON.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CitationCodec {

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
}
