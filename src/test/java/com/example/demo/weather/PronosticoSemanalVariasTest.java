package com.example.demo.weather;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class PronosticoSemanalVariasTest extends PruebaIntegracionOpenMeteo {

	private static final String RUTA = "/weather/week/batch";

	private static final String RESPUESTA_PRONOSTICO = """
			{"latitude":-16.55536,"longitude":-68.12201,"timezone":"America/La_Paz",
			"daily_units":{"time":"iso8601","weather_code":"wmo code","temperature_2m_max":"°C",
			"temperature_2m_min":"°C","precipitation_sum":"mm"},
			"daily":{"time":["2026-12-09","2026-12-10","2026-12-11","2026-12-12","2026-12-13","2026-12-14","2026-12-15"],
			"weather_code":[51,45,0,3,61,80,1234],
			"temperature_2m_max":[18.5,19.9,20.3,20.3,18.1,17.5,19.3],
			"temperature_2m_min":[3.6,3.9,1.7,4.6,4.2,5.7,4.8],
			"precipitation_sum":[0.10,0.10,0.90,4.50,1.80,1.50,0.00]}}
			""";

	@Test
	void deberiaDevolverUnResultadoPorCiudadEnElOrdenSolicitado() throws Exception {
		simularCiudadCorrecta();
		simularCiudadCorrecta();

		mockMvc.perform(get(RUTA).param("cities", "La Paz;Quito"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].query").value("La Paz"))
				.andExpect(jsonPath("$[0].forecast.city").value("La Paz"))
				.andExpect(jsonPath("$[0].forecast.days").value(hasSize(7)))
				.andExpect(jsonPath("$[0].forecast.days[0].date").value("2026-12-09"))
				.andExpect(jsonPath("$[0].forecast.days[0].description").value("Llovizna ligera"))
				.andExpect(jsonPath("$[0].error").doesNotExist())
				.andExpect(jsonPath("$[1].query").value("Quito"))
				.andExpect(jsonPath("$[1].forecast.days").value(hasSize(7)))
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
				.andExpect(jsonPath("$[0].forecast").doesNotExist())
				.andExpect(jsonPath("$[0].error").isNotEmpty())
				.andExpect(jsonPath("$[1].forecast").isNotEmpty())
				.andExpect(jsonPath("$[1].error").doesNotExist());
	}

	@Test
	void deberiaMarcarConErrorSoloLaCiudadCuyoPronosticoFalla() throws Exception {
		simularGeocodificacion();
		servidor.expect(requestTo(startsWith(URL_PRONOSTICO))).andRespond(withServerError());
		simularCiudadCorrecta();

		mockMvc.perform(get(RUTA).param("cities", "La Paz;Quito"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].forecast").doesNotExist())
				.andExpect(jsonPath("$[0].error").isNotEmpty())
				.andExpect(jsonPath("$[1].forecast").isNotEmpty())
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

	private void simularCiudadCorrecta() {
		simularGeocodificacion();
		simularPronosticoCorrecto();
	}

	private void simularPronosticoCorrecto() {
		servidor.expect(requestTo(startsWith(URL_PRONOSTICO)))
				.andRespond(withSuccess(RESPUESTA_PRONOSTICO, MediaType.APPLICATION_JSON));
	}

}
