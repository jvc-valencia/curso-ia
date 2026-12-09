# Plan — SPEC 03: Pronóstico semanal de una ciudad

Rama: `feature/week-weather`. Spec: `spec.md` (mismo directorio).

## Decisiones de diseño

- **Ramas.** Esta rama se creó desde `sdd` y no tiene el código de las SPEC 01 y 02. Antes de implementar se hace merge de `feature/current-weather` (que ya contiene la SPEC 01) en `feature/week-weather`.
- **Reutilización, no abstracciones nuevas.** Se mantienen las clases de `com.example.demo.weather` y se extienden:
  - `WeatherService`: se extrae un método privado `resolverCiudad(city)` (validación, recorte y búsqueda, con sus excepciones 400 y 404) usado por `tiempoActual` y por el nuevo `pronosticoSemanal`.
  - `OpenMeteoClient`: nuevo método `obtenerPronosticoDiario(Ciudad)`; las llamadas pasan por el mismo `llamar(...)` que traduce los fallos a 502.
  - `WeatherController`: nuevo `GET /weather/week`, con `city` como `@RequestParam(required = false)` igual que `/weather/current`.
  - `ApiExceptionHandler`, `ErrorRespuesta`, `DescripcionesWmo`, `Ciudad` y los timeouts se reutilizan sin cambios.
- **Registros nuevos:**
  - `PronosticoDiario`: destino de la deserialización del bloque `daily` de Open-Meteo (arreglos paralelos `time`, `weather_code`, `temperature_2m_max`, `temperature_2m_min`, `precipitation_sum`).
  - `DiaPronostico` (`date`, `temperatureMax`, `temperatureMin`, `precipitation`, `weatherCode`, `description`).
  - `PronosticoSemanal` (`city`, `country`, `latitude`, `longitude`, `days`).
  - El servicio combina los arreglos paralelos por índice y expone `days` como lista inmutable.
- **Tests.** Se extrae una clase base de test, `PruebaIntegracionOpenMeteo`, con las anotaciones `@SpringBootTest`, `@AutoConfigureMockMvc` y `@AutoConfigureMockRestServiceServer`, el servidor simulado, la verificación posterior a cada test, las URLs, el JSON de geocodificación de La Paz y los ayudantes `simularGeocodificacion()` y `parametro(...)`. `TiempoActualTest` pasa a extenderla sin cambiar sus tests; el nuevo `PronosticoSemanalTest` también. El JSON del pronóstico diario y `simularPronostico()` quedan en `PronosticoSemanalTest`.
- Sin validaciones defensivas adicionales: se asume que Open-Meteo devuelve los arreglos `daily` con el mismo largo.

## Estado de partida (hechos verificados)

- Respuesta real del pronóstico diario (verificada el 2026-12-09) con `daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum&timezone=auto`: `daily_units` y `daily` con `time` (7 fechas `YYYY-MM-DD`) y un arreglo de 7 valores por variable (`precipitation_sum` llega como `0.10`, `4.50`, etc.). Sin `forecast_days`, Open-Meteo devuelve 7 días; la spec lo envía explícito.
- Con el merge existirán la tabla WMO (51 → `Llovizna ligera`, código no listado → `Desconocido`), los tres manejadores de error y los timeouts de 5 s.
- `ROADMAP.md` tiene dos entradas "Feature 2"; esta spec corresponde a la segunda (`/weather/week`).

## Paso 0 — Preparación

- [ ] Hacer merge de `feature/current-weather` en `feature/week-weather` (con commit de merge).
- [ ] Confirmar el estado de partida: `./mvnw verify` termina con éxito (19 tests).

**Criterio de éxito:** build verde en `feature/week-weather` con el código de las SPEC 01 y 02.

## Paso 1 — Refactor de tests: clase base

- [ ] Crear `src/test/java/com/example/demo/weather/PruebaIntegracionOpenMeteo.java` con lo descrito en «Tests».
- [ ] Hacer que `TiempoActualTest` la extienda, quitando de él lo que pasa a la base.
- [ ] No cambiar el comportamiento ni los nombres de los 10 tests existentes.
- [ ] Commit: `refactor(test): extrae base común de tests de integración de Open-Meteo`.

**Criterio de éxito:** `./mvnw verify` sigue en verde con los mismos 19 tests (refactor sin cambio de comportamiento).

## Paso 2 — Refactor de producción: `resolverCiudad`

- [ ] En `WeatherService`, extraer `resolverCiudad(String city)` (validar + `buscarCiudad` + `CiudadNoEncontradaException`) y usarlo desde `tiempoActual`.
- [ ] Commit: `refactor: extrae resolverCiudad en WeatherService`.

**Criterio de éxito:** `./mvnw verify` en verde; los tests 400/404 de la SPEC 02 siguen pasando sin modificarse.

## Paso 3 — Camino feliz (criterios 1 a 7)

