# Template for a useful spec

This file is the reference the `/spec` skill consults when generating specs. Each section includes its purpose and a minimal example. **It is not text to be copied verbatim** — it is the shape the skill must respect.

---

# SPEC NN — Short, descriptive title

**Status:** Sin empezar | En curso | Terminado

## Objetivo

_Un párrafo: por qué existe esta funcionalidad y qué permite hacer._


## Depende de
_Especificaciones que ya deben estar integradas en `main` o «ninguna»._

## Alcance 
Dos secciones explícitas. **Ambas son obligatorias.**

**Parte del alcance:**

- Cosa concreta uno.
- Cosa concreta dos.

**Fuera del alcance (para futuras especificaciones):**

- Algo que podría hacerse pero no ahora.
- Something that came up in the conversation but is not in.
```

## Gestión de errores

_Qué errores pueden ocurrir y cómo se manejan._

## Modelo de datos

_Entidades, campos, relaciones y reglas de validación._

## Criterios de aceptación

_Cada criterio de aceptación debe ser una frase corta y clara, que pueda ser validada con un test y sigue el patrón Given/When/Then. Cada criterio de aceptación debe ser independiente de los demás._
