package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class AppTest {

	@Autowired
	private ApplicationContext contexto;

	@Autowired
	private RestTestClient cliente;

	@Autowired
	private RestClient.Builder restClientBuilder;

	@Autowired
	private Environment entorno;

	@Test
	void elContextoCarga() {
		assertNotNull(contexto);
	}

	@Test
	void rutaInexistenteResponde404() {
		cliente.get().uri("/ruta-inexistente")
				.exchange()
				.expectStatus().isNotFound();
	}

	@Test
	void restClientBuilderEstaDisponible() {
		assertNotNull(restClientBuilder);
	}

	@Test
	void urlsDeOpenMeteoEstanConfiguradas() {
		assertEquals("https://api.open-meteo.com/v1/forecast", entorno.getProperty("open-meteo.forecast-url"));
		assertEquals("https://geocoding-api.open-meteo.com/v1/search", entorno.getProperty("open-meteo.geocoding-url"));
	}

}
