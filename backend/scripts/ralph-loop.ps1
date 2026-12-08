param(
    [ValidateSet("gemini", "claude", "codex")]
    [string]$Agent = "gemini",
    [int]$MaxLoops = 6,
    [int]$MaxMinutes = 180,
    [switch]$AutoPush,
    [switch]$AllowNewRound,
    [int]$SleepSeconds = 8
)

$ErrorActionPreference = "Stop"
$RepoDir = Split-Path -Parent $PSScriptRoot
$RoadmapPath = Join-Path $RepoDir "ROADMAP.md"
$HandoffPath = Join-Path $RepoDir "HANDOFF.md"
$NeedsHumanPath = Join-Path $RepoDir "docs\NEEDS_HUMAN.md"
$LogPath = Join-Path $PSScriptRoot "ralph-loop.log"

function Write-Log {
    param([string]$Message)
    $ts = (Get-Date).ToString("yyyy-MM-dd HH:mm:ss")
    Add-Content -Path $LogPath -Value "[$ts] $Message" -Encoding UTF8
}

function Send-LoopAlert {
    param(
        [string]$Title,
        [string]$Message
    )
    Write-Host ""
    Write-Host "============================================================" -ForegroundColor Yellow
    Write-Host "[ALERT] $Title" -ForegroundColor Yellow
    Write-Host $Message -ForegroundColor White
    Write-Host "============================================================" -ForegroundColor Yellow
    Write-Log "ALERT [$Title]: $Message"

    try {
        [Console]::Beep(880, 300)
        [Console]::Beep(660, 400)
    } catch {
        # Ignore console beep failure in headless terminals
    }

    try {
        Add-Type -AssemblyName System.Windows.Forms -ErrorAction Stop
        Add-Type -AssemblyName System.Drawing -ErrorAction Stop
        $notify = New-Object System.Windows.Forms.NotifyIcon
        $notify.Icon = [System.Drawing.SystemIcons]::Information
        $notify.BalloonTipIcon = [System.Windows.Forms.ToolTipIcon]::Info
        $notify.BalloonTipTitle = $Title
        $notify.BalloonTipText = $Message
        $notify.Visible = $true
        $notify.ShowBalloonTip(8000)
        Start-Sleep -Milliseconds 600
        $notify.Dispose()
    } catch {
        # Ignore NotifyIcon failure in headless or non-interactive sessions
    }
}

function Test-NeedsHumanStop {
    if (-not (Test-Path $NeedsHumanPath)) {
        return $false
    }
    $content = Get-Content -Path $NeedsHumanPath -Raw -Encoding UTF8
    if ($content -match "\[NEEDS_HUMAN\]|\[BLOCKED\]") {
        Send-LoopAlert -Title "SIMMEN Ralph Loop Dung Lai" -Message "Phat hien docs/NEEDS_HUMAN.md can ban xu ly truoc khi chay tiep."
        Write-Host "--- Noi dung docs/NEEDS_HUMAN.md ---" -ForegroundColor Cyan
        Write-Host $content
        return $true
    }
    return $false
}

$cliCmd = Get-Command $Agent -ErrorAction SilentlyContinue
if (-not $cliCmd) {
    Write-Host "[ERROR] Chua cai dat CLI '$Agent'." -ForegroundColor Red
    if ($Agent -eq "gemini") {
        Write-Host "Chay lenh sau de cai 1 lan: npm install -g @google/gemini-cli" -ForegroundColor Yellow
        Write-Host "Sau do chay 'gemini' de dang nhap tai khoan Google Pro cua ban." -ForegroundColor Yellow
    } elseif ($Agent -eq "claude") {
        Write-Host "Cai dat Claude Code CLI va dang nhap truoc khi chay ralph-loop.ps1." -ForegroundColor Yellow
    } else {
        Write-Host "Cai dat OpenAI Codex CLI va dang nhap truoc khi chay ralph-loop.ps1." -ForegroundColor Yellow
    }
    exit 1
}

