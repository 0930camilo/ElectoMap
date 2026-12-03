package com.campania.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "red_social_administrador", uniqueConstraints = {
		@UniqueConstraint(name = "uk_red_social_admin_nombre", columnNames = {"administrador_id", "nombre"})
})
public class RedSocialAdministrador extends AuditableEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "administrador_id", nullable = false)
	private Usuario administrador;

	@Column(name = "nombre", nullable = false, length = 100)
	private String nombre;

	@Column(name = "enlace", nullable = false, length = 500)
	private String enlace;

	@Column(name = "activa", nullable = false)
	private boolean activa = true;
}

