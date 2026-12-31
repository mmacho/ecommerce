import { existsSync, readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

// Validates Agent Skills format basics (https://agentskills.io/specification).
// Keep this lightweight and dependency-free; it runs in pnpm verify/CI.

const root = process.cwd();
const skillsDir = join(root, '.agents', 'skills');
const dirs = readdirSync(skillsDir, { withFileTypes: true })
  .filter((d) => d.isDirectory())
  .map((d) => d.name)
  .sort();
const errors = [];
const warnings = [];
const mojibakeMarkers = ['\uFFFD', '\u01DF', '\uFFFD\uFFFD', '\u01FD\uFFFD\uFFFD\uFFFD', '\uFFFD\uFFFD\uFFFD\uFFFD'];
const namePattern = /^[a-z0-9]+(?:-[a-z0-9]+)*$/;

function extractFrontmatterName(fm) {
  const m = fm.match(/^name:\s*(.+)$/m);
  return m?.[1]?.trim();
}

function extractFrontmatterDescription(fm) {
  // Support single-line description: ... and simple quoted forms.
  const m = fm.match(/^description:\s*(.+)$/m);
  if (!m) return undefined;
  const raw = m[1].trim();
  if ((raw.startsWith('"') && raw.endsWith('"')) || (raw.startsWith("'") && raw.endsWith("'"))) {
    return raw.slice(1, -1).trim();
  }
  return raw;
}

for (const dir of dirs) {
  const file = join(skillsDir, dir, 'SKILL.md');
  if (!existsSync(file)) {
    errors.push(`${dir}: missing SKILL.md`);
    continue;
  }
  const buf = readFileSync(file);
  if (buf.length >= 3 && buf[0] === 0xef && buf[1] === 0xbb && buf[2] === 0xbf) {
    errors.push(`${dir}: UTF-8 BOM`);
  }
  const text = buf.toString('utf8');
  if (text.includes('\uFFFD')) {
    errors.push(`${dir}: invalid UTF-8 / replacement chars`);
  }
  if (mojibakeMarkers.some((marker) => marker !== '\uFFFD' && text.includes(marker))) {
    errors.push(`${dir}: possible mojibake`);
  }

  const m = text.match(/^---\r?\n([\s\S]*?)\r?\n---(?:\r?\n|$)/);
  if (!m) {
    errors.push(`${dir}: missing or invalid frontmatter`);
    continue;
  }
  const fm = m[1];
  const name = extractFrontmatterName(fm);
  const desc = extractFrontmatterDescription(fm);

  if (!name) {
    errors.push(`${dir}: missing frontmatter name`);
  } else {
    if (name !== dir) errors.push(`${dir}: frontmatter name '${name}' does not match folder`);
    if (name.length > 64) errors.push(`${dir}: name exceeds 64 characters`);
    if (!namePattern.test(name)) {
      errors.push(`${dir}: name must be lowercase alphanumerics/hyphens, no leading/trailing/consecutive hyphens`);
    }
  }

  if (!desc) {
    errors.push(`${dir}: missing frontmatter description`);
  } else if (desc.length > 1024) {
    errors.push(`${dir}: description exceeds 1024 characters`);
  }

  const lineCount = text.split(/\r?\n/).length;
  if (lineCount > 500) {
    warnings.push(`${dir}: SKILL.md has ${lineCount} lines (>500); consider moving detail to references/`);
  }
}

if (warnings.length) {
  console.log('Agent skill warnings:');
  for (const warning of warnings) console.log(`- ${warning}`);
}

if (errors.length) {
  console.error('Agent skill validation failed:');
  for (const e of errors) console.error(`- ${e}`);
  process.exit(1);
}
console.log(`[OK] ${dirs.length} skills validated (Agent Skills spec basics)`);
