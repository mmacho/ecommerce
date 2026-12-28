import { spawnSync } from 'node:child_process';

const root = process.cwd();
const isWindows = process.platform === 'win32';

const run = (label, command, args, cwd = root) => {
  console.log(`\n> ${label}\n  $ ${[command, ...args].join(' ')}`);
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

run('Frontend - format check', 'pnpm', ['--filter', 'frontend', 'run', 'format:check']);
run('Frontend - lint', 'pnpm', ['--filter', 'frontend', 'lint']);
run('Frontend - typecheck', 'pnpm', ['--filter', 'frontend', 'typecheck']);
run('Frontend - unit tests (coverage)', 'pnpm', ['--filter', 'frontend', 'test', '--watch=false', '--coverage']);
run('Frontend - production build', 'pnpm', ['--filter', 'frontend', 'build']);
run('Frontend - production apiBaseUrl guard', 'node', ['scripts/check-frontend-prod-api.mjs']);
run('Contract - OpenAPI drift', 'node', ['scripts/check-openapi-drift.mjs']);

console.log('\n[OK] Frontend verification passed.');
