# Plan — SPEC 05: Pronóstico semanal de varias ciudades

Rama: `feature/batch-week-weather`. Spec: `spec.md` (mismo directorio).

## Decisiones de diseño

- **Reutilización, no duplicación.** La SPEC 04 dejó en `WeatherService` la validación de `cities` y la captura de errores por ciudad dentro de `tiempoActualVarias`. Antes de agregar la SPEC 05 se extrae a un método privado genérico que usan ambos casos de uso:
  ```java
  private <R> List<R> consultarVarias(String cities, Function<String, R> consulta, BiFunction<String, String, R> fallo)
  ```
  Valida `cities` (`validarCiudades`, ya existente), consulta cada ciudad en orden con `consulta` y, si lanza `CiudadNoEncontradaException` u `OpenMeteoNoDisponibleException`, devuelve `fallo(query, mensaje)`.
  - `tiempoActualVarias` → `consultarVarias(cities, q -> ResultadoTiempoActual.exito(q, tiempoActual(q)), ResultadoTiempoActual::fallo)`.
  - `pronosticoSemanalVarias` → igual con `ResultadoPronosticoSemanal` y `pronosticoSemanal(q)`.
- **Dos records de resultado separados.** El JSON difiere (`weather` en SPEC 04, `forecast` en SPEC 05), así que no se usa un record genérico. Nuevo: `ResultadoPronosticoSemanal(String query, PronosticoSemanal forecast, String error)` con `exito` y `fallo`, igual que `ResultadoTiempoActual`.
- **Sin cambios** en `OpenMeteoClient`, `ApiExceptionHandler`, `PronosticoSemanal`, `DiaPronostico` ni `CiudadInvalidaException`: los 400 de petición ya los maneja el handler existente.
- **Controlador.** Nuevo `GET /weather/week/batch` con `cities` como `@RequestParam(required = false)`. No choca con `/weather/week`: son rutas distintas.
- **Tests.** Nuevo `PronosticoSemanalVariasTest` (extiende `PruebaIntegracionOpenMeteo`). Los ayudantes que ya usa `TiempoActualVariasTest` y que también necesitará el nuevo (`simularCiudadNoEncontrada()` y `ciudades(int)`) suben a la clase base. El JSON de pronóstico de 7 días y su ayudante se copian a la clase nueva (cada clase de test ya tiene el suyo).
- Sin paralelismo ni validaciones defensivas adicionales (spec: fuera de alcance).

## Estado de partida (hechos verificados)

- La rama contiene el código de las SPEC 01-04 (merge de `feature/batch-current-weather` ya hecho, commit `26e8994`). `./mvnw test` → 45 tests en verde (4 + 5 + 13 + 10 + 13).
- `WeatherService` ya tiene `validarCiudades`, `consultarCiudad` (específico de tiempo actual), las constantes `SEPARADOR_CIUDADES` y `MAX_CIUDADES = 10`, y `pronosticoSemanal(String)`.
- `postman/` está sin seguimiento y no se incluye en ningún commit.
- Los criterios de la spec 05 son los mismos 14 de la SPEC 04 adaptados a `forecast`.

## Paso 0 — Preparación

- [x] Commit de la implementación de la SPEC 04 en `feature/batch-current-weather` y merge en `feature/batch-week-weather`.
- [x] Confirmar el estado de partida: `./mvnw test` verde con 45 tests.

**Criterio de éxito:** build verde en `feature/batch-week-weather` con el código de las SPEC 01 a 04.

## Paso 1 — Refactor de producción: `consultarVarias`

- [x] En `WeatherService`, extraer `consultarVarias(cities, consulta, fallo)` desde `tiempoActualVarias` y eliminar `consultarCiudad`.
- [x] `tiempoActualVarias` pasa a delegar en él, sin cambiar firma ni comportamiento.
- [x] Commit: `refactor: extrae consultarVarias en WeatherService`.

