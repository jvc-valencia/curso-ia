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
	 */
	public TiempoActual tiempoActual(String city) {
		var ciudad = cliente.buscarCiudad(city).orElseThrow();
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

}
