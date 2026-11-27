package com.campania.service;

public interface PasswordRecoveryService {

	void requestRecovery(String email);

	void resetPassword(String token, String nuevaClave);
}