**Criterio de éxito:** `./mvnw test` sigue con los mismos 45 tests en verde sin modificar ningún test.

## Paso 2 — Refactor de tests: ayudantes compartidos

- [x] Mover `simularCiudadNoEncontrada()` y `ciudades(int)` de `TiempoActualVariasTest` a `PruebaIntegracionOpenMeteo` (`protected`, y `static` para `ciudades`).
- [x] No cambiar nombres ni comportamiento de los 13 tests de `TiempoActualVariasTest`.
- [x] Commit: `refactor(test): comparte los ayudantes de los tests batch`.

**Criterio de éxito:** `./mvnw test` verde con los mismos 45 tests.

## Paso 3 — Endpoint y validación de `cities` (criterios 10 y 11)

- [x] Crear `PronosticoSemanalVariasTest` con, en rojo:
  - [x] `deberiaResponder400SinCities` (criterio 10).
  - [x] `deberiaResponder400ConCitiesVaciaOSoloEspacios` (criterio 11).
- [x] Confirmar que fallan con 404 (la ruta no existe).
- [x] Crear `ResultadoPronosticoSemanal`, `WeatherService.pronosticoSemanalVarias` (delegando en `consultarVarias`) y `GET /weather/week/batch` en `WeatherController`, con JavaDoc.

**Criterio de éxito:** los 2 tests pasan de rojo (404) a verde (400 con `{"error": ...}`).

## Paso 4 — Camino feliz (criterios 1, 2, 3, 4, 5 y 9)

- [x] Agregar a `PronosticoSemanalVariasTest` (JSON de 7 días con valores conocidos):
  - [x] `deberiaDevolverUnResultadoPorCiudadEnElOrdenSolicitado` (criterios 1 y 2): 200, array de 2, `query`, `forecast.days` de 7 elementos y `error` ausente en cada uno.
  - [x] `deberiaDevolverUnSoloElementoConUnaCiudad` (criterio 5).
  - [x] `deberiaEnviarCiudadYPaisALaGeocodificacion` (criterio 3): `name=La Paz, Bolivia`.
  - [x] `deberiaRecortarLosEspaciosDeCadaCiudad` (criterio 4).
  - [x] `deberiaDevolverUnElementoPorCadaCiudadRepetida` (criterio 9).

**Criterio de éxito:** los tests pasan; si alguno nace en verde (por la lógica compartida), se demuestra su sensibilidad con una mutación temporal (p. ej. devolver la lista sin recortar o invertida), revertida con `git checkout` antes del commit.

## Paso 5 — Fallos parciales (criterios 6, 7 y 8)

- [x] Agregar:
  - [x] `deberiaMarcarConErrorSoloLaCiudadNoEncontrada` (criterio 6): 200, el elemento fallido tiene `error` y no `forecast`.
  - [x] `deberiaMarcarConErrorSoloLaCiudadCuyoPronosticoFalla` (criterio 7): pronóstico 500 en una ciudad.
  - [x] `deberiaResponder200ConTodosLosElementosConErrorSiNingunaCiudadExiste` (criterio 8).
- [x] Demostrar sensibilidad: quitar la captura en `consultarVarias` debe poner en rojo los tres (404 o 502 en lugar de 200); revertir.
- [x] Commit del conjunto de los pasos 3 a 5: `feat: GET /weather/week/batch devuelve el pronóstico semanal de varias ciudades`.

**Criterio de éxito:** los 3 tests pasan con el código real y fallan con la mutación; árbol limpio tras revertir.

## Paso 6 — Límites y elementos vacíos (criterios 12, 13 y 14)

La validación ya es compartida, por lo que estos tests no nacen en rojo.

