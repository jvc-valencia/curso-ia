---
name: feature-spec
description: Prepara la especificación para la siguiente feature aún no implementada en `ROADMAP.md`
disable-model-invocation: true
---

# Objetivo

Convierte el siguiente feature aún no implementada de `ROADMAP.md` en una especificación funcional.

Esta skill genera exactamente un directorio:
```
.sdd/specs/YYYY-MM-DD-<feature-name>/
├── spec.md            — lo que estamos construyendo en esta fase y cómo sabemos que es correcto
```
# Proceso

- Revisa `.claude/skills/feature-spec/spec-template.md` y crea un nuevo `spec.md` con la misma estructura.
- Entrevista al usuario exhaustivamente hasta que llegues a un entendimiento común sobre cada sección del  `spec.md`. Asegúrate que el usuario revise y apruebe la `spec.md`.
- El contenido de `spec.md` debe estar en español.
- Cuando el usuario haya aprobado la `spec.md`, crea una rama `feature/<feature-name>` desde `sdd` y aplica un commit con la `spec.md` en dicha rama.

Encontrar _hechos_ es tu trabajo, nunca el del usuario. Cuando una pregunta requiera un dato del entorno (sistema de archivos, herramientas, etc.), envía un subagente para obtenerlo; No le pidas al usuario nada que tú mismo puedas averiguar.


