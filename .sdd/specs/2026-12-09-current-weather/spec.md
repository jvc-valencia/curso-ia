    # SPEC 02 — Tiempo actual de una ciudad

**Status:** Terminado

## Objetivo

Permitir consultar el estado actual del tiempo de una ciudad por su nombre. El servicio resuelve la ciudad a coordenadas con la API de geocodificación de Open-Meteo, consulta el tiempo actual en la API de pronóstico y devuelve un JSON simple en español. Es la Feature 2 del `ROADMAP.md`.

## Depende de

- SPEC 01 — Base Spring Boot del servicio del tiempo (`2026-12-08-spring-boot-dependencies`): aún no integrada en `main`; debe estarlo antes de implementar esta.

## Alcance

**Parte del alcance:**

- Endpoint `GET /weather/current?city=<city-name>`.
- El parámetro `city` acepta un nombre simple (`La Paz`) o `Ciudad, País` (`La Paz, Bolivia`); se envía tal cual al parámetro `name` de la geocodificación.
- Geocodificación: `open-meteo.geocoding-url` con `count=1` y `language=es`; se usa el primer resultado.
- Tiempo actual: `open-meteo.forecast-url` con las variables `temperature_2m`, `apparent_temperature`, `relative_humidity_2m`, `wind_speed_10m`, `precipitation` y `weather_code`, y `timezone=auto`.
- Unidades fijas (las predeterminadas de Open-Meteo): °C, %, km/h y mm.
- Traducción del código WMO `weather_code` a una descripción en español.
- Las llamadas a Open-Meteo se hacen con `RestClient`.

**Fuera del alcance (para futuras especificaciones):**

- Pronóstico semanal `/weather/week`.
- Consulta de varias ciudades.
- Elegir entre ciudades homónimas más allá de `Ciudad, País` (sin país se usa el primer resultado de Open-Meteo).
- Parámetros de unidades o de idioma.
- Caché, reintentos y límites de uso.
- Autenticación.

## Gestión de errores

Todos los errores devuelven un cuerpo JSON `{"error": "<mensaje en español>"}`.

| Situación | HTTP |
|---|---|
| `city` ausente, vacía o solo espacios | 400 |
| La geocodificación no devuelve resultados (200 sin campo `results`) | 404 |
| Open-Meteo no responde, agota el tiempo o devuelve un error (4xx/5xx) | 502 |

## Modelo de datos

Respuesta exitosa (HTTP 200), un `record` inmutable:

| Campo | Tipo | Origen | Ejemplo |
|---|---|---|---|
| `city` | string | geocodificación `name` | `La Paz` |
| `country` | string | geocodificación `country` | `Bolivia` |
| `latitude` | número | geocodificación | `-16.5` |
| `longitude` | número | geocodificación | `-68.15` |
| `time` | string | `current.time` (hora local de la ciudad, ISO 8601) | `2026-12-09T00:30` |
| `temperature` | número (°C) | `temperature_2m` | `4.0` |
| `apparentTemperature` | número (°C) | `apparent_temperature` | `1.7` |
| `humidity` | entero (%) | `relative_humidity_2m` | `99` |
| `windSpeed` | número (km/h) | `wind_speed_10m` | `5.3` |
| `precipitation` | número (mm) | `precipitation` | `0.0` |
| `weatherCode` | entero | `weather_code` | `45` |
| `description` | string | tabla WMO en español | `Niebla` |

Reglas:

- `city` se recorta (trim) antes de validarse.
- Un `weather_code` que no esté en la tabla WMO produce `description` = `Desconocido`.

## Criterios de aceptación

Las llamadas a Open-Meteo se simulan en los tests; ningún test usa la red.

1. **Tiempo actual.** Dado que la geocodificación devuelve La Paz (Bolivia) y el pronóstico devuelve datos actuales, cuando se solicita `GET /weather/current?city=La Paz`, entonces responde 200 con `city`, `country`, `latitude`, `longitude`, `time`, `temperature`, `apparentTemperature`, `humidity`, `windSpeed`, `precipitation`, `weatherCode` y `description` con los valores recibidos.
2. **Descripción en español.** Dado un `weather_code` 45, cuando se solicita el tiempo actual, entonces `description` es `Niebla`.
3. **Código desconocido.** Dado un `weather_code` que no está en la tabla WMO, cuando se solicita el tiempo actual, entonces `description` es `Desconocido`.
4. **Ciudad y país.** Dado `city=La Paz, Bolivia`, cuando se solicita el tiempo actual, entonces la geocodificación recibe `name=La Paz, Bolivia`.
5. **Parámetros de geocodificación.** Dada cualquier ciudad, cuando se consulta la geocodificación, entonces se envía con `count=1` y `language=es`.
6. **Parámetros del pronóstico.** Dado un resultado de geocodificación con latitud y longitud, cuando se consulta el pronóstico, entonces se envían esas coordenadas, las seis variables `current` indicadas y `timezone=auto`.
7. **Ciudad ausente.** Dada una petición sin `city`, cuando se solicita `/weather/current`, entonces responde 400 con `{"error": "..."}`.
8. **Ciudad en blanco.** Dado `city` vacío o solo con espacios, cuando se solicita `/weather/current`, entonces responde 400 con `{"error": "..."}`.
9. **Ciudad no encontrada.** Dada una geocodificación que responde 200 sin campo `results`, cuando se solicita el tiempo actual, entonces responde 404 con `{"error": "..."}` y no se consulta el pronóstico.
10. **Geocodificación caída.** Dada una geocodificación que responde 500, cuando se solicita el tiempo actual, entonces responde 502 con `{"error": "..."}`.
11. **Pronóstico caído.** Dado un pronóstico que responde 500 tras una geocodificación correcta, cuando se solicita el tiempo actual, entonces responde 502 con `{"error": "..."}`.
