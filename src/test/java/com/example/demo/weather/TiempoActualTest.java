package com.example.demo.weather;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ResponseActions;

class TiempoActualTest extends PruebaIntegracionOpenMeteo {

	private static final String RESPUESTA_PRONOSTICO = """
			{"latitude":-16.55536,"longitude":-68.12201,"timezone":"America/La_Paz",
			"current_units":{"temperature_2m":"°C"},
			"current":{"time":"2026-12-09T00:30","interval":900,"temperature_2m":4.0,
			"apparent_temperature":1.7,"relative_humidity_2m":99,"wind_speed_10m":5.3,
			"precipitation":0.2,"weather_code":45}}
			""";

	@Test
	void deberiaDevolverElTiempoActualDeLaCiudad() throws Exception {
		simularGeocodificacion();
		simularPronostico();

		mockMvc.perform(get("/weather/current").param("city", "La Paz"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.city").value("La Paz"))
				.andExpect(jsonPath("$.country").value("Bolivia"))
				.andExpect(jsonPath("$.latitude").value(-16.5))
				.andExpect(jsonPath("$.longitude").value(-68.15))
				.andExpect(jsonPath("$.time").value("2026-12-09T00:30"))
				.andExpect(jsonPath("$.temperature").value(4.0))
				.andExpect(jsonPath("$.apparentTemperature").value(1.7))
				.andExpect(jsonPath("$.humidity").value(99))
				.andExpect(jsonPath("$.windSpeed").value(5.3))
				.andExpect(jsonPath("$.precipitation").value(0.2))
				.andExpect(jsonPath("$.weatherCode").value(45))
				.andExpect(jsonPath("$.description").value("Niebla"));
	}

	@Test
	void deberiaEnviarCiudadYPaisALaGeocodificacion() throws Exception {
		simularGeocodificacion().andExpect(parametro("name", "La Paz, Bolivia"));
		simularPronostico();

		mockMvc.perform(get("/weather/current").param("city", "La Paz, Bolivia"))
				.andExpect(status().isOk());
	}

	@Test
	void deberiaPedirUnResultadoEnEspanolALaGeocodificacion() throws Exception {
		simularGeocodificacion()
				.andExpect(parametro("count", "1"))
				.andExpect(parametro("language", "es"));
		simularPronostico();

		mockMvc.perform(get("/weather/current").param("city", "La Paz"))
				.andExpect(status().isOk());
	}

	@Test
	void deberiaConsultarElPronosticoConLasCoordenadasYVariables() throws Exception {
		simularGeocodificacion();
		simularPronostico()
				.andExpect(parametro("latitude", "-16.5"))
				.andExpect(parametro("longitude", "-68.15"))
				.andExpect(parametro("current",
						"temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,precipitation,weather_code"))
				.andExpect(parametro("timezone", "auto"));

		mockMvc.perform(get("/weather/current").param("city", "La Paz"))
				.andExpect(status().isOk());
	}

	@Test
	void deberiaResponder400SinCity() throws Exception {
		mockMvc.perform(get("/weather/current"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	@Test
	void deberiaResponder400ConCityVacia() throws Exception {
		mockMvc.perform(get("/weather/current").param("city", ""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	@Test
	void deberiaResponder400ConCitySoloEspacios() throws Exception {
		mockMvc.perform(get("/weather/current").param("city", "   "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	@Test
	void deberiaResponder404SiLaCiudadNoExiste() throws Exception {
		servidor.expect(requestTo(startsWith(URL_GEOCODIFICACION)))
				.andRespond(withSuccess("{\"generationtime_ms\":0.04}", MediaType.APPLICATION_JSON));

		mockMvc.perform(get("/weather/current").param("city", "zzzxqwv"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	@Test
	void deberiaResponder502SiLaGeocodificacionFalla() throws Exception {
		servidor.expect(requestTo(startsWith(URL_GEOCODIFICACION))).andRespond(withServerError());

		mockMvc.perform(get("/weather/current").param("city", "La Paz"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	@Test
	void deberiaResponder502SiElPronosticoFalla() throws Exception {
		simularGeocodificacion();
		servidor.expect(requestTo(startsWith(URL_PRONOSTICO))).andRespond(withServerError());

		mockMvc.perform(get("/weather/current").param("city", "La Paz"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	private ResponseActions simularPronostico() {
		var peticion = servidor.expect(requestTo(startsWith(URL_PRONOSTICO)));
		peticion.andExpect(method(HttpMethod.GET));
		peticion.andRespond(withSuccess(RESPUESTA_PRONOSTICO, MediaType.APPLICATION_JSON));
		return peticion;
	}

}
