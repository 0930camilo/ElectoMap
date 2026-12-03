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
@Table(name = "frase_lider", uniqueConstraints = { @UniqueConstraint(columnNames = { "texto", "administrador_id" }) })
public class FraseLider extends AuditableEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 300)
	private String texto;

	@Column(nullable = false)
	private boolean activa = true;

	@Column(nullable = false)
	private boolean predeterminada = false;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "administrador_id", nullable = false)
	private Usuario administrador;
}
