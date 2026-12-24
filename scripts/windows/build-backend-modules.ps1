$ErrorActionPreference = "Stop"
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "../..")).Path
Set-Location $repoRoot

function Invoke-Maven([string[]]$Arguments) {
    for ($attempt = 1; $attempt -le 5; $attempt++) {
        & mvn @Arguments
        if ($LASTEXITCODE -eq 0) { return }
        if ($attempt -eq 5) {
            throw "Maven failed after $attempt attempts: mvn $($Arguments -join ' ')"
        }
        $delay = 10 * $attempt
        Write-Warning "Maven failed; retrying in $delay seconds (attempt $attempt/5). Check the first failure for non-network errors."
        Start-Sleep -Seconds $delay
    }
}

$java = (java -version 2>&1 | Select-Object -First 1).ToString()
if ($java -notmatch '17\.') { throw "JDK 17 is required. Current Java: $java" }

if (-not (Test-Path "mom-extensions/pom.xml")) {
    throw "MOM Maven reactor pom.xml is missing. Ensure you have the latest develop source."
}

Write-Host "Testing MOM backend modules in a single Maven reactor..." -ForegroundColor Cyan
Invoke-Maven @("-B", "-U", "-Dmaven.wagon.http.retryHandler.count=5", "-f", "mom-extensions/pom.xml", "test")

Write-Host "Packaging MOM backend modules..." -ForegroundColor Cyan
Invoke-Maven @("-B", "-U", "-Dmaven.wagon.http.retryHandler.count=5", "-f", "mom-extensions/pom.xml", "-DskipTests", "package")

Write-Host "MOM standalone module reactor tests and package succeeded." -ForegroundColor Green
Write-Warning "This does NOT build the complete RuoYi Admin executable JAR or prove backend startup/login. RuoYi integration modules require the pinned host dependencies and are built separately after the host reactor is installed."
