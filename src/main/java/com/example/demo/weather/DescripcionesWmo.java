package com.example.demo.weather;

import java.util.Map;

/**
 * Traduce los códigos WMO de Open-Meteo a una descripción en español.
 */
public final class DescripcionesWmo {

	private static final String DESCONOCIDO = "Desconocido";

	private static final Map<Integer, String> DESCRIPCIONES = Map.ofEntries(
			Map.entry(0, "Cielo despejado"),
			Map.entry(1, "Mayormente despejado"),
			Map.entry(2, "Parcialmente nublado"),
			Map.entry(3, "Nublado"),
			Map.entry(45, "Niebla"),
			Map.entry(48, "Niebla con escarcha"),
			Map.entry(51, "Llovizna ligera"),
			Map.entry(53, "Llovizna moderada"),
			Map.entry(55, "Llovizna densa"),
			Map.entry(56, "Llovizna helada ligera"),
			Map.entry(57, "Llovizna helada densa"),
			Map.entry(61, "Lluvia ligera"),
			Map.entry(63, "Lluvia moderada"),
			Map.entry(65, "Lluvia intensa"),
			Map.entry(66, "Lluvia helada ligera"),
			Map.entry(67, "Lluvia helada intensa"),
			Map.entry(71, "Nevada ligera"),
			Map.entry(73, "Nevada moderada"),
			Map.entry(75, "Nevada intensa"),
			Map.entry(77, "Granos de nieve"),
			Map.entry(80, "Chubascos ligeros"),
			Map.entry(81, "Chubascos moderados"),
			Map.entry(82, "Chubascos violentos"),
			Map.entry(85, "Chubascos de nieve ligeros"),
			Map.entry(86, "Chubascos de nieve intensos"),
			Map.entry(95, "Tormenta eléctrica"),
			Map.entry(96, "Tormenta eléctrica con granizo ligero"),
			Map.entry(99, "Tormenta eléctrica con granizo intenso"));

	private DescripcionesWmo() {
	}

	/**
	 * Devuelve la descripción en español de un código WMO.
	 *
	 * @param codigo código WMO recibido de Open-Meteo
	 * @return la descripción del código, o {@code Desconocido} si no está en la tabla
	 */
	public static String describir(int codigo) {
		return DESCRIPCIONES.getOrDefault(codigo, DESCONOCIDO);
	}

}
