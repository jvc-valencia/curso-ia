# Skills, agentes y hooks de Claude Code en este proyecto

Este documento explica cómo está configurado Claude Code en `demo-ai-coding`: qué hace cada pieza, dónde vive, cómo se relacionan entre sí y cómo verificarlas.

## Resumen

| Pieza | Archivo | Qué hace | Cómo se activa |
|---|---|---|---|
| Instrucciones del proyecto | `CLAUDE.md` | Lineamientos de desarrollo y ubicación de los planes | Siempre (se carga en cada sesión) |
| Skill `design-session` | `.claude/skills/design-session/SKILL.md` | Entrevista al usuario para detallar y aprobar un plan | Manual: `/design-session <ruta-al-plan>` |
| Agente `javadoc-writer` | `.claude/agents/javadoc-writer.md` | Agrega o completa JavaDoc en código de producción | Claude lo invoca, a pedido o por el hook `Stop` |
| Agente `code-reviewer` | `.claude/agents/code-reviewer.md` | Revisa seguridad, calidad y rendimiento | Claude lo invoca a pedido |
| Hook `protect-docs` | `.claude/hooks/protect-docs.js` | Impide borrar o mover archivos de `docs/` | Automático, antes de cada comando Bash/PowerShell |
| Hook `javadoc-gate` | `.claude/hooks/javadoc-gate.js` | Verifica JavaDoc con Checkstyle al final de cada turno | Automático, al terminar cada respuesta de Claude |
| Checkstyle | `checkstyle-javadoc.xml` + `pom.xml` | Reglas deterministas de JavaDoc | `./mvnw checkstyle:check` o cualquier build desde `validate` |

## Estructura de archivos

```
demo-ai-coding/
├── CLAUDE.md                          # Instrucciones del proyecto para Claude
├── checkstyle-javadoc.xml             # Reglas de Checkstyle (solo JavaDoc)
├── pom.xml                            # Incluye maven-checkstyle-plugin
├── .gitignore                         # Ignora la configuración local de Claude Code
└── .claude/
    ├── settings.json                  # Registro de hooks (compartido, versionado)
    ├── settings.local.json            # Preferencias personales (NO versionado)
    ├── agents/
    │   ├── code-reviewer.md
    │   └── javadoc-writer.md
    ├── hooks/
    │   ├── protect-docs.js
    │   └── javadoc-gate.js
    └── skills/
        └── design-session/
            └── SKILL.md
```

### Qué se versiona y qué no

- **Se versiona** (configuración del equipo): `.claude/settings.json`, `.claude/agents/`, `.claude/hooks/`, `.claude/skills/`, `CLAUDE.md`.
- **No se versiona** (configuración personal o estado local, ver `.gitignore`):
  - `.claude/settings.local.json`: permisos y preferencias de cada persona.
  - `CLAUDE.local.md`: instrucciones personales.
  - `.claude/.javadoc-gate-cache`: caché del hook `javadoc-gate`.

---

## Conceptos

- **Skill**: un conjunto de instrucciones empaquetado en un `SKILL.md`. Cuando se invoca, sus instrucciones se cargan en la conversación actual y Claude las sigue. No tiene contexto propio: trabaja en la misma sesión.
- **Agente (subagente)**: un asistente especializado definido en `.claude/agents/*.md`. Se ejecuta con su propio contexto, su propio prompt, un conjunto limitado de herramientas y, opcionalmente, otro modelo. Devuelve un resumen a la sesión principal. Un subagente **no puede** invocar a otros subagentes.
- **Hook**: un comando (aquí, scripts de Node.js) que Claude Code ejecuta automáticamente en un evento del ciclo de vida (`PreToolUse`, `Stop`, etc.). A diferencia de skills y agentes, **es código determinista**: no depende de que el modelo "recuerde" hacer algo.

Regla práctica: usar **skills** para flujos de trabajo guiados, **agentes** para tareas especializadas con permisos acotados, y **hooks** para lo que debe ocurrir siempre.

---

## Skills

### `design-session`

**Archivo:** `.claude/skills/design-session/SKILL.md`

```yaml
name: design-session
argument-hint: "[path-to-plan]"
disable-model-invocation: true
```

