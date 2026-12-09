package com.example.demo.weather;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Convierte las excepciones del servicio del tiempo en respuestas JSON de error.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

	/**
	 * Responde 400 cuando el parámetro {@code city} no es válido.
	 *
	 * @param excepcion error de validación
	 * @return el cuerpo de error
	 */
	@ExceptionHandler(CiudadInvalidaException.class)
	@ResponseStatus(HttpStatus.BAD_REQUEST)
	public ErrorRespuesta ciudadInvalida(CiudadInvalidaException excepcion) {
		return new ErrorRespuesta(excepcion.getMessage());
	}

	/**
	 * Responde 404 cuando la ciudad no existe.
	 *
	 * @param excepcion error de ciudad no encontrada
	 * @return el cuerpo de error
	 */
	@ExceptionHandler(CiudadNoEncontradaException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public ErrorRespuesta ciudadNoEncontrada(CiudadNoEncontradaException excepcion) {
		return new ErrorRespuesta(excepcion.getMessage());
	}

	/**
	 * Responde 502 cuando Open-Meteo no está disponible.
	 *
	 * @param excepcion error al consultar Open-Meteo
	 * @return el cuerpo de error
	 */
	@ExceptionHandler(OpenMeteoNoDisponibleException.class)
	@ResponseStatus(HttpStatus.BAD_GATEWAY)
	public ErrorRespuesta openMeteoNoDisponible(OpenMeteoNoDisponibleException excepcion) {
		return new ErrorRespuesta(excepcion.getMessage());
	}

}
