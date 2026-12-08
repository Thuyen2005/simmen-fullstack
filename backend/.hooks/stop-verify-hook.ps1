$ErrorActionPreference = "SilentlyContinue"
$rawInput = [Console]::In.ReadToEnd()

if (-not [string]::IsNullOrWhiteSpace($rawInput)) {
    try {
        $payload = $rawInput | ConvertFrom-Json
        if ($payload.continuationActive -eq $true -or $payload.terminationReason -ne "NO_TOOL_CALL") {
            Write-Output "{}"
            exit 0
        }
    } catch {
        Write-Output "{}"
        exit 0
    }
}

$verifyScript = Join-Path $PSScriptRoot "verify-spring.ps1"
$output = & powershell.exe -NoProfile -ExecutionPolicy Bypass -File $verifyScript 2>&1
if ($LASTEXITCODE -eq 0) {
    Write-Output "{}"
    exit 0
} else {
    $msg = @{
        decision = "continue"
        reason = "Verification hook (.hooks/verify-spring.ps1) failed. Run .\mvnw.cmd test, inspect the errors, and fix them before completing the task."
    } | ConvertTo-Json -Compress
    Write-Output $msg
    exit 0
}
