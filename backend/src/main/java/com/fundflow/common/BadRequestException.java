package com.fundflow.common;

/** The request itself makes no sense. Returned to the caller as HTTP 400. */
public class BadRequestException extends RuntimeException {

	public BadRequestException(String message) {
		super(message);
	}

}
