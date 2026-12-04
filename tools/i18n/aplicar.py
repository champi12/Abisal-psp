"""Applies the translations: every UI literal that has an English version becomes T.s(n),
and T.java holds both languages (chosen from the console's system language).
Usage: python3 tools/i18n/aplicar.py   (run once on the Spanish-only sources)"""
import json, os, re, sys
D = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(D, '..', '..', 'game', 'src', 'abisal')
sys.path.insert(0, D)
from extraer import candidatos, EXCL_FILES

textos = json.load(open(os.path.join(D, 'textos.json'), encoding='utf-8'))
en = {}
for n in range(1, 7):
    for linea in open(os.path.join(D, 'en%d.txt' % n), encoding='utf-8'):
        linea = linea.rstrip('\n')
        if not linea:
            continue
        i, t = linea.split('|', 1)
        en[int(i)] = t
pares = []          # (es, en) for each translated text, in id order
ident = {}
for i, x in enumerate(textos):
    if i in en and en[i] != x['es']:
        ident[x['es']] = len(pares)
        pares.append((x['es'], en[i]))
# lines that name files, models or keys: never touched
NO = ('pp(', 'partes(', '.m3g', 'mmed', 'm3g(', 'm3gPanel(', 'malla(', 'Galeria(', 'RecordStore', 'abisal_opciones',
      'NOMBRES', 'cargar(')
cambios = 0
for fn in sorted(os.listdir(SRC)):
    if not fn.endswith('.java') or fn in EXCL_FILES or fn == 'T.java':
        continue
    ruta = os.path.join(SRC, fn)
    lineas = open(ruta, encoding='utf-8').read().split('\n')
    for k, linea in enumerate(lineas):
        if any(n in linea for n in NO):
            continue
        cs = candidatos(linea)
        for (a, b, s) in reversed(cs):
            if s in ident:
                linea = linea[:a] + 'T.s(%d)' % ident[s] + linea[b:]
                cambios += 1
        lineas[k] = linea
    open(ruta, 'w', encoding='utf-8').write('\n'.join(lineas))

def lit(s):
    return '"' + s + '"'
with open(os.path.join(SRC, 'T.java'), 'w', encoding='utf-8') as o:
    o.write('package abisal;\n\n/**\n * The game\'s texts in Spanish and English (tools/i18n). The language follows the\n'
            ' * console\'s: Spanish when the PSP is set to Spanish, English otherwise.\n */\n')
    o.write('final class T {\n    /** true: English */\n    static final boolean EN = j2me.VM.idioma() != 3;\n\n')
    o.write('    static String s(int i) {\n        return EN ? EN_T[i] : ES_T[i];\n    }\n\n')
    o.write('    private static final String[] ES_T = {\n')
    o.write(',\n'.join('            ' + lit(a) for a, _ in pares))
    o.write(' };\n\n    private static final String[] EN_T = {\n')
    o.write(',\n'.join('            ' + lit(b) for _, b in pares))
    o.write(' };\n}\n')
print('textos', len(pares), 'sustituciones', cambios)
