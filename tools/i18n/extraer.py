"""Extract the game's UI strings (literals) that need translating."""
import re, glob, json, sys
SRC = '/home/user/champi12-abisal-psp/game/src/abisal/'
EXCL_FILES = {'Modelos.java', 'Galeria.java', 'Log.java', 'MB.java', 'Texturas.java', 'Terreno.java', 'ModeloM3G.java',
              'Sonido.java', 'Guardado.java'}
LIT = re.compile(r'"((?:[^"\\]|\\.)*)"')

def candidatos(linea):
    """the literals of a line that are UI text (or [] if the line must not be touched)"""
    t = linea.strip()
    if 'Log.d(' in linea or t.startswith('//') or t.startswith('*') or t.startswith('/*') or 'getAppProperty' in linea \
            or t.startswith('case ') or 'Manager.createPlayer' in linea or 'getControl(' in linea:
        return []
    out = []
    for m in LIT.finditer(linea):
        s = m.group(1)
        if not re.search(r'[a-zA-ZáéíóúñÁÉÍÓÚÑüÜ]{3,}', s):
            continue
        if s.startswith('/') or s.startswith('Abisal-') or s.endswith('.m3g') or s.endswith('.wav'):
            continue
        # comparisons and keys
        pre = linea[:m.start()]
        if pre.rstrip().endswith('equals(') or pre.rstrip().endswith('.equals(') or 'equals("' + s in linea and pre.endswith('equals('):
            continue
        out.append((m.start(), m.end(), s))
    return out

if __name__ == '__main__':
    textos = {}
    for f in sorted(glob.glob(SRC + '*.java')):
        n = f.split('/')[-1]
        if n in EXCL_FILES:
            continue
        for linea in open(f, encoding='utf-8'):
            for (_, _, s) in candidatos(linea):
                textos.setdefault(s, n)
    lista = sorted(textos.items(), key=lambda x: (x[1], x[0]))
    json.dump([{"es": s, "f": fn} for s, fn in lista], open('textos.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=0)
    print(len(lista), sum(len(s) for s, _ in lista))
