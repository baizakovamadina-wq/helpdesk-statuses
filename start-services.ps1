$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$logDir = Join-Path $env:TEMP "helpdesk-service-logs"
New-Item -ItemType Directory -Force -Path $logDir | Out-Null

$env:INTERNAL_SERVICE_SECRET = [Environment]::GetEnvironmentVariable(
    "INTERNAL_SERVICE_SECRET", "User"
)

if (-not $env:INTERNAL_SERVICE_SECRET) {
    throw "Internal service secret is missing"
}

$bytes = New-Object byte[] 48
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()

$env:CSS_JWT_SECRET = [Convert]::ToBase64String($bytes)
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:SERVER_ADDRESS = "127.0.0.1"

$env:AUTH_SERVICE_URL = "http://localhost:8091"
$env:TICKET_SERVICE_URL = "http://localhost:8092"
$env:NOTIFICATION_SERVICE_URL = "http://localhost:8094"

Remove-Item Env:SPRING_DATASOURCE_URL -ErrorAction SilentlyContinue
Remove-Item Env:SPRING_DATASOURCE_USERNAME -ErrorAction SilentlyContinue
Remove-Item Env:SPRING_DATASOURCE_PASSWORD -ErrorAction SilentlyContinue

$services = @(
    @{Name="auth"; Port=8091; DbPort=5441},
    @{Name="ticket"; Port=8092; DbPort=5442},
    @{Name="analytics"; Port=8093; DbPort=5443},
    @{Name="notification"; Port=8094; DbPort=5444}
)

foreach ($service in $services) {

    $name = $service.Name
    $prefix = $name.ToUpper()
    $container = "helpdesk-$name-db"

    docker start $container | Out-Null

    if ($LASTEXITCODE -ne 0) {
        throw "Cannot start $container"
    }

    $password = (docker exec $container printenv POSTGRES_PASSWORD).Trim()

    if ($LASTEXITCODE -ne 0 -or -not $password) {
        throw "Cannot read database credentials for $name"
    }

    Set-Item "Env:${prefix}_DB_PASSWORD" $password
    Set-Item "Env:${prefix}_DB_USER" "${name}_user"
    Set-Item "Env:${prefix}_DB_URL" "jdbc:postgresql://localhost:$($service.DbPort)/${name}_db"

    $env:PORT = "$($service.Port)"

    $jar = "$name-service/target/$name-service-1.0-SNAPSHOT.jar"

    if (-not (Test-Path $jar)) {
        throw "Missing JAR: $jar"
    }

    Start-Process `
        -FilePath "java" `
        -ArgumentList "-jar", $jar `
        -WindowStyle Hidden `
        -RedirectStandardOutput "$logDir/$name.log" `
        -RedirectStandardError "$logDir/$name-error.log"

    Remove-Item "Env:${prefix}_DB_PASSWORD"

    Write-Host "Starting $name service on port $($service.Port)" -ForegroundColor Green
}

Remove-Item Env:CSS_JWT_SECRET
Remove-Item Env:INTERNAL_SERVICE_SECRET

Write-Host "Logs: $logDir"
