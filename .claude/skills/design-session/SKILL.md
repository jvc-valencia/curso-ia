---
name: design-session
description: Pregunta al usuario, de forma insistente, sobre una especificación para desarrollar un feature.
argument-hint: "[path-to-spec]"
disable-model-invocation: true
---

Entrevista al usuario exhaustivamente hasta que llegues a un entendimiento común sobre la implementación de la especificación en $0. Crea un documento `plan.md` en el mismo folder que la especificación para planificar cada una de las partes en detalle, incluyendo subpasos presentados como una lista de verificación que el agente deberá completar, además de pruebas y criterios de éxito para cada una. Asegúrate que el usuario revise y apruebe el plan.

Encontrar _hechos_ es tu trabajo, nunca el del usuario. Cuando una pregunta requiera un dato del entorno (sistema de archivos, herramientas, etc.), envía un subagente para obtenerlo; No le pidas al usuario nada que tú mismo puedas averiguar.