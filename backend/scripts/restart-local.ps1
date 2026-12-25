$ErrorActionPreference = 'Stop'
$taskBackend = Split-Path $PSScriptRoot -Parent
Push-Location $taskBackend
try {
    $taskConfigText = 'import {loadConfig} from "./src/config/config.js"; const c=loadConfig(); console.log(JSON.stringify({host:c.host,port:c.port}));' | & node --input-type=module
    $taskConfig = $taskConfigText | ConvertFrom-Json
    if ($LASTEXITCODE -ne 0 -or $taskConfig.host -notin @('127.0.0.1','localhost')) { throw 'Script này chỉ khởi động lại backend localhost.' }
    $taskListener = Get-NetTCPConnection -LocalPort $taskConfig.port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($taskListener) {
        $taskProcess = Get-CimInstance Win32_Process -Filter "ProcessId=$($taskListener.OwningProcess)"
        if ($taskProcess.Name -ne 'node.exe' -or $taskProcess.CommandLine -notmatch 'node(?:\.exe)?"?\s+src/server\.js\s*$') { throw 'Cổng đang do tiến trình khác sử dụng; không dừng tiến trình đó.' }
        $taskHealth = Invoke-RestMethod "http://127.0.0.1:$($taskConfig.port)/api/health" -TimeoutSec 3
        if ($taskHealth.status -ne 'ok') { throw 'Chưa xác nhận được backend FoodieGo hiện tại.' }
        $taskRunning = Get-Process -Id $taskProcess.ProcessId
        Stop-Process -Id $taskProcess.ProcessId -ErrorAction Stop
        $taskRunning.WaitForExit(3000) | Out-Null
    }
    $taskStarted = Start-Process -FilePath (Get-Command node.exe).Source -ArgumentList 'src/server.js' -WorkingDirectory $taskBackend -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $taskBackend 'server.log') -RedirectStandardError (Join-Path $taskBackend 'server-error.log')
    $taskReady = $false
    for ($i=0; $i -lt 10; $i++) {
        Start-Sleep -Milliseconds 500
        if ($taskStarted.HasExited) { throw 'Backend dừng khi khởi động. Xem backend/server-error.log.' }
        try { $taskStatus=Invoke-RestMethod "http://127.0.0.1:$($taskConfig.port)/api/health" -TimeoutSec 2; if ($taskStatus.status -eq 'ok') { $taskReady=$true; break } } catch {}
    }
    if (-not $taskReady) { throw 'Backend chưa phản hồi. Xem backend/server-error.log.' }
    Write-Output "FoodieGo API ready: http://127.0.0.1:$($taskConfig.port), PID=$($taskStarted.Id)"
} finally { Pop-Location }