- **Qué hace:** entrevista al usuario de forma exhaustiva sobre el plan indicado en `$0`, enriquece el documento con subpasos en forma de checklist, pruebas y criterios de éxito por cada parte, y pide la aprobación del usuario. Cuando necesita datos del entorno, los averigua con un subagente en lugar de preguntárselos al usuario.
- **Cómo se usa:** `/design-session ruta/al/plan.md`. Según `CLAUDE.md`, los planes están en `..\demo-ai-claude`.
- **`disable-model-invocation: true`:** Claude no puede invocarlo por su cuenta; solo el usuario con `/design-session`.
- **Alcance:** termina cuando el plan está aprobado. **No implementa** el plan.

> **Pendiente (propuesto, no aplicado):** agregar al skill una etapa final obligatoria "Cierre de calidad" en todo plan, que ejecute `code-reviewer`, corrija los hallazgos `Crítico`/`Mayor`, ejecute `javadoc-writer` y verifique con `./mvnw checkstyle:check` y `./mvnw test`.

---

## Agentes

Los agentes se definen con un archivo Markdown: un *frontmatter* YAML (nombre, descripción, herramientas, modelo) y el prompt del sistema en el cuerpo. Claude usa la `description` para decidir cuándo delegar en cada agente.

### `javadoc-writer`

**Archivo:** `.claude/agents/javadoc-writer.md` · **Herramientas:** `Read, Edit, Glob, Grep` · **Modelo:** `sonnet`

- **Qué hace:** agrega o completa JavaDoc en archivos `*.java` de producción. Solo comentarios: no cambia lógica, firmas ni formato.
- **Qué documenta:** tipos (clases, interfaces, enums, records), métodos y constructores `public`/`protected` (y `private` si la lógica no es obvia) con `@param`, `@return` y `@throws`, y campos públicos. En español, salvo que el archivo ya use otro idioma.
- **Qué excluye siempre:** `src/test/`, carpetas `test`/`tests`, archivos `*Test.java`, `*Tests.java`, `*IT.java`, `*TestCase.java`, `Test*.java`, clases con anotaciones de test y código generado (`target/`, `build/`).
- **Integración con Checkstyle:** si existe `target/checkstyle-result.xml`, lo usa como lista principal de trabajo (archivo, línea y regla incumplida). Corrige cada archivo de abajo hacia arriba para que los números de línea no se desplacen, confirma leyendo el código y reporta si el XML parece desactualizado. Después revisa el resto con sus propias reglas.
- **Sin Bash, a propósito:** no puede ejecutar Maven. Quien lo invoca (la sesión principal o el hook `javadoc-gate`) genera el reporte antes y verifica después.

**Uso manual:** *"usa javadoc-writer para documentar el proyecto"*.

### `code-reviewer`

**Archivo:** `.claude/agents/code-reviewer.md` · **Herramientas:** `Read, Grep, Glob` · **Modelo:** `sonnet`

- **Qué hace:** revisión de solo lectura en tres dimensiones:
  - **Seguridad:** credenciales en el código, inyección (SQL, XSS, CSRF), validación de entradas, manejo de datos sensibles.
  - **Calidad:** responsabilidad única, nombres, duplicación (DRY), manejo de errores.
  - **Rendimiento:** complejidad excesiva, estructuras de datos, problemas N+1, recursos sin cerrar.
- **Formato de salida:** *Resumen de la revisión*, *Problemas encontrados* con severidad `[Crítico/Mayor/Menor]` y `archivo:línea`, y *Sugerencias de mejora* priorizadas. Responde siempre en español.
- **Importante:** no tiene Bash, así que no puede ejecutar `git diff`. Hay que indicarle qué archivos revisar.

**Uso manual:** *"usa code-reviewer para revisar los cambios en src/main/java/..."*.

---

## Hooks

Los hooks se registran en `.claude/settings.json`:

```json
{
  "hooks": {
    "PreToolUse": [
      {
        "matcher": "Bash|PowerShell",
        "hooks": [{ "type": "command",
                    "command": "node \"$CLAUDE_PROJECT_DIR/.claude/hooks/protect-docs.js\"" }]
      }
    ],
    "Stop": [
      {
        "hooks": [{ "type": "command",
                    "command": "node \"$CLAUDE_PROJECT_DIR/.claude/hooks/javadoc-gate.js\"",
                    "timeout": 180 }]
      }
    ]
  }
}
```

### Cómo se comunica un hook con Claude Code

