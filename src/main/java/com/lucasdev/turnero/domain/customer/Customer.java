package com.lucasdev.turnero.domain.customer;

import com.lucasdev.turnero.domain.comercio.Comercio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Cliente del comercio. La identidad es {@code UNIQUE (comercio_id, phone)}.
 *
 * <p>{@code email} es opcional en la base (los clientes viejos no lo tienen) y
 * solo se completa si estaba vacio: nunca se sobreescribe con el de otra persona.
 * Es la llave de "Ver mis turnos", por eso se guarda normalizado en minusculas.</p>
 */
@Entity
@Table(name = "customer")
@Getter
@Setter
@NoArgsConstructor
public class Customer {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String name;

	@Column(nullable = false)
	private String phone;

	@Column(length = 254)
	private String email;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "comercio_id", nullable = false)
	private Comercio comercio;
}
