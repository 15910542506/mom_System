$ErrorActionPreference = "Stop"
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "../..")).Path
Set-Location $repoRoot

function Invoke-Checked([string]$Command, [string[]]$Arguments) {
    & $Command @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Command failed ($LASTEXITCODE): $Command $($Arguments -join ' ')"
    }
}

$java = (java -version 2>&1 | Select-Object -First 1).ToString()
if ($java -notmatch '17\.') { throw "JDK 17 is required. Current Java: $java" }
if (-not (Test-Path "framework/ruoyi-vue-plus/ruoyi-admin/pom.xml")) {
    throw "RuoYi submodule is missing. Initialize/extract the complete recursive source bundle first."
}
if (-not (Get-Command bash -ErrorAction SilentlyContinue)) {
    throw "Git for Windows Bash is required to apply the pinned upstream Java 17 compatibility patch."
}
if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
    throw "Git for Windows is required to prepare the pinned SnailJob 2.0.2 client source."
}

Write-Host "Applying reproducible Java 17 compatibility patch and MOM Admin wiring..." -ForegroundColor Cyan
Invoke-Checked "bash" @("./scripts/apply-java17-upstream-patches.sh")

$snailJob = Join-Path $repoRoot ".ci/snail-job"
if (-not (Test-Path (Join-Path $snailJob ".git"))) {
    New-Item -ItemType Directory -Force -Path (Split-Path $snailJob) | Out-Null
    Invoke-Checked "git" @("clone", "https://github.com/aizuda/snail-job.git", $snailJob)
}
Invoke-Checked "git" @("-C", $snailJob, "checkout", "cacc2b698c1880552d4b0c3582b44713dc350566")

Write-Host "Installing Java 17 SnailJob client dependency required by the RuoYi scheduler..." -ForegroundColor Cyan
Push-Location $snailJob
try {
    Invoke-Checked "mvn" @("-B", "-U", "-Djava.version=17", "-Dmaven.compiler.source=17", "-Dmaven.compiler.target=17", "-pl", "snail-job-client-starter", "-am", "-DskipTests", "install")
} finally { Pop-Location }

$hostRoot = Join-Path $repoRoot "framework/ruoyi-vue-plus"
$mvnw = Join-Path $hostRoot "mvnw.cmd"
if (-not (Test-Path $mvnw)) { throw "RuoYi Maven Wrapper is missing: $mvnw" }

Write-Host "Installing RuoYi host dependencies required by MOM..." -ForegroundColor Cyan
Push-Location $hostRoot
try {
    Invoke-Checked $mvnw @("-B", "-U", "-Djava.version=17", "-pl", "ruoyi-common/ruoyi-common-satoken,ruoyi-common/ruoyi-common-mybatis,ruoyi-modules/ruoyi-system,ruoyi-modules/ruoyi-job,ruoyi-modules/ruoyi-workflow", "-am", "-DskipTests", "install")
} finally { Pop-Location }

Write-Host "Installing MOM runtime integration..." -ForegroundColor Cyan
Invoke-Checked "mvn" @("-B", "-U", "-f", "mom-extensions/pom.xml", "-Pruoyi-integration", "-DskipTests", "install")

Write-Host "Packaging complete RuoYi Admin executable on Java 17..." -ForegroundColor Cyan
Push-Location $hostRoot
try {
    Invoke-Checked $mvnw @("-B", "-U", "-Djava.version=17", "-pl", "ruoyi-admin", "-am", "-DskipTests", "package")
} finally { Pop-Location }

$jar = Join-Path $hostRoot "ruoyi-admin/target/ruoyi-admin.jar"
if (-not (Test-Path $jar)) { throw "Expected executable JAR was not produced: $jar" }
$entries = (& jar tf $jar) -join "`n"
if ($LASTEXITCODE -ne 0) { throw "Unable to inspect executable JAR." }
if ($entries -notmatch "BOOT-INF/lib/mom-ruoyi-integration-") {
    throw "MOM RuoYi integration is missing from the executable JAR."
}
if ($entries -match "BOOT-INF/lib/(ruoyi-ai-|.*snail-ai)") {
    throw "Snail AI / ruoyi-ai unexpectedly remains in the Java 17 executable."
}

Write-Host "Java 17 RuoYi Admin package verified: $jar" -ForegroundColor Green
Write-Warning "Snail AI Agent/chat capabilities are intentionally unavailable in this Java 17 runtime. Upstream source and submodule commits remain intact."
