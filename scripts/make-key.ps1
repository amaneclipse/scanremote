# Создаёт ключ подписи ScanRemote и помогает положить его в секреты GitHub.
# Запуск: powershell -ExecutionPolicy Bypass -File .\scripts\make-key.ps1
$ErrorActionPreference = "Stop"
$folder = Join-Path $HOME "ScanRemote-key"
$key = Join-Path $folder "scanremote.p12"
$passFile = Join-Path $folder "password.txt"
$page = "https://github.com/amaneclipse/scanremote/settings/secrets/actions/new"

if (Test-Path $key) {
    Write-Host "Ключ уже есть: $folder. Новый не создаю, использую его."
} else {
    $places = @("$env:JAVA_HOME\bin\keytool.exe", "$env:ProgramFiles\Android\Android Studio\jbr\bin\keytool.exe", "$env:LOCALAPPDATA\Programs\Android Studio\jbr\bin\keytool.exe")
    $keytool = $places | Where-Object { Test-Path $_ } | Select-Object -First 1
    if (-not $keytool) { $found = Get-Command keytool -ErrorAction SilentlyContinue; if ($found) { $keytool = $found.Source } }
    if (-not $keytool) { Write-Host "Не нашёл keytool.exe. Он лежит в папке Android Studio: jbr\bin."; exit 1 }

    New-Item -ItemType Directory -Force $folder | Out-Null
    $bytes = New-Object byte[] 24
    $random = [Security.Cryptography.RandomNumberGenerator]::Create()
    $random.GetBytes($bytes)
    $password = ([BitConverter]::ToString($bytes)).Replace("-", "").ToLower()
    [IO.File]::WriteAllText($passFile, $password)

    # keytool пишет обычные сообщения в поток ошибок, это не сбой.
    $ErrorActionPreference = "Continue"
    & $keytool -genkeypair -keystore $key -storetype PKCS12 -alias scanremote -keyalg RSA -keysize 4096 -validity 10950 -storepass $password -keypass $password -dname "CN=Aman Musaliev, O=ScanRemote" 2>&1 | Out-Null
    $ErrorActionPreference = "Stop"
    if (-not (Test-Path $key)) { Write-Host "Ключ не создался."; exit 1 }
    Write-Host "Ключ создан: $folder"
}

Start-Process $page
Set-Clipboard ([Convert]::ToBase64String([IO.File]::ReadAllBytes($key)))
Write-Host ""
Write-Host "1. В открывшейся странице:  Name = KEYSTORE_BASE64"
Write-Host "   Secret = нажмите Ctrl+V (уже скопировано). Затем Add secret."
Read-Host "   Сделали? Нажмите Enter"

Start-Process $page
Set-Clipboard ([IO.File]::ReadAllText($passFile))
Write-Host "2. Ещё раз:  Name = KEYSTORE_PASSWORD"
Write-Host "   Secret = нажмите Ctrl+V. Затем Add secret."
Read-Host "   Сделали? Нажмите Enter"
Set-Clipboard " "

Write-Host ""
Write-Host "Готово. Скопируйте папку $folder на флешку и храните её."
Write-Host "Без этого ключа обновления перестанут ставиться. Никому его не отправляйте."
