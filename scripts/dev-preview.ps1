param(
    [ValidateSet("start", "restart", "stop", "status")]
    [string]$Action = "start",
    [switch]$Start,
    [switch]$Restart,
    [switch]$Stop,
    [int]$BackendPort = 8080,
    [int]$FrontendPort = 3000
)

$ErrorActionPreference = "Stop"
if ($Start) { $Action = "start" }
if ($Restart) { $Action = "restart" }
if ($Stop) { $Action = "stop" }

$RepoRoot = Split-Path -Parent $PSScriptRoot
$BackendDir = Join-Path $RepoRoot "backend"
$FrontendDir = Join-Path $RepoRoot "frontend"

function Get-ListeningPids {
    param([int]$Port)
    $conns = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    if (-not $conns) {
        return @()
    }
    return @($conns | Select-Object -ExpandProperty OwningProcess -Unique | Where-Object { $_ -gt 0 })
}

function Stop-PortListeners {
    param([int]$Port)
    $pids = Get-ListeningPids -Port $Port
    foreach ($procId in $pids) {
        Write-Host "[PREVIEW] Stopping process PID $procId on port $Port..." -ForegroundColor Yellow
        Stop-Process -Id $procId -Force -ErrorAction SilentlyContinue
    }
    if ($pids.Count -gt 0) {
        Start-Sleep -Seconds 2
    }
}

function Start-EncodedWindow {
    param(
        [string]$Title,
        [string]$WorkDir,
        [string]$CommandBody
    )
    $fullCmd = "`$Host.UI.RawUI.WindowTitle = '$Title'; Set-Location '$WorkDir'; $CommandBody"
    $encoded = [Convert]::ToBase64String([System.Text.Encoding]::Unicode.GetBytes($fullCmd))
    Start-Process -FilePath "powershell.exe" -ArgumentList @("-NoExit", "-NoProfile", "-ExecutionPolicy", "Bypass", "-EncodedCommand", $encoded) -WorkingDirectory $WorkDir | Out-Null
}

switch ($Action) {
    "status" {
        $bPids = Get-ListeningPids -Port $BackendPort
        $fPids = Get-ListeningPids -Port $FrontendPort
        Write-Host "[PREVIEW] Backend :$BackendPort -> $(if ($bPids.Count) { "LISTENING (PID $($bPids -join ', '))" } else { 'STOPPED' })"
        Write-Host "[PREVIEW] Frontend :$FrontendPort -> $(if ($fPids.Count) { "LISTENING (PID $($fPids -join ', '))" } else { 'STOPPED' })"
    }
    "stop" {
        Stop-PortListeners -Port $FrontendPort
        Stop-PortListeners -Port $BackendPort
        Write-Host "[PREVIEW] Da dung Preview (:Backend $BackendPort, :Frontend $FrontendPort)." -ForegroundColor Green
    }
    "restart" {
        Stop-PortListeners -Port $FrontendPort
        Stop-PortListeners -Port $BackendPort
        Start-EncodedWindow -Title "SIMMEN API :$BackendPort" -WorkDir $BackendDir -CommandBody "`$env:SERVER_PORT = '$BackendPort'; .\mvnw.cmd spring-boot:run"
        Start-EncodedWindow -Title "SIMMEN WEB :$FrontendPort" -WorkDir $FrontendDir -CommandBody "`$env:PORT = '$FrontendPort'; `$env:BACKEND_INTERNAL_URL = 'http://localhost:$BackendPort'; npm run dev -- -p $FrontendPort"
        Write-Host "[PREVIEW] Da restart Preview: http://localhost:$FrontendPort (API -> http://localhost:$BackendPort)" -ForegroundColor Green
    }
    "start" {
        if ((Get-ListeningPids -Port $BackendPort).Count -eq 0) {
            Start-EncodedWindow -Title "SIMMEN API :$BackendPort" -WorkDir $BackendDir -CommandBody "`$env:SERVER_PORT = '$BackendPort'; .\mvnw.cmd spring-boot:run"
            Write-Host "[PREVIEW] Khoi dong Backend :$BackendPort..." -ForegroundColor Green
        } else {
            Write-Host "[PREVIEW] Backend :$BackendPort dang chay (giu nguyen)." -ForegroundColor Cyan
        }
        if ((Get-ListeningPids -Port $FrontendPort).Count -eq 0) {
            Start-EncodedWindow -Title "SIMMEN WEB :$FrontendPort" -WorkDir $FrontendDir -CommandBody "`$env:PORT = '$FrontendPort'; `$env:BACKEND_INTERNAL_URL = 'http://localhost:$BackendPort'; npm run dev -- -p $FrontendPort"
            Write-Host "[PREVIEW] Khoi dong Frontend :$FrontendPort..." -ForegroundColor Green
        } else {
            Write-Host "[PREVIEW] Frontend :$FrontendPort dang chay (giu nguyen)." -ForegroundColor Cyan
        }
    }
}
