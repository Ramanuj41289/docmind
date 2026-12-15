
package com.ramanuj.docmind.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(name = "SimilaritySearchResult", description = "Vector retrieval result containing matching citation chunks.")
public class SearchResultDto {

	@Schema(description = "Original retrieval query.", example = "What is the investment strategy?")
	private String query;

	@Schema(description = "Number of chunks returned by vector similarity search.", example = "5")
	private int totalMatches;

	@Schema(description = "Retrieved chunks, represented as citation objects with document and chunk metadata.")
	private List<CitationDto> matches;


	public SearchResultDto() {}

	public SearchResultDto(String query, int totalMatches, List<CitationDto> matches) {
		this.query = query;
		this.totalMatches = totalMatches;
		this.matches = matches;
	}

	public String getQuery() {
		return query;
	}

	public int getTotalMatches() {
		return totalMatches;
	}

	public List<CitationDto> getMatches() {
		return matches;
	}

	public void setQuery(String query) {
		this.query = query;
	}

	public void setTotalMatches(int totalMatches) {
		this.totalMatches = totalMatches;
	}

	public void setMatches(List<CitationDto> matches) {
		this.matches = matches;
	}

	public static SearchResultDtoBuilder builder() {
		return new SearchResultDtoBuilder();
	}

	public static class SearchResultDtoBuilder {
		private String query;
		private int totalMatches;
		private List<CitationDto> matches;
		public SearchResultDtoBuilder query(String query) {
			this.query = query;
			return this;
		}
		public SearchResultDtoBuilder totalMatches(int totalMatches) {
			this.totalMatches = totalMatches;
			return this;
		}
		public SearchResultDtoBuilder matches(List<CitationDto> matches) {
			this.matches = matches;
			return this;
		}
		public SearchResultDto build() {
			return new SearchResultDto(this.query, this.totalMatches, this.matches);
		}
	}
}
