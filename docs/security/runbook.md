# Security / Supply Chain Runbook

## Repository settings (GitHub)

- Enable **Secret scanning** and **Push protection** in repository settings.
- Enable **Dependabot alerts** and security updates (recommended).
- Keep CodeQL and Gitleaks workflows required for protected branches.

## CI gates

- `codeql.yml`: static analysis for Java.
- `gitleaks.yml`: secret scanning in git history/changes.
- `sbom-sca.yml`: generates CycloneDX SBOM (`apps/backend/target/bom.json`) and scans with Trivy.

## Vulnerability policy

- CI fails on **HIGH/CRITICAL** vulnerabilities (ignore unfixed as configured in workflow).
- Temporary allowlist only with: owner, justification, expiry date, and tracking issue.
- Remove allowlist entries when fixed/upgraded.

## Local checks

```bash
cd apps/backend
./mvnw -B -ntp verify
./mvnw -B -ntp -Plocal-sbom verify
./mvnw -B -ntp -Plocal-owasp dependency-check:check
```

`local-owasp` uses `apps/backend/owasp-suppressions.xml` only for narrow, justified suppressions (confirmed false positives or no upstream fix yet). Each suppression must include rationale and be reviewed/removed on dependency upgrades.
