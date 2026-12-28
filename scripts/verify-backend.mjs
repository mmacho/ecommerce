import { join } from 'node:path';
import { isWindows, root, run } from './lib/task-runner.mjs';

run('Skills - frontmatter/structure validation', 'node', ['scripts/validate-skills.mjs']);
run(
  'Backend - format, static analysis, Modulith, Testcontainers, coverage, SpotBugs/PMD',
  isWindows ? 'mvnw.cmd' : './mvnw',
  ['-B', '-ntp', 'test-compile', 'spotless:check', 'checkstyle:check', 'verify'],
  join(root, 'apps', 'backend'),
);

console.log('\n[OK] Backend verification passed.');
