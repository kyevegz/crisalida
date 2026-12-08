import re,sys
from pathlib import Path
# Se corre desde la raíz del repo:  python docs/contraste.py   (-v muestra también los que pasan)
# Opcional: python docs/contraste.py ruta/a/Paleta.kt
RUTA = Path(sys.argv[1]) if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else \
    Path(__file__).resolve().parent.parent / "app/src/main/java/com/example/crisalida/ui/theme/Paleta.kt"
src=RUTA.read_text(encoding="utf-8")
P={}
for m in re.finditer(r"val (\w+): Color get\(\) = (?:c\(0xFF(\w{6}), 0xFF(\w{6})\)|Color\(0xFF(\w{6})\))",src):
    n,a,b,f=m.groups(); P[n]=(a or f,b or f)
def lum(h):
    r,g,b=[int(h[i:i+2],16)/255 for i in (0,2,4)]
    f=lambda c:c/12.92 if c<=0.03928 else ((c+0.055)/1.055)**2.4
    return 0.2126*f(r)+0.7152*f(g)+0.0722*f(b)
def cr(a,b):
    la,lb=lum(a),lum(b);
    if la<lb: la,lb=lb,la
    return (la+0.05)/(lb+0.05)
# (descripción, texto, fondo, umbral)
PARES=[
 ("Título de pantalla (tituloRosa) sobre fondo de la app","tituloRosa","fondoApp",4.5),
 ("Título (titulo) sobre fondo de la app","titulo","fondoApp",4.5),
 ("Título (titulo) sobre tarjeta blanca","titulo","superficie",4.5),
 ("Sugerencia de servicios (13.12): título sobre fondoIntro","titulo","fondoIntro",4.5),
 ("Sugerencia de servicios (13.12): textoCampo sobre fondoIntro","textoCampo","fondoIntro",4.5),
 ("Sugerencia de servicios (13.12): textoCampo sobre tarjeta blanca","textoCampo","superficie",4.5),
 ("Sugerencia de servicios (13.12): textoGris sobre tarjeta blanca","textoGris","superficie",4.5),
 ("Texto principal sobre fondo de la app","textoPrincipal","fondoApp",4.5),
 ("Texto principal sobre tarjeta","textoPrincipal","tarjetaGris",4.5),
 ("Texto gris (textoGris) sobre fondo de la app","textoGris","fondoApp",4.5),
 ("Texto gris sobre tarjeta (tarjetaGris)","textoGris","tarjetaGris",4.5),
 ("Texto suave sobre superficie suave","textoSuave","superficieSuave",4.5),
 ("Subtítulo de la barra superior (grisInicio) sobre fondo","grisInicio","fondoApp",4.5),
 ("Pestañas inferiores sin seleccionar (iconosBarraNormal) sobre rosaBarra","iconosBarraNormal","rosaBarra",4.5),
 ("Pestaña inferior seleccionada sobre su pastilla (rosaTarjeta)","vino","rosaTarjeta",4.5),
 ("Pestaña inferior seleccionada (vino) sobre rosaBarra","vino","rosaBarra",4.5),
 ("Salida de emergencia (textoEmergencia) sobre moradoEmergencia","textoEmergencia","moradoEmergencia",4.5),
 ("Marcador de texto (placeholder) sobre campo","placeholder","campo",4.5),
 ("Chip seleccionado: blanco sobre vinoFijo","blanco","vinoFijo",4.5),
 ("Chip normal: textoPrincipal sobre chipNormal","textoPrincipal","chipNormal",4.5),
 ("Chip de reto seleccionado (verde): blanco sobre verdeChip","blanco","verdeChip",4.5),
 ("Botón Comprar: blanco sobre verdeBoton","blanco","verdeBoton",4.5),
 ("Botón principal Perfil: blanco sobre verdeOscuro","blanco","verdeOscuro",4.5),
 ("Botón lila (inicio de sesión, registro...): blanco sobre botonEntrar","blanco","botonEntrar",4.5),
 ("Radar: textoSobreMorado sobre moradoAcento","textoSobreMorado","moradoAcento",4.5),
 ("Lila como texto (textoEnlace) sobre fondo de la app","textoEnlace","fondoApp",4.5),
 ("Lila como texto (textoEnlace) sobre tarjeta","textoEnlace","superficie",4.5),
 ("Texto secundario (placeholder) sobre fondo de la app","placeholder","fondoApp",4.5),
 ("Texto secundario (placeholder) sobre tarjeta","placeholder","tarjetaGris",4.5),
 ("Borde lila (botonEntrar) sobre fondo de la app (gráfico, 3:1)","botonEntrar","fondoApp",3.0),
 ("Botón vino: blanco sobre botonVino","blanco","botonVino",4.5),
 ("Pestaña de Perfil seleccionada: blanco sobre avatarSeleccionado","blanco","avatarSeleccionado",4.5),
 ("Pestaña de Perfil sin seleccionar: textoGris sobre barraFondo","textoGris","barraFondo",4.5),
 ("Etiqueta verde (verdeSuaveTexto) sobre verdeSuaveFondo","verdeSuaveTexto","verdeSuaveFondo",4.5),
 ("Etiqueta ámbar (amarilloTexto) sobre amarilloFondo","amarilloTexto","amarilloFondo",4.5),
 ("Punto verde (verdeTextoPunto) sobre fondoEtiquetaVendedora","verdeTextoPunto","fondoEtiquetaVendedora",4.5),
 ("Texto en etiqueta de vendedora (textoPrincipal) sobre fondoEtiquetaVendedora","textoPrincipal","fondoEtiquetaVendedora",4.5),
 ("Etiqueta azul","etiquetaAzulTexto","etiquetaAzulFondo",4.5),
 ("Etiqueta morada","etiquetaMoradaTexto","etiquetaMoradaFondo",4.5),
 ("Etiqueta naranja","etiquetaNaranjaTexto","etiquetaNaranjaFondo",4.5),
 ("Etiqueta verde","etiquetaVerdeTexto","etiquetaVerdeFondo",4.5),
 ("Etiqueta ámbar","etiquetaAmbarTexto","etiquetaAmbarFondo",4.5),
 ("Error (error) sobre fondoError","error","fondoError",4.5),
 ("Éxito (exito) sobre fondoExito","exito","fondoExito",4.5),
 ("Barra de progreso (barraProgreso) sobre barraFondo (gráfico, 3:1)","barraProgreso","barraFondo",3.0),
 ("Icono gris sobre fondo (3:1)","iconoGris","fondoApp",3.0),
]
# Pares que todavía NO pasan y están fuera de las cinco pantallas revisadas: se muestran como pendientes (no hacen fallar el script)
PENDIENTES=[
]
def tabla(extra=None):
    out=[]
    for d,t,f,u in PARES:
        for i,modo in enumerate(("claro","oscuro")):
            r=cr(P[t][i],P[f][i]); out.append((d,modo,P[t][i],P[f][i],r,u,r>=u))
    return out
if __name__=="__main__":
    fallan=0
    for d,modo,t,f,r,u,ok in tabla():
        if not ok or "-v" in sys.argv:
            print(("FALLA " if not ok else "ok    ")+f"{r:5.2f} (mín {u}) {modo:6} #{t} sobre #{f}  {d}"); fallan+= (not ok)
    for d,t,f,u in PENDIENTES:
        for i,modo in enumerate(("claro","oscuro")):
            r=cr(P[t][i],P[f][i])
            if r<u: print(f"PENDIENTE {r:5.2f} (mín {u}) {modo:6} {d}")
    print("fallan:",fallan)
    sys.exit(1 if fallan else 0)