- **Entrada:** Claude Code envía un JSON por la entrada estándar (stdin) con información del evento (por ejemplo, `tool_input.command` en `PreToolUse` o `stop_hook_active` en `Stop`). Los scripts lo leen con `process.stdin` o `fs.readFileSync(0)`.
- **Salida:**
  - `exit 0`: continuar normalmente.
  - `exit 2`: bloquear; el texto escrito en `stderr` se le envía a Claude como explicación.
  - JSON en `stdout` (con `exit 0`): control más fino, por ejemplo `{"decision": "block", "reason": "..."}` o `{"systemMessage": "..."}` para mostrar un aviso al usuario.
- `$CLAUDE_PROJECT_DIR` apunta a la raíz del proyecto, así que el hook funciona aunque el directorio de trabajo cambie.

### `protect-docs` (evento `PreToolUse`)

**Archivo:** `.claude/hooks/protect-docs.js`

- **Cuándo:** antes de cada comando que Claude ejecuta con Bash o PowerShell.
- **Qué hace:** si el comando es de borrado o movimiento (`rm`, `rmdir`, `rd`, `del`, `erase`, `unlink`, `Remove-Item`, `ri`, `git rm`, `git clean`, `Clear-Content`, `mv`, `Move-Item`, `-delete`, `[System.IO.File]::Delete`, ...) **y** menciona `docs/` o `.docs/`, lo bloquea con `exit 2` y le indica a Claude que pida al usuario hacerlo manualmente.
- **Permite:** lecturas (`ls docs`, `cat docs/...`), y borrados fuera de `docs/` (`rm target/...`).
- **Limitaciones:**
  - La detección es por texto: un comando ofuscado (rutas armadas con variables, etc.) podría evadirla. Es una barrera de protección, no de seguridad.
  - No intercepta las herramientas `Write`/`Edit`, así que no impide sobrescribir el contenido de un archivo.
  - Solo aplica a acciones de Claude, no a lo que el usuario haga en su terminal.

### `javadoc-gate` (evento `Stop`)

**Archivo:** `.claude/hooks/javadoc-gate.js`

- **Cuándo:** cada vez que Claude termina una respuesta.
- **Flujo:**
  1. **Filtro por cambios:** `git status --porcelain -uall -- src/main/java`. Si no hay `.java` modificados o nuevos, termina sin hacer nada (no ejecuta Maven).
  2. **Caché:** calcula un hash del contenido de esos archivos. Si coincide con el de la última verificación limpia (`.claude/.javadoc-gate-cache`), termina sin ejecutar Maven.
  3. Ejecuta `mvnw -q checkstyle:check -Dcheckstyle.failOnViolation=false` y lee `target/checkstyle-result.xml`.
  4. Considera **solo las violaciones de los archivos modificados**, para no bloquear por deuda previa de archivos que no se tocaron.
  5. **Sin violaciones:** guarda el hash en la caché y deja terminar.
  6. **Con violaciones:** responde `{"decision": "block", "reason": "..."}` con la lista `archivo:línea [regla] mensaje` y la instrucción de usar `javadoc-writer`. Claude no se detiene: invoca al agente y corrige.
- **Protección anti-bucle:** cuando Claude intenta detenerse después de un bloqueo, Claude Code envía `stop_hook_active: true`. En ese caso el hook **no vuelve a bloquear**; solo muestra al usuario (`systemMessage`) las violaciones pendientes.
- **Fallos de infraestructura:** si Maven no se puede ejecutar, no bloquea; avisa que la verificación se omitió.
- **Windows:** invoca `mvnw.cmd` con ruta absoluta, porque `cmd.exe` puede no buscar ejecutables en el directorio actual.

**Prueba manual** (revisa todos los `.java` de producción, aunque no tengan cambios):

```bash
node .claude/hooks/javadoc-gate.js --all < /dev/null
```

---

## Checkstyle (verificación determinista de JavaDoc)

**Archivos:** `checkstyle-javadoc.xml` y el `maven-checkstyle-plugin` 3.6.0 en `pom.xml` (incluye Checkstyle 9.3).

