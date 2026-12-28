import { spawnSync } from 'node:child_process';
import { join } from 'node:path';

const root = process.cwd();
const isWindows = process.platform === 'win32';
const commandWord = (arg) => {
  if (!/[\s"]/u.test(arg)) {
    return arg;
  }
  return '"' + arg.replaceAll('"', '\\"') + '"';
};

/**
 * Runs the backend harness (Spotless, Checkstyle, Modulith, Testcontainers, JaCoCo, SpotBugs/PMD),
 * the frontend harness (format, lint, typecheck, unit tests with coverage, build) and the OpenAPI
 * drift check. E2E is opt-in because it needs the full stack: RUN_E2E=true pnpm verify
 */
const run = (label, command, args, cwd = root) => {
  const rendered = [command, ...args].map(commandWord).join(' ');
  console.log(`\n> ${label}\n  $ ${rendered}`);
  const result = spawnSync(command, args, { cwd, stdio: 'inherit', shell: isWindows });
  if (result.error) {
    console.error(`[FAIL] ${label} failed to start: ${result.error.message}`);
    process.exit(1);
  }
  if (result.status !== 0) {
    console.error(`[FAIL] ${label} failed with exit code ${result.status ?? 'unknown'}`);
    process.exit(result.status ?? 1);
  }
};

run('Skills - frontmatter/structure validation', 'node', ['scripts/validate-skills.mjs']);

run(
  'Backend - format, static analysis, Modulith, Testcontainers, coverage, SpotBugs/PMD',
  isWindows ? 'mvnw.cmd' : './mvnw',
  ['-B', '-ntp', 'test-compile', 'spotless:check', 'checkstyle:check', 'verify'],
  join(root, 'apps', 'backend'),
);

run('Frontend - format check', 'pnpm', ['--filter', 'frontend', 'run', 'format:check']);
run('Frontend - lint', 'pnpm', ['--filter', 'frontend', 'lint']);
run('Frontend - typecheck', 'pnpm', ['--filter', 'frontend', 'typecheck']);
run('Frontend - unit tests (coverage)', 'pnpm', [
  '--filter',
  'frontend',
  'test',
  '--watch=false',
  '--coverage',
]);
run('Frontend - production build', 'pnpm', ['--filter', 'frontend', 'build']);
run('Frontend - production apiBaseUrl guard', 'node', ['scripts/check-frontend-prod-api.mjs']);
run('Contract - OpenAPI drift', 'node', ['scripts/check-openapi-drift.mjs']);

if (process.env.RUN_E2E === 'true') {
  run('E2E - Playwright', 'pnpm', ['--filter', '@shopstack/e2e', 'test']);
} else {
  console.log('\n[skip] E2E (set RUN_E2E=true to run Playwright flows).');
}

console.log('\n[OK] Everything is green.');
