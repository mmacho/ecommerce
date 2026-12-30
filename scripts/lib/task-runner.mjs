import { spawnSync } from 'node:child_process';

export const root = process.cwd();
export const isWindows = process.platform === 'win32';

const commandWord = (arg) => {
  if (!/[\s"]/u.test(arg)) {
    return arg;
  }
  return '"' + arg.replaceAll('"', '\\"') + '"';
};

export const run = (label, command, args, cwd = root) => {
  const rendered = [command, ...args].map(commandWord).join(' ');
  console.log(`\n> ${label}\n  $ ${rendered}`);
  // On Windows shell:true is needed for .cmd tools, but passing args with shell triggers DEP0190.
  const result = isWindows
    ? spawnSync(rendered, { cwd, stdio: 'inherit', shell: true })
    : spawnSync(command, args, { cwd, stdio: 'inherit', shell: false });
  if (result.error) {
    console.error(`[FAIL] ${label} failed to start: ${result.error.message}`);
    process.exit(1);
  }
  if (result.status !== 0) {
    console.error(`[FAIL] ${label} failed with exit code ${result.status ?? 'unknown'}`);
    process.exit(result.status ?? 1);
  }
};
