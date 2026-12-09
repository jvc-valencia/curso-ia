package com.example.demo.weather;

/**
 * Pronóstico de un día.
 *
 * @param date fecha local de la ciudad en formato ISO 8601
 * @param temperatureMax temperatura máxima en °C
 * @param temperatureMin temperatura mínima en °C
 * @param precipitation precipitación total en mm
 * @param weatherCode código WMO del tiempo
 * @param description descripción en español del código WMO
 */
public record DiaPronostico(
		String date,
		double temperatureMax,
		double temperatureMin,
		double precipitation,
		int weatherCode,
		String description) {
}
