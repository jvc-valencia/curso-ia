# Plan — SPEC 02: Tiempo actual de una ciudad

Rama: `feature/current-weather`. Spec: `spec.md` (mismo directorio).

## Decisiones de diseño

- **Ramas.** Esta rama se creó desde `sdd` y no tiene el código de la SPEC 01. Antes de implementar se hace merge de `feature/spring-boot-dependencies` en `feature/current-weather`; la historia de cada spec se conserva.
- **Tests.** Dos niveles, sin mocks de clases internas:
  - Test unitario de la tabla WMO (criterios 2 y 3).
  - Un test de integración `@SpringBootTest` + `@AutoConfigureMockMvc` + `@AutoConfigureMockRestServiceServer` que ejercita `GET /weather/current` de punta a punta contra un Open-Meteo simulado (criterios 1 y 4 a 11). Ningún test usa la red.
- **Paquete** `com.example.demo.weather`, con clases pequeñas de una sola responsabilidad:
  - `WeatherController`: expone `GET /weather/current`; `city` se declara como `@RequestParam(required = false)` para que la validación (ausente o en blanco) viva en un solo sitio.
  - `WeatherService`: valida y recorta `city`, resuelve la ciudad, obtiene el tiempo y arma la respuesta. La resolución de ciudad es un método propio para que la SPEC 03 la reutilice.
  - `OpenMeteoClient`: las dos llamadas HTTP con `RestClient` (construido desde el `RestClient.Builder` inyectado, para que el servidor simulado lo intercepte). Traduce cualquier fallo de red o respuesta 4xx/5xx a `OpenMeteoNoDisponibleException`.
  - `OpenMeteoProperties`: `record` con `@ConfigurationProperties("open-meteo")` y `forecastUrl` y `geocodingUrl`.
  - `DescripcionesWmo`: tabla código WMO → texto en español (los 28 códigos del documento de Open-Meteo) y `Desconocido` para el resto. Se reutilizará en la SPEC 03.
  - Registros: `Ciudad` (nombre, país, latitud, longitud) y `TiempoActual` (los 12 campos de la spec), más los registros privados que mapean el JSON de Open-Meteo (`snake_case`).
  - Excepciones: `CiudadInvalidaException` (400), `CiudadNoEncontradaException` (404) y `OpenMeteoNoDisponibleException` (502).
  - `ApiExceptionHandler` (`@RestControllerAdvice`): convierte las tres excepciones en `{"error": "<mensaje en español>"}` con su código HTTP.
- **Mensajes de error** (en español): `El parámetro city es obligatorio`, `No se encontró la ciudad: <city>`, `No se pudo consultar el servicio del tiempo`.
- **Timeouts.** Se configuran en `application.properties` conexión y lectura de 5 s con las propiedades de cliente HTTP de Spring Boot (`spring.http.clients.connect-timeout` y `spring.http.clients.read-timeout`, confirmadas en los metadatos de configuración de 4.2.0; si no aplican al `RestClient.Builder`, se usa un `RestClientCustomizer`). No hay test de timeout: la spec no lo pide; el criterio 10 y el 11 cubren el mapeo de errores a 502.
- Sin caché, sin reintentos ni abstracciones adicionales (interfaces para un único cliente, etc.).

## Estado de partida (hechos verificados)

- Con el merge de la SPEC 01 existen Spring Boot 4.2.0, `RestClient`, `application.properties` con las dos URLs de Open-Meteo y `AppTest` con 4 tests.
- Existen en 4.2.0 `AutoConfigureMockMvc`, `AutoConfigureMockRestServiceServer`, `RestClientTest` y `AutoConfigureTestRestTemplate`.
- Respuestas reales de Open-Meteo (verificadas el 2026-12-09):
  - Geocodificación con `name=La Paz, Bolivia&count=1&language=es` devuelve La Paz (Bolivia) primero; una ciudad inexistente devuelve 200 sin campo `results`.
  - El pronóstico con las variables `current` y `timezone=auto` devuelve `current` con `time`, `interval` y un valor por variable, y `current_units`.
