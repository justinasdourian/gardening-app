# Creates the key that signs Heirloom releases and gives it to GitHub Actions. Run it once.
# The key folder, alias (garden-patch) and GARDEN_PATCH_KEY_PASSWORD keep the old name on purpose: renaming them would
# mean re-exporting the key into Actions secrets for no user benefit.
# Running it again reuses the existing key and uploads it again. Needs a signed-in GitHub CLI (gh).
$ErrorActionPreference = 'Stop'

$repo = 'justinasdourian/gardening-app'
$folder = Join-Path $env:USERPROFILE 'GardenPatch-signing'
$keystore = Join-Path $folder 'garden-patch-release.keystore'
$javaHome = if ($env:JAVA_HOME) { $env:JAVA_HOME } else { 'C:\Program Files\Android\Android Studio\jbr' }
$keytool = Join-Path $javaHome 'bin\keytool.exe'

function Read-Password([string] $prompt) {
    $secure = Read-Host $prompt -AsSecureString
    [System.Net.NetworkCredential]::new('', $secure).Password
}

$isNew = -not (Test-Path $keystore)
if ($isNew) {
    Write-Host 'Choose a password for the release key: 12 or more letters, digits or symbols.'
    Write-Host 'A password manager is the best place to make and keep it.'
    $password = Read-Password 'Password'
    if ($password -cnotmatch '^[\x20-\x7E]{12,}$') { throw 'Use at least 12 plain keyboard characters.' }
    if ($password -cne (Read-Password 'Password again')) { throw 'The passwords did not match.' }
} else {
    Write-Host "Reusing the key in $keystore"
    $password = Read-Password 'Password for this key'
}

try {
    # The password goes through an environment variable and stdin, never a command line.
    $env:GARDEN_PATCH_KEY_PASSWORD = $password
    if ($isNew) {
        New-Item -ItemType Directory -Force $folder | Out-Null
        & $keytool -genkeypair -keystore $keystore -storetype PKCS12 -alias garden-patch -keyalg RSA -keysize 4096 `
            -validity 10000 -dname 'CN=Garden Patch' -storepass:env GARDEN_PATCH_KEY_PASSWORD
    } else {
        & $keytool -list -keystore $keystore -alias garden-patch -storepass:env GARDEN_PATCH_KEY_PASSWORD | Out-Null
    }
    if ($LASTEXITCODE -ne 0) { throw 'keytool failed. Nothing was uploaded.' }

    $OutputEncoding = [System.Text.UTF8Encoding]::new($false)
    [Convert]::ToBase64String([IO.File]::ReadAllBytes($keystore)) | gh secret set RELEASE_KEYSTORE_BASE64 --repo $repo
    if ($LASTEXITCODE -ne 0) { throw 'Could not upload the key to GitHub.' }
    $password | gh secret set RELEASE_KEYSTORE_PASSWORD --repo $repo
    if ($LASTEXITCODE -ne 0) { throw 'Could not upload the password to GitHub.' }
} finally {
    Remove-Item Env:GARDEN_PATCH_KEY_PASSWORD -ErrorAction SilentlyContinue
}

Write-Host ''
Write-Host 'Done. Now back up BOTH of these somewhere safe, away from this computer:'
Write-Host "  1. The key file: $keystore"
Write-Host '  2. Its password'
Write-Host 'Without them, a new version cannot install over an old one.'
