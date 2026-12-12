"""Genera el PDF de la actividad a partir de las fotos de ./fotos.

Uso:  python generar.py
"""
import base64
import subprocess
from pathlib import Path

HERE = Path(__file__).resolve().parent
OUT = HERE.parent / "Imagen social y lenguaje corporal.pdf"
FONTS = HERE.parent.parent / "Linea del tiempo" / "_fuente" / "fonts"
NAVEGADORES = (
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe",
    r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
)
CHROME = next(p for p in map(Path, NAVEGADORES) if p.exists())

PROFESIONES = [
    ("Bailarín", "bailarin"),
    ("Educadora", "educadora"),
    ("Médico", "medico"),
    ("Vendedor de seguros", "vendedor-de-seguros"),
    ("Cajer@ del metro", "cajero-del-metro"),
    ("Enfermer@", "enfermero"),
]
ANIMOS = [
    ("Temeroso", "temeroso"),
    ("Irritado", "irritado"),
    ("Apenado", "apenado"),
    ("Amado", "amado"),
    ("Preparado", "preparado"),
    ("Sexy", "sexy"),
    ("Modo hot", "modo-hot"),
    ("Ansioso", "ansioso"),
    ("Melancólico", "melancolico"),
    ("Sorprendido", "sorprendido"),
    ("Pensativo", "pensativo"),
    ("Feliz", "feliz"),
    ("Relajado", "relajado"),
    ("Desconfiado", "desconfiado"),
]

CSS = """
@page { size: 215.9mm 279.4mm; margin: 0; }
* { margin: 0; padding: 0; box-sizing: border-box; }
body { font-family: 'Crimson Pro', serif; color: #1E1C19;
       -webkit-print-color-adjust: exact; print-color-adjust: exact; }
section { width: 215.9mm; height: 279mm; padding: 16mm 17mm; overflow: hidden;
          break-after: page; }
section:last-of-type { break-after: auto; }
header { border-bottom: 0.3mm solid #6E1F3E; padding-bottom: 4mm; margin-bottom: 7mm; }
h1 { font-size: 21pt; line-height: 1.1; }
header p { font-size: 12pt; margin-top: 1.5mm; }
h2 { font-size: 16pt; color: #6E1F3E; margin-bottom: 5mm; }
.grid { display: flex; flex-wrap: wrap; justify-content: center; gap: 5mm 5mm; }
figure { width: 57mm; }
.marco { height: var(--alto); display: flex; align-items: center; justify-content: center; }
img { width: 100%; height: 100%; object-fit: contain; }
figcaption { text-align: center; font-size: 13pt; font-weight: 700; margin-top: 2mm; }
"""


def b64(path):
    return base64.b64encode(path.read_bytes()).decode()


def fonts():
    faces = (("Regular", 400), ("Bold", 700))
    return "".join(
        "@font-face{font-family:'Crimson Pro';font-weight:%d;"
        "src:url(data:font/ttf;base64,%s)}" % (weight, b64(FONTS / f"CrimsonPro-{name}.ttf"))
        for name, weight in faces
    )


def grid(items, alto):
    figures = "".join(
        f'<figure><div class="marco"><img src="data:image/jpeg;base64,'
        f'{b64(HERE / "fotos" / (slug + ".jpg"))}" alt="{label}"></div>'
        f"<figcaption>{label}</figcaption></figure>"
        for label, slug in items
    )
    return f'<div class="grid" style="--alto:{alto}">{figures}</div>'


def main():
    header = (
        "<header><h1>IMAGEN SOCIAL Y LENGUAJE CORPORAL</h1>"
        "<p>Liderazgo Personal · Grupo 8CM2</p>"
        "<p>Angel Frausto Robles</p></header>"
    )
    pages = [
        header + "<h2>Profesiones</h2>" + grid(PROFESIONES, "92mm"),
        "<h2>Estados de ánimo</h2>" + grid(ANIMOS[:9], "69mm"),
        "<h2>Estados de ánimo</h2>" + grid(ANIMOS[9:], "69mm"),
    ]
    html = (
        '<!doctype html><html lang="es"><head><meta charset="utf-8">'
        "<title>IMAGEN SOCIAL Y LENGUAJE CORPORAL</title>"
        f"<style>{fonts()}{CSS}</style></head><body>"
        + "".join(f"<section>{page}</section>" for page in pages)
        + "</body></html>"
    )
    build = HERE / "build.html"
    build.write_text(html, encoding="utf-8")
    subprocess.run(
        [str(CHROME), "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
         "--run-all-compositor-stages-before-draw", "--virtual-time-budget=10000",
         f"--print-to-pdf={OUT}", build.as_uri()],
        check=True, capture_output=True,
    )
    print(OUT)


if __name__ == "__main__":
    main()
