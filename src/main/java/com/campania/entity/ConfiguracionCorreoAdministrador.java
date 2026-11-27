package com.campania.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "configuracion_correo_administrador",
		uniqueConstraints = @UniqueConstraint(
				name = "uk_configuracion_correo_administrador", columnNames = "administrador_id"))
public class ConfiguracionCorreoAdministrador extends AuditableEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "administrador_id", nullable = false, unique = true)
	private Usuario administrador;

	@Column(name = "correo_origen", nullable = false, length = 150)
	private String correoOrigen;

	@Column(name = "smtp_host", nullable = false, length = 255)
	private String smtpHost;

	@Column(name = "smtp_puerto", nullable = false)
	private int smtpPuerto;

	@Column(name = "smtp_usuario", nullable = false, length = 150)
	private String smtpUsuario;

	@Column(name = "clave_aplicacion", nullable = false, length = 500)
	private String claveAplicacion;

	@Column(name = "smtp_starttls", nullable = false)
	private boolean startTls;

	@Column(name = "smtp_ssl", nullable = false)
	private boolean ssl;
}
