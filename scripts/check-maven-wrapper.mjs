import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { root } from './lib/task-runner.mjs';

const wrapperDir = join(root, 'apps', 'backend', '.mvn', 'wrapper');
const propsPath = join(wrapperDir, 'maven-wrapper.properties');
const mvnwPath = join(root, 'apps', 'backend', 'mvnw');
const mvnwCmdPath = join(root, 'apps', 'backend', 'mvnw.cmd');

function fail(message) {
  console.error(`[FAIL] ${message}`);
  process.exitCode = 1;
}

const props = readFileSync(propsPath, 'utf8').replace(/^\uFEFF/, '');
const version = props.match(/^wrapperVersion\s*=\s*(.+)$/m)?.[1]?.trim();
const distributionUrl = props.match(/^distributionUrl\s*=\s*(.+)$/m)?.[1]?.trim();

if (!version) fail('maven-wrapper.properties: missing wrapperVersion');
if (!distributionUrl) fail('maven-wrapper.properties: missing distributionUrl');

const distMatch = distributionUrl?.match(/\/apache-maven-([^/]+)-bin\.zip$/);
if (!distMatch) {
  fail(`maven-wrapper.properties: distributionUrl must point to apache-maven-<version>-bin.zip (got: ${distributionUrl ?? 'missing'})`);
}

const mavenVersion = distMatch?.[1];
if (mavenVersion && !/^\d+\.\d+\.\d+(?:[.-][A-Za-z0-9]+)*$/.test(mavenVersion)) {
  fail(`maven-wrapper.properties: unexpected Maven distribution version "${mavenVersion}"`);
}

for (const [name, path] of [['mvnw', mvnwPath], ['mvnw.cmd', mvnwCmdPath]]) {
  const content = readFileSync(path, 'utf8');
  if (version && !content.includes(`Apache Maven Wrapper startup batch script, version ${version}`)) {
    fail(`${name}: script version does not match wrapperVersion=${version}`);
  }
}

if (process.exitCode) {
  process.exit(process.exitCode);
}

console.log(`✔ Maven wrapper aligned (wrapper ${version}, maven ${mavenVersion})`);
