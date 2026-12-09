# Plan — SPEC 01: Base Spring Boot del servicio del tiempo

Rama: `feature/spring-boot-dependencies`. Spec: `spec.md` (mismo directorio).

## Decisiones de diseño

- Una sola clase de test, `AppTest`, con `@SpringBootTest(webEnvironment = RANDOM_PORT)`; reemplaza al `AppTest` actual (los dos tests de jsoup y JMESPath desaparecen con ella).
- El 404 se prueba con `TestRestTemplate` (viene en `spring-boot-resttestclient`, incluido por `spring-boot-starter-webmvc-test`). Punto a verificar en el primer arranque: Spring Boot 4 puede exigir `@AutoConfigureTestRestTemplate` en la clase de test.
- `junit-jupiter` se elimina del `pom.xml`: JUnit 5 llega transitivamente con `spring-boot-starter-test`.
- Se limpia el `pom.xml`: `spring-boot-starter-parent` 4.2.0 gestiona las versiones de los plugins de Maven y `spring-boot-maven-plugin` empaqueta el jar con la clase principal, por lo que se eliminan las versiones fijadas de clean, resources, compiler, surefire y jar, el plugin jar con `mainClass` y la propiedad `main.class`. Se conservan `maven.compiler.release=21`, la codificación UTF-8 y Checkstyle (con su configuración y su ejecución en `validate`).
- Las propiedades de Open-Meteo se leen en el test con `Environment`; todavía no hay clase que las consuma (el cliente es otra spec).
- `App` y su método `main` necesitan JavaDoc para pasar Checkstyle (el hook `javadoc-gate` usa el subagente `javadoc-writer` si falta).

## Estado de partida (hechos verificados)

- Java 21.0.9 y Maven wrapper 3.10.1 disponibles; puerto 8080 libre.
- Spring Boot 4.2.0 es la última versión estable y existen los cuatro starters.
- `./mvnw validate` falla hoy porque `App.java` tiene cambios sin commit con una `/` suelta al final (línea 13); esos cambios no son de este plan. Se descartan al reescribir `App` en el paso 2.
- `spec.md` tiene también dos líneas en blanco sin commit; se dejan como están.

## Paso 1 — Tests en rojo (criterios 2, 3, 4 y 7)

- [ ] Reemplazar `src/test/java/com/example/demo/AppTest.java` por una clase con `@SpringBootTest(webEnvironment = RANDOM_PORT)` y estos métodos (nombres en español, Given/When/Then):
  - [ ] `elContextoCarga` (criterio 2): el contexto arranca (`ApplicationContext` inyectado y no nulo).
  - [ ] `rutaInexistenteResponde404` (criterio 3): `GET /ruta-inexistente` con `TestRestTemplate` devuelve 404.
  - [ ] `restClientBuilderEstaDisponible` (criterio 4): `RestClient.Builder` inyectado y no nulo.
  - [ ] `urlsDeOpenMeteoEstanConfiguradas` (criterio 7): `open-meteo.forecast-url` = `https://api.open-meteo.com/v1/forecast` y `open-meteo.geocoding-url` = `https://geocoding-api.open-meteo.com/v1/search`.
- [ ] No tocar aún `pom.xml`, `App.java` ni `application.properties`.
- [ ] Commit: `test: define tests de la base Spring Boot (en rojo)`.

**Criterio de éxito:** `./mvnw test-compile` falla porque las clases de Spring Boot no existen en el classpath (rojo por la causa esperada, no por un error de sintaxis en el test).

## Paso 2 — Implementación hasta verde (criterios 2, 3, 4 y 7)

- [ ] `pom.xml`:
  - [ ] Agregar `spring-boot-starter-parent` 4.2.0 como `<parent>`.
  - [ ] Agregar dependencias `spring-boot-starter-webmvc` y `spring-boot-starter-restclient` (compile) y `spring-boot-starter-webmvc-test` y `spring-boot-starter-restclient-test` (scope test), sin versión.
  - [ ] Eliminar `jsoup`, `jmespath-gson` y `junit-jupiter`.
  - [ ] Agregar `spring-boot-maven-plugin`.
  - [ ] Eliminar versiones fijadas de plugins gestionados, el plugin jar y la propiedad `main.class`; conservar Checkstyle.
- [ ] `src/main/java/com/example/demo/App.java`: `@SpringBootApplication` con `main` que llama a `SpringApplication.run`; JavaDoc en la clase y en `main`. Se descarta la `/` suelta.
- [ ] `src/main/resources/application.properties`: `open-meteo.forecast-url` y `open-meteo.geocoding-url` con los valores de la spec (no se fija `server.port`: 8080 es el valor por defecto).
- [ ] Si `TestRestTemplate` no se inyecta, agregar `@AutoConfigureTestRestTemplate` (o el equivalente de 4.2.0) y anotar la causa real en el commit.
- [ ] Commit: `feat: convierte App en servicio Spring Boot con starters y URLs de Open-Meteo`.

**Criterio de éxito:** `./mvnw test` ejecuta los 4 tests y pasan; ninguno hace llamadas de red.

## Paso 3 — Verificación de build y jar (criterios 1, 5 y 6)

- [ ] Criterio 1: `./mvnw verify` termina con éxito e incluye la ejecución de Checkstyle (`javadoc-check`) sin violaciones.
- [ ] Criterio 6: `./mvnw dependency:tree` no contiene `jsoup` ni `jmespath-gson`.
- [ ] Criterio 5: con el puerto 8080 libre, ejecutar `java -jar target/demo-ai-coding-0.0.1-SNAPSHOT.jar` en segundo plano, esperar a que el puerto 8080 esté escuchando y comprobar que una petición a `http://localhost:8080/ruta-inexistente` devuelve 404; después detener el proceso y confirmar que el puerto queda libre.
- [ ] Marcar `Status: Terminado` en `spec.md` y el estado de la Feature 1 y de la Fase 0 en `ROADMAP.md`.
- [ ] Commit: `docs: marca como terminada la spec 01`.

**Criterio de éxito:** los tres comandos anteriores dan el resultado indicado y quedan registrados en el mensaje final del paso.

## Matriz de criterios

| Criterio de la spec | Cómo se valida | Paso |
|---|---|---|
| 1. Construcción | `./mvnw verify` | 3 |
| 2. Contexto | `AppTest.elContextoCarga` | 1 → 2 |
| 3. Servidor web (404) | `AppTest.rutaInexistenteResponde404` | 1 → 2 |
| 4. Cliente HTTP | `AppTest.restClientBuilderEstaDisponible` | 1 → 2 |
| 5. Jar ejecutable | `java -jar` + petición al puerto 8080 | 3 |
| 6. Limpieza | `./mvnw dependency:tree` | 3 |
| 7. Configuración Open-Meteo | `AppTest.urlsDeOpenMeteoEstanConfiguradas` | 1 → 2 |

## Riesgos

- Los paquetes y anotaciones de test de Spring Boot 4 cambiaron respecto a 3.x (por ejemplo `TestRestTemplate`): se confirman en el paso 1 al compilar y se corrigen sin cambiar el criterio.
