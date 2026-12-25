<#
.SYNOPSIS
Runs the full local check and prints only errors and a one-line pass/fail.

.DESCRIPTION
Runs spotlessApply, spotlessCheck, assembleDebug, lint, the Android unit tests of both modules and the iPhone
compile from the repo root. The full Gradle output goes to build/check.log. Extra arguments go to Gradle, such as --rerun-tasks after fixing local.properties.
#>
param([Parameter(ValueFromRemainingArguments)][string[]]$GradleArgs)

$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr' }
if (-not (Test-Path 'local.properties')) {
    Write-Output 'FAIL: local.properties is missing. See CLAUDE.md for the sdk.dir line.'
    exit 1
}

$log = 'build/check.log'
New-Item -ItemType Directory -Force build | Out-Null
# Windows can compile the iPhone code but not run it; the tests run in .github/workflows/ios.yml.
$tasks = 'spotlessApply spotlessCheck assembleDebug lint testDebugUnitTest :shared:testAndroidHostTest ' +
    ':shared:compileKotlinIosArm64 :shared:compileTestKotlinIosArm64 ' +
    ':shared:compileKotlinIosSimulatorArm64 :shared:compileTestKotlinIosSimulatorArm64'
# cmd keeps Gradle's stderr warnings from becoming PowerShell NativeCommandError noise.
cmd /c ".\gradlew.bat --console=plain $tasks $($GradleArgs -join ' ') > $log 2>&1"
$code = $LASTEXITCODE

if ($code -eq 0) {
    Write-Output 'PASS: local check is green.'
    exit 0
}
$errors = Select-String -Path $log -Pattern '^e: ', 'FAILED$', '^\s*> ', 'error:', 'What went wrong' |
    Select-Object -First 40 -ExpandProperty Line
$errors | ForEach-Object { Write-Output $_ }
Write-Output "FAIL: local check failed (exit $code). Full log: $log"
exit $code
