# Every software renderer (swiftshader, swangle, lavapipe) crashes when our chat list is drawn; host only dies when the shared graphics card resets.
$free = [int]((& nvidia-smi --query-gpu=memory.free --format=csv,noheader,nounits) | Select-Object -First 1)
# tgtest: clean, for our app. tgnext: Telegraph with the test account, damaged by the power cut of 12-26 (backup: attic/avd-tgnext-1226), never wipe it.
# tglive: our app with the login of the owner (MLBB), never wipe it.
$avd = if ($env:EMU_AVD) { $env:EMU_AVD } else { 'tgtest' }
$port = if ($env:EMU_PORT) { $env:EMU_PORT } else { '5580' }
# nothing stays on tgtest; tgnext has to keep its login
$keep = if ($avd -eq 'tgtest') { '-read-only' } else { '' }
$gpu = if ($env:EMU_GPU) { $env:EMU_GPU } else { 'host' }
$cmd = 'cmd /c ""C:\Android\Sdk\emulator\emulator.exe" -avd AVDNAME -port PORTNO KEEP -no-window -no-audio -no-boot-anim -no-snapshot -gpu GPUMODE -memory 4096 -cores 6 > C:\dev\tg-next\logs\emu-PORTNO.log 2>&1"'
$cmd = $cmd.Replace('GPUMODE', $gpu).Replace('AVDNAME', $avd).Replace('PORTNO', $port).Replace('KEEP', $keep)
$si = New-CimInstance -ClassName Win32_ProcessStartup -ClientOnly -Property @{ ShowWindow = [uint16]0 }
$r = Invoke-CimMethod -ClassName Win32_Process -MethodName Create -Arguments @{ CommandLine = $cmd; ProcessStartupInformation = $si }
"$avd on port $port started with gpu $gpu ($free MB free), pid $($r.ProcessId), code $($r.ReturnValue)"
