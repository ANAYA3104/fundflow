package com.fundflow.common;

/** The requested record does not exist. Returned to the caller as HTTP 404. */
public class NotFoundException extends RuntimeException {

	public NotFoundException(String message) {
		super(message);
	}

}
