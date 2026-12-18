package com.campania.security;

public class InactiveAccountException extends RuntimeException {

	public InactiveAccountException(String message) {
		super(message);
	}
}