- [ ] Crear `PronosticoSemanalTest` (extiende la base) con estos tests en rojo y un JSON de pronóstico de 7 días con valores conocidos:
  - [ ] `deberiaDevolverElPronosticoDeSieteDias` (criterio 1): 200, `city`, `country`, `latitude`, `longitude` y `days` con 7 elementos.
  - [ ] `deberiaMapearLosCamposDeCadaDia` (criterio 2): `date`, `temperatureMax`, `temperatureMin`, `precipitation`, `weatherCode` y `description` de al menos el primer y el último día con los valores del mismo índice.
  - [ ] `deberiaConservarElOrdenCronologico` (criterio 3): las fechas de `days` coinciden con las de `daily.time`, en orden.
  - [ ] `deberiaDescribirEnEspanolElCodigoDelDia` (criterio 4): código 51 → `Llovizna ligera`.
  - [ ] `deberiaDescribirComoDesconocidoUnCodigoSinDescripcion` (criterio 5): código fuera de la tabla → `Desconocido`.
  - [ ] `deberiaEnviarCiudadYPaisALaGeocodificacion` (criterio 6): `name=La Paz, Bolivia`.
  - [ ] `deberiaConsultarElPronosticoConCoordenadasVariablesYDias` (criterio 7): latitud, longitud, `daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum`, `forecast_days=7` y `timezone=auto`.
- [ ] Implementar `PronosticoDiario`, `DiaPronostico`, `PronosticoSemanal`, `OpenMeteoClient.obtenerPronosticoDiario`, `WeatherService.pronosticoSemanal` y `GET /weather/week` en `WeatherController`, con JavaDoc.
- [ ] Commit: `feat: GET /weather/week devuelve el pronóstico de 7 días de una ciudad`.

**Criterio de éxito:** los tests fallan antes por la causa esperada (la ruta `/weather/week` no existe y el servidor simulado no recibe las peticiones esperadas) y pasan después; `./mvnw verify` verde.

## Paso 4 — Errores en `/weather/week` (criterios 8 a 12)

La lógica de errores ya es compartida (paso 2 y `ApiExceptionHandler`), por lo que estos tests no nacen en rojo. Para demostrar que sí detectan fallos:

- [ ] Agregar a `PronosticoSemanalTest`:
  - [ ] `deberiaResponder400SinCity` (criterio 8).
  - [ ] `deberiaResponder400ConCityVacia` y `deberiaResponder400ConCitySoloEspacios` (criterio 9).
  - [ ] `deberiaResponder404SiLaCiudadNoExiste` (criterio 10): sin llamada al pronóstico.
  - [ ] `deberiaResponder502SiLaGeocodificacionFalla` (criterio 11).
  - [ ] `deberiaResponder502SiElPronosticoFalla` (criterio 12).
- [ ] Demostrar sensibilidad (mutaciones temporales, revertidas con `git checkout` antes del commit): quitar la validación de `resolverCiudad` debe poner en rojo los tests de 400; quitar la excepción de ciudad no encontrada debe poner en rojo el de 404; quitar la traducción en `OpenMeteoClient.llamar` debe poner en rojo los de 502.
- [ ] Commit: `test: cubre los errores 400, 404 y 502 de /weather/week`.

**Criterio de éxito:** los 6 tests pasan con el código real y cada grupo falla con su mutación correspondiente; el árbol de trabajo queda limpio tras revertir las mutaciones.

## Paso 5 — Verificación final

- [ ] `./mvnw verify` verde, con Checkstyle sin violaciones.
- [ ] Prueba manual contra la API real (la única que usa la red), con la aplicación en el 8080: `GET /weather/week?city=La Paz, Bolivia` devuelve 200 con 7 días y fechas consecutivas; sin `city` devuelve 400; con `city=zzzxqwv` devuelve 404.
- [ ] Marcar `Status: Terminado` en `spec.md` y la segunda "Feature 2" en `ROADMAP.md`.
- [ ] Commit: `docs: marca como terminada la spec 03`.

**Criterio de éxito:** los tres resultados de la prueba manual coinciden y el build está verde.

## Matriz de criterios

| Criterio de la spec | Test (`PronosticoSemanalTest`) | Paso |
|---|---|---|
| 1. Pronóstico semanal | `deberiaDevolverElPronosticoDeSieteDias` | 3 |
| 2. Campos de cada día | `deberiaMapearLosCamposDeCadaDia` | 3 |
| 3. Orden | `deberiaConservarElOrdenCronologico` | 3 |
| 4. Descripción en español | `deberiaDescribirEnEspanolElCodigoDelDia` | 3 |
| 5. Código desconocido | `deberiaDescribirComoDesconocidoUnCodigoSinDescripcion` | 3 |
| 6. Ciudad y país | `deberiaEnviarCiudadYPaisALaGeocodificacion` | 3 |
| 7. Parámetros del pronóstico | `deberiaConsultarElPronosticoConCoordenadasVariablesYDias` | 3 |
| 8. Ciudad ausente | `deberiaResponder400SinCity` | 4 |
| 9. Ciudad en blanco | `deberiaResponder400ConCityVacia` y `...ConCitySoloEspacios` | 4 |
| 10. Ciudad no encontrada | `deberiaResponder404SiLaCiudadNoExiste` | 4 |
| 11. Geocodificación caída | `deberiaResponder502SiLaGeocodificacionFalla` | 4 |
| 12. Pronóstico caído | `deberiaResponder502SiElPronosticoFalla` | 4 |

## Riesgos

- El refactor de tests (paso 1) toca `TiempoActualTest`; por eso se hace en un commit aparte, con los mismos 19 tests en verde antes y después.
- En el test de 404, una ruta inexistente también respondería 404: el servidor simulado exige que se llame a la geocodificación (`servidor.verify()`), lo que descarta el falso positivo.
- Si algún día Open-Meteo devuelve `null` en un valor diario, el servicio fallaría; la spec no lo contempla y no se agrega código defensivo.
