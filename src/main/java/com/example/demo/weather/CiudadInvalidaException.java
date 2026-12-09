package com.example.demo.weather;

/**
 * Se lanza cuando el parámetro {@code city} falta, está vacío o solo tiene espacios.
 */
public class CiudadInvalidaException extends RuntimeException {

	/**
	 * Crea la excepción con el mensaje que verá el cliente.
	 *
	 * @param mensaje descripción del error en español
	 */
	public CiudadInvalidaException(String mensaje) {
		super(mensaje);
	}

}
