import { execSync } from "node:child_process";
import { existsSync, readFileSync } from "node:fs";
import path from "node:path";

const repoRoot = process.cwd();
const jacocoCsv = path.join(repoRoot, "apps", "backend", "target", "site", "jacoco", "jacoco.csv");
const baseRef = process.env.COVERAGE_BASE_REF || "origin/main";
const minLine = Number(process.env.CHANGED_COVERAGE_MIN_LINE || "80");
const minBranch = Number(process.env.CHANGED_COVERAGE_MIN_BRANCH || "0");

function sh(cmd) {
  return execSync(cmd, { cwd: repoRoot, encoding: "utf8", stdio: ["ignore", "pipe", "pipe"] }).trim();
}

function changedJavaClasses() {
  let diff = "";
  const attempts = [
    `git diff --name-only ${baseRef}...HEAD -- apps/backend/src/main/java`,
    `git diff --name-only origin/main...HEAD -- apps/backend/src/main/java`,
    `git diff --name-only main...HEAD -- apps/backend/src/main/java`,
  ];
  let resolved = false;
  for (const cmd of attempts) {
    try {
      diff = sh(cmd);
      resolved = true;
      break;
    } catch {
      // try next
    }
  }
  if (!resolved) {
    try {
      diff = sh(`git diff --name-only HEAD~1...HEAD -- apps/backend/src/main/java`);
    } catch {
      diff = "";
    }
  }
  return diff
    .split(/\r?\n/)
    .map((s) => s.trim())
    .filter((s) => s.endsWith(".java"))
    .map((s) => s.replace(/^apps\/backend\/src\/main\/java\//, "").replace(/\.java$/, "").replaceAll("/", "."));
}

function parseCsv(text) {
  const [headerLine, ...lines] = text.split(/\r?\n/).filter(Boolean);
  const headers = headerLine.split(",");
  return lines.map((line) => {
    const cols = line.split(",");
    const row = {};
    headers.forEach((h, i) => (row[h] = cols[i] ?? ""));
    return row;
  });
}

function pct(covered, missed) {
  const total = covered + missed;
  return total === 0 ? 100 : (covered / total) * 100;
}

if (!existsSync(jacocoCsv)) {
  console.error(`[FAIL] Missing JaCoCo CSV: ${jacocoCsv}. Run backend verify first.`);
  process.exit(1);
}

const changed = changedJavaClasses();
if (changed.length === 0) {
  console.log("[OK] No changed backend main Java classes; skipping changed-code coverage check.");
  process.exit(0);
}

const rows = parseCsv(readFileSync(jacocoCsv, "utf8"));
const byClass = new Map(rows.map((r) => [`${r.PACKAGE}.${r.CLASS}`, r]));

const failures = [];
const checked = [];
for (const className of changed) {
  const sourcePath = path.join(repoRoot, "apps", "backend", "src", "main", "java", ...className.split("."));
  const sourceFile = `${sourcePath}.java`;
  if (!existsSync(sourceFile)) continue; // deleted/renamed
  const row = byClass.get(className);
  if (!row) continue; // not in jacoco report
  const linePct = pct(Number(row.LINE_COVERED), Number(row.LINE_MISSED));
  const branchCovered = Number(row.BRANCH_COVERED);
  const branchMissed = Number(row.BRANCH_MISSED);
  const branchPct = pct(branchCovered, branchMissed);
  checked.push({ className, linePct, branchPct, branchTotal: branchCovered + branchMissed });
  if (linePct + 1e-9 < minLine || (minBranch > 0 && branchCovered + branchMissed > 0 && branchPct + 1e-9 < minBranch)) {
    failures.push({ className, linePct, branchPct, branchTotal: branchCovered + branchMissed });
  }
}

for (const c of checked) {
  const branch = c.branchTotal > 0 ? ` branch ${c.branchPct.toFixed(1)}%` : " branch n/a";
  console.log(`  - ${c.className}: line ${c.linePct.toFixed(1)}%${branch}`);
}

if (failures.length > 0) {
  console.error(`\n[FAIL] Changed backend classes below coverage threshold (line>=${minLine}%, branch>=${minBranch}% when present):`);
  for (const f of failures) {
    const branch = f.branchTotal > 0 ? ` branch ${f.branchPct.toFixed(1)}%` : " branch n/a";
    console.error(`  - ${f.className}: line ${f.linePct.toFixed(1)}%${branch}`);
  }
  process.exit(1);
}

console.log(`[OK] Changed backend class coverage meets threshold (line>=${minLine}%, branch>=${minBranch}% when present).`);
