package com.example.demo.weather;

import org.springframework.stereotype.Service;

/**
 * Casos de uso de consulta del tiempo de una ciudad.
 */
@Service
public class WeatherService {

	private final OpenMeteoClient cliente;

	/**
	 * Crea el servicio.
	 *
	 * @param cliente cliente de Open-Meteo
	 */
	public WeatherService(OpenMeteoClient cliente) {
		this.cliente = cliente;
	}

	/**
	 * Devuelve el tiempo actual de una ciudad.
	 *
	 * @param city nombre de la ciudad, opcionalmente seguido de {@code , País}
	 * @return el tiempo actual de la ciudad
	 * @throws CiudadInvalidaException si {@code city} es nulo, está vacío o solo tiene espacios
	 * @throws CiudadNoEncontradaException si la geocodificación no encuentra la ciudad
	 */
	public TiempoActual tiempoActual(String city) {
		var ciudad = resolverCiudad(city);
		var actual = cliente.obtenerCondicionesActuales(ciudad);
		return new TiempoActual(
				ciudad.name(),
				ciudad.country(),
				ciudad.latitude(),
				ciudad.longitude(),
				actual.time(),
				actual.temperature(),
				actual.apparentTemperature(),
				actual.humidity(),
				actual.windSpeed(),
				actual.precipitation(),
				actual.weatherCode(),
				DescripcionesWmo.describir(actual.weatherCode()));
	}

	private Ciudad resolverCiudad(String city) {
		var nombre = validar(city);
		return cliente.buscarCiudad(nombre).orElseThrow(() -> new CiudadNoEncontradaException(nombre));
	}

	private String validar(String city) {
		if (city == null || city.isBlank()) {
			throw new CiudadInvalidaException("El parámetro city es obligatorio");
		}
		return city.strip();
	}

}
