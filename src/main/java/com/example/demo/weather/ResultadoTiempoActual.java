package com.example.demo.weather;

/**
 * Resultado de una ciudad en {@code GET /weather/current/batch}: trae el tiempo o un error, nunca ambos.
 *
 * @param query texto solicitado, recortado
 * @param weather tiempo actual de la ciudad, o {@code null} si hubo error
 * @param error mensaje del error en español, o {@code null} si hubo éxito
 */
public record ResultadoTiempoActual(String query, TiempoActual weather, String error) {

	/**
	 * Crea el resultado de una ciudad consultada con éxito.
	 *
	 * @param query texto solicitado, recortado
	 * @param weather tiempo actual de la ciudad
	 * @return el resultado exitoso
	 */
	public static ResultadoTiempoActual exito(String query, TiempoActual weather) {
		return new ResultadoTiempoActual(query, weather, null);
	}

	/**
	 * Crea el resultado de una ciudad que no pudo consultarse.
	 *
	 * @param query texto solicitado, recortado
	 * @param error mensaje del error en español
	 * @return el resultado fallido
	 */
	public static ResultadoTiempoActual fallo(String query, String error) {
		return new ResultadoTiempoActual(query, null, error);
	}

}
