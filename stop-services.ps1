Get-CimInstance Win32_Process |
    Where-Object {
        $_.Name -eq "java.exe" -and
        $_.CommandLine -match '(auth-service|ticket-service|analytics-service|notification-service)-1\.0-SNAPSHOT\.jar'
    } |
    ForEach-Object {
        Stop-Process -Id $_.ProcessId -Force
        Write-Host "Stopped process $($_.ProcessId)"
    }
