package com.example.demo.weather;

import java.util.List;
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
	 * Devuelve el tiempo actual de varias ciudades.
	 *
	 * @param cities nombres de ciudades separados por {@code ;}
	 * @return un resultado por ciudad, en el orden solicitado
	 */
	@GetMapping("/weather/current/batch")
	public List<ResultadoTiempoActual> tiempoActualVarias(@RequestParam(required = false) String cities) {
		return servicio.tiempoActualVarias(cities);
	}

	/**
	 * Devuelve el pronóstico de los próximos 7 días de varias ciudades.
	 *
	 * @param cities nombres de ciudades separados por {@code ;}
	 * @return un resultado por ciudad, en el orden solicitado
	 */
	@GetMapping("/weather/week/batch")
	public List<ResultadoPronosticoSemanal> pronosticoSemanalVarias(@RequestParam(required = false) String cities) {
		return servicio.pronosticoSemanalVarias(cities);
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
