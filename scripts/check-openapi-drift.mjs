#!/usr/bin/env node
/**
 * Fails when the generated Angular client no longer matches the committed OpenAPI contract.
 *
 * The contract (apps/backend/openapi.json) is produced by the backend contract test. Regenerate
 * the client with: pnpm --filter frontend gen:api
 */
import { execFileSync } from 'node:child_process';
import { mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = dirname(dirname(fileURLToPath(import.meta.url)));
const committed = join(root, 'apps', 'frontend', 'src', 'app', 'core', 'api', 'schema.d.ts');
const tempDir = mkdtempSync(join(tmpdir(), 'shopstack-openapi-'));
const generated = join(tempDir, 'schema.d.ts');

const normalize = (value) => value.replace(/\r\n/g, '\n').trimEnd();

function quote(arg) {
  return /[\s"]/u.test(arg) ? `"${arg.replaceAll('"', '\\"')}"` : arg;
}

try {
  const args = [
    '--filter',
    'frontend',
    'exec',
    'openapi-typescript',
    '../backend/openapi.json',
    '-o',
    generated,
  ];
  // On Windows .cmd/.ps1 shims need a shell; pass a single command string to avoid DEP0190.
  if (process.platform === 'win32') {
    execFileSync(['pnpm', ...args].map(quote).join(' '), [], {
      cwd: root,
      stdio: 'inherit',
      shell: true,
    });
  } else {
    execFileSync('pnpm', args, { cwd: root, stdio: 'inherit' });
  }

  if (normalize(readFileSync(committed, 'utf8')) !== normalize(readFileSync(generated, 'utf8'))) {
    console.error(
      '\n✖ OpenAPI drift detected: src/app/core/api/schema.d.ts is stale.\n' +
        '  Run: pnpm --filter frontend gen:api\n' +
        '  (and refresh apps/backend/openapi.json from the backend contract test first)',
    );
    process.exit(1);
  }

  console.log('✔ OpenAPI client matches apps/backend/openapi.json');
} finally {
  rmSync(tempDir, { recursive: true, force: true });
}
