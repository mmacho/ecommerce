#!/usr/bin/env bash
set -euo pipefail

# Fix ownership for mounted caches (volumes may be root-owned on first create)
if command -v sudo >/dev/null 2>&1; then
  sudo mkdir -p /home/vscode/.local/bin /home/vscode/.m2 /home/vscode/.local/share/pnpm /home/vscode/.config/opencode /home/vscode/.local/share/opencode /home/vscode/.opencode /home/vscode/.config/gh /home/vscode/.config/vercel /home/vscode/.config/neonctl
  sudo chown -R "$(id -u):$(id -g)" /home/vscode/.local /home/vscode/.m2 /home/vscode/.config /home/vscode/.opencode 2>/dev/null || true
else
  mkdir -p /home/vscode/.local/bin /home/vscode/.m2 /home/vscode/.local/share/pnpm /home/vscode/.config/opencode /home/vscode/.local/share/opencode /home/vscode/.opencode /home/vscode/.config/gh /home/vscode/.config/vercel /home/vscode/.config/neonctl
fi

echo "==> Tool versions"
java -version || true
node --version
pnpm --version || true
docker --version || true

# Ensure pnpm is available (node feature installs it, but keep fallback)
if ! command -v pnpm >/dev/null 2>&1; then
  corepack enable
  corepack prepare pnpm@12.30.1 --activate
fi

echo "==> Installing JS dependencies"
pnpm install --frozen-lockfile

echo "==> Making Maven wrapper executable"
chmod +x apps/backend/mvnw || true

echo "==> Warming Maven dependencies (offline-safe skip if no network cache)"
(cd apps/backend && ./mvnw -B -ntp -q -DskipTests dependency:go-offline) || echo "Maven warm-up skipped (will download on first build)."

echo "==> Installing OpenCode (if missing)"
if ! command -v opencode >/dev/null 2>&1; then
  curl -fsSL https://opencode.ai/install | bash || echo "OpenCode install skipped (install manually)."
fi

echo "==> Installing optional CLIs (best effort)"
export PATH="$HOME/.local/bin:$HOME/.opencode/bin:$PATH"
if ! command -v vercel >/dev/null 2>&1; then
  npm install -g vercel@latest >/dev/null 2>&1 || pnpm add -g vercel@latest >/dev/null 2>&1 || echo "Vercel CLI install skipped."
fi
if ! command -v neonctl >/dev/null 2>&1; then
  npm install -g neonctl@latest >/dev/null 2>&1 || pnpm add -g neonctl@latest >/dev/null 2>&1 || echo "Neon CLI install skipped."
fi
if ! command -v codegraph >/dev/null 2>&1; then
  curl -fsSL https://raw.githubusercontent.com/colbymchenry/codegraph/main/install.sh | bash || echo "CodeGraph install skipped (install manually)."
fi

echo "==> Devcontainer ready"
echo "Run: pnpm verify"
echo "Run: opencode  (config persisted in /home/vscode/.config/opencode volume)"