Push-Location $RepoDir
try {
    $startTime = Get-Date
    Write-Log "=== START ralph-loop Agent=$Agent MaxLoops=$MaxLoops MaxMinutes=$MaxMinutes AutoPush=$AutoPush AllowNewRound=$AllowNewRound ==="

    for ($i = 1; $i -le $MaxLoops; $i++) {
        if (Test-NeedsHumanStop) {
            break
        }

        $elapsedMinutes = ((Get-Date) - $startTime).TotalMinutes
        if ($elapsedMinutes -ge $MaxMinutes) {
            Send-LoopAlert -Title "Het thoi gian ca lam viec" -Message "Da chay $([math]::Round($elapsedMinutes, 1)) / $MaxMinutes phut. Vui long kiem tra HANDOFF.md."
            break
        }

        if (-not (Test-Path $RoadmapPath)) {
            Send-LoopAlert -Title "Thieu ROADMAP.md" -Message "Khong tim thay $RoadmapPath."
            break
        }

        $roadmapContent = Get-Content -Path $RoadmapPath -Raw -Encoding UTF8
        $hasUnchecked = ($roadmapContent -match "- \[ \]")
        if (-not $hasUnchecked -and -not $AllowNewRound) {
            Send-LoopAlert -Title "Da hoan thanh Round hien tai" -Message "Khong con task [ ] trong ROADMAP.md. Chay voi -AllowNewRound neu muon AI tu audit sinh Round moi."
            break
        }

        Write-Host ""
        Write-Host "=== Vong lap $i / $MaxLoops (Agent: $Agent) ===" -ForegroundColor Cyan
        Write-Log "Loop $i / $MaxLoops starting (hasUnchecked=$hasUnchecked)"

        $newRoundRule = if ($AllowNewRound) {
            "Neu khong con muc [ ] trong ROADMAP.md, hay thuc hien deep-audit va tao Round moi trong ROADMAP.md roi lam DUNG 1 muc [ ] dau tien."
        } else {
            "Neu khong con muc [ ] trong ROADMAP.md, dung ngay va cap nhat HANDOFF.md."
        }

        $prompt = @"
Ban dang chay o che do autonomous trong thu muc $RepoDir.
Hay doc AGENTS.md, ROADMAP.md, HANDOFF.md va kiem tra docs/NEEDS_HUMAN.md truoc.
Neu docs/NEEDS_HUMAN.md da co [NEEDS_HUMAN] hoac [BLOCKED], KHONG lam gi them va thoat ngay.
Quy tac bat buoc:
1. Chon DUNG 1 muc [ ] chua xong dau tien trong ROADMAP.md ($newRoundRule).
2. Thuc hien sach se, chay .\mvnw.cmd test dat 100% PASS (0 fail, 0 skip).
3. Tuyet doi KHONG dung tien trinh tren cong 8080 va KHONG sua thu muc D:\SIMMAN\SIMMEN_PREVIEW. Neu test server hay E2E chi dung cong 8081.
4. Neu gap CAPTCHA, 2FA, dang nhap, thanh toan hoac thieu quyet dinh: ghi ngay vao docs/NEEDS_HUMAN.md dong dau [NEEDS_HUMAN] kem 3 muc (dang ket o dau, ly do khong tu lam duoc, nguoi dung can lam gi) va thoat ngay.
5. Neu sua 1 loi build/test qua 2 lan van fail: hoan tac phan hong, ghi [BLOCKED] vao docs/NEEDS_HUMAN.md va HANDOFF.md, roi thoat ngay.
6. Khi dat 100% PASS: danh dau [x] trong ROADMAP.md, cap nhat HANDOFF.md (<80 dong), git commit sach thay doi va ket thuc phien nay.
"@

        $cliOutput = @()
        $exitCode = 0
        try {
            if ($Agent -eq "gemini") {
                $cliOutput = & gemini -p $prompt --yolo 2>&1
            } elseif ($Agent -eq "claude") {
                $cliOutput = & claude -p $prompt --permission-mode acceptEdits 2>&1
            } else {
                $cliOutput = & codex exec $prompt 2>&1
            }
            $exitCode = $LASTEXITCODE
        } catch {
            $cliOutput += $_.Exception.Message
            $exitCode = 1
        }

        foreach ($line in $cliOutput) {
            Write-Host $line
        }
        $cliOutput | Out-File -FilePath $LogPath -Append -Encoding UTF8
        Write-Log "Loop $i finished with exitCode=$exitCode"

        if ($exitCode -ne 0) {
            Send-LoopAlert -Title "CLI dung voi ma loi $exitCode" -Message "CLI dung voi ma loi $exitCode - co the het quota hoac loi mang."
            break
        }

        if (Test-NeedsHumanStop) {
            break
        }

        if ($AutoPush) {
            $hasOrigin = (git remote) -contains "origin"
            if ($hasOrigin) {
                try {
                    git push origin main 2>&1 | Out-File -FilePath $LogPath -Append -Encoding UTF8
                    if ($LASTEXITCODE -ne 0) {
                        Write-Host "[WARN] git push origin main that bai (exit $LASTEXITCODE). Xem scripts/ralph-loop.log." -ForegroundColor Yellow
                    }
                } catch {
                    Write-Host "[WARN] git push origin main gap loi: $($_.Exception.Message)" -ForegroundColor Yellow
                }
            }
        }

        if ($i -lt $MaxLoops) {
            Start-Sleep -Seconds $SleepSeconds
        }
    }

    Write-Host ""
    Write-Host "=== TOM TAT SAU KHI DUNG ===" -ForegroundColor Green
    Write-Host "--- 5 commit gan nhat ---" -ForegroundColor Cyan
    git log -n 5 --oneline
    if (Test-Path $HandoffPath) {
        Write-Host "--- HANDOFF.md ---" -ForegroundColor Cyan
        Get-Content -Path $HandoffPath -Encoding UTF8
    }
} finally {
    Pop-Location
}
