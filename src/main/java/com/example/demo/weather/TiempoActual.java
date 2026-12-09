package com.example.demo.weather;

/**
 * Respuesta de {@code GET /weather/current}.
 *
 * @param city nombre de la ciudad
 * @param country país de la ciudad
 * @param latitude latitud en grados
 * @param longitude longitud en grados
 * @param time hora local de la ciudad en formato ISO 8601
 * @param temperature temperatura en °C
 * @param apparentTemperature sensación térmica en °C
 * @param humidity humedad relativa en %
 * @param windSpeed velocidad del viento en km/h
 * @param precipitation precipitación en mm
 * @param weatherCode código WMO del tiempo
 * @param description descripción en español del código WMO
 */
public record TiempoActual(
		String city,
		String country,
		double latitude,
		double longitude,
		String time,
		double temperature,
		double apparentTemperature,
		int humidity,
		double windSpeed,
		double precipitation,
		int weatherCode,
		String description) {
}
