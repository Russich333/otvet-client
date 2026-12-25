# Находит самый свежий архив otvet-client*.zip в папке Загрузки
$zip = Get-ChildItem "$env:USERPROFILE\Downloads\otvet-client*.zip" | Sort-Object LastWriteTime -Descending | Select-Object -First 1

if (-not $zip) {
    Write-Host "Архив otvet-client*.zip не найден в Загрузках!" -ForegroundColor Red
    pause
    exit
}

Write-Host "Распаковываю: $($zip.Name)" -ForegroundColor Cyan
$tmp = ".\_tmp_unpack"
if (Test-Path $tmp) { Remove-Item $tmp -Recurse -Force }
Expand-Archive -Path $zip.FullName -DestinationPath $tmp -Force
Get-ChildItem "$tmp\otvet-client-main" -Force | Copy-Item -Destination . -Recurse -Force
Remove-Item $tmp -Recurse -Force

$ver = (Select-String "versionName" app\build.gradle.kts).Line.Trim()
Write-Host "Текущая версия: $ver" -ForegroundColor Green

git add -A
git commit -m "Update $ver ($($zip.Name))"
git push -u origin main --force
pause