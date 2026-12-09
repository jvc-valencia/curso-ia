package com.example.demo.weather;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Pronóstico diario tal como lo entrega Open-Meteo: un arreglo por variable, alineados por índice.
 *
 * @param time fechas locales de la ciudad en formato ISO 8601
 * @param weatherCode códigos WMO del tiempo
 * @param temperatureMax temperaturas máximas en °C
 * @param temperatureMin temperaturas mínimas en °C
 * @param precipitation precipitaciones totales en mm
 */
public record PronosticoDiario(
		List<String> time,
		@JsonProperty("weather_code") List<Integer> weatherCode,
		@JsonProperty("temperature_2m_max") List<Double> temperatureMax,
		@JsonProperty("temperature_2m_min") List<Double> temperatureMin,
		@JsonProperty("precipitation_sum") List<Double> precipitation) {
}
