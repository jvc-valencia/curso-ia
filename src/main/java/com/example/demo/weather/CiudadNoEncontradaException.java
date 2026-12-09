package com.example.demo.weather;

/**
 * Se lanza cuando la geocodificación no encuentra la ciudad solicitada.
 */
public class CiudadNoEncontradaException extends RuntimeException {

	/**
	 * Crea la excepción para la ciudad indicada.
	 *
	 * @param ciudad nombre de la ciudad que no se encontró
	 */
	public CiudadNoEncontradaException(String ciudad) {
		super("No se encontró la ciudad: " + ciudad);
	}

}
