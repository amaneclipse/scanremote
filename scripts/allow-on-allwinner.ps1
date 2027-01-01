# Adds ScanRemote to the background whitelist of Allwinner TV boxes (TX68 and similar).
# Needs firmware that allows "adb root". Changes one file and can undo it.
#   powershell -ExecutionPolicy Bypass -File allow-on-allwinner.ps1 -Ip 192.168.0.50
#   powershell -ExecutionPolicy Bypass -File allow-on-allwinner.ps1 -Ip 192.168.0.50 -Undo
param([Parameter(Mandatory = $true)][string]$Ip, [switch]$Undo)

$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
if (-not (Test-Path $adb)) {
    $found = Get-Command adb -ErrorAction SilentlyContinue
    if (-not $found) { Write-Host "adb not found. Install Android SDK Platform-Tools."; exit 1 }
    $adb = $found.Source
}
$device = "${Ip}:5555"

$apply = @'
F=/data/system/awbms_config
V=/vendor/etc/awbms_config
P=kg.com.pixelberry.scanremote
[ "$(id -u)" = 0 ] || { echo "STOP: this firmware does not allow adb root"; exit 1; }
[ -f $V ] || [ -f $F ] || { echo "STOP: no Allwinner limiter here, this fix is not for your box"; exit 1; }
if [ -f $F ]; then [ -f $F.bak ] || [ -f $F.created ] || cp $F $F.bak; else cp $V $F; touch $F.created; fi
grep -q "^$P" $F || sed -i "s/^whitelist:/whitelist:\n$P/" $F
chown system:system $F; chmod 644 $F; restorecon $F
grep -q "^$P" $F && echo "OK: ScanRemote is in the list. Restart the box."
'@
$revert = @'
F=/data/system/awbms_config
[ "$(id -u)" = 0 ] || { echo "STOP: this firmware does not allow adb root"; exit 1; }
if [ -f $F.bak ]; then mv $F.bak $F; restorecon $F; echo "OK: old list is back. Restart the box."
elif [ -f $F.created ]; then rm $F $F.created; echo "OK: the added file is removed. Restart the box."
else echo "Nothing to undo"; fi
'@

$file = Join-Path $env:TEMP "scanremote-allow.sh"
$text = if ($Undo) { $revert } else { $apply }
[IO.File]::WriteAllText($file, $text.Replace("`r", ""))
& $adb connect $device
& $adb -s $device root
Start-Sleep 4
& $adb connect $device
& $adb -s $device push $file /data/local/tmp/scanremote-allow.sh
& $adb -s $device shell sh /data/local/tmp/scanremote-allow.sh
