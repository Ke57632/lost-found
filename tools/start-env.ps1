# 一键启动本地开发环境（答辩演示用）
$ErrorActionPreference = "Continue"

Write-Host "[1/3] 检查 MySQL ..."
$svc = Get-Service MySQL57 -ErrorAction SilentlyContinue
if (-not $svc) { Write-Host "  未找到服务 MySQL57，请手动启动小皮面板" }
elseif ($svc.Status -ne "Running") { net start MySQL57 | Out-Null; Start-Sleep 2 }
Write-Host ("  MySQL: " + (Get-Service MySQL57).Status)

Write-Host "[2/3] 检查 Redis ..."
$listening = Get-NetTCPConnection -LocalPort 6379 -State Listen -ErrorAction SilentlyContinue
if (-not $listening) {
    if (Test-Path "D:\redis\redis-server.exe") {
        Start-Process -FilePath "D:\redis\redis-server.exe" -WorkingDirectory "D:\redis" -WindowStyle Minimized
        Start-Sleep 2
    } else { Write-Host "  未找到 D:\redis\redis-server.exe" }
}
$ping = & "D:\redis\redis-cli.exe" ping 2>$null
Write-Host ("  Redis: " + $ping)

Write-Host "[3/3] 检查后端 8080 ..."
$be = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
if ($be) { Write-Host "  后端已在运行" }
else { Write-Host "  后端未启动（IDEA 运行 LostAndFoundApplication 或执行 mvnw spring-boot:run）" }

Write-Host ""
Write-Host "环境就绪后："
Write-Host "  后端      http://localhost:8080/swagger-ui.html"
Write-Host "  前端工程  LostAndFound-System\frontend（uni-app CLI 工程）"
Write-Host "  启动前端  cd frontend; npm install; npm run dev:h5  ->  http://127.0.0.1:5175"
Write-Host "  或在 HBuilderX 中打开 frontend 目录，运行 -> 运行到浏览器"
Write-Host "  大屏页面  http://127.0.0.1:5175/#/pages/dashboard/dashboard"
Write-Host "  后台登录  http://127.0.0.1:5175/#/pages/login/login   （admin / 123456）"