# Roadmap

## Phase 0 — Foundation

**Goal:** todas las dependencias de Spring Boot necesarias el este proyecto están incluidas en el `pom.xml` Estado: Terminado

- Feature 1. Actualizar `pom.xml` con dependencias de Spring Boot pare consultar `https://api.open-meteo.com/v1/forecast`. Estado: Terminado

## Phase 1 — Soportar consulta pronósticos del tiempo para una ciudad

- Feature 2. GET `/weather/current?city=<city-name>` que retorna el estado actual del tiempo para la ciudad especificada. Estado: Terminado
- Feature 2. GET `/weather/week?city=<city-name>` que retorna el pronóstico semanal del tiempo para la ciudad especificada. Estado: Terminado

## Phase 2 — Soportar consulta pronósticos del tiempo para varias ciudades

- Feature 4. GET `/weather/current/batch?cities=<city-1>;<city-2>` que retorna el estado actual del tiempo para varias ciudades. Estado: Terminado
- Feature 5. GET `/weather/week/batch?cities=<city-1>;<city-2>` que retorna el pronóstico semanal del tiempo para varias ciudades. Estado: Terminado
