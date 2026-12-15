
package com.ramanuj.docmind.dto;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;
@Schema(description = "Standard API response wrapper containing operation status, message, response data and timestamp.")
public class ApiResponse<T> {

	@Schema(description = "Indicates whether the API operation completed successfully.", example = "true")
	private Boolean success;

	@Schema(description = "Human-readable response message.", example = "Request processed successfully")
	private String message;

	@Schema(description = "Response payload. Its schema is resolved from the endpoint's generic response type.")
	private T data;

	@Schema(description = "Date and time when the response was generated.", example = "2026-11-26T01:30:00")
	private Instant timestamp;


	public ApiResponse() {}

	public ApiResponse(Boolean success, String message, T data, Instant timestamp) {
		this.success = success;
		this.message = message;
		this.data = data;
		this.timestamp = timestamp;
	}

	public Boolean getSuccess() {
		return success;
	}

	public Boolean isSuccess() {
		return success;
	}

	public String getMessage() {
		return message;
	}

	public T getData() {
		return data;
	}

	public Instant getTimestamp() {
		return timestamp;
	}

	public void setSuccess(Boolean success) {
		this.success = success;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public void setData(T data) {
		this.data = data;
	}

	public void setTimestamp(Instant timestamp) {
		this.timestamp = timestamp;
	}

	public static <T> ApiResponseBuilder<T> builder() {
		return new ApiResponseBuilder<>();
	}

	public static class ApiResponseBuilder<T> {
		private Boolean success;
		private String message;
		private T data;
		private Instant timestamp;
		public ApiResponseBuilder<T> success(Boolean success) {
			this.success = success;
			return this;
		}
		public ApiResponseBuilder<T> message(String message) {
			this.message = message;
			return this;
		}
		public ApiResponseBuilder<T> data(T data) {
			this.data = data;
			return this;
		}
		public ApiResponseBuilder<T> timestamp(Instant timestamp) {
			this.timestamp = timestamp;
			return this;
		}
		public ApiResponse<T> build() {
			return new ApiResponse<>(this.success, this.message, this.data, this.timestamp);
		}
	}
}
