package com.example.demo.weather;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Cliente HTTP de las APIs de geocodificación y pronóstico de Open-Meteo.
 */
@Component
public class OpenMeteoClient {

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
	 */
	public Optional<Ciudad> buscarCiudad(String nombre) {
		var respuesta = restClient.get()
				.uri(propiedades.geocodingUrl() + "?name={name}&count=1&language=es", nombre)
				.retrieve()
				.body(RespuestaGeocodificacion.class);
		return respuesta.results().stream().findFirst();
	}

	/**
	 * Consulta las condiciones actuales en las coordenadas de la ciudad.
	 *
	 * @param ciudad ciudad ya resuelta
	 * @return las condiciones actuales
	 */
	public CondicionesActuales obtenerCondicionesActuales(Ciudad ciudad) {
		var respuesta = restClient.get()
				.uri(propiedades.forecastUrl() + "?latitude={lat}&longitude={lon}&current={variables}&timezone=auto",
						ciudad.latitude(), ciudad.longitude(), VARIABLES_ACTUALES)
				.retrieve()
				.body(RespuestaPronostico.class);
		return respuesta.current();
	}

	private record RespuestaGeocodificacion(List<Ciudad> results) {

		RespuestaGeocodificacion {
			results = results == null ? List.of() : results;
		}
	}

	private record RespuestaPronostico(CondicionesActuales current) {
	}

}
