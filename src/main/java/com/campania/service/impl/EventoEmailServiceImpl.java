package com.campania.service.impl;

import com.campania.entity.Evento;
import com.campania.entity.Lider;
import com.campania.entity.ConfiguracionCorreoAdministrador;
import com.campania.entity.FraseLider;
import com.campania.exception.BusinessRuleException;
import com.campania.exception.EventoEmailException;
import com.campania.repository.ConfiguracionCorreoAdministradorRepository;
import com.campania.repository.FraseLiderRepository;
import com.campania.repository.RedSocialAdministradorRepository;
import com.campania.service.EventoEmailService;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class EventoEmailServiceImpl implements EventoEmailService {

	private static final DateTimeFormatter FECHA_HORA =
			DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm");

	private final ConfiguracionCorreoAdministradorRepository configuracionRepository;
	private final FraseLiderRepository fraseLiderRepository;
	private final RedSocialAdministradorRepository redSocialRepository;

	@Override
	public void enviarInvitacion(Lider lider, Evento evento) {
		ConfiguracionCorreoAdministrador configuracion = configuracionRepository
				.findByAdministrador_Id(evento.getAdministrador().getId())
				.orElseThrow(() -> new BusinessRuleException(
						"Configura tu correo de origen antes de enviar invitaciones."));
		try {
			JavaMailSenderImpl mailSender = crearRemitente(configuracion);
			MimeMessageHelper message = new MimeMessageHelper(mailSender.createMimeMessage(), false, "UTF-8");
			message.setFrom(evento.getAdministrador().getEmail());
			message.setTo(lider.getEmail());
			message.setSubject("Invitación: " + evento.getTitulo());
			message.setText(construirMensaje(lider, evento), false);
			mailSender.send(message.getMimeMessage());
		} catch (MessagingException | MailException exception) {
			throw new EventoEmailException(exception);
		}
	}

	private JavaMailSenderImpl crearRemitente(ConfiguracionCorreoAdministrador configuracion) {
		JavaMailSenderImpl sender = new JavaMailSenderImpl();
		sender.setHost(configuracion.getSmtpHost());
		sender.setPort(configuracion.getSmtpPuerto());
		sender.setUsername(configuracion.getSmtpUsuario());
		sender.setPassword(configuracion.getClaveAplicacion());
		sender.setDefaultEncoding("UTF-8");

		Properties properties = sender.getJavaMailProperties();
		properties.put("mail.smtp.auth", "true");
		properties.put("mail.smtp.starttls.enable", Boolean.toString(configuracion.isStartTls()));
		properties.put("mail.smtp.starttls.required", Boolean.toString(configuracion.isStartTls()));
		properties.put("mail.smtp.ssl.enable", Boolean.toString(configuracion.isSsl()));
		properties.put("mail.smtp.connectiontimeout", "10000");
		properties.put("mail.smtp.timeout", "10000");
		properties.put("mail.smtp.writetimeout", "10000");
		return sender;
	}

	private String construirMensaje(Lider lider, Evento evento) {
		StringBuilder mensaje = new StringBuilder()
				.append("Hola ").append(lider.getNombres()).append(",\n\n")
				.append("Te invitamos al siguiente evento:\n\n")
				.append("Evento: ").append(evento.getTitulo()).append('\n')
				.append("Tipo: ").append(evento.getTipo()).append('\n')
				.append("Fecha y hora: ").append(evento.getFechaHora().format(FECHA_HORA)).append('\n')
				.append("Lugar: ").append(evento.getLugar()).append('\n');
		if (evento.getDescripcion() != null && !evento.getDescripcion().isBlank()) {
			mensaje.append("Descripción: ").append(evento.getDescripcion()).append('\n');
		}
		mensaje.append("\n\nAtt. ")
				.append(evento.getAdministrador().getNombres())
				.append(" ").append(evento.getAdministrador().getApellidos());
		FraseLider frase = evento.getFraseLider();
		if (frase != null) {
			mensaje.append("\n\n").append(frase.getTexto());
		} else {
			FraseLider fraseAlternativa = fraseLiderRepository
					.findFirstByAdministrador_IdAndPredeterminadaTrueAndActivaTrue(evento.getAdministrador().getId())
					.orElse(null);
			if (fraseAlternativa == null) {
				List<FraseLider> activas = fraseLiderRepository
						.findByAdministrador_IdAndActivaTrueOrderByIdAsc(evento.getAdministrador().getId());
				if (!activas.isEmpty()) {
					fraseAlternativa = activas.get(ThreadLocalRandom.current().nextInt(activas.size()));
				}
			}
			if (fraseAlternativa != null) {
				mensaje.append("\n\n").append(fraseAlternativa.getTexto());
			}
		}
		List<com.campania.entity.RedSocialAdministrador> redes = redSocialRepository
				.findAllByAdministrador_IdAndActivaTrueOrderByIdAsc(evento.getAdministrador().getId());
		if (!redes.isEmpty()) {
			mensaje.append("\n\nSíguenos:");
			for (com.campania.entity.RedSocialAdministrador red : redes) {
				mensaje.append("\n").append(red.getNombre()).append(": ").append(red.getEnlace());
			}
		}
		return mensaje.toString();
	}
}
