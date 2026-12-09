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

}
