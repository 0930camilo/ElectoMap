package com.campania.service;

public interface PasswordRecoveryEmailService {

	void sendRecoveryEmail(String email, String recoveryLink);
}
