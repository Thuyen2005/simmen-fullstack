param(
    [int]$Port = 8080,
    [switch]$Install,
    [string]$LocalBin = "D:\SIMMAN\tools\cloudflared.exe"
)

$ErrorActionPreference = "Stop"
$DownloadUrl = "https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-windows-amd64.exe"

$cloudflaredBin = $null
$sysCmd = Get-Command "cloudflared" -ErrorAction SilentlyContinue
if ($sysCmd) {
    $cloudflaredBin = $sysCmd.Source
} elseif (Test-Path $LocalBin) {
    $cloudflaredBin = $LocalBin
}

if (-not $cloudflaredBin) {
    if ($Install) {
        $binDir = Split-Path -Parent $LocalBin
        if (-not (Test-Path $binDir)) {
            New-Item -ItemType Directory -Path $binDir -Force | Out-Null
        }
        Write-Host "[INSTALL] Dang tai cloudflared chinh thuc tu GitHub ve $LocalBin..." -ForegroundColor Cyan
        Invoke-WebRequest -Uri $DownloadUrl -OutFile $LocalBin -UseBasicParsing
        $cloudflaredBin = $LocalBin
        Write-Host "[INSTALL] Tai xong: $cloudflaredBin" -ForegroundColor Green
    } else {
        Write-Host "[ERROR] Chua tim thay cloudflared. Chay lai voi co -Install de tu tai ve:" -ForegroundColor Red
        Write-Host "  .\scripts\share-preview-free.ps1 -Install" -ForegroundColor Yellow
        exit 1
    }
}

$listening = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
if (-not $listening) {
    Write-Host "[WARN] Chua thay server nao lang nghe tren http://localhost:$Port." -ForegroundColor Yellow
    Write-Host "       Hay chay '.\scripts\sync-preview.ps1 -Start' de bat web preview truoc khi mo link." -ForegroundColor Yellow
}

Write-Host "[TUNNEL] Dang mo Cloudflare Quick Tunnel cho http://localhost:$Port (Nhan Ctrl+C de tat)..." -ForegroundColor Cyan
& $cloudflaredBin tunnel --url "http://localhost:$Port"
