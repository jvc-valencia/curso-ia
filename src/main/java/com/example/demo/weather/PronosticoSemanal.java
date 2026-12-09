package com.example.demo.weather;

import java.util.List;

/**
 * Respuesta de {@code GET /weather/week}.
 *
 * @param city nombre de la ciudad
 * @param country país de la ciudad
 * @param latitude latitud en grados
 * @param longitude longitud en grados
 * @param days pronóstico de cada día, en orden cronológico
 */
public record PronosticoSemanal(
		String city,
		String country,
		double latitude,
		double longitude,
		List<DiaPronostico> days) {
}
