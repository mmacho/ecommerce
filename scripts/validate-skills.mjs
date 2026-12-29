import { existsSync, readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

const root = process.cwd();
const skillsDir = join(root, '.agents', 'skills');
const dirs = readdirSync(skillsDir, { withFileTypes: true })
  .filter((d) => d.isDirectory())
  .map((d) => d.name)
  .sort();
const errors = [];
const mojibakeMarkers = ['\uFFFD', 'Ã', 'Â', 'â€', 'ðŸ'];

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
  const m = text.match(/^---\r?\n([\s\S]*?)\r?\n---/);
  if (!m) {
    errors.push(`${dir}: missing frontmatter`);
    continue;
  }
  const fm = m[1];
  const name = fm.match(/^name:\s*(.+)$/m)?.[1]?.trim();
  const desc = fm.match(/^description:\s*(.+)$/m)?.[1]?.trim();
  if (!name) errors.push(`${dir}: missing frontmatter name`);
  if (!desc) errors.push(`${dir}: missing frontmatter description`);
  if (name && name !== dir) errors.push(`${dir}: frontmatter name '${name}' does not match folder`);
}

if (errors.length) {
  console.error('Skill validation failed:');
  for (const e of errors) console.error(`- ${e}`);
  process.exit(1);
}
console.log(`[OK] ${dirs.length} skills validated`);
