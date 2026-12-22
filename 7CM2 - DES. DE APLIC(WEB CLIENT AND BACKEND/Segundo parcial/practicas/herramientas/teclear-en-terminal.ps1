param(
    [Parameter(Mandatory = $true)][string[]]$Lineas,
    [int]$PausaMs = 700
)

Add-Type @'
using System; using System.Runtime.InteropServices;
public class TecTerm {
    [DllImport("user32.dll")] public static extern IntPtr GetForegroundWindow();
}
'@
Add-Type -AssemblyName System.Windows.Forms

function ConvertTo-SendKeys([string]$t) {
    $sb = New-Object System.Text.StringBuilder
    foreach ($c in $t.ToCharArray()) {
        if ('+^%~(){}[]'.IndexOf($c) -ge 0) { [void]$sb.Append('{' + $c + '}') } else { [void]$sb.Append($c) }
    }
    $sb.ToString()
}

$p = Get-Process WindowsTerminal | Where-Object MainWindowHandle -ne 0 | Select-Object -First 1
(New-Object -ComObject WScript.Shell).AppActivate($p.Id) | Out-Null
Start-Sleep -Milliseconds 1200

if ([TecTerm]::GetForegroundWindow() -ne $p.MainWindowHandle) {
    throw "ABORTADO: la terminal no quedo en primer plano; no se tecleo nada"
}

foreach ($linea in $Lineas) {
    [System.Windows.Forms.SendKeys]::SendWait((ConvertTo-SendKeys $linea) + '{ENTER}')
    Start-Sleep -Milliseconds $PausaMs
}
"Tecleadas $($Lineas.Count) linea(s) en la pestana activa de Windows Terminal"
