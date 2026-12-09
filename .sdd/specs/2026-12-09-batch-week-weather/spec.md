# SPEC 05 — Pronóstico semanal de varias ciudades

**Status:** Sin empezar

## Objetivo

Permitir consultar en una sola llamada el pronóstico de los próximos 7 días de varias ciudades. Reutiliza la lógica de `/weather/week` para cada ciudad y devuelve una lista con un resultado por ciudad, de modo que el fallo de una no impida obtener las demás. Es el segundo feature de la Fase 2 del `ROADMAP.md`.

## Depende de

- SPEC 03 — Pronóstico semanal de una ciudad (`2026-12-09-week-weather`): debe estar integrada en `main`.
- SPEC 04 — Tiempo actual de varias ciudades (`2026-12-09-batch-current-weather`): debe estar integrada en `main`; esta spec reutiliza sus reglas de validación de `cities`.

## Alcance

**Parte del alcance:**

- Endpoint `GET /weather/week/batch?cities=<ciudad1>;<ciudad2>;...`.
- El parámetro `cities` es una lista separada por punto y coma (`;`), porque la coma ya se usa en `Ciudad, País`. Cada elemento sigue las reglas de `city` de la SPEC 03 (nombre simple o `Ciudad, País`).
- Cada elemento se recorta (trim) y se consulta con la misma lógica de la SPEC 03 (geocodificación + pronóstico diario de 7 días).
- Máximo 10 ciudades por petición.
- Las ciudades se consultan de forma secuencial, y la respuesta conserva el orden de la petición.
- Fallos parciales: una ciudad que falla no hace fallar la petición; su elemento lleva el error.

**Fuera del alcance (para futuras especificaciones):**

- Número de días configurable.
- Comparación entre ciudades.
- Consultas en paralelo, caché, reintentos y límites de uso.
- Eliminar ciudades duplicadas: una ciudad repetida se consulta y se devuelve tantas veces como aparezca.
- Parámetros de unidades o de idioma.
- Autenticación.

## Gestión de errores

**Errores de la petición** (afectan a toda la llamada). Devuelven `{"error": "<mensaje en español>"}`:

| Situación | HTTP |
|---|---|
| `cities` ausente, vacía o solo espacios | 400 |
| Algún elemento vacío tras recortar (p. ej. `Quito;;Lima` o `Quito;`) | 400 |
| Más de 10 ciudades | 400 |

**Errores por ciudad** (no afectan a las demás). La petición responde 200 y el elemento de esa ciudad lleva `error` en lugar de `forecast`:

| Situación | Mensaje del elemento |
|---|---|
| La geocodificación no devuelve resultados | el mismo mensaje en español que el 404 de la SPEC 03 |
| Open-Meteo no responde, agota el tiempo o devuelve un error (4xx/5xx) | el mismo mensaje en español que el 502 de la SPEC 03 |

## Modelo de datos

Respuesta exitosa (HTTP 200): un array JSON con un elemento por ciudad solicitada, en el orden de la petición. Cada elemento es un `record` inmutable:

| Campo | Tipo | Descripción | Ejemplo |
|---|---|---|---|
| `query` | string | texto solicitado, recortado | `La Paz, Bolivia` |
| `forecast` | objeto o `null` | mismo modelo `PronosticoSemanal` de la SPEC 03; `null` si hubo error | ver SPEC 03 |
| `error` | string o `null` | mensaje en español; `null` si hubo éxito | `Ciudad no encontrada` |

Reglas:

- Exactamente uno de `forecast` o `error` es distinto de `null`.
- El cuerpo de errores de petición usa `{"error": "..."}` como en la SPEC 03 (no es un array).

## Criterios de aceptación

Las llamadas a Open-Meteo se simulan en los tests; ningún test usa la red.

1. **Varias ciudades.** Dado que la geocodificación y el pronóstico responden correctamente para La Paz y Quito, cuando se solicita `GET /weather/week/batch?cities=La Paz;Quito`, entonces responde 200 con un array de 2 elementos, con `query`, `forecast` de 7 días y `error` nulo en cada uno.
2. **Orden.** Dadas varias ciudades, cuando se solicita el batch, entonces los elementos aparecen en el mismo orden que en `cities`.
3. **Ciudad y país.** Dado `cities=La Paz, Bolivia;Quito`, cuando se solicita el batch, entonces la geocodificación de la primera recibe `name=La Paz, Bolivia`.
4. **Recorte de espacios.** Dado `cities= La Paz ; Quito `, cuando se solicita el batch, entonces `query` es `La Paz` y `Quito`.
5. **Una sola ciudad.** Dado `cities=La Paz`, cuando se solicita el batch, entonces responde 200 con un array de 1 elemento.
6. **Ciudad no encontrada.** Dado que una ciudad no tiene resultados en la geocodificación y otra sí, cuando se solicita el batch, entonces responde 200, el elemento fallido tiene `error` y `forecast` nulo, y el otro tiene `forecast` y `error` nulo.
7. **Open-Meteo caído para una ciudad.** Dado que el pronóstico responde 500 para una ciudad y bien para otra, cuando se solicita el batch, entonces responde 200 y solo el elemento de la ciudad fallida lleva `error`.
8. **Todas fallan.** Dado que ninguna ciudad se encuentra, cuando se solicita el batch, entonces responde 200 con todos los elementos con `error`.
9. **Ciudades duplicadas.** Dado `cities=Quito;Quito`, cuando se solicita el batch, entonces el array tiene 2 elementos.
10. **Parámetro ausente.** Dada una petición sin `cities`, cuando se solicita el batch, entonces responde 400 con `{"error": "..."}`.
11. **Parámetro en blanco.** Dado `cities` vacío o solo con espacios, cuando se solicita el batch, entonces responde 400 con `{"error": "..."}`.
12. **Elemento vacío.** Dado `cities=Quito;;Lima`, cuando se solicita el batch, entonces responde 400 con `{"error": "..."}` y no se consulta Open-Meteo.
13. **Límite superado.** Dadas 11 ciudades, cuando se solicita el batch, entonces responde 400 con `{"error": "..."}` y no se consulta Open-Meteo.
14. **Límite exacto.** Dadas 10 ciudades, cuando se solicita el batch, entonces responde 200 con 10 elementos.
