# Stops every test of this project that still runs here. Closing the window on the other computer does not stop them.
powershell -NoProfile -Command "Get-CimInstance Win32_Process -Filter \"Name='bash.exe'\" | Where-Object { \$_.CommandLine -match 'tools/(run_two|run_tests|[a-z0-9]+_test)\.sh' } | ForEach-Object { Stop-Process -Id \$_.ProcessId -Force -ErrorAction SilentlyContinue; 'stopped ' + \$_.ProcessId }"
rm -rf "$(dirname "$0")/../logs/.tests"* "$(dirname "$0")/../logs/.taken"
