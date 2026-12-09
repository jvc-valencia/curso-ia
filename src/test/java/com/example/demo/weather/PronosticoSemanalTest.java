package com.example.demo.weather;

import static org.hamcrest.Matchers.hasSize;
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

class PronosticoSemanalTest extends PruebaIntegracionOpenMeteo {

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
	void deberiaDevolverElPronosticoDeSieteDias() throws Exception {
		simularGeocodificacion();
		simularPronostico();

		mockMvc.perform(get("/weather/week").param("city", "La Paz"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.city").value("La Paz"))
				.andExpect(jsonPath("$.country").value("Bolivia"))
				.andExpect(jsonPath("$.latitude").value(-16.5))
				.andExpect(jsonPath("$.longitude").value(-68.15))
				.andExpect(jsonPath("$.days").value(hasSize(7)));
	}

	@Test
	void deberiaMapearLosCamposDeCadaDia() throws Exception {
		simularGeocodificacion();
		simularPronostico();

		mockMvc.perform(get("/weather/week").param("city", "La Paz"))
				.andExpect(jsonPath("$.days[0].date").value("2026-12-09"))
				.andExpect(jsonPath("$.days[0].temperatureMax").value(18.5))
				.andExpect(jsonPath("$.days[0].temperatureMin").value(3.6))
				.andExpect(jsonPath("$.days[0].precipitation").value(0.1))
				.andExpect(jsonPath("$.days[0].weatherCode").value(51))
				.andExpect(jsonPath("$.days[0].description").value("Llovizna ligera"))
				.andExpect(jsonPath("$.days[3].date").value("2026-12-12"))
				.andExpect(jsonPath("$.days[3].temperatureMax").value(20.3))
				.andExpect(jsonPath("$.days[3].temperatureMin").value(4.6))
				.andExpect(jsonPath("$.days[3].precipitation").value(4.5))
				.andExpect(jsonPath("$.days[3].weatherCode").value(3))
				.andExpect(jsonPath("$.days[6].date").value("2026-12-15"))
				.andExpect(jsonPath("$.days[6].temperatureMax").value(19.3))
				.andExpect(jsonPath("$.days[6].temperatureMin").value(4.8))
				.andExpect(jsonPath("$.days[6].precipitation").value(0.0))
				.andExpect(jsonPath("$.days[6].weatherCode").value(1234));
	}

	@Test
	void deberiaConservarElOrdenCronologico() throws Exception {
		simularGeocodificacion();
		simularPronostico();

		mockMvc.perform(get("/weather/week").param("city", "La Paz"))
				.andExpect(jsonPath("$.days[0].date").value("2026-12-09"))
				.andExpect(jsonPath("$.days[1].date").value("2026-12-10"))
				.andExpect(jsonPath("$.days[2].date").value("2026-12-11"))
				.andExpect(jsonPath("$.days[3].date").value("2026-12-12"))
				.andExpect(jsonPath("$.days[4].date").value("2026-12-13"))
				.andExpect(jsonPath("$.days[5].date").value("2026-12-14"))
				.andExpect(jsonPath("$.days[6].date").value("2026-12-15"));
	}

	@Test
	void deberiaDescribirEnEspanolElCodigoDelDia() throws Exception {
		simularGeocodificacion();
		simularPronostico();

		mockMvc.perform(get("/weather/week").param("city", "La Paz"))
				.andExpect(jsonPath("$.days[0].weatherCode").value(51))
				.andExpect(jsonPath("$.days[0].description").value("Llovizna ligera"));
	}

	@Test
	void deberiaDescribirComoDesconocidoUnCodigoSinDescripcion() throws Exception {
		simularGeocodificacion();
		simularPronostico();

		mockMvc.perform(get("/weather/week").param("city", "La Paz"))
				.andExpect(jsonPath("$.days[6].weatherCode").value(1234))
				.andExpect(jsonPath("$.days[6].description").value("Desconocido"));
	}

	@Test
	void deberiaEnviarCiudadYPaisALaGeocodificacion() throws Exception {
		simularGeocodificacion().andExpect(parametro("name", "La Paz, Bolivia"));
		simularPronostico();

		mockMvc.perform(get("/weather/week").param("city", "La Paz, Bolivia"))
				.andExpect(status().isOk());
	}

	@Test
	void deberiaConsultarElPronosticoConCoordenadasVariablesYDias() throws Exception {
		simularGeocodificacion();
		simularPronostico()
				.andExpect(parametro("latitude", "-16.5"))
				.andExpect(parametro("longitude", "-68.15"))
				.andExpect(parametro("daily", "weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum"))
				.andExpect(parametro("forecast_days", "7"))
				.andExpect(parametro("timezone", "auto"));

		mockMvc.perform(get("/weather/week").param("city", "La Paz"))
				.andExpect(status().isOk());
	}

	@Test
	void deberiaResponder400SinCity() throws Exception {
		mockMvc.perform(get("/weather/week"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	@Test
	void deberiaResponder400ConCityVacia() throws Exception {
		mockMvc.perform(get("/weather/week").param("city", ""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	@Test
	void deberiaResponder400ConCitySoloEspacios() throws Exception {
		mockMvc.perform(get("/weather/week").param("city", "   "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	@Test
	void deberiaResponder404SiLaCiudadNoExiste() throws Exception {
		servidor.expect(requestTo(startsWith(URL_GEOCODIFICACION)))
				.andRespond(withSuccess("{\"generationtime_ms\":0.04}", MediaType.APPLICATION_JSON));

		mockMvc.perform(get("/weather/week").param("city", "zzzxqwv"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	@Test
	void deberiaResponder502SiLaGeocodificacionFalla() throws Exception {
		servidor.expect(requestTo(startsWith(URL_GEOCODIFICACION))).andRespond(withServerError());

		mockMvc.perform(get("/weather/week").param("city", "La Paz"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.error").isNotEmpty());
	}

	@Test
	void deberiaResponder502SiElPronosticoFalla() throws Exception {
		simularGeocodificacion();
		servidor.expect(requestTo(startsWith(URL_PRONOSTICO))).andRespond(withServerError());

		mockMvc.perform(get("/weather/week").param("city", "La Paz"))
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
