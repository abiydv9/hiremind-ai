$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
foreach ($key in @("DB_PASSWORD","ADMIN_PASSWORD","READER_PASSWORD")) {
    if (!(Test-Path "Env:$key")) {
        $secret = Read-Host "Enter $key (12+ characters)" -AsSecureString
        Set-Item "Env:$key" ([System.Net.NetworkCredential]::new("", $secret).Password)
    }
}
if (!$env:DB_URL) {
    docker compose up -d --wait
    if ($LASTEXITCODE -ne 0) { throw "PostgreSQL did not start" }
}
.\mvnw.cmd spring-boot:run