- `ROADMAP.md` tiene dos entradas con la etiqueta "Feature 2"; esta spec corresponde a la primera (`/weather/current`).

## Paso 0 — Preparación

- [ ] Hacer merge de `feature/spring-boot-dependencies` en `feature/current-weather` (con commit de merge).
- [ ] Confirmar el estado de partida: `./mvnw verify` termina con éxito y pasan los 4 tests de `AppTest`.

**Criterio de éxito:** build verde en `feature/current-weather` con el código de la SPEC 01 presente.

## Paso 1 — Tabla WMO (criterios 2 y 3)

- [ ] Test (rojo) `DescripcionesWmoTest`: `deberiaDescribirNieblaParaCodigo45` y `deberiaDevolverDesconocidoParaCodigoSinDescripcion` (por ejemplo, 1234). Dos casos adicionales parametrizados con `0 → Cielo despejado` y `95 → Tormenta eléctrica` para comprobar los extremos de la tabla.
- [ ] Implementar `DescripcionesWmo` con los 28 códigos en español y JavaDoc.
- [ ] Commit: `test+feat: describe en español los códigos WMO`.

**Criterio de éxito:** el test falla antes (no compila) y pasa después; `./mvnw verify` verde.

## Paso 2 — Camino feliz (criterios 1, 4, 5 y 6)

- [ ] Crear `TiempoActualTest` (integración) con una ayuda para simular la geocodificación y el pronóstico (JSON de ejemplo en text blocks) y estos métodos en rojo:
  - [ ] `deberiaDevolverElTiempoActualDeLaCiudad` (criterio 1): los 12 campos con los valores simulados, incluida `description`.
  - [ ] `deberiaEnviarCiudadYPaisALaGeocodificacion` (criterio 4): `city=La Paz, Bolivia` llega como `name=La Paz, Bolivia`.
  - [ ] `deberiaPedirUnResultadoEnEspanolALaGeocodificacion` (criterio 5): `count=1` y `language=es`.
  - [ ] `deberiaConsultarElPronosticoConLasCoordenadasYVariables` (criterio 6): latitud, longitud, las seis variables `current` y `timezone=auto`.
- [ ] Implementar `OpenMeteoProperties`, `Ciudad`, `TiempoActual`, `OpenMeteoClient`, `WeatherService` y `WeatherController` (solo camino feliz) y registrar las propiedades de configuración.
- [ ] Verificar el mapeo `snake_case` del JSON de Open-Meteo con Jackson de Spring Boot 4 (paquete `tools.jackson`) y anotar en el commit cualquier ajuste necesario.
- [ ] Commit: `feat: GET /weather/current devuelve el tiempo actual de una ciudad`.

**Criterio de éxito:** los 4 tests fallan antes por la causa esperada (el endpoint no existe, 404) y pasan después; el servidor simulado confirma que se hicieron exactamente una llamada de geocodificación y una de pronóstico.

## Paso 3 — `city` inválida (criterios 7 y 8)

- [ ] Tests en rojo: `deberiaResponder400SinCity`, `deberiaResponder400ConCityVacia` y `deberiaResponder400ConCitySoloEspacios`; cada uno comprueba el estado 400 y que el cuerpo contiene `error` con texto, y que no se llamó a Open-Meteo.
- [ ] Implementar la validación en `WeatherService` (recorte con `strip()`), `CiudadInvalidaException` y `ApiExceptionHandler`.
- [ ] Commit: `feat: responde 400 cuando falta el parámetro city`.

**Criterio de éxito:** los tests fallan antes (responde 200 o 500) y pasan después.

## Paso 4 — Ciudad no encontrada (criterio 9)

- [ ] Test en rojo `deberiaResponder404SiLaCiudadNoExiste`: la geocodificación simulada responde 200 sin `results`; se espera 404 con `error` y que no se llama al pronóstico (el servidor simulado rechaza peticiones no esperadas).
- [ ] Implementar `CiudadNoEncontradaException` y su traducción en `ApiExceptionHandler`.
- [ ] Commit: `feat: responde 404 si la ciudad no existe`.

