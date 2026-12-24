$ErrorActionPreference = "Stop"
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "../..")).Path
Set-Location (Join-Path $repoRoot "frontend/plus-ui")

if (-not (Test-Path "package.json")) { throw "Frontend package.json not found. Ensure the complete source bundle was extracted." }
if (-not (Test-Path "pnpm-lock.yaml")) { throw "pnpm-lock.yaml not found." }

corepack pnpm install --frozen-lockfile
if ($LASTEXITCODE -ne 0) { throw "Frontend dependency installation failed." }

corepack pnpm build
if ($LASTEXITCODE -ne 0) { throw "Frontend production build failed." }

if (-not (Test-Path "dist/index.html")) { throw "Build finished without dist/index.html." }
Write-Host "Frontend build succeeded: $((Resolve-Path dist).Path)" -ForegroundColor Green
