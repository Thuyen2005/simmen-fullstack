param(
    [ValidateSet("start", "stop", "status")]
    [string]$Action = "status",
    [int]$BackendPort = 8081,
    [int]$FrontendPort = 3001,
    [int]$TimeoutSeconds = 120
)

$ErrorActionPreference = "Stop"

if ($BackendPort -eq 8080 -or $FrontendPort -eq 3000) {
    throw "CHOT 4 VIOLATION: Cam tuyet doi dung vao cong Preview 8080 hoac 3000 trong script E2E!"
}

$RepoRoot = Split-Path -Parent $PSScriptRoot
$BackendDir = Join-Path $RepoRoot "backend"
$FrontendDir = Join-Path $RepoRoot "frontend"
$PidFile = Join-Path $RepoRoot ".e2e-pids.json"
$LogDir = Join-Path $RepoRoot ".e2e-logs"

function Get-ListeningPids {
    param([int]$Port)
    $conns = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    if (-not $conns) {
        return @()
    }
    return @($conns | Select-Object -ExpandProperty OwningProcess -Unique | Where-Object { $_ -gt 0 })
}

function Stop-ProcessTree {
    param([int]$RootPid)
    if ($RootPid -le 0) { return }
    & taskkill.exe /PID $RootPid /T /F 2>$null | Out-Null
}

function Stop-E2EServers {
    if (Test-Path $PidFile) {
        try {
            $state = Get-Content -Raw $PidFile | ConvertFrom-Json
            if ($state.backendPid) { Stop-ProcessTree -RootPid ([int]$state.backendPid) }
            if ($state.frontendPid) { Stop-ProcessTree -RootPid ([int]$state.frontendPid) }
        } catch {
            Write-Warning "Khong doc duoc $PidFile, tiep tuc don theo cong."
        }
        Remove-Item -Force $PidFile -ErrorAction SilentlyContinue
    }
    foreach ($p in @($FrontendPort, $BackendPort)) {
        foreach ($listenPid in (Get-ListeningPids -Port $p)) {
            Stop-ProcessTree -RootPid $listenPid
        }
    }
    Start-Sleep -Seconds 1
}

function Wait-HttpOk {
    param(
        [string]$Url,
        [int]$MaxWaitSeconds,
        [int]$WatchPid,
        [string]$Label
    )
    $deadline = (Get-Date).AddSeconds($MaxWaitSeconds)
    while ((Get-Date) -lt $deadline) {
        $proc = Get-Process -Id $WatchPid -ErrorAction SilentlyContinue
        if (-not $proc) {
            throw "$Label process (PID $WatchPid) thoat som truoc khi san sang tai $Url"
        }
        try {
            $resp = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 15
            if ($resp.StatusCode -ge 200 -and $resp.StatusCode -lt 400) {
                return
            }
        } catch {
            Start-Sleep -Milliseconds 1000
        }
    }
    throw "Het thoi gian cho $Label ($MaxWaitSeconds s) tai $Url"
}

switch ($Action) {
    "status" {
        $bPids = Get-ListeningPids -Port $BackendPort
        $fPids = Get-ListeningPids -Port $FrontendPort
        Write-Host "[E2E] Backend :$BackendPort -> $(if ($bPids.Count) { "LISTENING (PID $($bPids -join ', '))" } else { 'STOPPED' })"
        Write-Host "[E2E] Frontend :$FrontendPort -> $(if ($fPids.Count) { "LISTENING (PID $($fPids -join ', '))" } else { 'STOPPED' })"
    }
    "stop" {
        Stop-E2EServers
        $bRem = Get-ListeningPids -Port $BackendPort
        $fRem = Get-ListeningPids -Port $FrontendPort
        if ($bRem.Count -gt 0 -or $fRem.Count -gt 0) {
            throw "Van con tien trinh lang nghe tren cong E2E (:8081=$($bRem -join ','), :3001=$($fRem -join ','))."
        }
        Write-Host "[E2E] Da tat sach Backend :$BackendPort va Frontend :$FrontendPort." -ForegroundColor Green
    }
    "start" {
        Stop-E2EServers
        New-Item -ItemType Directory -Force -Path $LogDir | Out-Null

        $bOut = Join-Path $LogDir "backend-$BackendPort.out.log"
        $bErr = Join-Path $LogDir "backend-$BackendPort.err.log"
        $fOut = Join-Path $LogDir "frontend-$FrontendPort.out.log"
        $fErr = Join-Path $LogDir "frontend-$FrontendPort.err.log"

        $bCmd = "Set-Location '$BackendDir'; `$env:SERVER_PORT = '$BackendPort'; `$env:MAIL_ENABLED = 'false'; .\mvnw.cmd spring-boot:run"
        $bEnc = [Convert]::ToBase64String([System.Text.Encoding]::Unicode.GetBytes($bCmd))
        $bProc = Start-Process -FilePath "powershell.exe" -ArgumentList @("-NoProfile", "-ExecutionPolicy", "Bypass", "-EncodedCommand", $bEnc) -WorkingDirectory $BackendDir -WindowStyle Hidden -RedirectStandardOutput $bOut -RedirectStandardError $bErr -PassThru

        $fCmd = "Set-Location '$FrontendDir'; `$env:PORT = '$FrontendPort'; `$env:NEXT_DIST_DIR = '.next-e2e'; `$env:BACKEND_INTERNAL_URL = 'http://localhost:$BackendPort'; npx next dev -p $FrontendPort"
        $fEnc = [Convert]::ToBase64String([System.Text.Encoding]::Unicode.GetBytes($fCmd))
        $fProc = Start-Process -FilePath "powershell.exe" -ArgumentList @("-NoProfile", "-ExecutionPolicy", "Bypass", "-EncodedCommand", $fEnc) -WorkingDirectory $FrontendDir -WindowStyle Hidden -RedirectStandardOutput $fOut -RedirectStandardError $fErr -PassThru

        @{
            backendPid = $bProc.Id
            frontendPid = $fProc.Id
            backendPort = $BackendPort
            frontendPort = $FrontendPort
            startedAt = (Get-Date).ToString("o")
        } | ConvertTo-Json | Set-Content -Path $PidFile -Encoding UTF8

        try {
            Write-Host "[E2E] Dang cho Backend :$BackendPort..." -ForegroundColor Cyan
            Wait-HttpOk -Url "http://localhost:$BackendPort/actuator/health" -MaxWaitSeconds $TimeoutSeconds -WatchPid $bProc.Id -Label "Backend :$BackendPort"
            Write-Host "[E2E] Dang cho Frontend :$FrontendPort..." -ForegroundColor Cyan
            Wait-HttpOk -Url "http://localhost:$FrontendPort/" -MaxWaitSeconds $TimeoutSeconds -WatchPid $fProc.Id -Label "Frontend :$FrontendPort"
            Write-Host "[E2E] San sang: Frontend http://localhost:$FrontendPort -> API http://localhost:$BackendPort" -ForegroundColor Green
        } catch {
            Stop-E2EServers
            throw
        }
    }
}
