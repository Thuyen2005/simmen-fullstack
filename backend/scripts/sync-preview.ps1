param(
    [string]$PreviewDir = "D:\SIMMAN\SIMMEN_PREVIEW",
    [string]$Ref = "main",
    [int]$Port = 8080,
    [switch]$Start,
    [switch]$Restart
)

$ErrorActionPreference = "Stop"
$RepoDir = Split-Path -Parent $PSScriptRoot

$targetHash = (& git -C $RepoDir rev-parse --verify $Ref 2>$null).Trim()
if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($targetHash)) {
    throw "Khong resolve duoc git ref '$Ref' trong $RepoDir"
}

if (-not (Test-Path $PreviewDir)) {
    Write-Host "[SYNC] Tao git worktree preview tai $PreviewDir (@ $targetHash)..." -ForegroundColor Cyan
    & git -C $RepoDir worktree add --detach $PreviewDir $targetHash
    if ($LASTEXITCODE -ne 0) {
        throw "Tao worktree $PreviewDir that bai."
    }
} else {
    $gitMarker = Join-Path $PreviewDir ".git"
    if (-not (Test-Path $gitMarker)) {
        throw "$PreviewDir da ton tai nhung khong phai git worktree hop le."
    }
    Write-Host "[SYNC] Cap nhat $PreviewDir sang $Ref ($targetHash)..." -ForegroundColor Cyan
    & git -C $PreviewDir checkout --detach $targetHash
    if ($LASTEXITCODE -ne 0) {
        throw "Cap nhat worktree $PreviewDir sang $targetHash that bai."
    }
}

$srcEnv = Join-Path $RepoDir ".env.properties"
$dstEnv = Join-Path $PreviewDir ".env.properties"
if (Test-Path $srcEnv) {
    Copy-Item -Path $srcEnv -Destination $dstEnv -Force
    Write-Host "[SYNC] Da dong bo .env.properties sang $PreviewDir" -ForegroundColor Green
} else {
    Write-Host "[WARN] Khong thay $srcEnv; bo qua copy .env.properties." -ForegroundColor Yellow
}

function Get-ListeningPids {
    param([int]$ListenPort)
    $conns = Get-NetTCPConnection -LocalPort $ListenPort -State Listen -ErrorAction SilentlyContinue
    if (-not $conns) {
        return @()
    }
    return @($conns | Select-Object -ExpandProperty OwningProcess -Unique | Where-Object { $_ -gt 0 })
}

function Start-PreviewServer {
    param(
        [string]$WorkDir,
        [int]$ListenPort
    )
    # Use SERVER_PORT env var + -EncodedCommand to avoid Windows argument-quoting bugs
    # (PowerShell 5.1 splits unquoted "-Dspring-boot.run.arguments=..." at the dot).
    $cmd = "`$Host.UI.RawUI.WindowTitle = 'SIMMEN PREVIEW :$ListenPort'; Set-Location '$WorkDir'; `$env:SERVER_PORT = '$ListenPort'; .\mvnw.cmd spring-boot:run"
    $encoded = [Convert]::ToBase64String([System.Text.Encoding]::Unicode.GetBytes($cmd))
    Start-Process -FilePath "powershell.exe" -ArgumentList @("-NoExit", "-NoProfile", "-ExecutionPolicy", "Bypass", "-EncodedCommand", $encoded) -WorkingDirectory $WorkDir | Out-Null
    Write-Host "[PREVIEW] Da mo cua so server moi cho $WorkDir tren http://localhost:$ListenPort" -ForegroundColor Green
}

$pids = Get-ListeningPids -ListenPort $Port

if ($Restart) {
    if ($pids.Count -gt 0) {
        foreach ($procId in $pids) {
            Write-Host "[PREVIEW] Dung tien trinh cu tren cong $Port (PID $procId)..." -ForegroundColor Yellow
            Stop-Process -Id $procId -Force -ErrorAction SilentlyContinue
        }
        Start-Sleep -Seconds 2
    }
    Start-PreviewServer -WorkDir $PreviewDir -ListenPort $Port
} elseif ($Start) {
    if ($pids.Count -gt 0) {
        Write-Host "[PREVIEW] Cong $Port dang chay (PID: $($pids -join ', ')). Giu nguyen, khong tat. Dung -Restart neu muon nap ban moi." -ForegroundColor Yellow
    } else {
        Start-PreviewServer -WorkDir $PreviewDir -ListenPort $Port
    }
} else {
    Write-Host "[OK] Da dong bo $PreviewDir -> $Ref ($targetHash)." -ForegroundColor Green
    if ($pids.Count -gt 0) {
        Write-Host "[INFO] Cong $Port dang co tien trinh lang nghe (PID: $($pids -join ', '))." -ForegroundColor Cyan
    } else {
        Write-Host "[INFO] Cong $Port hien dang trong." -ForegroundColor Cyan
    }
    Write-Host "[HINT] Chay '.\scripts\sync-preview.ps1 -Start' hoac '.\scripts\sync-preview.ps1 -Restart' de xem tai http://localhost:$Port" -ForegroundColor Gray
}
