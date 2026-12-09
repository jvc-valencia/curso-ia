package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Punto de entrada del servicio web del tiempo.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class App {

	/**
	 * Arranca el servicio web.
	 *
	 * @param args argumentos de línea de comandos
	 */
	public static void main(String[] args) {
		SpringApplication.run(App.class, args);
	}

}
