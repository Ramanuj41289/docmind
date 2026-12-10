package com.ramanuj.docmind.exception;

public class GuardrailViolationException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public GuardrailViolationException(String message) {
		super(message);
	}
}
