param(
    [Parameter(Mandatory = $true)][string]$Carpeta,
    [Parameter(Mandatory = $true)][string]$Nombre,
    [switch]$SinBibliografia
)

$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $Carpeta
New-Item -ItemType Directory -Force build | Out-Null

function Invoke-Pdflatex {
    pdflatex -interaction=nonstopmode -halt-on-error -output-directory=build "$Nombre.tex" | Out-Null
    if ($LASTEXITCODE -ne 0) {
        Write-Host "pdflatex fallo. Lineas de error del log:"
        Select-String -Path "build\$Nombre.log" -Pattern '^!' -Context 0, 3 | ForEach-Object { $_.ToString() }
        throw "Compilacion detenida"
    }
}

Invoke-Pdflatex
if (-not $SinBibliografia) {
    biber --input-directory=build --output-directory=build $Nombre | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "biber fallo; revisa build\$Nombre.blg" }
    Invoke-Pdflatex
    Invoke-Pdflatex
} else {
    Invoke-Pdflatex
}

Copy-Item "build\$Nombre.pdf" ".\$Nombre.pdf" -Force
Select-String -Path "build\$Nombre.log" -Pattern 'undefined|Overfull|Output written' | Select-Object -First 8 | ForEach-Object { $_.Line }
Write-Host "Listo: $Carpeta\$Nombre.pdf"
