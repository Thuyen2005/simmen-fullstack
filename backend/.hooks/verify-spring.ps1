$ErrorActionPreference = "Stop"
$OutputEncoding = [Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$proj = Split-Path -Parent $PSScriptRoot
Push-Location $proj
try {
    Write-Host "=== [1/4] Checking .env.properties is NOT tracked in Git ==="
    if (Test-Path ".git") {
        $trackedEnv = git ls-files ".env.properties"
        if ($trackedEnv) {
            Write-Host "FAIL: .env.properties must NOT be tracked by Git!" -ForegroundColor Red
            exit 1
        }
    }
    Write-Host "OK: .env.properties is excluded from Git." -ForegroundColor Green

    Write-Host "=== [2/4] Scanning source & config for hardcoded DB passwords ==="
    $scanTargets = @()
    if (Test-Path "src") {
        $scanTargets += Get-ChildItem "src" -Recurse -File -Include "*.java","*.properties","*.yml","*.yaml","*.html"
    }
    $secretHits = @()
    foreach ($f in $scanTargets) {
        $m = Select-String -Path $f.FullName -Pattern 'spring\.datasource\.password\s*=\s*[^$\s]+|DB_PASSWORD\s*=\s*123|DriverManager\.getConnection\s*\(.*123' -AllMatches
        if ($m) { $secretHits += $m }
    }
    if ($secretHits.Count -gt 0) {
        $secretHits | ForEach-Object { Write-Host ("FAIL Hardcoded Secret: " + $_.Path + ":" + $_.LineNumber + " -> " + $_.Line) -ForegroundColor Red }
        exit 1
    }
    Write-Host "OK: 0 hardcoded DB passwords found." -ForegroundColor Green

    Write-Host "=== [3/4] Scanning Java sources for raw createStatement ==="
    $javaFiles = Get-ChildItem "src\main\java" -Recurse -Filter "*.java" -ErrorAction SilentlyContinue
    $stmtHits = @()
    foreach ($jf in $javaFiles) {
        $m = Select-String -Path $jf.FullName -Pattern 'createStatement\s*\(' -AllMatches
        if ($m) { $stmtHits += $m }
    }
    if ($stmtHits.Count -gt 0) {
        $stmtHits | ForEach-Object { Write-Host ("FAIL createStatement: " + $_.Path + ":" + $_.LineNumber + " -> " + $_.Line) -ForegroundColor Red }
        exit 1
    }
    Write-Host ("OK: " + $javaFiles.Count + " Java files checked, 0 createStatement() calls.") -ForegroundColor Green

    Write-Host "=== [4/4] Running Maven build & JUnit tests (.\mvnw.cmd -q test) ==="
    & "$proj\mvnw.cmd" -q test
    if ($LASTEXITCODE -ne 0) {
        Write-Host "FAIL: Maven tests failed!" -ForegroundColor Red
        exit 1
    }
    Write-Host "OK: Maven build & all tests passed." -ForegroundColor Green
} finally {
    Pop-Location
}
