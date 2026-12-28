import { execFileSync } from 'node:child_process';
import { existsSync, mkdtempSync, readFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = dirname(dirname(fileURLToPath(import.meta.url)));
const committedSchema = join(root, 'apps', 'frontend', 'src', 'app', 'core', 'api', 'schema.d.ts');
const committedOpenApi = join(root, 'apps', 'backend', 'openapi.json');
const snapshotOpenApi = join(root, 'apps', 'backend', 'target', 'openapi.json');
const tempDir = mkdtempSync(join(tmpdir(), 'shopstack-openapi-'));
const generated = join(tempDir, 'schema.d.ts');

const normalize = (value) => value.replace(/\r\n/g, '\n').trimEnd();

function normalizeOpenApiForComparison(jsonText) {
  const doc = JSON.parse(jsonText);
  if (Array.isArray(doc.servers)) {
    doc.servers = doc.servers.map((s) => {
      if (s && typeof s.url === 'string') {
        return { ...s, url: s.url.replace(/^http:\/\/localhost:\d+$/u, 'http://localhost') };
      }
      return s;
    });
  }
  return JSON.stringify(doc);
}

function quote(arg) {
  return /[\s"]/u.test(arg) ? `"${arg.replaceAll('"', '\\"')}"` : arg;
}

try {
  if (existsSync(snapshotOpenApi)) {
    const committed = normalizeOpenApiForComparison(readFileSync(committedOpenApi, 'utf8'));
    const snapshot = normalizeOpenApiForComparison(readFileSync(snapshotOpenApi, 'utf8'));
    if (committed !== snapshot) {
      console.error(
        '\n✖ OpenAPI drift detected: apps/backend/openapi.json is stale vs backend target/openapi.json.\n' +
          '  Refresh the committed contract from the backend contract test output (target/openapi.json),\n' +
          '  then run: pnpm --filter frontend gen:api',
      );
      process.exit(1);
    }
  } else {
    console.warn('[warn] Skipping openapi.json snapshot comparison (apps/backend/target/openapi.json not found).');
  }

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

  if (normalize(readFileSync(committedSchema, 'utf8')) !== normalize(readFileSync(generated, 'utf8'))) {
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
