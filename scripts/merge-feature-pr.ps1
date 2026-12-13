<#
.SYNOPSIS
Waits for a PR's CI, then squash-merges it into a feature branch and deletes its head branch. Refuses a red PR or
any PR whose base is main.

.DESCRIPTION
The permission rule in .claude/settings.json allows only this script, so builders can merge into feature
branches without a prompt while every merge to main still needs Justin's OK. See the ship-pr skill for which
sign-offs a PR needs first.
#>
param([Parameter(Mandatory)][int]$Pr)

$ErrorActionPreference = 'Stop'
$info = gh pr view $Pr --json baseRefName,headRefName,state | ConvertFrom-Json
if ($info.state -ne 'OPEN') { Write-Output "FAIL: PR $Pr is $($info.state)."; exit 1 }
if ($info.baseRefName -in 'main', 'master') {
    Write-Output "FAIL: PR $Pr targets $($info.baseRefName). Merges to main need Justin's explicit OK."
    exit 1
}
# A PR merged before its CI finished turned the seed inventory feature branch red (PR 63).
gh pr checks $Pr --watch --fail-fast | Out-Null
if ($LASTEXITCODE -ne 0) { Write-Output "FAIL: PR $Pr's checks are not green. Fix them before merging."; exit 1 }
gh pr merge $Pr --squash --delete-branch
if ($LASTEXITCODE -ne 0) { Write-Output "FAIL: gh pr merge exited $LASTEXITCODE."; exit $LASTEXITCODE }
if (git ls-remote --heads origin $info.headRefName) { git push origin --delete $info.headRefName }
Write-Output "PASS: merged PR $Pr into $($info.baseRefName) and deleted $($info.headRefName)."