**Criterio de éxito:** el test falla antes y pasa después.

## Paso 5 — Open-Meteo no disponible (criterios 10 y 11) y timeouts

- [ ] Tests en rojo: `deberiaResponder502SiLaGeocodificacionFalla` (respuesta 500) y `deberiaResponder502SiElPronosticoFalla` (geocodificación correcta, pronóstico 500).
- [ ] Implementar `OpenMeteoNoDisponibleException` (cubre respuestas 4xx/5xx y errores de red) y su traducción 502 en `ApiExceptionHandler`.
- [ ] Agregar los timeouts de 5 s a `application.properties` y comprobar con los metadatos de configuración (o con un arranque de la aplicación) que las propiedades existen y se aplican.
- [ ] Commit: `feat: responde 502 si Open-Meteo falla y configura timeouts`.

**Criterio de éxito:** los tests fallan antes (responde 500) y pasan después; la aplicación arranca sin errores de propiedades desconocidas.

## Paso 6 — Verificación final

- [ ] `./mvnw verify` verde, con Checkstyle sin violaciones en el código de producción nuevo (JavaDoc vía el subagente `javadoc-writer` si falta).
- [ ] Prueba manual contra la API real (la única que usa la red): con la aplicación en el 8080, `GET /weather/current?city=La Paz, Bolivia` devuelve 200 con ciudad `La Paz` y país `Bolivia`; sin `city` devuelve 400; con `city=zzzxqwv` devuelve 404.
- [ ] Marcar `Status: Terminado` en `spec.md` y la primera "Feature 2" en `ROADMAP.md`.
- [ ] Commit: `docs: marca como terminada la spec 02`.

**Criterio de éxito:** los tres resultados de la prueba manual coinciden y el build está verde.

## Matriz de criterios

| Criterio de la spec | Test | Paso |
|---|---|---|
| 1. Tiempo actual | `TiempoActualTest.deberiaDevolverElTiempoActualDeLaCiudad` | 2 |
| 2. Descripción en español | `DescripcionesWmoTest.deberiaDescribirNieblaParaCodigo45` | 1 |
| 3. Código desconocido | `DescripcionesWmoTest.deberiaDevolverDesconocidoParaCodigoSinDescripcion` | 1 |
| 4. Ciudad y país | `TiempoActualTest.deberiaEnviarCiudadYPaisALaGeocodificacion` | 2 |
| 5. Parámetros de geocodificación | `TiempoActualTest.deberiaPedirUnResultadoEnEspanolALaGeocodificacion` | 2 |
| 6. Parámetros del pronóstico | `TiempoActualTest.deberiaConsultarElPronosticoConLasCoordenadasYVariables` | 2 |
| 7. Ciudad ausente | `TiempoActualTest.deberiaResponder400SinCity` | 3 |
| 8. Ciudad en blanco | `TiempoActualTest.deberiaResponder400ConCityVacia` y `...ConCitySoloEspacios` | 3 |
| 9. Ciudad no encontrada | `TiempoActualTest.deberiaResponder404SiLaCiudadNoExiste` | 4 |
| 10. Geocodificación caída | `TiempoActualTest.deberiaResponder502SiLaGeocodificacionFalla` | 5 |
| 11. Pronóstico caído | `TiempoActualTest.deberiaResponder502SiElPronosticoFalla` | 5 |

## Riesgos

- `MockRestServiceServer` solo intercepta clientes creados desde el `RestClient.Builder` inyectado; si el cliente se construye con `RestClient.create()` los tests irían a la red. El paso 2 lo evita construyendo desde el builder.
- Los códigos WMO de la tabla provienen de la documentación de Open-Meteo; el test de extremos (0 y 95) detecta errores de transcripción groseros, no cada texto.
- El criterio de la SPEC 03 usa la misma tabla (por ejemplo, 51 → `Llovizna ligera`): el texto del código 51 queda fijado aquí.
