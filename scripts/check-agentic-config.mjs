import { existsSync, readFileSync } from 'node:fs';
import { join } from 'node:path';

const root = process.cwd();
const errors = [];
const warnings = [];

function readText(relPath) {
  const full = join(root, relPath);
  if (!existsSync(full)) {
    errors.push(`${relPath}: missing file`);
    return null;
  }
  return readFileSync(full, 'utf8');
}

function assertIncludes(relPath, text, needle, label = needle) {
  if (text == null) return;
  if (!text.includes(needle)) {
    errors.push(`${relPath}: missing ${label}`);
  }
}

function assertNotIncludes(relPath, text, needle, label = needle) {
  if (text == null) return;
  if (text.includes(needle)) {
    errors.push(`${relPath}: unexpected ${label}`);
  }
}

function assertNoBom(relPath) {
  const full = join(root, relPath);
  if (!existsSync(full)) return;
  const bytes = readFileSync(full);
  if (bytes.length >= 3 && bytes[0] === 0xef && bytes[1] === 0xbb && bytes[2] === 0xbf) {
    errors.push(`${relPath}: UTF-8 BOM detected (breaks frontmatter/parsers on some tools)`);
  }
}

for (const relPath of [
  '.gitignore',
  'AGENTS.md',
  'apps/backend/AGENTS.md',
  'apps/frontend/AGENTS.md',
  'docs/engineering/agentic-config.md',
  'opencode.json',
  '.codex/config.toml',
  'evals/agentic/golden-tasks.json',
]) {
  assertNoBom(relPath);
}

const gitignore = readText('.gitignore');
assertIncludes('.gitignore', gitignore, '.codegraph/', '.codegraph/ ignore rule');

const agents = readText('AGENTS.md');
assertIncludes('AGENTS.md', agents, '## CodeGraph', 'CodeGraph section');
assertIncludes('AGENTS.md', agents, 'codegraph explore', 'codegraph explore usage');
assertIncludes('AGENTS.md', agents, '.codegraph/', '.codegraph/ guard');

const agenticDoc = readText('docs/engineering/agentic-config.md');
assertIncludes('docs/engineering/agentic-config.md', agenticDoc, '## CodeGraph', 'CodeGraph section');
assertIncludes('docs/engineering/agentic-config.md', agenticDoc, 'codegraph init', 'codegraph init command');
assertIncludes('docs/engineering/agentic-config.md', agenticDoc, 'codegraph index', 'codegraph index command');

const opencode = readText('opencode.json');
if (opencode != null) {
  try {
    const cfg = JSON.parse(opencode);
    const codegraph = cfg?.mcp?.servers?.codegraph;
    if (!codegraph) errors.push('opencode.json: missing mcp.servers.codegraph');
    else {
      if (codegraph.enabled !== true) errors.push('opencode.json: codegraph.enabled must be true');
      const cmd = Array.isArray(codegraph.command) ? codegraph.command.join(' ') : '';
      if (!cmd.includes('codegraph')) errors.push('opencode.json: codegraph command must invoke codegraph');
      if (!cmd.includes('serve') || !cmd.includes('--mcp')) {
        errors.push('opencode.json: codegraph command must include "serve --mcp"');
      }
    }
    const instructions = Array.isArray(cfg?.instructions) ? cfg.instructions : [];
    for (const required of ['AGENTS.md', 'apps/backend/AGENTS.md', 'apps/frontend/AGENTS.md']) {
      if (!instructions.includes(required)) errors.push(`opencode.json: instructions missing ${required}`);
    }
  } catch (error) {
    errors.push(`opencode.json: invalid JSON (${error.message})`);
  }
}

const codex = readText('.codex/config.toml');
assertIncludes('.codex/config.toml', codex, '[mcp_servers.codegraph]', 'codegraph MCP section');
assertIncludes('.codex/config.toml', codex, 'command = "codegraph"', 'codegraph command');
assertIncludes('.codex/config.toml', codex, '["serve", "--mcp"]', 'codegraph serve --mcp args');
if (codex != null) {
  const codegraphBlock = codex.match(/\[mcp_servers\.codegraph\][\s\S]*?(?=\n\[mcp_servers\.|\n*$)/);
  if (!codegraphBlock || !/enabled\s*=\s*true/.test(codegraphBlock[0])) {
    errors.push('.codex/config.toml: codegraph MCP must be enabled = true');
  }
}

const goldenPath = 'evals/agentic/golden-tasks.json';
const goldenRaw = readText(goldenPath);
if (goldenRaw != null) {
  try {
    const pack = JSON.parse(goldenRaw);
    if (!Number.isInteger(pack.version) || pack.version < 1) errors.push(`${goldenPath}: version must be a positive integer`);
    if (typeof pack.purpose !== 'string' || !pack.purpose.trim()) errors.push(`${goldenPath}: purpose is required`);
    if (!Array.isArray(pack.tasks) || pack.tasks.length < 5) errors.push(`${goldenPath}: tasks must contain at least 5 entries`);
    const ids = new Set();
    for (const [index, task] of (pack.tasks ?? []).entries()) {
      const label = `${goldenPath}: tasks[${index}]`;
      if (!task || typeof task !== 'object') {
        errors.push(`${label}: must be an object`);
        continue;
      }
      for (const key of ['id', 'category', 'prompt']) {
        if (typeof task[key] !== 'string' || !task[key].trim()) errors.push(`${label}: ${key} is required`);
      }
      if (typeof task.id === 'string') {
        if (ids.has(task.id)) errors.push(`${label}: duplicate id ${task.id}`);
        ids.add(task.id);
      }
      const required = task?.rubric?.required;
      if (!Array.isArray(required) || required.length === 0 || required.some((item) => typeof item !== 'string' || !item.trim())) {
        errors.push(`${label}: rubric.required must be a non-empty string array`);
      }
    }
  } catch (error) {
    errors.push(`${goldenPath}: invalid JSON (${error.message})`);
  }
}

if (!existsSync(join(root, '.codegraph'))) {
  warnings.push('.codegraph/: index not present locally (run `codegraph init .` or `codegraph index .`); CI smoke check only validates config.');
}

if (warnings.length) {
  console.log('Agentic config smoke warnings:');
  for (const warning of warnings) console.log(`- ${warning}`);
}

if (errors.length) {
  console.error('Agentic config smoke check failed:');
  for (const error of errors) console.error(`- ${error}`);
  process.exit(1);
}

console.log('[OK] Agentic config smoke check passed');
