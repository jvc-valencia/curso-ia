package com.example.demo.weather;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de consulta del tiempo.
 */
@RestController
public class WeatherController {

	private final WeatherService servicio;

	/**
	 * Crea el controlador.
	 *
	 * @param servicio servicio de consulta del tiempo
	 */
	public WeatherController(WeatherService servicio) {
		this.servicio = servicio;
	}

	/**
	 * Devuelve el tiempo actual de una ciudad.
	 *
	 * @param city nombre de la ciudad, opcionalmente seguido de {@code , País}
	 * @return el tiempo actual de la ciudad
	 */
	@GetMapping("/weather/current")
	public TiempoActual tiempoActual(@RequestParam(required = false) String city) {
		return servicio.tiempoActual(city);
	}

	/**
	 * Devuelve el pronóstico de los próximos 7 días de una ciudad.
	 *
	 * @param city nombre de la ciudad, opcionalmente seguido de {@code , País}
	 * @return el pronóstico semanal de la ciudad
	 */
	@GetMapping("/weather/week")
	public PronosticoSemanal pronosticoSemanal(@RequestParam(required = false) String city) {
		return servicio.pronosticoSemanal(city);
	}

}
