"""
Verificacion de los invariantes de transicion con UNA SOLA expresion regular.

Es la misma regex que usa simulacion/LogAnalyzer.java. Tiene la forma de la red:
    T0 (.*?) ( T1 (.*?) T2 (.*?) T3  |  T4 (.*?) T5  |  T6 (.*?) T7 (.*?) T8 ) (.*?) T9
    - T0: admision
    - las tres alternativas separadas por |: el conflicto en P1 (tarjeta, alto riesgo, transferencia)
    - T9: el join en P9
Cada (.*?) es perezoso: captura lo MINIMO posible, que son los disparos de otras transacciones
intercalados entre medio.

Algoritmo: se busca un invariante completo, se lo borra del log dejando lo que estaba intercalado
(los grupos capturados) y se repite hasta que no haya mas. Como la ejecucion termina con todas las
transacciones completas, NO debe sobrar nada: si sobra cualquier transicion, el log es invalido.

Uso:
    python RegEx.py                      (analiza transiciones.txt de esta misma carpeta)
    python RegEx.py otro_archivo.txt     (por ejemplo, un log modificado a mano)
"""
import os
import re
import sys

INVARIANTES = re.compile(r'T0(.*?)(?:T1(.*?)T2(.*?)T3|T4(.*?)T5|T6(.*?)T7(.*?)T8)(.*?)T9')

# Grupos que solo existen en cada camino: el que participo dice de que tipo es el invariante
GRUPO_TARJETA, GRUPO_ALTO_RIESGO, GRUPO_TRANSFERENCIA = 2, 4, 5


def analizar(texto):
    conteos = {"tarjeta": 0, "alto_riesgo": 0, "transferencia": 0}
    resto = re.sub(r'\s+', '', texto)
    while True:
        m = INVARIANTES.search(resto)
        if not m:
            break
        if m.group(GRUPO_TARJETA) is not None:
            conteos["tarjeta"] += 1
        elif m.group(GRUPO_ALTO_RIESGO) is not None:
            conteos["alto_riesgo"] += 1
        elif m.group(GRUPO_TRANSFERENCIA) is not None:
            conteos["transferencia"] += 1
        intercalado = "".join(g for g in m.groups() if g)
        resto = resto[:m.start()] + intercalado + resto[m.end():]
    return conteos, resto


def main():
    carpeta = os.path.dirname(os.path.abspath(__file__))
    archivo = sys.argv[1] if len(sys.argv) > 1 else os.path.join(carpeta, "transiciones.txt")

    with open(archivo, "r", encoding="utf-8") as f:
        contenido = f.read().strip()

    conteos, resto = analizar(contenido)
    completos = sum(conteos.values())

    print("Archivo:", os.path.abspath(archivo))
    print(f"  Tarjeta:       {conteos['tarjeta']}")
    print(f"  Alto riesgo:   {conteos['alto_riesgo']}")
    print(f"  Transferencia: {conteos['transferencia']}")
    print(f"  Completos:     {completos}")
    print(f"  Disparos de T9 en el log: {contenido.count('T9')}")
    if resto == "":
        print("OK: no sobro ninguna transicion, el log es valido.")
    else:
        sobrantes = len(re.findall(r'T\d+', resto)) or 1
        print(f"ERROR: el log no es valido, sobraron {sobrantes} transiciones: {resto}")


if __name__ == "__main__":
    main()
