import { run } from './lib/task-runner.mjs';

run('Frontend - format check', 'pnpm', ['--filter', 'frontend', 'run', 'format:check']);
run('Frontend - lint', 'pnpm', ['--filter', 'frontend', 'lint']);
run('Frontend - typecheck', 'pnpm', ['--filter', 'frontend', 'typecheck']);
run('Frontend - unit tests (coverage)', 'pnpm', ['--filter', 'frontend', 'test', '--watch=false', '--coverage']);
run('Frontend - production build', 'pnpm', ['--filter', 'frontend', 'build']);
run('Frontend - production apiBaseUrl guard', 'node', ['scripts/check-frontend-prod-api.mjs']);
run('Contract - OpenAPI drift', 'node', ['scripts/check-openapi-drift.mjs']);

console.log('\n[OK] Frontend verification passed.');
