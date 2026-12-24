$ErrorActionPreference = "Stop"

function Require-Command([string]$Name, [string]$Hint) {
    if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) {
        throw "$Name was not found. $Hint"
    }
}

Require-Command "node" "Install Node.js 22.12.0."
Require-Command "corepack" "Install Node.js 22.12.0 with Corepack."
Require-Command "java" "Install and select JDK 17."
Require-Command "mvn" "Install Apache Maven 3.9.x and add it to PATH for MOM module builds."
Require-Command "mysql" "Install MySQL 8 client and add mysql.exe to PATH."
Require-Command "bash" "Install Git for Windows with Bash and add bash.exe to PATH."
Require-Command "python3" "Install Python 3.11+ and ensure python3.exe is available in PATH."

$node = (node --version).Trim()
$java = (java -version 2>&1 | Select-Object -First 1).ToString()
$maven = (mvn -version 2>&1 | Select-Object -First 1).ToString()
$pnpm = (corepack pnpm --version 2>&1 | Select-Object -Last 1).ToString().Trim()
$python = (python3 --version 2>&1 | Select-Object -Last 1).ToString().Trim()

Write-Host "Node: $node"
Write-Host "Java: $java"
Write-Host "Maven: $maven"
Write-Host "pnpm: $pnpm"
Write-Host "Python: $python"

if ($node -ne "v22.12.0") { throw "Expected Node.js v22.12.0, got $node" }
if ($java -notmatch '17\.') { throw "Expected JDK 17, got: $java" }
if ($pnpm -ne "10.34.5") { throw "Expected pnpm 10.34.5, got $pnpm" }

if (Test-Path ".git") {
    Require-Command "git" "Install Git for Windows."
    $submodules = git submodule status --recursive
    if ($LASTEXITCODE -ne 0) { throw "Unable to read Git submodule status." }
    if ($submodules -match '(?m)^[-+U]') {
        throw "One or more Git submodules are missing or not at the pinned revision. Run: git submodule update --init --recursive"
    }
}

if (-not (Test-Path "frontend/plus-ui/package.json")) { throw "Frontend source missing: frontend/plus-ui/package.json" }
if (-not (Test-Path "framework/ruoyi-vue-plus/pom.xml")) { throw "RuoYi backend source missing: framework/ruoyi-vue-plus/pom.xml" }
if (-not (Test-Path "mom-extensions/mom-ruoyi-integration/pom.xml")) { throw "MOM backend source missing." }
if (-not (Test-Path "db/migration")) { throw "Database migrations missing." }

Write-Host "Environment and complete source checks passed." -ForegroundColor Green
