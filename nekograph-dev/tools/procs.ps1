# lists java processes of this project; -StopJadx stops only our own jadx (command line must contain tg-next's jadx)
param([switch]$StopJadx)
$p = Get-CimInstance Win32_Process -Filter "Name='java.exe'"
foreach ($x in $p) {
  $k = 'other'
  if ($x.CommandLine -like '*jadx*') { $k = 'jadx' } elseif ($x.CommandLine -like '*GradleDaemon*') { $k = 'gradle daemon' } elseif ($x.CommandLine -like '*kotlin*') { $k = 'kotlin daemon' } elseif ($x.CommandLine -like '*gradle-wrapper*') { $k = 'gradle client' }
  "{0,6} {1,6}MB {2}" -f $x.ProcessId, [int]($x.WorkingSetSize/1MB), $k
  if ($StopJadx -and $k -eq 'jadx' -and $x.CommandLine -like '*tg-next*') { Stop-Process -Id $x.ProcessId -Force; "stopped jadx $($x.ProcessId)" }
}
"free GB " + [math]::Round((Get-CimInstance Win32_OperatingSystem).FreePhysicalMemory/1MB,1)
