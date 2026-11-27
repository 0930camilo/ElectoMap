package com.campania.service.impl;

import com.campania.exception.PasswordRecoveryEmailException;
import com.campania.service.PasswordRecoveryEmailService;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PasswordRecoveryEmailServiceImpl implements PasswordRecoveryEmailService {

	private final JavaMailSender mailSender;

	@Value("${MAIL_FROM:${MAIL_USERNAME:no-reply@localhost}}")
	private String fromAddress;

	@Override
	public void sendRecoveryEmail(String email, String recoveryLink) {
		try {
			MimeMessageHelper message = new MimeMessageHelper(mailSender.createMimeMessage(), false, "UTF-8");
			message.setFrom(fromAddress);
			message.setTo(email);
			message.setSubject("Solicitud de recuperación de contraseña");
			String body = "Recibimos una solicitud de recuperación de contraseña. "
					+ "Si existe una cuenta asociada a este correo, siga las instrucciones incluidas en este mensaje.";
			if (recoveryLink != null) {
				body += "\n\nUse este enlace dentro de los próximos 20 minutos para cambiar su contraseña:\n"
						+ recoveryLink;
			}
			message.setText(body, false);
			mailSender.send(message.getMimeMessage());
		} catch (MailException | MessagingException exception) {
			throw new PasswordRecoveryEmailException(exception);
		}
	}
}
