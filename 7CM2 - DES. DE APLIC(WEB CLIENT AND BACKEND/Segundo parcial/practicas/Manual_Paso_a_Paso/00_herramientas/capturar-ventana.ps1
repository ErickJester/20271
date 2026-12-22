param(
    [Parameter(Mandatory = $true)][string]$Salida,
    [string]$Proceso = 'WindowsTerminal',
    [string]$TituloContiene = ''
)

Add-Type @'
using System; using System.Runtime.InteropServices;
public class CapVentana {
    [DllImport("user32.dll")] public static extern bool SetProcessDpiAwarenessContext(IntPtr v);
    [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr h, IntPtr dc, uint f);
    [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr h, out RECT r);
    public struct RECT { public int L, T, R, B; }
}
'@
Add-Type -AssemblyName System.Drawing
[CapVentana]::SetProcessDpiAwarenessContext([IntPtr](-4)) | Out-Null

$p = Get-Process $Proceso -ErrorAction SilentlyContinue |
    Where-Object { $_.MainWindowHandle -ne 0 -and $_.MainWindowTitle -like "*$TituloContiene*" } |
    Select-Object -First 1
if (-not $p) { throw "No hay ventana del proceso '$Proceso' con titulo que contenga '$TituloContiene'" }

$r = New-Object CapVentana+RECT
[CapVentana]::GetWindowRect($p.MainWindowHandle, [ref]$r) | Out-Null
$bmp = New-Object System.Drawing.Bitmap ($r.R - $r.L), ($r.B - $r.T)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$dc = $g.GetHdc()
[CapVentana]::PrintWindow($p.MainWindowHandle, $dc, 2) | Out-Null
$g.ReleaseHdc($dc); $g.Dispose()
$bmp.Save($Salida); $bmp.Dispose()
"Capturada '$($p.MainWindowTitle)' -> $Salida"
