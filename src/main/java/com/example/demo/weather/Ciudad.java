package com.example.demo.weather;

/**
 * Ciudad resuelta por la geocodificación de Open-Meteo.
 *
 * @param name nombre de la ciudad
 * @param country país de la ciudad
 * @param latitude latitud en grados
 * @param longitude longitud en grados
 */
public record Ciudad(String name, String country, double latitude, double longitude) {
}
