package com.fundflow.common;

/** The request clashes with existing data. Returned to the caller as HTTP 409. */
public class ConflictException extends RuntimeException {

	public ConflictException(String message) {
		super(message);
	}

}
