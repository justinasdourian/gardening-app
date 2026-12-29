# Tests scripts/merge-feature-pr.ps1 against sample gh output, with stand-ins for gh and git, so nothing is
# merged and nothing reaches GitHub. CI runs it on Windows PowerShell, which is what the Lenovo uses.
$ErrorActionPreference = 'Stop'

function gh {
    $global:LASTEXITCODE = 0
    if ($args[0] -eq 'api') {
        if ($global:fake.apiFails) { $global:LASTEXITCODE = 1; return }
        if ($args[1] -like '*/actions/runs*') { $items = @($global:fake.runs); $key = 'workflow_runs' }
        elseif ($args[1] -like '*/check-runs*') { $items = @($global:fake.checks); $key = 'check_runs' }
        else { $items = @($global:fake.statuses); $key = 'statuses' }
        return @{ total_count = $items.Count; $key = $items } | ConvertTo-Json -Depth 5
    }
    if ($args[1] -eq 'view') { return $global:fake.pr | ConvertTo-Json }
    $global:fake.merged = $true
}
function git { $global:LASTEXITCODE = 0 }

function Run([string]$Name, [string]$Conclusion, [string]$Status = 'completed') {
    @{ id = 1; name = $Name; status = $Status; conclusion = $Conclusion }
}

# A green iOS build PR. Each case below changes one thing about it.
function New-Fake {
    @{
        pr = @{ state = 'OPEN'; baseRefName = 'claude/ios'; headRefName = 'claude/ios-dates'; headRefOid = '3e0ad98' }
        runs = @((Run 'Build' 'success'), (Run 'iOS' 'success'))
        checks = @(
            (Run 'docs' 'success'), (Run 'assemble' 'success'),
            (Run 'iPhone 17, iOS 26.4' 'success'), (Run 'iPhone SE (3rd generation), iOS 18' 'success')
        )
        statuses = @()
        apiFails = $false
        merged = $false
    }
}

$failures = 0
function Test-Case([string]$Title, [bool]$Merges, [string]$Says, [scriptblock]$Change) {
    $global:fake = New-Fake
    & $Change
    $output = (& "$PSScriptRoot/merge-feature-pr.ps1" -Pr 1 -WaitMinutes 0) -join "`n"
    if ($global:fake.merged -eq $Merges -and $output.Contains($Says)) { Write-Host "ok    $Title" }
    else { Write-Host "FAIL  $Title`n$output"; $script:failures++ }
}

Test-Case 'all checks pass' $true 'PASS' {}
# The check results GitHub holds for PR 136's last commit: no runner ever picked up the iPhone jobs.
Test-Case 'PR 136: iPhone jobs cancelled' $false "'iPhone 17, iOS 26.4' ended as cancelled" {
    $fake.runs[1] = Run 'iOS' 'failure'
    $fake.checks[2] = Run 'iPhone 17, iOS 26.4' 'cancelled'
    $fake.checks[3] = Run 'iPhone SE (3rd generation), iOS 18' 'cancelled'
}
Test-Case 'a job failed' $false "'assemble' ended as failure" { $fake.checks[1] = Run 'assemble' 'failure' }
Test-Case 'a job timed out' $false 'ended as timed_out' { $fake.checks[1] = Run 'assemble' 'timed_out' }
Test-Case 'a workflow was cancelled before its jobs' $false 'ended as cancelled' { $fake.runs[1] = Run 'iOS' 'cancelled' }
Test-Case 'a job is still running' $false "'assemble' is in_progress" {
    $fake.checks[1] = Run 'assemble' $null 'in_progress'
}
Test-Case 'a workflow is still queued' $false 'is queued' { $fake.runs[1] = Run 'iOS' $null 'queued' }
Test-Case 'iOS never ran' $false 'the iOS workflow has not run' { $fake.runs = @(Run 'Build' 'success') }
Test-Case 'nothing ran' $false 'the Build workflow has not run' { $fake.runs = @(); $fake.checks = @() }
Test-Case 'a skipped job passes' $true 'PASS' { $fake.checks[1] = Run 'assemble' 'skipped' }
Test-Case 'a skipped required workflow does not' $false 'was skipped' { $fake.runs[1] = Run 'iOS' 'skipped' }
Test-Case 'a failed commit status' $false "'lint' is failure" {
    $fake.statuses = @(@{ context = 'lint'; state = 'failure' })
}
Test-Case 'GitHub does not answer' $false "didn't return the checks" { $fake.apiFails = $true }
Test-Case 'iOS PR from a branch iOS skips' $false 'never runs on' { $fake.pr.headRefName = 'claude/dates' }
Test-Case 'Android feature PR needs no iOS run' $true 'PASS' {
    $fake.pr.baseRefName = 'claude/feature'
    $fake.pr.headRefName = 'claude/feature-ui'
    $fake.runs = @(Run 'Build' 'success')
}
Test-Case 'base is main' $false 'targets main' { $fake.pr.baseRefName = 'main' }

if ($failures) { Write-Host "FAIL: $failures case(s)."; exit 1 }
Write-Host 'PASS'
exit 0
