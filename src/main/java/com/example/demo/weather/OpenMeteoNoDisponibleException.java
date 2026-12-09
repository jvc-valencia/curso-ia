package com.example.demo.weather;

/**
 * Se lanza cuando Open-Meteo no responde, agota el tiempo o devuelve un error.
 */
public class OpenMeteoNoDisponibleException extends RuntimeException {

	/**
	 * Crea la excepción conservando la causa técnica.
	 *
	 * @param causa error original del cliente HTTP
	 */
	public OpenMeteoNoDisponibleException(Throwable causa) {
		super("No se pudo consultar el servicio del tiempo", causa);
	}

}
