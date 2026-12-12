$ErrorActionPreference = "Stop"

Set-Location $PSScriptRoot

$envFile = Join-Path $PSScriptRoot ".env.cloud"

if (-not (Test-Path $envFile)) {
    Write-Host "Missing .env.cloud file." -ForegroundColor Red
    Write-Host "Copy .env.cloud.example to .env.cloud and configure credentials."
    exit 1
}

Get-Content $envFile | ForEach-Object {
    $line = $_.Trim()

    if ($line -and -not $line.StartsWith("#") -and $line.Contains("=")) {
        $parts = $line -split "=", 2
        $key = $parts[0].Trim()
        $value = $parts[1].Trim()

        [Environment]::SetEnvironmentVariable(
            $key,
            $value,
            "Process"
        )
    }
}

$requiredVariables = @(
    "CLOUD_DB_URL",
    "CLOUD_DB_USERNAME",
    "CLOUD_DB_PASSWORD",
    "CLOUD_JWT_SECRET"
)

foreach ($name in $requiredVariables) {
    $value = [Environment]::GetEnvironmentVariable($name, "Process")

    if ([string]::IsNullOrWhiteSpace($value) -or $value.StartsWith("YOUR_")) {
        Write-Host "Missing or invalid configuration: $name" -ForegroundColor Red
        exit 1
    }
}

$env:SPRING_PROFILES_ACTIVE = "cloud,demo"

Write-Host "Starting ScentStation Backend..." -ForegroundColor Cyan
Write-Host "Active profile: cloud" -ForegroundColor Green

$env:CLOUD_MQTT_ENABLED = "true"
$env:CLOUD_DISPENSE_SCHEDULER_ENABLED = "true"
$env:MONITORING_SCHEDULER_ENABLED = "true"
$env:MQTT_BROKER_URL = "tcp://127.0.0.1:1883"

$env:APP_KIOSK_DEMO_PAYMENT_ENABLED = "true"
$env:APP_KIOSK_DEMO_MACHINE_ID = "1"

.\mvnw.cmd spring-boot:run

exit $LASTEXITCODE