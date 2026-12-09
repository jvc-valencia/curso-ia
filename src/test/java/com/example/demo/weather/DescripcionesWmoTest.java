package com.example.demo.weather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DescripcionesWmoTest {

	@Test
	void deberiaDescribirNieblaParaCodigo45() {
		assertEquals("Niebla", DescripcionesWmo.describir(45));
	}

	@Test
	void deberiaDevolverDesconocidoParaCodigoSinDescripcion() {
		assertEquals("Desconocido", DescripcionesWmo.describir(1234));
	}

	@ParameterizedTest
	@CsvSource({
			"0, Cielo despejado",
			"51, Llovizna ligera",
			"95, Tormenta eléctrica"
	})
	void deberiaDescribirCodigosConocidos(int codigo, String descripcion) {
		assertEquals(descripcion, DescripcionesWmo.describir(codigo));
	}

}
