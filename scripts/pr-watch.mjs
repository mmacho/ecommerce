import { execSync } from 'node:child_process';

const args = process.argv.slice(2);
const prArg = args.find((a) => !a.startsWith('--'));
const showLogs = args.includes('--logs');

function sh(cmd) {
  return execSync(cmd, { encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'] }).trim();
}

function trySh(cmd) {
  try {
    return { ok: true, out: sh(cmd) };
  } catch (e) {
    return { ok: false, out: (e.stdout || e.stderr || String(e)).trim() };
  }
}

const pr = prArg || sh('gh pr view --json number -q .number');
console.log(`[pr-watch] PR #${pr}`);

const watch = trySh(`gh pr checks ${pr} --watch --interval 15`);
console.log(watch.out);
if (watch.ok) {
  console.log('[pr-watch] All checks passed.');
  process.exit(0);
}

const checksJson = trySh(`gh pr checks ${pr} --json name,state,link,bucket`);
if (checksJson.ok) {
  const checks = JSON.parse(checksJson.out);
  const failed = checks.filter((c) => c.bucket === 'fail');
  console.log(`\n[pr-watch] Failed checks: ${failed.length}`);
  for (const c of failed) {
    console.log(`- ${c.name}: ${c.link}`);
  }
  if (showLogs) {
    for (const c of failed) {
      const m = String(c.link).match(/\/runs\/(\d+)/);
      if (!m) continue;
      console.log(`\n[pr-watch] logs for ${c.name} (run ${m[1]})`);
      const logs = trySh(`gh run view ${m[1]} --log-failed`);
      console.log(logs.out.split(/\r?\n/).slice(-120).join('\n'));
    }
  }
}
process.exit(1);
