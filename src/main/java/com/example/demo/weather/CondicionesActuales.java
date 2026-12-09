package com.example.demo.weather;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Condiciones actuales tal como las entrega el pronóstico de Open-Meteo.
 *
 * @param time hora local de la ciudad en formato ISO 8601
 * @param temperature temperatura en °C
 * @param apparentTemperature sensación térmica en °C
 * @param humidity humedad relativa en %
 * @param windSpeed velocidad del viento en km/h
 * @param precipitation precipitación en mm
 * @param weatherCode código WMO del tiempo
 */
public record CondicionesActuales(
		String time,
		@JsonProperty("temperature_2m") double temperature,
		@JsonProperty("apparent_temperature") double apparentTemperature,
		@JsonProperty("relative_humidity_2m") int humidity,
		@JsonProperty("wind_speed_10m") double windSpeed,
		double precipitation,
		@JsonProperty("weather_code") int weatherCode) {
}
