# SPEC 03 — Pronóstico semanal de una ciudad

**Status:** Sin empezar

## Objetivo

Permitir consultar el pronóstico de los próximos 7 días de una ciudad por su nombre. Reutiliza la resolución de ciudad y el manejo de errores de la SPEC 02 y agrega la consulta del pronóstico diario a Open-Meteo. Es la segunda feature de la Fase 1 del `ROADMAP.md`.

## Depende de

- SPEC 01 — Base Spring Boot del servicio del tiempo (`2026-12-08-spring-boot-dependencies`).
- SPEC 02 — Tiempo actual de una ciudad (`2026-12-09-current-weather`). Ambas aún no están integradas en `main`; deben estarlo antes de implementar esta.

## Alcance

**Parte del alcance:**

- Endpoint `GET /weather/week?city=<city-name>`.
- Resolución de la ciudad, formatos de `city` aceptados (`Ciudad` o `Ciudad, País`), validación del parámetro y respuestas de error 400, 404 y 502 con cuerpo `{"error": "<mensaje en español>"}`: exactamente como en la SPEC 02.
- Pronóstico diario: `open-meteo.forecast-url` con las variables `daily` `weather_code`, `temperature_2m_max`, `temperature_2m_min` y `precipitation_sum`, `forecast_days=7` y `timezone=auto`.
- Unidades fijas (las predeterminadas de Open-Meteo): °C y mm.
- Descripción en español del código WMO, con la misma tabla y el mismo valor `Desconocido` de la SPEC 02.

**Fuera del alcance (para futuras especificaciones):**

- Número de días configurable.
- Probabilidad de precipitación, viento, humedad, amanecer y atardecer u otras variables diarias.
- Pronóstico por horas.
- Consulta de varias ciudades.
- Parámetros de unidades o de idioma.
- Caché, reintentos y límites de uso.

## Gestión de errores

Igual que en la SPEC 02; todos los errores devuelven `{"error": "<mensaje en español>"}`.

| Situación | HTTP |
|---|---|
| `city` ausente, vacía o solo espacios | 400 |
| La geocodificación no devuelve resultados | 404 |
| Open-Meteo no responde, agota el tiempo o devuelve un error (4xx/5xx) | 502 |

## Modelo de datos

Respuesta exitosa (HTTP 200), `records` inmutables:

Pronóstico semanal:

| Campo | Tipo | Origen | Ejemplo |
|---|---|---|---|
| `city` | string | geocodificación `name` | `La Paz` |
| `country` | string | geocodificación `country` | `Bolivia` |
| `latitude` | número | geocodificación | `-16.5` |
| `longitude` | número | geocodificación | `-68.15` |
| `days` | lista de 7 días | ver abajo | |

Día:

| Campo | Tipo | Origen | Ejemplo |
|---|---|---|---|
| `date` | string (fecha ISO, hora local de la ciudad) | `daily.time` | `2026-12-09` |
| `temperatureMax` | número (°C) | `temperature_2m_max` | `18.5` |
| `temperatureMin` | número (°C) | `temperature_2m_min` | `3.6` |
| `precipitation` | número (mm) | `precipitation_sum` | `0.1` |
| `weatherCode` | entero | `weather_code` | `51` |
| `description` | string | tabla WMO en español | `Llovizna ligera` |

Reglas:

- `days` conserva el orden cronológico de Open-Meteo: el primer día es hoy en la ciudad.
- `city` se recorta (trim) antes de validarse.
- Open-Meteo entrega `daily` como arreglos paralelos; el servicio los combina por índice en un día.

## Criterios de aceptación

Las llamadas a Open-Meteo se simulan en los tests; ningún test usa la red.

1. **Pronóstico semanal.** Dado que la geocodificación devuelve La Paz (Bolivia) y el pronóstico devuelve 7 días, cuando se solicita `GET /weather/week?city=La Paz`, entonces responde 200 con `city`, `country`, `latitude`, `longitude` y una lista `days` de 7 elementos.
2. **Campos de cada día.** Dado un pronóstico diario con valores conocidos, cuando se solicita el pronóstico semanal, entonces cada día tiene `date`, `temperatureMax`, `temperatureMin`, `precipitation`, `weatherCode` y `description` con los valores del mismo índice recibido.
3. **Orden.** Dado un pronóstico con fechas consecutivas, cuando se solicita el pronóstico semanal, entonces `days` está en el mismo orden que `daily.time`.
4. **Descripción en español.** Dado un `weather_code` 51, cuando se solicita el pronóstico semanal, entonces `description` es `Llovizna ligera`.
5. **Código desconocido.** Dado un `weather_code` que no está en la tabla WMO, cuando se solicita el pronóstico semanal, entonces `description` de ese día es `Desconocido`.
6. **Ciudad y país.** Dado `city=La Paz, Bolivia`, cuando se solicita el pronóstico semanal, entonces la geocodificación recibe `name=La Paz, Bolivia`.
7. **Parámetros del pronóstico.** Dado un resultado de geocodificación con latitud y longitud, cuando se consulta el pronóstico, entonces se envían esas coordenadas, las cuatro variables `daily` indicadas, `forecast_days=7` y `timezone=auto`.
8. **Ciudad ausente.** Dada una petición sin `city`, cuando se solicita `/weather/week`, entonces responde 400 con `{"error": "..."}`.
9. **Ciudad en blanco.** Dado `city` vacío o solo con espacios, cuando se solicita `/weather/week`, entonces responde 400 con `{"error": "..."}`.
10. **Ciudad no encontrada.** Dada una geocodificación que responde 200 sin campo `results`, cuando se solicita el pronóstico semanal, entonces responde 404 con `{"error": "..."}` y no se consulta el pronóstico.
11. **Geocodificación caída.** Dada una geocodificación que responde 500, cuando se solicita el pronóstico semanal, entonces responde 502 con `{"error": "..."}`.
12. **Pronóstico caído.** Dado un pronóstico que responde 500 tras una geocodificación correcta, cuando se solicita el pronóstico semanal, entonces responde 502 con `{"error": "..."}`.
