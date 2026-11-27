#!/usr/bin/env node
// PreToolUse hook: bloquea cualquier comando que intente borrar archivos de docs\ o .docs\
let input = '';
process.stdin.on('data', (c) => (input += c));
process.stdin.on('end', () => {
  let data;
  try { data = JSON.parse(input); } catch { process.exit(0); }

  const cmd = String((data.tool_input && data.tool_input.command) || '');
  if (!cmd) process.exit(0);

  // Normaliza separadores y comillas para simplificar la detección
  const norm = cmd.replace(/\\/g, '/').replace(/["'`]/g, '').toLowerCase();

  // Comandos de borrado (bash, cmd y PowerShell) y movimientos que sacan archivos
  const deleteRe = /(^|[\s;&|(])(rm|rmdir|rd|del|erase|unlink|shred|remove-item|ri|git\s+rm|git\s+clean|clear-content|mv|move|move-item|mi)(?=\s|$)|\.delete\(\)|-delete\b|\[system\.io\.(file|directory)\]::delete/;
  // Referencia a la carpeta docs/ o .docs/ (relativa o absoluta)
  const docsRe = /(^|[\s/=:(])\.?docs(\/|\s|$|;|\))/;

  if (deleteRe.test(norm) && docsRe.test(norm)) {
    process.stderr.write(
      'BLOQUEADO: no está permitido borrar ni mover archivos de la carpeta docs/ (.docs/).' +
      'Si realmente necesitas hacerlo, pídele al usuario que lo haga manualmente.\n'
    );
    process.exit(2); // exit 2 = bloquear la herramienta y enviar el mensaje a Claude
  }
  process.exit(0);
});