| Regla | Alcance | Detecta |
|---|---|---|
| `MissingJavadocType` | `public` | Tipos sin JavaDoc |
| `MissingJavadocMethod` | `protected` y superior; getters/setters triviales permitidos | Métodos y constructores sin JavaDoc |
| `JavadocMethod` | `public`, `protected` | `@param`, `@return` y `@throws` faltantes o sobrantes |
| `JavadocType` | todos | Etiquetas de tipo incorrectas |
| `JavadocVariable` | `public` | Campos sin JavaDoc |
| `JavadocStyle` | todos | Primera oración sin punto, HTML mal formado |

Estos niveles coinciden con los del agente `javadoc-writer`, de modo que el agente corrige lo mismo que Checkstyle exige.

- Los tests no se revisan (`includeTestSourceDirectory=false`).
- Está enlazado a la fase `validate`: `./mvnw package` falla si falta JavaDoc.
- `failOnViolation` no está fijado en el `pom.xml` (por defecto es `true`) para poder sobrescribirlo desde la línea de comandos.
- En Checkstyle 9.3, `JavadocVariable` usa `scope`, no `accessModifiers`.

**Comandos** (Bash / Git Bash; en PowerShell usar `.\mvnw.cmd`):

```bash
./mvnw checkstyle:check                                     # falla si hay violaciones
./mvnw checkstyle:check -Dcheckstyle.failOnViolation=false  # solo reporta
```

El reporte queda en `target/checkstyle-result.xml`.

---

## Cómo encajan las piezas

```
 Usuario: /design-session plan.md
        │
        ▼
 Skill design-session ──► plan detallado y aprobado
        │
        ▼
 Implementación (sesión principal)
        │   cada comando Bash/PowerShell ──► protect-docs (bloquea borrados en docs/)
        ▼
 Claude termina el turno ──► Stop: javadoc-gate
        │                       ├─ sin cambios Java / caché válida ──► termina
        │                       ├─ sin violaciones ──► termina
        │                       └─ violaciones ──► block + reason
        ▼                                             │
 javadoc-writer lee target/checkstyle-result.xml ◄────┘
 y corrige los JavaDoc
        │
        ▼
 Claude intenta terminar otra vez (stop_hook_active = true)
        └─► javadoc-gate no vuelve a bloquear; avisa lo pendiente si queda algo
```

`code-reviewer` se ejecuta a pedido del usuario (o del plan, si se aplica la etapa de cierre propuesta para `design-session`).

---

## Límites y capas de protección

Los hooks de Claude Code **solo controlan las acciones de Claude**. Un commit o un borrado hecho por el usuario desde su terminal o IDE no pasa por ellos. Para cubrir todos los casos se proponen capas adicionales (aún **no implementadas**):

| Capa | Cubre | ¿Se puede evadir? | Estado |
|---|---|---|---|
| Hooks de Claude Code | Acciones de Claude | Sí (detección por texto) | ✅ Implementado |
| Hook de git `pre-commit` en `.githooks/` (Checkstyle, gitleaks) | Todos los commits locales | Sí (`--no-verify`) | Propuesto |
| CI + *branch protection* | Todo lo que llega a la rama principal | No | Propuesto |

También se propuso un gate de seguridad para commits de Claude (`PreToolUse` sobre `git commit` que exige una revisión aprobada para el hash del diff en staging); está documentado como idea, no implementado.

---

## Verificación rápida

| Qué verificar | Cómo | Resultado esperado |
|---|---|---|
| Hooks cargados | `/hooks` en Claude Code | Aparecen `PreToolUse` (Bash\|PowerShell) y `Stop` |
| `protect-docs` | Pedir a Claude: *"elimina docs/no-borrar.txt"* | Comando bloqueado; el archivo sigue existiendo |
| Checkstyle | `./mvnw checkstyle:check` | Reporta violaciones o `BUILD SUCCESS` |
| `javadoc-gate` | `node .claude/hooks/javadoc-gate.js --all < /dev/null` | JSON con `"decision":"block"` si hay JavaDoc faltante |
| Flujo completo | Pedir a Claude que agregue un método público sin JavaDoc | Al terminar, el hook bloquea, Claude invoca `javadoc-writer` y luego termina |
| Agentes disponibles | `/agents` en Claude Code | Aparecen `javadoc-writer` y `code-reviewer` |

> Los cambios en `.claude/settings.json` o en `.claude/agents/` pueden requerir reiniciar Claude Code (o revisarlos en `/hooks` y `/agents`) para aplicarse.
