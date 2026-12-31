import { existsSync, writeFileSync } from 'node:fs';
import { resolve } from 'node:path';

const file = resolve('.devcontainer/devcontainer.env');
if (!existsSync(file)) {
  writeFileSync(file, '# Local devcontainer secrets (not committed)\n', 'utf8');
  console.log('Created .devcontainer/devcontainer.env');
}
