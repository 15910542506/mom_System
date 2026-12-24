$ErrorActionPreference = "Stop"
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "../..")).Path
$overlayRoot = Join-Path $repoRoot "frontend/mom-ui/src"
$frontendRoot = Join-Path $repoRoot "frontend/plus-ui/src"
if (-not (Test-Path (Join-Path $overlayRoot "api/mom/master.ts"))) { throw "MOM frontend overlay is incomplete." }
New-Item -ItemType Directory -Force -Path (Join-Path $frontendRoot "api/mom"), (Join-Path $frontendRoot "views/mom") | Out-Null
Copy-Item -Path (Join-Path $overlayRoot "api/mom/*") -Destination (Join-Path $frontendRoot "api/mom") -Recurse -Force
Copy-Item -Path (Join-Path $overlayRoot "views/mom/*") -Destination (Join-Path $frontendRoot "views/mom") -Recurse -Force
Write-Host "MOM frontend overlay applied." -ForegroundColor Green
Set-Location (Join-Path $repoRoot "frontend/plus-ui")

if (-not (Test-Path "package.json")) { throw "Frontend package.json not found. Ensure the complete source bundle was extracted." }
if (-not (Test-Path "pnpm-lock.yaml")) { throw "pnpm-lock.yaml not found." }

corepack pnpm install --frozen-lockfile
if ($LASTEXITCODE -ne 0) { throw "Frontend dependency installation failed." }

# The pinned upstream gzip plugin scans dist after bundle close and fails on clean Vite 8 builds.
# Nginx/deployment handles HTTP compression; disable only the upstream build-time hook.
$env:VITE_BUILD_COMPRESS = ""
corepack pnpm build
if ($LASTEXITCODE -ne 0) { throw "Frontend production build failed." }

if (-not (Test-Path "dist/index.html")) { throw "Build finished without dist/index.html." }
Write-Host "Frontend build succeeded: $((Resolve-Path dist).Path)" -ForegroundColor Green
