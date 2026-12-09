package com.example.demo.weather;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * URLs base de las APIs de Open-Meteo.
 *
 * @param forecastUrl URL de la API de pronóstico
 * @param geocodingUrl URL de la API de geocodificación
 */
@ConfigurationProperties("open-meteo")
public record OpenMeteoProperties(String forecastUrl, String geocodingUrl) {
}
