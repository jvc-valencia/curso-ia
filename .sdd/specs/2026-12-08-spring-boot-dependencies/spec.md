# SPEC 01 — Base Spring Boot del servicio del tiempo

**Status:** Terminado



## Objetivo

Convertir la actual aplicación de consola en un servicio web Spring Boot arrancable, con las dependencias necesarias para exponer endpoints HTTP y consultar la API de Open-Meteo. Es la base sobre la que se construirán las consultas del tiempo por ciudad (Feature 1 del `ROADMAP.md`).

## Depende de

Ninguna.

## Alcance

**Parte del alcance:**

- Usar Spring Boot 4.2.0 con Java 21 y Maven (`spring-boot-starter-parent`).
- Agregar `spring-boot-starter-webmvc` (endpoints HTTP) y `spring-boot-starter-restclient` (consumo de APIs con `RestClient`).
- Agregar sus dependencias de test: `spring-boot-starter-webmvc-test` y `spring-boot-starter-restclient-test`.
- Agregar `spring-boot-maven-plugin` para generar un jar ejecutable.
- Convertir `App` en una clase `@SpringBootApplication` que arranca en el puerto 8080.
- Eliminar `jsoup`, `jmespath-gson`, la dependencia explícita de `junit-jupiter` y los dos tests de demostración.
- Conservar la verificación de JavaDoc con Checkstyle.
- Definir en `application.properties` las URLs base de Open-Meteo: `open-meteo.forecast-url=https://api.open-meteo.com/v1/forecast` y `open-meteo.geocoding-url=https://geocoding-api.open-meteo.com/v1/search`.

**Fuera del alcance (para futuras especificaciones):**

- Endpoints `/weather/current` y `/weather/week`.
- Cliente de Open-Meteo (llamadas HTTP y mapeo de respuestas); aquí solo se definen sus URLs.
- Consulta de varias ciudades.
- Spring Boot Actuator y health checks.

## Gestión de errores

No se escribe código de manejo de errores en esta especificación. Los fallos de compilación o de arranque (por ejemplo, puerto 8080 ocupado) los reportan Maven y Spring Boot con su comportamiento por defecto.

## Modelo de datos

No aplica: esta especificación no introduce entidades ni validaciones.

## Criterios de aceptación

1. **Construcción.** Dado el proyecto con Java 21, cuando se ejecuta `./mvnw verify`, entonces la construcción termina con éxito, incluida la verificación de JavaDoc.
2. **Contexto.** Dada la aplicación, cuando se carga el contexto de Spring, entonces carga sin errores.
3. **Servidor web.** Dada la aplicación iniciada en un puerto aleatorio, cuando se solicita una ruta inexistente, entonces responde HTTP 404.
4. **Cliente HTTP.** Dado el contexto cargado, cuando se solicita un `RestClient.Builder`, entonces está disponible para inyección.
5. **Jar ejecutable.** Dado el jar empaquetado y el puerto 8080 libre, cuando se ejecuta con `java -jar`, entonces el servicio queda escuchando en el puerto 8080.
6. **Limpieza.** Dado el `pom.xml` actualizado, cuando se listan las dependencias del proyecto, entonces no aparecen `jsoup` ni `jmespath-gson`.
7. **Configuración de Open-Meteo.** Dado el contexto cargado, cuando se leen las propiedades `open-meteo.forecast-url` y `open-meteo.geocoding-url`, entonces valen `https://api.open-meteo.com/v1/forecast` y `https://geocoding-api.open-meteo.com/v1/search`.
