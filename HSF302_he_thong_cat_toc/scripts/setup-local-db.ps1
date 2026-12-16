param(
    [string]$PgHost = "127.0.0.1",
    [int]$PgPort = 5432,
    [string]$PgUser = "postgres",
    [string]$PgPassword = "",
    [string]$DbName = "barbershop_demo"
)

$ErrorActionPreference = "Stop"

# 1. Tim psql.exe (trong PATH hoac C:\Program Files\PostgreSQL\*\bin)
$psqlCmd = Get-Command psql -ErrorAction SilentlyContinue
if ($psqlCmd) {
    $psql = $psqlCmd.Source
} else {
    $found = Get-ChildItem "C:\Program Files\PostgreSQL\*\bin\psql.exe" -ErrorAction SilentlyContinue |
        Sort-Object FullName -Descending |
        Select-Object -First 1
    if (-not $found) {
        Write-Error "Khong tim thay psql.exe. Hay cai PostgreSQL (https://www.postgresql.org/download/windows/) truoc."
        exit 1
    }
    $psql = $found.FullName
}

Write-Host "Su dung psql: $psql" -ForegroundColor Cyan

# 2. Nhap mat khau neu chua truyen tham so
if ([string]::IsNullOrWhiteSpace($PgPassword)) {
    $sec = Read-Host "Nhap mat khau cua user '$PgUser' (mac dinh luc cai PostgreSQL)" -AsSecureString
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
    try {
        $PgPassword = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    } finally {
        [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
}

$env:PGPASSWORD = $PgPassword

# 3. Kiem tra ket noi & tao database neu chua ton tai
Write-Host "Kiem tra ket noi PostgreSQL ($PgHost`:$PgPort)..." -ForegroundColor Cyan
$exists = & $psql -h $PgHost -p $PgPort -U $PgUser -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = '$DbName';"
if ($LASTEXITCODE -ne 0) {
    Write-Error "Khong ket noi duoc PostgreSQL. Kiem tra lai mat khau hoac service PostgreSQL da chay chua."
    exit 1
}

if ($exists.Trim() -ne "1") {
    Write-Host "Tao database '$DbName'..." -ForegroundColor Yellow
    & $psql -h $PgHost -p $PgPort -U $PgUser -d postgres -v ON_ERROR_STOP=1 -c "CREATE DATABASE $DbName;"
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Tao database '$DbName' that bai."
        exit 1
    }
} else {
    Write-Host "Database '$DbName' da ton tai — se ghi de schema 'barbershop'." -ForegroundColor Yellow
}

# 4. Import file dump
$projectDir = Split-Path -Parent $PSScriptRoot
$dumpFile = Join-Path $projectDir "src\main\resources\db\local_barbershop_dump.sql"
if (-not (Test-Path $dumpFile)) {
    Write-Error "Khong tim thay file dump: $dumpFile"
    exit 1
}

Write-Host "Dang import du lieu tu $dumpFile ..." -ForegroundColor Cyan
& $psql -h $PgHost -p $PgPort -U $PgUser -d $DbName -v ON_ERROR_STOP=1 -f $dumpFile | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Error "Import du lieu that bai."
    exit 1
}

# 5. Ghi file .env cho local-postgres (giu lai cac bien khac neu da co)
$envFile = Join-Path $projectDir ".env"
$localVars = [ordered]@{
    "LOCAL_DB_PORT"     = "$PgPort"
    "LOCAL_DB_NAME"     = "$DbName"
    "LOCAL_DB_USER"     = "$PgUser"
    "LOCAL_DB_PASSWORD" = "$PgPassword"
}

$existingLines = @()
if (Test-Path $envFile) {
    $existingLines = Get-Content $envFile | Where-Object {
        $line = $_
        $isLocal = $false
        foreach ($k in $localVars.Keys) {
            if ($line -match "^$k=") { $isLocal = $true; break }
        }
        -not $isLocal
    }
}

$newLines = @()
$newLines += $existingLines
foreach ($k in $localVars.Keys) {
    $newLines += "$k=$($localVars[$k])"
}
[System.IO.File]::WriteAllLines($envFile, $newLines, [System.Text.UTF8Encoding]::new($false))

Write-Host ""
Write-Host "HOAN TAT! Da tao DB '$DbName', import du lieu va ghi file .env." -ForegroundColor Green
Write-Host "Chay ung dung bang lenh:" -ForegroundColor Green
Write-Host '  .\mvnw.cmd spring-boot:run -DskipTests "-Dspring-boot.run.profiles=local-postgres"' -ForegroundColor White
Write-Host "Sau do mo: http://localhost:8080 (Admin: 0900000001 / Khach: 0900000002 / Pass: Test@123)" -ForegroundColor Cyan
