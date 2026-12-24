#!/usr/bin/env node
/**
 * Single deterministic gate for the whole monorepo.
 *
 * Runs the backend harness (Spotless, Checkstyle, Modulith, Testcontainers), the frontend harness
 * (lint, typecheck, unit tests, build) and the OpenAPI drift check. E2E is opt-in because it needs
 * the full stack: RUN_E2E=true pnpm verify
 */
import { spawnSync } from 'node:child_process';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = dirname(dirname(fileURLToPath(import.meta.url)));
const isWindows = process.platform === 'win32';

function quote(arg) {
  return /[\s"]/u.test(arg) ? `"${arg.replaceAll('"', '\\"')}"` : arg;
}

function run(label, command, args, cwd = root) {
  console.log(`\n▶ ${label}`);
  console.log(`  $ ${command} ${args.join(' ')}`);
  // On Windows .cmd/.ps1 shims need a shell; pass a single command string to avoid DEP0190.
  const result = isWindows
    ? spawnSync([command, ...args].map(quote).join(' '), [], {
        cwd,
        stdio: 'inherit',
        shell: true,
      })
    : spawnSync(command, args, { cwd, stdio: 'inherit', shell: false });
  if (result.error) {
    console.error(result.error);
    process.exit(1);
  }
  if (result.status !== 0) {
    console.error(`\n✖ ${label} failed with exit code ${result.status}`);
    process.exit(result.status ?? 1);
  }
}

run(
  'Backend · format, static analysis, Modulith, Testcontainers, coverage, SpotBugs',
  isWindows ? 'mvnw.cmd' : './mvnw',
  ['-B', '-ntp', 'test-compile', 'spotless:check', 'checkstyle:check', 'verify'],
  join(root, 'apps', 'backend'),
);

run('Frontend · format check', 'pnpm', ['--filter', 'frontend', 'run', 'format:check']);
run('Frontend · lint', 'pnpm', ['--filter', 'frontend', 'lint']);
run('Frontend · typecheck', 'pnpm', ['--filter', 'frontend', 'typecheck']);
run('Frontend · unit tests', 'pnpm', ['--filter', 'frontend', 'exec', 'ng', 'test', '--watch=false']);
run('Frontend · production build', 'pnpm', ['--filter', 'frontend', 'build']);
run('Contract · OpenAPI drift', process.execPath, [join(root, 'scripts', 'check-openapi-drift.mjs')]);

if (process.env.RUN_E2E === 'true') {
  run('E2E · Playwright', 'pnpm', ['--filter', '@shopstack/e2e', 'test']);
}

console.log('\n✔ Everything is green.');
