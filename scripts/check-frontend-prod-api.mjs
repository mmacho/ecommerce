import { readFileSync } from 'node:fs';
import { join } from 'node:path';

const root = process.cwd();
const file = join(root, 'apps', 'frontend', 'src', 'environments', 'environment.production.ts');
const src = readFileSync(file, 'utf8');

const match = src.match(/apiBaseUrl\s*:\s*'([^']*)'/);
if (!match) {
  console.error(`[FAIL] Could not find apiBaseUrl in ${file}`);
  process.exit(1);
}

const value = match[1].trim();
const isHttps = /^https:\/\/[^\s]+$/i.test(value);
const isRelative = value.startsWith('/') && !value.startsWith('//');
const isLocal = /localhost|127\.0\.0\.1|0\.0\.0\.0/i.test(value);

if (isLocal) {
  console.error(`[FAIL] Frontend production apiBaseUrl points to local host: ${value}`);
  process.exit(1);
}
if (value === '') {
  console.log('[OK] Frontend production apiBaseUrl uses same-origin requests (Vercel /api rewrite expected).');
  process.exit(0);
}
if (!isHttps && !isRelative) {
  console.error(`[FAIL] Frontend production apiBaseUrl must be https://..., a same-origin relative path, or empty when /api is proxied same-origin: ${value}`);
  process.exit(1);
}

console.log(`[OK] Frontend production apiBaseUrl looks safe: ${value}`);
