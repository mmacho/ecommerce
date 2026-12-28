import { spawnSync } from 'node:child_process';
import { join } from 'node:path';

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

run('Skills - frontmatter/structure validation', 'node', ['scripts/validate-skills.mjs']);
run(
  'Backend - format, static analysis, Modulith, Testcontainers, coverage, SpotBugs/PMD',
  isWindows ? 'mvnw.cmd' : './mvnw',
  ['-B', '-ntp', 'test-compile', 'spotless:check', 'checkstyle:check', 'verify'],
  join(root, 'apps', 'backend'),
);

console.log('\n[OK] Backend verification passed.');