- [x] Agregar:
  - [x] `deberiaResponder400SiAlgunElementoEstaVacio` (criterio 12): `Quito;;Lima`, `Quito;`, `;Quito`, `Quito; ;Lima`; sin llamadas a Open-Meteo.
  - [x] `deberiaResponder400ConMasDeDiezCiudades` (criterio 13): sin llamadas a Open-Meteo.
  - [x] `deberiaResponder200ConDiezCiudades` (criterio 14).
- [x] Demostrar sensibilidad: quitar la comprobación de elementos vacíos pone en rojo el criterio 12; cambiar `MAX_CIUDADES` a 11 pone en rojo el 13; cambiarlo a 9 pone en rojo el 14; revertir.
- [x] Commit: `test: cubre los límites y elementos vacíos de /weather/week/batch`.

**Criterio de éxito:** los 3 tests pasan y cada mutación los pone en rojo.

## Paso 7 — Verificación final

- [x] `./mvnw verify` verde, con Checkstyle sin violaciones.
- [x] Prueba manual contra la API real (única que usa la red), con la aplicación en el 8081 (el 8080 estaba ocupado por otra aplicación ajena al proyecto): `GET /weather/week/batch?cities=La Paz, Bolivia;Quito;zzzxqwv` devuelve 200 con tres elementos (dos con `forecast` de 7 días y el último con `error`); sin `cities` devuelve 400; con 11 ciudades devuelve 400.
- [x] Marcar `Status: Terminado` en `spec.md` y agregar «Feature 5» a la Fase 2 de `ROADMAP.md`.
- [x] Commit: `docs: marca como terminada la spec 05`.

**Criterio de éxito:** los tres resultados de la prueba manual coinciden y el build está verde.

## Matriz de criterios

| Criterio de la spec | Test (`PronosticoSemanalVariasTest`) | Paso |
|---|---|---|
| 1. Varias ciudades | `deberiaDevolverUnResultadoPorCiudadEnElOrdenSolicitado` | 4 |
| 2. Orden | `deberiaDevolverUnResultadoPorCiudadEnElOrdenSolicitado` | 4 |
| 3. Ciudad y país | `deberiaEnviarCiudadYPaisALaGeocodificacion` | 4 |
| 4. Recorte de espacios | `deberiaRecortarLosEspaciosDeCadaCiudad` | 4 |
| 5. Una sola ciudad | `deberiaDevolverUnSoloElementoConUnaCiudad` | 4 |
| 6. Ciudad no encontrada | `deberiaMarcarConErrorSoloLaCiudadNoEncontrada` | 5 |
| 7. Open-Meteo caído para una ciudad | `deberiaMarcarConErrorSoloLaCiudadCuyoPronosticoFalla` | 5 |
| 8. Todas fallan | `deberiaResponder200ConTodosLosElementosConErrorSiNingunaCiudadExiste` | 5 |
| 9. Duplicadas | `deberiaDevolverUnElementoPorCadaCiudadRepetida` | 4 |
| 10. Parámetro ausente | `deberiaResponder400SinCities` | 3 |
| 11. Parámetro en blanco | `deberiaResponder400ConCitiesVaciaOSoloEspacios` | 3 |
| 12. Elemento vacío | `deberiaResponder400SiAlgunElementoEstaVacio` | 6 |
| 13. Límite superado | `deberiaResponder400ConMasDeDiezCiudades` | 6 |
| 14. Límite exacto | `deberiaResponder200ConDiezCiudades` | 6 |

## Riesgos

- El refactor del paso 1 toca código ya terminado de la SPEC 04; se hace en un commit aparte y con los 45 tests como red de seguridad.
- `MockRestServiceServer` espera las peticiones en orden: las ciudades se consultan de forma secuencial y cada test simula sus llamadas en el mismo orden que `cities`.
- Los tests de 12 y 13 solo prueban que no hay llamadas porque el servidor simulado no tiene expectativas: cualquier llamada lanza `AssertionError`.
- Sin código defensivo si Open-Meteo devolviera un `daily` incompleto: la spec no lo contempla.
