<#
.SYNOPSIS
Waits for every check on a PR's latest commit to pass, then squash-merges it into a feature branch and deletes its
head branch. Refuses a PR with a check that failed, was cancelled, timed out, is missing or is still running after
the wait, and any PR whose base is main.

.DESCRIPTION
The permission rule in .claude/settings.json allows only this script, so builders can merge into feature
branches without a prompt while every merge to main still needs Justin's OK. See the ship-pr skill for which
sign-offs a PR needs first. scripts/test-merge-feature-pr.ps1 tests it against sample gh output.
#>
param([Parameter(Mandatory)][int]$Pr, [int]$WaitMinutes = 60)

$ErrorActionPreference = 'Stop'
# A skipped job is one whose condition turned it off. A job skipped because an earlier one failed or was
# cancelled is caught by that earlier job.
$passing = 'success', 'skipped', 'neutral'

function Stop-Merge([string]$Reason) {
    Write-Output "FAIL: $Reason"
    exit 1
}

function Read-Api([string]$Path) {
    $json = gh api "repos/{owner}/{repo}/$Path"
    if ($LASTEXITCODE -eq 0) { $json | ConvertFrom-Json }
}

function New-Problem([bool]$IsFinal, [string]$Text) { [pscustomobject]@{ IsFinal = $IsFinal; Text = $Text } }

# Everything that stops this commit from merging. A problem that isn't final may clear up by waiting.
function Get-Problems([string]$Sha, [string[]]$Required) {
    $runs = Read-Api "actions/runs?head_sha=$Sha&per_page=100"
    $checks = Read-Api "commits/$Sha/check-runs?per_page=100"
    $statuses = Read-Api "commits/$Sha/status?per_page=100"
    if (-not ($runs -and $checks -and $statuses)) { return New-Problem $false "GitHub didn't return the checks" }

    if ($runs.total_count -gt 100 -or $checks.total_count -gt 100 -or $statuses.total_count -gt 100) {
        New-Problem $true 'there are more than 100 checks, and this script reads only the first 100'
    }
    # A queued workflow may have no check runs yet, so the workflows are judged as well as their jobs.
    foreach ($name in $Required) {
        $found = @($runs.workflow_runs | Where-Object { $_.name -eq $name })
        if (-not $found) { New-Problem $false "the $name workflow has not run on this commit" }
        foreach ($run in $found) {
            if ($run.conclusion -in 'skipped', 'neutral') { New-Problem $true "the $name workflow was skipped" }
        }
    }
    foreach ($run in $runs.workflow_runs) {
        $label = "workflow $($run.name) (run $($run.id))"
        if ($run.status -ne 'completed') { New-Problem $false "$label is $($run.status)" }
        elseif ($run.conclusion -notin $passing) { New-Problem $true "$label ended as $($run.conclusion)" }
    }
    foreach ($check in $checks.check_runs) {
        if ($check.status -ne 'completed') { New-Problem $false "check '$($check.name)' is $($check.status)" }
        elseif ($check.conclusion -notin $passing) {
            New-Problem $true "check '$($check.name)' ended as $($check.conclusion)"
        }
    }
    foreach ($status in $statuses.statuses) {
        if ($status.state -eq 'pending') { New-Problem $false "status '$($status.context)' is pending" }
        elseif ($status.state -ne 'success') { New-Problem $true "status '$($status.context)' is $($status.state)" }
    }
}

$info = gh pr view $Pr --json baseRefName,headRefName,headRefOid,state | ConvertFrom-Json
if ($info.state -ne 'OPEN') { Stop-Merge "PR $Pr is $($info.state)." }
if ($info.baseRefName -in 'main', 'master') {
    Stop-Merge "PR $Pr targets $($info.baseRefName). Merges to main need Justin's explicit OK."
}

# The workflows that must have run. Update this list when a workflow is added, renamed or retriggered.
$required = @('Build')
$iosBranch = '^claude/ios($|-)'
if ($info.baseRefName -match $iosBranch -or $info.headRefName -match $iosBranch) {
    # The iOS workflow runs on pushes to these branches, not on pull requests.
    if ($info.headRefName -notmatch $iosBranch) {
        Stop-Merge "the iOS workflow never runs on $($info.headRefName). Name the branch claude/ios-<topic>."
    }
    $required += 'iOS'
}

# A PR merged before its CI finished turned the seed inventory feature branch red (PR 63), and `gh pr checks`
# exits 0 for cancelled checks, which let PR 136 merge without its iPhone tests.
$deadline = (Get-Date).AddMinutes($WaitMinutes)
while ($true) {
    $problems = @(Get-Problems $info.headRefOid $required)
    if (-not $problems) { break }
    $hasFinal = @($problems | Where-Object { $_.IsFinal }).Count -gt 0
    if ($hasFinal -or (Get-Date) -ge $deadline) {
        $list = ($problems | ForEach-Object { "  - $($_.Text)" }) -join "`n"
        $lead = if ($hasFinal) { 'has checks that did not pass' } else { "isn't ready after $WaitMinutes minutes" }
        Stop-Merge "PR $Pr $lead. Fix or re-run them (gh run rerun <run> --failed), then try again.`n$list"
    }
    Start-Sleep -Seconds 30
}

# --match-head-commit stops the merge if someone pushed after these checks ran.
gh pr merge $Pr --squash --delete-branch --match-head-commit $info.headRefOid
if ($LASTEXITCODE -ne 0) { Write-Output "FAIL: gh pr merge exited $LASTEXITCODE."; exit $LASTEXITCODE }
if (git ls-remote --heads origin $info.headRefName) { git push origin --delete $info.headRefName }
Write-Output "PASS: merged PR $Pr into $($info.baseRefName) and deleted $($info.headRefName)."
