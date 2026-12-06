#!/usr/bin/env node
/*
 * Hook Stop: verifica JavaDoc con Checkstyle al terminar cada turno de Claude.
 *
 * - Solo actua si hay archivos *.java modificados/nuevos en src/main/java (segun git status).
 * - Si esos archivos tienen violaciones, bloquea el Stop y pide a Claude que use javadoc-writer.
 * - Proteccion anti-bucle: si stop_hook_active es true (ya se bloqueo una vez en este ciclo),
 *   no vuelve a bloquear; solo informa al usuario lo que quedo pendiente.
 * - Cache: si los archivos modificados no cambiaron desde la ultima verificacion limpia,
 *   no vuelve a ejecutar Maven.
 *
 * Uso manual para pruebas:  node .claude/hooks/javadoc-gate.js --all < /dev/null
 *   (--all revisa todos los .java de src/main/java, aunque no tengan cambios)
 */
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { spawnSync } = require('child_process');

const SRC_DIR = 'src/main/java';
const REPORT = 'target/checkstyle-result.xml';
const CACHE = '.claude/.javadoc-gate-cache';
const MAX_LISTED = 30;

function readStdin() {
  try { return JSON.parse(fs.readFileSync(0, 'utf8') || '{}'); } catch { return {}; }
}

function output(obj) {
  process.stdout.write(JSON.stringify(obj));
  process.exit(0);
}

function allow(message) {
  if (message) output({ systemMessage: message });
  process.exit(0);
}

function git(args, cwd) {
  const r = spawnSync('git', args, { cwd, encoding: 'utf8' });
  return r.status === 0 ? r.stdout : null;
}

function changedJavaFiles(root, all) {
  if (all) {
    const out = git(['ls-files', '--cached', '--others', '--exclude-standard', '--', SRC_DIR], root);
    return out === null ? null : out.split('\n').filter((f) => f.endsWith('.java'));
  }
  const out = git(['status', '--porcelain', '-uall', '--', SRC_DIR], root);
  if (out === null) return null; // no es un repo git o git no disponible
  return out
    .split('\n')
    .filter((l) => l.length > 3 && !l.startsWith(' D') && !l.startsWith('D '))
    .map((l) => {
      let p = l.slice(3).trim();
      if (p.includes(' -> ')) p = p.split(' -> ')[1]; // renombrados
      return p.replace(/^"|"$/g, '');
    })
    .filter((p) => p.endsWith('.java') && fs.existsSync(path.join(root, p)));
}

function hashFiles(root, files) {
  const h = crypto.createHash('sha256');
  for (const f of [...files].sort()) {
    h.update(f);
    h.update(fs.readFileSync(path.join(root, f)));
  }
  return h.digest('hex');
}

function runCheckstyle(root) {
  const args = '-q checkstyle:check -Dcheckstyle.failOnViolation=false';
  // Ruta absoluta: cmd.exe puede no buscar ejecutables en el directorio actual.
  // En Windows los .cmd requieren shell; se pasa un unico string (sin argumentos externos).
  const cmd =
    process.platform === 'win32'
      ? `"${path.join(root, 'mvnw.cmd')}" ${args}`
      : `"${path.join(root, 'mvnw')}" ${args}`;
  const r = spawnSync(cmd, { cwd: root, encoding: 'utf8', shell: true });
  return r.status === 0;
}

function parseReport(root) {
  const xml = fs.readFileSync(path.join(root, REPORT), 'utf8');
  const violations = [];
  const fileRe = /<file name="([^"]+)">([\s\S]*?)<\/file>/g;
  const errRe = /<error line="(\d+)"(?: column="\d+")? severity="\w+" message="([^"]*)" source="[^"]*\.(\w+?)(?:Check)?"/g;
  let fm;
  while ((fm = fileRe.exec(xml))) {
    const rel = path.relative(root, fm[1]).replace(/\\/g, '/');
    let em;
    while ((em = errRe.exec(fm[2]))) {
      violations.push({ file: rel, line: Number(em[1]), message: decode(em[2]), rule: em[3] });
    }
  }
  return violations;
}

function decode(s) {
  return s.replace(/&quot;/g, '"').replace(/&apos;/g, "'").replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&');
}

function formatList(violations) {
  const lines = violations.slice(0, MAX_LISTED).map((v) => `- ${v.file}:${v.line} [${v.rule}] ${v.message}`);
  if (violations.length > MAX_LISTED) lines.push(`- ... y ${violations.length - MAX_LISTED} mas`);
  return lines.join('\n');
}

// ---------------------------------------------------------------------------
const input = readStdin();
const root = process.env.CLAUDE_PROJECT_DIR || input.cwd || process.cwd();
const all = process.argv.includes('--all');

const files = changedJavaFiles(root, all);
if (!files || files.length === 0) allow(); // sin cambios Java de produccion: no hacer nada

const hash = hashFiles(root, files);
const cachePath = path.join(root, CACHE);
if (!all && fs.existsSync(cachePath) && fs.readFileSync(cachePath, 'utf8').trim() === hash) {
  allow(); // ya verificados sin violaciones y sin cambios desde entonces
}

if (!runCheckstyle(root) || !fs.existsSync(path.join(root, REPORT))) {
  // No bloquear por fallos de infraestructura (Maven, red, etc.); solo avisar.
  allow('javadoc-gate: no se pudo ejecutar Checkstyle (./mvnw checkstyle:check). Verificacion de JavaDoc omitida.');
}

const changed = new Set(files.map((f) => f.replace(/\\/g, '/')));
const violations = parseReport(root).filter((v) => changed.has(v.file));

if (violations.length === 0) {
  fs.writeFileSync(cachePath, hash);
  allow();
}

if (input.stop_hook_active) {
  // Segundo intento en el mismo ciclo: no bloquear otra vez (evita bucles), solo informar.
  allow(
    `javadoc-gate: quedan ${violations.length} violacion(es) de JavaDoc sin corregir:\n` +
      formatList(violations)
  );
}

output({
  decision: 'block',
  reason:
    `Checkstyle encontro ${violations.length} violacion(es) de JavaDoc en archivos Java de produccion modificados:\n` +
    formatList(violations) +
    `\n\nUsa el subagente javadoc-writer para corregirlas. El reporte completo esta en ${REPORT}; ` +
    `pasale estos archivos: ${[...new Set(violations.map((v) => v.file))].join(', ')}. ` +
    `No modifiques la logica del codigo.`,
});
