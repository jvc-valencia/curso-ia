package com.example.demo.weather;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.stream.Collectors.joining;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.AutoConfigureMockRestServiceServer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.RequestMatcher;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

/**
 * Base de los tests de integración de los endpoints del tiempo: Open-Meteo siempre se simula.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMockRestServiceServer
abstract class PruebaIntegracionOpenMeteo {

	protected static final String URL_GEOCODIFICACION = "https://geocoding-api.open-meteo.com/v1/search";
	protected static final String URL_PRONOSTICO = "https://api.open-meteo.com/v1/forecast";

	private static final String RESPUESTA_GEOCODIFICACION = """
			{"results":[{"id":3911925,"name":"La Paz","latitude":-16.5,"longitude":-68.15,
			"country_code":"BO","country":"Bolivia","timezone":"America/La_Paz"}]}
			""";

	@Autowired
	protected MockMvc mockMvc;

	@Autowired
	protected MockRestServiceServer servidor;

	@AfterEach
	void verificarPeticionesEsperadas() {
		servidor.verify();
	}

	// El matcher queryParam de Spring compara el valor sin decodificar; este lo decodifica.
	protected static RequestMatcher parametro(String nombre, String valorEsperado) {
		return peticion -> {
			var valores = UriComponentsBuilder.fromUri(peticion.getURI()).build().getQueryParams().get(nombre);
			assertEquals(List.of(valorEsperado), valores.stream().map(valor -> UriUtils.decode(valor, UTF_8)).toList());
		};
	}

	protected ResponseActions simularGeocodificacion() {
		var peticion = servidor.expect(requestTo(startsWith(URL_GEOCODIFICACION)));
		peticion.andExpect(method(HttpMethod.GET));
		peticion.andRespond(withSuccess(RESPUESTA_GEOCODIFICACION, MediaType.APPLICATION_JSON));
		return peticion;
	}

	protected void simularCiudadNoEncontrada() {
		servidor.expect(requestTo(startsWith(URL_GEOCODIFICACION)))
				.andRespond(withSuccess("{\"generationtime_ms\":0.04}", MediaType.APPLICATION_JSON));
	}

	protected static String ciudades(int cantidad) {
		return IntStream.rangeClosed(1, cantidad).mapToObj(i -> "Ciudad" + i).collect(joining(";"));
	}

}
