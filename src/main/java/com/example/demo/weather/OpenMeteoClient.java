package com.example.demo.weather;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Cliente HTTP de las APIs de geocodificación y pronóstico de Open-Meteo.
 */
@Component
public class OpenMeteoClient {

	private static final String VARIABLES_DIARIAS =
			"weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum";

	private static final String VARIABLES_ACTUALES =
			"temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,precipitation,weather_code";

	private final RestClient restClient;
	private final OpenMeteoProperties propiedades;

	/**
	 * Crea el cliente a partir del constructor de {@link RestClient} de Spring.
	 *
	 * @param restClientBuilder constructor de clientes HTTP configurado por Spring Boot
	 * @param propiedades URLs de Open-Meteo
	 */
	public OpenMeteoClient(RestClient.Builder restClientBuilder, OpenMeteoProperties propiedades) {
		this.restClient = restClientBuilder.build();
		this.propiedades = propiedades;
	}

	/**
	 * Busca la ciudad en la geocodificación y devuelve el primer resultado.
	 *
	 * @param nombre nombre de la ciudad, opcionalmente seguido de {@code , País}
	 * @return la ciudad encontrada, o vacío si la geocodificación no devuelve resultados
	 * @throws OpenMeteoNoDisponibleException si Open-Meteo falla o no responde
	 */
	public Optional<Ciudad> buscarCiudad(String nombre) {
		var respuesta = llamar(() -> restClient.get()
				.uri(propiedades.geocodingUrl() + "?name={name}&count=1&language=es", nombre)
				.retrieve()
				.body(RespuestaGeocodificacion.class));
		return respuesta.results().stream().findFirst();
	}

	/**
	 * Consulta las condiciones actuales en las coordenadas de la ciudad.
	 *
	 * @param ciudad ciudad ya resuelta
	 * @return las condiciones actuales
	 * @throws OpenMeteoNoDisponibleException si Open-Meteo falla o no responde
	 */
	public CondicionesActuales obtenerCondicionesActuales(Ciudad ciudad) {
		var respuesta = llamar(() -> restClient.get()
				.uri(propiedades.forecastUrl() + "?latitude={lat}&longitude={lon}&current={variables}&timezone=auto",
						ciudad.latitude(), ciudad.longitude(), VARIABLES_ACTUALES)
				.retrieve()
				.body(RespuestaPronostico.class));
		return respuesta.current();
	}

	/**
	 * Consulta el pronóstico de los próximos 7 días en las coordenadas de la ciudad.
	 *
	 * @param ciudad ciudad ya resuelta
	 * @return el pronóstico diario
	 * @throws OpenMeteoNoDisponibleException si Open-Meteo falla o no responde
	 */
	public PronosticoDiario obtenerPronosticoDiario(Ciudad ciudad) {
		var respuesta = llamar(() -> restClient.get()
				.uri(propiedades.forecastUrl()
						+ "?latitude={lat}&longitude={lon}&daily={variables}&forecast_days=7&timezone=auto",
						ciudad.latitude(), ciudad.longitude(), VARIABLES_DIARIAS)
				.retrieve()
				.body(RespuestaPronosticoDiario.class));
		return respuesta.daily();
	}

	private <T> T llamar(Supplier<T> llamada) {
		try {
			return llamada.get();
		} catch (RestClientException e) {
			throw new OpenMeteoNoDisponibleException(e);
		}
	}

	private record RespuestaGeocodificacion(List<Ciudad> results) {

		RespuestaGeocodificacion {
			results = results == null ? List.of() : results;
		}
	}

	private record RespuestaPronostico(CondicionesActuales current) {
	}

	private record RespuestaPronosticoDiario(PronosticoDiario daily) {
	}

}
