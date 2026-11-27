package com.campania.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

@Configuration
public class PasswordRecoveryMailConfig {

	@Bean
	JavaMailSender javaMailSender(
			@Value("${mail.default.host:smtp.gmail.com}") String host,
			@Value("${mail.default.port:587}") int port,
			@Value("${mail.default.starttls:true}") boolean startTls,
			@Value("${MAIL_USERNAME:}") String username,
			@Value("${MAIL_PASSWORD:}") String password
	) {
		JavaMailSenderImpl sender = new JavaMailSenderImpl();
		sender.setHost(host);
		sender.setPort(port);
		sender.setDefaultEncoding("UTF-8");
		if (!username.isBlank() && !password.isBlank()) {
			sender.setUsername(username);
			sender.setPassword(password);
		}

		Properties properties = sender.getJavaMailProperties();
		properties.put("mail.smtp.auth", Boolean.toString(!username.isBlank() && !password.isBlank()));
		properties.put("mail.smtp.starttls.enable", Boolean.toString(startTls));
		properties.put("mail.smtp.starttls.required", Boolean.toString(startTls));
		properties.put("mail.smtp.connectiontimeout", "10000");
		properties.put("mail.smtp.timeout", "10000");
		properties.put("mail.smtp.writetimeout", "10000");
		return sender;
	}
}
