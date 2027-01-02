import { mkdirSync } from 'node:fs';
import { resolve } from 'node:path';
import { spawnSync } from 'node:child_process';

const args = process.argv.slice(2);
const mode = args[0];
const has = (name) => args.includes(name);
const value = (name, fallback) => {
  const i = args.indexOf(name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
};

const usage = 'Usage: node scripts/zap-scan.mjs <baseline|api|full> [--target URL] [--auth] [--token TOKEN] [--token-url URL] [--report-name NAME]';
if (!['baseline', 'api', 'full'].includes(mode) || has('--help')) {
  console.log(usage);
  process.exit(mode ? 0 : 2);
}

const targetDefault = {
  baseline: 'http://host.docker.internal:4200',
  api: 'http://host.docker.internal:8080/v3/api-docs',
  full: 'http://host.docker.internal:8080',
}[mode];
const target = value('--target', targetDefault);
const reportName = value('--report-name', `zap-${mode}${has('--auth') ? '-auth' : ''}.html`);
const reportsDir = resolve('.zap-reports');
mkdirSync(reportsDir, { recursive: true });

async function getToken() {
  const explicit = value('--token', '');
  if (explicit) return explicit;
  const tokenUrl = value('--token-url', 'http://localhost:8080/api/e2e/auth/token');
  const res = await fetch(tokenUrl, {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ email: 'admin@shopstack.dev', role: 'ADMIN' }),
  });
  if (!res.ok) {
    throw new Error(`Token request failed (${res.status}). Start backend with SHOPSTACK_E2E_AUTH_ENABLED=true and SEED_DEMO_DATA=true. URL: ${tokenUrl}`);
  }
  const body = await res.json();
  const token = body.accessToken || body.token;
  if (!token) throw new Error('Token response missing accessToken/token');
  return token;
}

const dockerArgs = ['run', '--rm', '-t', '-v', `${reportsDir}:/zap/wrk/:rw`, 'ghcr.io/zaproxy/zaproxy:stable'];
const zapArgs = [];

if (mode === 'baseline') {
  zapArgs.push('zap-baseline.py', '-t', target, '-r', reportName, '-I');
} else if (mode === 'api') {
  zapArgs.push('zap-api-scan.py', '-t', target, '-f', 'openapi', '-r', reportName, '-I');
} else {
  zapArgs.push('zap-full-scan.py', '-t', target, '-r', reportName, '-I');
}

if (has('--auth')) {
  const token = await getToken();
  const z = [
    '-config replacer.full_list(0).description=authbearer',
    '-config replacer.full_list(0).enabled=true',
    '-config replacer.full_list(0).matchtype=REQ_HEADER',
    '-config replacer.full_list(0).matchstr=Authorization',
    '-config replacer.full_list(0).regex=false',
    `-config replacer.full_list(0).replacement=Bearer ${token}`,
  ].join(' ');
  zapArgs.push('-z', z);
}

console.log(`[zap] mode=${mode} target=${target}${has('--auth') ? ' auth=enabled' : ''}`);
console.log(`[zap] report=.zap-reports/${reportName}`);
const result = spawnSync('docker', [...dockerArgs, ...zapArgs], { stdio: 'inherit', shell: false });
if (result.error) {
  console.error(result.error.message);
  process.exit(1);
}
process.exit(result.status ?? 1);