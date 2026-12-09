package com.example.demo.weather;

/**
 * Resultado de una ciudad en {@code GET /weather/week/batch}: trae el pronóstico o un error, nunca ambos.
 *
 * @param query texto solicitado, recortado
 * @param forecast pronóstico semanal de la ciudad, o {@code null} si hubo error
 * @param error mensaje del error en español, o {@code null} si hubo éxito
 */
public record ResultadoPronosticoSemanal(String query, PronosticoSemanal forecast, String error) {

	/**
	 * Crea el resultado de una ciudad consultada con éxito.
	 *
	 * @param query texto solicitado, recortado
	 * @param forecast pronóstico semanal de la ciudad
	 * @return el resultado exitoso
	 */
	public static ResultadoPronosticoSemanal exito(String query, PronosticoSemanal forecast) {
		return new ResultadoPronosticoSemanal(query, forecast, null);
	}

	/**
	 * Crea el resultado de una ciudad que no pudo consultarse.
	 *
	 * @param query texto solicitado, recortado
	 * @param error mensaje del error en español
	 * @return el resultado fallido
	 */
	public static ResultadoPronosticoSemanal fallo(String query, String error) {
		return new ResultadoPronosticoSemanal(query, null, error);
	}

}
