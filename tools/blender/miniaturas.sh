#!/bin/sh
# Renderiza las miniaturas del bestiario (assets/miniaturas/NN.png, 96x72) con Blender.
#   tools/blender/miniaturas.sh          -> todas
#   tools/blender/miniaturas.sh 14 52    -> solo esas entradas
# Cada línea: código del bestiario, modelo (assets/modelos/<modelo>.py) y piezas (vacío = todas)
set -e
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
OUT="$ROOT/assets/miniaturas"
TMP=$(mktemp -d)
mkdir -p "$OUT"
LISTA="
0 burbujin
1 farolillo
2 lazofin
3 planeador
4 medusa
5 cardumen
6 pastor
7 manta
8 caracol
9 camarones
10 tortuga
11 pez_candil
12 flotador
13 erizo
14 serpiente_diente cadena=1.125
15 serpiente_anguila cadena=1.05
16 calamar
17 sapo
18 acorazado
19 escupidor
20 coloso
21 guardian
22 medusa
23 errante
24 velo
25 aguijonero
26 medusa_rayo
27 chillon
28 rondador
29 flora 1
30 flora 3
31 flora 5
32 flora 10
33 flora 12
34 flora 14
35 flora 17
36 flora 19
37 flora 21
38 flora 25
39 flora 27
40 flora 29
41 flora 32
42 flora 31
43 vejiga
44 rocas 19
45 rocas 18
46 rocas 16
47 gusano
48 raya_chispa
49 caballito
50 farol_llanura
51 raya_llanura
52 serpiente_vitrea cadena=1.0
53 serpiente_hueso cadena=0.95
54 pez_espejo
55 raspa
56 peces_zonas 1,2
57 peces_zonas 3,4
58 peces_zonas 5,6
59 peces_zonas 7,8
60 peces_zonas 9,10
61 peces_zonas 11,12
62 peces_zonas 13,14
63 peces_zonas 15,16
64 zonas 1
65 zonas 3
66 zonas 4
67 zonas 6
68 zonas 8
69 zonas 9
70 zonas 10
71 zonas 12
72 bomba_azufre
73 lapa
74 mordisquero
75 destellador
76 tintero
"
echo "$LISTA" | while read cod modelo piezas extra; do
    [ -z "$cod" ] && continue
    if [ $# -gt 0 ]; then
        case " $* " in *" $cod "*) ;; *) continue ;; esac
    fi
    if [ -f "$ROOT/assets/modelos/atlas/$modelo.json" ] && python3 -c "
import sys; sys.path.insert(0, sys.argv[1]); import m3g_leer as M
sys.exit(0 if any(p['uv'] for p in M.leer(sys.argv[2])) else 1)" "$ROOT/tools/blender" "$ROOT/assets/modelos/$modelo.m3g"; then
        # an atlas creature: straight from the game's .m3g (its UVs are what the game shows)
        blender -b -P "$ROOT/tools/blender/miniatura.py" -- "$TMP/$cod.png" "$piezas" $extra \
            "m3g=$ROOT/assets/modelos/$modelo.m3g" > "$TMP/$cod.log" 2>&1 || true
    else
        blender -b -P "$ROOT/assets/modelos/$modelo.py" -P "$ROOT/tools/blender/miniatura.py" -- "$TMP/$cod.png" \
            "$piezas" $extra > "$TMP/$cod.log" 2>&1 || true
    fi
    if [ -f "$TMP/$cod.png" ]; then
        python3 -c "
from PIL import Image; import sys
Image.open(sys.argv[1]).convert('RGB').resize((96, 72), Image.LANCZOS).save(sys.argv[2], optimize=True)
" "$TMP/$cod.png" "$OUT/$cod.png"
        echo "miniatura $cod ($modelo $piezas)"
    else
        echo "FALLO $cod ($modelo $piezas)"; tail -5 "$TMP/$cod.log"
    fi
done
rm -rf "$TMP"
