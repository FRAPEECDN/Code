package com.fp.demo_web_rest.exceptions;

public class ExternalPostNotFoundException extends RuntimeException {

	public ExternalPostNotFoundException(int id) {
		super("External post " + id + " was not found.");
	}
}
