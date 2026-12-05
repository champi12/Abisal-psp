"""Lector mínimo de archivos M3G (JSR-184) como los que escribe nuestro exportador: saca de
cada Mesh su ID de usuario, su transformación, posiciones, coordenadas de textura y triángulos.
Lo usa tools/blender/miniatura.py para dibujar las criaturas exactamente como el juego (las UV
del atlas salen del archivo, no del script del modelo, que puede empaquetarlo distinto)."""
import math
import struct
import zlib

ID = bytes([0xAB, 0x4A, 0x53, 0x52, 0x31, 0x38, 0x34, 0xBB, 0x0D, 0x0A, 0x1A, 0x0A])


class R:
    def __init__(self, b):
        self.b, self.p = b, 0

    def u8(self):
        v = self.b[self.p]
        self.p += 1
        return v

    def i8(self):
        return struct.unpack_from('<b', self.b, self._av(1))[0]

    def u16(self):
        return struct.unpack_from('<H', self.b, self._av(2))[0]

    def i16(self):
        return struct.unpack_from('<h', self.b, self._av(2))[0]

    def u32(self):
        return struct.unpack_from('<I', self.b, self._av(4))[0]

    def f(self):
        return struct.unpack_from('<f', self.b, self._av(4))[0]

    def _av(self, n):
        p = self.p
        self.p += n
        return p


def _obj3d(r):
    uid = r.u32()
    for _ in range(r.u32()):
        r.u32()
    for _ in range(r.u32()):
        r.u32()
        r.p += r.u32()
    return uid


def _mat_mul(a, b):
    return [sum(a[i * 4 + k] * b[k * 4 + j] for k in range(4)) for i in range(4) for j in range(4)]


def _transformable(r):
    m = [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]
    if r.u8():
        t = (r.f(), r.f(), r.f())
        s = (r.f(), r.f(), r.f())
        ang = r.f()
        ax = (r.f(), r.f(), r.f())
        T = [1, 0, 0, t[0], 0, 1, 0, t[1], 0, 0, 1, t[2], 0, 0, 0, 1]
        l = math.sqrt(sum(c * c for c in ax))
        if l > 1e-9 and ang != 0:
            x, y, z = (c / l for c in ax)
            c, sn = math.cos(math.radians(ang)), math.sin(math.radians(ang))
            C = 1 - c
            Rm = [x * x * C + c, x * y * C - z * sn, x * z * C + y * sn, 0,
                  y * x * C + z * sn, y * y * C + c, y * z * C - x * sn, 0,
                  z * x * C - y * sn, z * y * C + x * sn, z * z * C + c, 0, 0, 0, 0, 1]
        else:
            Rm = [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1]
        S = [s[0], 0, 0, 0, 0, s[1], 0, 0, 0, 0, s[2], 0, 0, 0, 0, 1]
        m = _mat_mul(_mat_mul(T, Rm), S)
    if r.u8():
        g = [r.f() for _ in range(16)]
        m = _mat_mul(m, g)
    return m


def _node(r):
    m = _transformable(r)
    r.u8(); r.u8(); r.u8(); r.u32()
    if r.u8():
        r.u8(); r.u8(); r.u32(); r.u32()
    return m


def leer(ruta):
    """lista de piezas: dict(id, matriz, pos [(x,y,z)], uv [(s,t)] o None, tris [(a,b,c)])"""
    d = open(ruta, 'rb').read()
    assert d[:12] == ID, ruta
    p = 12
    objs = [None]  # index 0 = null
    while p < len(d):
        comp = d[p]
        total, sin = struct.unpack_from('<II', d, p + 1)
        datos = d[p + 9:p + total - 4]
        if comp:
            datos = zlib.decompress(datos)
        p += total
        q = 0
        while q < len(datos):
            tipo = datos[q]
            ln = struct.unpack_from('<I', datos, q + 1)[0]
            cuerpo = datos[q + 5:q + 5 + ln]
            q += 5 + ln
            objs.append(_objeto(tipo, cuerpo))
    piezas = []
    for o in objs:
        if not isinstance(o, tuple) or len(o) != 5 or o[0] != 'mesh':
            continue
        _, uid, m, vbi, subs = o
        vb = objs[vbi]
        pa = objs[vb['pos']]
        sc, bias = vb['pscale'], vb['pbias']
        pos = [tuple(pa[i * 3 + k] * sc + bias[k] for k in range(3)) for i in range(len(pa) // 3)]
        uv = None
        if vb['tex']:
            ta, tb, ts, _ = vb['tex']
            arr = objs[ta]
            tn = arr.n
            uv = [(arr[i * tn] * ts + tb[0], arr[i * tn + 1] * ts + tb[1]) for i in range(len(arr) // tn)]
        tris = []
        for ib, _ap in subs:
            idx, lens = objs[ib]
            k = 0
            for L in lens:
                s = idx[k:k + L]
                for j in range(L - 2):
                    a, b, c = s[j], s[j + 1], s[j + 2]
                    tris.append((a, b, c) if j % 2 == 0 else (b, a, c))
                k += L
        piezas.append(dict(id=uid, matriz=m, pos=pos, uv=uv, tris=tris))
    return piezas


def _objeto(tipo, b):
    r = R(b)
    if tipo == 20:  # VertexArray
        _obj3d(r)
        size, ncomp, enc, nv = r.u8(), r.u8(), r.u8(), r.u16()
        vals = []
        prev = [0] * ncomp
        for _ in range(nv):
            for c in range(ncomp):
                v = r.i8() if size == 1 else r.i16()
                if enc:
                    v = prev[c] + v
                    if size == 1:
                        v = (v + 128) % 256 - 128
                    else:
                        v = (v + 32768) % 65536 - 32768
                    prev[c] = v
                vals.append(v)
        return _Arr(vals, ncomp)
    if tipo == 21:  # VertexBuffer
        _obj3d(r)
        r.p += 4
        pos = r.u32()
        pbias = (r.f(), r.f(), r.f())
        pscale = r.f()
        r.u32(); r.u32()
        tex = None
        for k in range(r.u32()):
            ta = r.u32()
            tb = (r.f(), r.f(), r.f())
            ts = r.f()
            if k == 0:
                tex = [ta, tb, ts, 0]
        return {'pos': pos, 'pbias': pbias, 'pscale': pscale, 'tex': tex}
    if tipo == 11:  # TriangleStripArray
        _obj3d(r)
        enc = r.u8()
        if enc in (0, 1, 2):
            start = r.u32() if enc == 0 else (r.u8() if enc == 1 else r.u16())
            idx = None
        else:
            n = r.u32()
            idx = [r.u32() if enc == 128 else (r.u8() if enc == 129 else r.u16()) for _ in range(n)]
        lens = [r.u32() for _ in range(r.u32())]
        if idx is None:
            idx = list(range(start, start + sum(lens)))
        return (idx, lens)
    if tipo == 14:  # Mesh
        uid = _obj3d(r)
        m = _node(r)
        vb = r.u32()
        subs = [(r.u32(), r.u32()) for _ in range(r.u32())]
        return ('mesh', uid, m, vb, subs)
    return None


class _Arr(list):
    def __init__(self, vals, n):
        super().__init__(vals)
        self.n = n

