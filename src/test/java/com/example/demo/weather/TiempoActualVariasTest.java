package com.example.demo.weather;

import static java.util.stream.Collectors.joining;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class TiempoActualVariasTest extends PruebaIntegracionOpenMeteo {

	private static final String RUTA = "/weather/current/batch";

	private static final String RESPUESTA_PRONOSTICO = """
			{"latitude":-16.55536,"longitude":-68.12201,"timezone":"America/La_Paz",
			"current":{"time":"2026-12-09T00:30","interval":900,"temperature_2m":4.0,
			"apparent_temperature":1.7,"relative_humidity_2m":99,"wind_speed_10m":5.3,
			"precipitation":0.2,"weather_code":45}}
			""";

	@Test
	void deberiaDevolverUnResultadoPorCiudadEnElOrdenSolicitado() throws Exception {
		simularCiudadCorrecta();
		simularCiudadCorrecta();

		mockMvc.perform(get(RUTA).param("cities", "La Paz;Quito"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].query").value("La Paz"))
				.andExpect(jsonPath("$[0].weather.city").value("La Paz"))
				.andExpect(jsonPath("$[0].weather.temperature").value(4.0))
				.andExpect(jsonPath("$[0].weather.description").value("Niebla"))
				.andExpect(jsonPath("$[0].error").doesNotExist())
				.andExpect(jsonPath("$[1].query").value("Quito"))
				.andExpect(jsonPath("$[1].weather").isNotEmpty())
				.andExpect(jsonPath("$[1].error").doesNotExist());
	}

	@Test
	void deberiaDevolverUnSoloElementoConUnaCiudad() throws Exception {
		simularCiudadCorrecta();

		mockMvc.perform(get(RUTA).param("cities", "La Paz"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].query").value("La Paz"));
	}

	@Test
	void deberiaEnviarCiudadYPaisALaGeocodificacion() throws Exception {
		simularGeocodificacion().andExpect(parametro("name", "La Paz, Bolivia"));
		simularPronosticoCorrecto();

		mockMvc.perform(get(RUTA).param("cities", "La Paz, Bolivia"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].query").value("La Paz, Bolivia"));
	}

	@Test
	void deberiaRecortarLosEspaciosDeCadaCiudad() throws Exception {
		simularCiudadCorrecta();
		simularCiudadCorrecta();

		mockMvc.perform(get(RUTA).param("cities", " La Paz ; Quito "))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].query").value("La Paz"))
				.andExpect(jsonPath("$[1].query").value("Quito"));
	}

	@Test
	void deberiaDevolverUnElementoPorCadaCiudadRepetida() throws Exception {
		simularCiudadCorrecta();
		simularCiudadCorrecta();

		mockMvc.perform(get(RUTA).param("cities", "Quito;Quito"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	void deberiaMarcarConErrorSoloLaCiudadNoEncontrada() throws Exception {
		simularCiudadNoEncontrada();
		simularCiudadCorrecta();

		mockMvc.perform(get(RUTA).param("cities", "zzzxqwv;La Paz"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].query").value("zzzxqwv"))
				.andExpect(jsonPath("$[0].weather").doesNotExist())
				.andExpect(jsonPath("$[0].error").isNotEmpty())
				.andExpect(jsonPath("$[1].weather").isNotEmpty())
				.andExpect(jsonPath("$[1].error").doesNotExist());
	}

	@Test
	void deberiaMarcarConErrorSoloLaCiudadCuyoPronosticoFalla() throws Exception {
		simularGeocodificacion();
		servidor.expect(requestTo(startsWith(URL_PRONOSTICO))).andRespond(withServerError());
		simularCiudadCorrecta();

		mockMvc.perform(get(RUTA).param("cities", "La Paz;Quito"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].weather").doesNotExist())
				.andExpect(jsonPath("$[0].error").isNotEmpty())
				.andExpect(jsonPath("$[1].weather").isNotEmpty())
				.andExpect(jsonPath("$[1].error").doesNotExist());
	}

	@Test
	void deberiaResponder200ConTodosLosElementosConErrorSiNingunaCiudadExiste() throws Exception {
		simularCiudadNoEncontrada();
		simularCiudadNoEncontrada();

		mockMvc.perform(get(RUTA).param("cities", "zzzxqwv;yyyxqwv"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].error").isNotEmpty())
				.andExpect(jsonPath("$[1].error").isNotEmpty());
	}

	@Test
	void deberiaResponder400SiAlgunElementoEstaVacio() throws Exception {
		for (var cities : new String[] {"Quito;;Lima", "Quito;", ";Quito", "Quito; ;Lima"}) {
			mockMvc.perform(get(RUTA).param("cities", cities))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.error").isNotEmpty());
		}
	}

	@Test
	void deberiaResponder400ConMasDeDiezCiudades() throws Exception {
		mockMvc.perform(get(RUTA).param("cities", ciudades(11)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	@Test
	void deberiaResponder200ConDiezCiudades() throws Exception {
		for (var i = 0; i < 10; i++) {
			simularCiudadCorrecta();
		}

		mockMvc.perform(get(RUTA).param("cities", ciudades(10)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(10));
	}

	@Test
	void deberiaResponder400SinCities() throws Exception {
		mockMvc.perform(get(RUTA))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	@Test
	void deberiaResponder400ConCitiesVaciaOSoloEspacios() throws Exception {
		mockMvc.perform(get(RUTA).param("cities", ""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").isNotEmpty());
		mockMvc.perform(get(RUTA).param("cities", "   "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	private static String ciudades(int cantidad) {
		return IntStream.rangeClosed(1, cantidad).mapToObj(i -> "Ciudad" + i).collect(joining(";"));
	}

	private void simularCiudadCorrecta() {
		simularGeocodificacion();
		simularPronosticoCorrecto();
	}

	private void simularCiudadNoEncontrada() {
		servidor.expect(requestTo(startsWith(URL_GEOCODIFICACION)))
				.andRespond(withSuccess("{\"generationtime_ms\":0.04}", MediaType.APPLICATION_JSON));
	}

	private void simularPronosticoCorrecto() {
		servidor.expect(requestTo(startsWith(URL_PRONOSTICO)))
				.andRespond(withSuccess(RESPUESTA_PRONOSTICO, MediaType.APPLICATION_JSON));
	}

}
