#!/bin/bash
# Genera los dos diagramas entregables con mermaid-cli (mismo estilo que Mermaid por defecto):
#   bash docs/uml/generar.sh
cd "$(dirname "$0")"
mmdc -i diagrama_clases.mmd   -o diagrama_clases.png   -s 3 -w 1800 -b white
mmdc -i diagrama_secuencia.mmd -o diagrama_secuencia.png -s 3 -w 1600 -b white
cp diagrama_clases.png    "../Diagrama De clases, Sistema de procesamiento de transacciones..png"
cp diagrama_secuencia.png "../Diagrama de secuencias, fireTransition completo.png"
