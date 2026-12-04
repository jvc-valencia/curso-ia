---
paths:
  - "**/*.java"
---

# Código limpio en Java moderno (Java 21+)

## Nombres

- Nombres que revelen intención: `calcularImpuestoNeto()`, no `calc()` ni `proc2()`.
- Clases con sustantivos (`Factura`, `CalculadoraIva`); métodos con verbos (`emitir`, `validar`).
- Booleanos como pregunta: `esValido`, `tieneDescuento`.
- Sin abreviaturas crípticas ni prefijos húngaros (`strNombre`, `iContador`).
- Constantes en `MAYUSCULAS_CON_GUION_BAJO`; evita números mágicos.

## Métodos y clases

- Métodos cortos que hagan una sola cosa, en un único nivel de abstracción.
- Máximo 3 parámetros; si se necesitan más, agrúpalos en un `record`.
- Evita parámetros booleanos que cambian el comportamiento: crea dos métodos.
- Clases pequeñas con una sola responsabilidad (SRP).
- Prefiere composición sobre herencia.
- Usa retornos tempranos (guard clauses) en vez de `if` anidados.

## Inmutabilidad y modelado de datos

- Usa `record` para DTOs, value objects y resultados (Java 16+).
- Valida invariantes en el constructor compacto del `record`.
- Declara campos `final` siempre que sea posible.
- Usa colecciones inmutables: `List.of()`, `Map.of()`, `Stream.toList()`, `List.copyOf()`.
- No expongas colecciones internas mutables.

```java
public record Monto(BigDecimal valor, Currency moneda) {
    public Monto {
        Objects.requireNonNull(moneda);
        if (valor.signum() < 0) throw new IllegalArgumentException("Monto negativo");
    }
}
```

## Jerarquías cerradas y pattern matching

- Usa `sealed` interfaces/clases para modelar un conjunto cerrado de variantes (Java 17+).
- Usa `switch` con pattern matching y record patterns (Java 21) en lugar de cadenas de `instanceof` o `if/else`.
- Con tipos `sealed`, omite el `default` para que el compilador verifique la exhaustividad.
- Usa `instanceof` con pattern (`if (obj instanceof Factura f)`) en vez de casts explícitos.

```java
sealed interface Contribuyente permits PersonaNatural, Empresa {}
record PersonaNatural(String ci) implements Contribuyente {}
record Empresa(String nit, String razonSocial) implements Contribuyente {}

String identificador(Contribuyente c) {
    return switch (c) {
        case PersonaNatural(var ci) -> "CI " + ci;
        case Empresa e -> "NIT " + e.nit();
    };
}
```

## Expresiones switch

- Prefiere `switch` como expresión con `->` (sin `break`, sin fall-through).
- Usa `yield` solo cuando un caso necesite un bloque.

## Nulos y `Optional`

- No retornes `null` desde métodos públicos; usa `Optional<T>` para valores que pueden faltar y colecciones vacías (no `Optional<List<T>>`) cuando no hay elementos.
- `Optional` solo como tipo de retorno: no en campos, parámetros ni colecciones.
- Evita `optional.get()`; usa `orElse`, `orElseThrow`, `map`, `ifPresent`.
- Valida argumentos con `Objects.requireNonNull` solo en las fronteras de la API.

## Inferencia de tipos (`var`)

- Usa `var` cuando el tipo es obvio por el lado derecho (`var facturas = new ArrayList<Factura>()`).
- No uses `var` si oculta el tipo y reduce la legibilidad (`var x = servicio.procesar()`).

## Streams y lambdas

- Usa streams para transformaciones declarativas; un bucle `for` es mejor si es más claro.
- Mantén pipelines cortos; extrae lambdas largas a métodos con nombre.
- Prefiere referencias a métodos (`Factura::total`) cuando sean más legibles.
- Sin efectos secundarios dentro de `map`/`filter`.
- Usa `Stream.toList()` en vez de `collect(Collectors.toList())`.

## Colecciones secuenciadas (Java 21)

- Usa `getFirst()`, `getLast()`, `reversed()` de `SequencedCollection` en lugar de `get(0)` o `get(size() - 1)`.

## Texto

- Usa text blocks (`"""`) para SQL, JSON o textos multilínea.
- Usa `String.formatted(...)` en vez de concatenaciones complejas.

## Concurrencia

- Para tareas de E/S bloqueante usa virtual threads (Java 21): `Executors.newVirtualThreadPerTaskExecutor()`.
- No uses `synchronized` alrededor de operaciones bloqueantes largas en virtual threads; prefiere `ReentrantLock`.
- No hagas pool de virtual threads.

## Excepciones

- Lanza excepciones específicas y con mensajes útiles; no `Exception` ni `RuntimeException` genéricas.
- Prefiere excepciones no verificadas para errores de programación o de negocio.
- Nunca captures y silencies una excepción (`catch (Exception e) {}`).
- Usa try-with-resources para todo `AutoCloseable`.
- No uses excepciones para control de flujo.

## Dinero y fechas

- Usa `BigDecimal` para montos (nunca `double`/`float`), con `RoundingMode` explícito.
- Crea `BigDecimal` desde `String` o `BigDecimal.valueOf(...)`, no con `new BigDecimal(double)`.
- Usa `java.time` (`LocalDate`, `YearMonth`, `Instant`); nunca `Date` ni `Calendar`.

## Comentarios

- El código debe explicarse solo; comenta el *por qué*, no el *qué*.
- Elimina código comentado y `TODO` obsoletos.
- Usa JavaDoc en la API pública.

## Pruebas

- Una prueba verifica un solo comportamiento; nombre descriptivo (`deberiaRechazarMontoNegativo`).
- Estructura Arrange / Act / Assert (o Given / When / Then).
- Pruebas rápidas, independientes y deterministas.

## Evitar

- Clases utilitarias gigantes (`Utils`, `Helper`) y "god classes".
- Getters/setters generados por reflejo cuando un `record` basta.
- Herencia profunda y métodos `static` mutables.
- Optimizaciones prematuras y abstracciones especulativas.
