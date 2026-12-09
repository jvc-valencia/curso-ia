package com.example.demo.weather;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;

/**
 * Casos de uso de consulta del tiempo de una ciudad.
 */
@Service
public class WeatherService {

	private static final String SEPARADOR_CIUDADES = ";";
	private static final int MAX_CIUDADES = 10;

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

	/**
	 * Devuelve el pronóstico de los próximos 7 días de una ciudad.
	 *
	 * @param city nombre de la ciudad, opcionalmente seguido de {@code , País}
	 * @return el pronóstico semanal de la ciudad
	 * @throws CiudadInvalidaException si {@code city} es nulo, está vacío o solo tiene espacios
	 * @throws CiudadNoEncontradaException si la geocodificación no encuentra la ciudad
	 */
	public PronosticoSemanal pronosticoSemanal(String city) {
		var ciudad = resolverCiudad(city);
		var diario = cliente.obtenerPronosticoDiario(ciudad);
		return new PronosticoSemanal(
				ciudad.name(),
				ciudad.country(),
				ciudad.latitude(),
				ciudad.longitude(),
				dias(diario));
	}

	/**
	 * Devuelve el tiempo actual de varias ciudades, en el orden solicitado.
	 *
	 * @param cities nombres de ciudades separados por {@code ;}
	 * @return un resultado por ciudad, con el tiempo o el error de esa ciudad
	 * @throws CiudadInvalidaException si {@code cities} es nulo, está en blanco, tiene algún elemento vacío
	 *         o supera las 10 ciudades
	 */
	public List<ResultadoTiempoActual> tiempoActualVarias(String cities) {
		return consultarVarias(cities,
				query -> ResultadoTiempoActual.exito(query, tiempoActual(query)),
				ResultadoTiempoActual::fallo);
	}

	/**
	 * Devuelve el pronóstico de los próximos 7 días de varias ciudades, en el orden solicitado.
	 *
	 * @param cities nombres de ciudades separados por {@code ;}
	 * @return un resultado por ciudad, con el pronóstico o el error de esa ciudad
	 * @throws CiudadInvalidaException si {@code cities} es nulo, está en blanco, tiene algún elemento vacío
	 *         o supera las 10 ciudades
	 */
	public List<ResultadoPronosticoSemanal> pronosticoSemanalVarias(String cities) {
		return consultarVarias(cities,
				query -> ResultadoPronosticoSemanal.exito(query, pronosticoSemanal(query)),
				ResultadoPronosticoSemanal::fallo);
	}

	private <R> List<R> consultarVarias(
			String cities, Function<String, R> consulta, BiFunction<String, String, R> fallo) {
		return validarCiudades(cities).stream()
				.map(query -> consultarCiudad(query, consulta, fallo))
				.toList();
	}

	private <R> R consultarCiudad(String query, Function<String, R> consulta, BiFunction<String, String, R> fallo) {
		try {
			return consulta.apply(query);
		} catch (CiudadNoEncontradaException | OpenMeteoNoDisponibleException e) {
			return fallo.apply(query, e.getMessage());
		}
	}

	private List<String> validarCiudades(String cities) {
		if (cities == null || cities.isBlank()) {
			throw new CiudadInvalidaException("El parámetro cities es obligatorio");
		}
		var ciudades = Arrays.stream(cities.split(SEPARADOR_CIUDADES, -1)).map(String::strip).toList();
		if (ciudades.stream().anyMatch(String::isEmpty)) {
			throw new CiudadInvalidaException("El parámetro cities no admite ciudades vacías");
		}
		if (ciudades.size() > MAX_CIUDADES) {
			throw new CiudadInvalidaException("El parámetro cities admite como máximo " + MAX_CIUDADES + " ciudades");
		}
		return ciudades;
	}

	private List<DiaPronostico> dias(PronosticoDiario diario) {
		return IntStream.range(0, diario.time().size())
				.mapToObj(i -> new DiaPronostico(
						diario.time().get(i),
						diario.temperatureMax().get(i),
						diario.temperatureMin().get(i),
						diario.precipitation().get(i),
						diario.weatherCode().get(i),
						DescripcionesWmo.describir(diario.weatherCode().get(i))))
				.toList();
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
