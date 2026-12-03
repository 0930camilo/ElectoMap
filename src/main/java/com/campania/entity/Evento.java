package com.campania.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "evento", indexes = {
		@Index(name = "idx_evento_administrador_fecha", columnList = "administrador_id, fecha_hora")
})
public class Evento extends AuditableEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "titulo", nullable = false, length = 150)
	private String titulo;

	@Column(name = "tipo", nullable = false, length = 50)
	private String tipo;

	@Column(name = "descripcion", length = 1000)
	private String descripcion;

	@Column(name = "fecha_hora", nullable = false)
	private LocalDateTime fechaHora;

	@Column(name = "lugar", nullable = false, length = 250)
	private String lugar;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "administrador_id", nullable = false)
	private Usuario administrador;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "frase_lider_id")
	private FraseLider fraseLider;
}
