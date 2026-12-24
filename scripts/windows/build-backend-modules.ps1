param(
    [int]$MaxAttempts = 4
)
$ErrorActionPreference = "Stop"
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "../..")).Path
Set-Location $repoRoot

function Invoke-Maven([string[]]$Arguments) {
    for ($attempt = 1; $attempt -le $MaxAttempts; $attempt++) {
        & mvn @Arguments
        if ($LASTEXITCODE -eq 0) { return }
        if ($attempt -eq $MaxAttempts) {
            throw "Maven failed after $MaxAttempts attempts: mvn $($Arguments -join ' ')"
        }
        $delay = 10 * $attempt
        Write-Warning "Maven failed (often transient repository throttling). Retrying in $delay seconds, attempt $attempt/$MaxAttempts."
        Start-Sleep -Seconds $delay
    }
}

$java = (java -version 2>&1 | Select-Object -First 1).ToString()
if ($java -notmatch '17\.') { throw "JDK 17 is required. Current Java: $java" }

$modules = @(
    @{ Pom = "mom-extensions/mom-license/pom.xml"; Goal = "test" },
    @{ Pom = "mom-extensions/mom-platform-security/pom.xml"; Goal = "test" },
    @{ Pom = "mom-extensions/mom-manufacturing-core/pom.xml"; Goal = "test" },
    @{ Pom = "mom-extensions/mom-manufacturing-core/pom.xml"; Goal = "-DskipTests install" },
    @{ Pom = "mom-extensions/mom-manufacturing-persistence/pom.xml"; Goal = "test" },
    @{ Pom = "mom-extensions/mom-platform-security/pom.xml"; Goal = "-DskipTests install" },
    @{ Pom = "mom-extensions/mom-manufacturing-persistence/pom.xml"; Goal = "-DskipTests install" },
    @{ Pom = "mom-extensions/mom-manufacturing-api/pom.xml"; Goal = "test" },
    @{ Pom = "mom-extensions/mom-manufacturing-api/pom.xml"; Goal = "-DskipTests install" }
)

foreach ($module in $modules) {
    Write-Host "Building $($module.Pom) $($module.Goal)" -ForegroundColor Cyan
    $args = @("-B", "-U", "-Dmaven.wagon.http.retryHandler.count=5", "-f", $module.Pom) + ($module.Goal -split ' ')
    Invoke-Maven $args
}

Write-Host "MOM standalone modules compiled and tested." -ForegroundColor Green
Write-Warning "This does NOT build the complete RuoYi Admin executable JAR or prove backend startup/login. The full host remains a separate Java 17 release gate."
