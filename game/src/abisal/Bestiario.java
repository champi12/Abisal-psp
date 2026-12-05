package abisal;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * The bestiary: every creature and plant the hand scanner can record. Hold L with the
 * scanner pointed at something for a moment; its entry (a short field note) then shows
 * in the PDA (L inside the PDA). Codes: 0-13 small fauna (the Peces species), 14-28 big
 * and dangerous fauna, 29-46 flora.
 */
final class Bestiario {
    static final int PECES = 0, DEP = 14, ACORAZADO = 18, ESCUPIDOR = 19, COLOSO = 20, GUARDIAN = 21,
            MEDUSA_LUNA = 22, ERRANTE = 23, VELO = 24, AGUIJONERO = 25, MEDUSA_RAYO = 26, CHILLON = 27,
            RONDADOR = 28, FLORA = 29, GUSANO = 47, RAYA = 48, CABALLITO = 49, FAROL_L = 50, RAYA_P = 51,
            LANZA = 52, ROEHUESOS = 53, PECES2 = 54, FLORA2 = 64, BOMBA = 72,
            LAPA = 73, MORDISQUERO = 74, DESTELLADOR = 75, TINTERO = 76;
    /** the new zones' scenery with an entry, in code order from FLORA2 */
    static final int[] FLORA2_TIPO = { Mundo.P_AGUJA, Mundo.P_GEODA, Mundo.P_FLORCRISTAL, Mundo.P_VERTEBRA,
            Mundo.P_CRANEO, Mundo.P_COLMILLO, Mundo.P_TUETANO, Mundo.P_AZUFRE };
    /** prop kinds with an entry, in code order from FLORA */
    static final int[] FLORA_TIPO = { Mundo.P_ABANICO, Mundo.P_TUBOS, Mundo.P_ALGA, Mundo.P_LANZA, Mundo.P_FLOR,
            Mundo.P_PASTO, Mundo.P_ESPONJA, Mundo.P_TUBOG, Mundo.P_LIRIO, Mundo.P_CORALCENIZA, Mundo.P_ANEMONA,
            Mundo.P_HIERBA, Mundo.P_ESPINO, Mundo.P_HONGO, Mundo.P_VEJIGA, Mundo.P_CRISTALT, Mundo.P_OPALO,
            Mundo.P_FUMAROLA };
    /**
     * A code is a creature unless it falls inside the flora block. Anything at or above
     * GUSANO is an extra creature (worm, rays, seahorse, lanternfish): with a plain range
     * test those ended up labelled as plants.
     */
    static boolean esFauna(int c) {
        return c < FLORA || (c >= GUSANO && c < FLORA2) || c >= BOMBA;
    }

    /** 0 = small fauna, 1 = large fauna, 2 = flora, 3 = minerals and vents */
    static int grupo(int c) {
        if (c >= FLORA2 && c < BOMBA) {
            int t = FLORA2_TIPO[c - FLORA2];
            return t == Mundo.P_FLORCRISTAL || t == Mundo.P_TUETANO ? 2 : 3;
        }
        if (!esFauna(c)) {
            int idx = c - FLORA;
            if (idx >= 0 && idx < FLORA_TIPO.length) {
                int tipo = FLORA_TIPO[idx];
                if (tipo == Mundo.P_CRISTALT || tipo == Mundo.P_OPALO || tipo == Mundo.P_FUMAROLA) {
                    return 3;
                }
            }
            return 2;
        }
        return (c < DEP || c == RAYA || c == CABALLITO || c == RAYA_P || c == FAROL_L || (c >= PECES2 && c < FLORA2)) ? 0 : 1;
    }

    static int colorGrupo(int g) {
        switch (g) {
        case 0:
            return 0x9fe0ff;
        case 1:
            return 0xffb08a;
        case 2:
            return 0x9fffa0;
        default:
            return 0xd9c9a4;
        }
    }

    static final String[] GRUPO = { "Fauna", T.s(64), "Flora", T.s(103) };

    static final String[] NOMBRE = {
            // small fauna (Peces species order)
            T.s(17), T.s(63), T.s(89), T.s(137), T.s(97), T.s(26), T.s(110),
            T.s(95), T.s(24), T.s(20), T.s(168), T.s(116),
            T.s(71), T.s(56),
            // big fauna
            T.s(52), T.s(9), T.s(0), T.s(104), T.s(1),
            T.s(58), T.s(35), T.s(78), T.s(99), T.s(57),
            T.s(175), T.s(2), T.s(101), T.s(29), T.s(151),
            // flora
            T.s(37), T.s(39), T.s(6), T.s(139), T.s(65), T.s(109),
            T.s(60), T.s(170), T.s(92), T.s(38), T.s(12), T.s(82),
            T.s(59), T.s(84), T.s(174), T.s(47), T.s(245),
            T.s(72),
            // 0.25
            T.s(79), T.s(145), T.s(18), T.s(62), T.s(148),
            // the new zones
            T.s(88), T.s(150), T.s(121), T.s(144), T.s(129), T.s(4), T.s(124),
            T.s(22), T.s(133), T.s(117), T.s(127), T.s(125),
            T.s(3), T.s(73), T.s(66), T.s(178),
            T.s(49), T.s(34), T.s(69), T.s(42),
            T.s(16),
            T.EN ? "Sand leech" : "Lapa de arena",
            T.EN ? "Biter" : "Mordisquero",
            T.EN ? "Flasher" : "Destellador",
            T.EN ? "Inker" : "Tintero" };
    static final String[][] TEXTO = {
            { T.s(131), T.s(164),
                    T.s(188) },
            { T.s(114), T.s(209),
                    T.s(207) },
            { T.s(172), T.s(176),
                    T.s(200) },
            { T.s(135), T.s(87) },
            { T.s(21), T.s(165) },
            { T.s(31), T.s(159) },
            { T.s(81), T.s(212) },
            { T.s(96), T.s(160) },
            { T.s(25), T.s(105) },
            { T.s(54), T.s(48) },
            { T.s(169), T.s(107) },
            { T.s(154), T.s(187) },
            { T.s(77), T.s(5) },
            { T.s(132), T.s(182),
                    T.s(228) },
            { T.s(51), T.s(206) },
            { T.s(10), T.s(183) },
            { T.s(19), T.s(194) },
            { T.s(156), T.s(155) },
            { T.s(23), T.s(90) },
            { T.s(177), T.s(246) },
            { T.s(75), T.s(221), T.s(226) },
            { T.s(91), T.s(111), T.s(157) },
            { T.s(98), T.s(230) },
            { T.s(76), T.s(8),
                    T.s(244) },
            { T.s(32), T.s(94),
                    T.s(220) },
            { T.s(113), T.s(190),
                    T.s(242) },
            { T.s(100), T.s(204) },
            { T.s(45), T.s(205) },
            { T.s(28), T.s(234) },
            { T.s(40), T.s(201) },
            { T.s(143), T.s(201) },
            { T.s(7), T.s(227) },
            { T.s(140), T.s(44) },
            { T.s(68), T.s(232) },
            { T.s(141), T.s(196) },
            { T.s(61), T.s(192) },
            { T.s(171), T.s(193) },
            { T.s(67), T.s(219) },
            { T.s(41), T.s(237) },
            { T.s(13), T.s(86) },
            { T.s(83), T.s(93) },
            { T.s(14), T.s(102) },
            { T.s(85), T.s(233) },
            { T.s(138), T.s(241),
                    T.s(167) },
            { T.s(46), T.s(106) },
            { T.s(74), T.s(199) },
            { T.s(30), T.s(108) },
            { T.s(80), T.s(218),
                    T.s(222) },
            { T.s(146), T.s(191),
                    T.s(214) },
            { T.s(134), T.s(215),
                    T.s(189) },
            { T.s(118), T.s(239),
                    T.s(229) },
            { T.s(147), T.s(185),
                    T.s(224) },
            { T.s(161), T.s(208),
                    T.s(216), T.s(50) },
            { T.s(11), T.s(153),
                    T.s(238) },
            { T.s(122), T.s(235),
                    T.s(36) },
            { T.s(27), T.s(240) },
            { T.s(112), T.s(213) },
            { T.s(123), T.s(195) },
            { T.s(128), T.s(203) },
            { T.s(130), T.s(243) },
            { T.s(115), T.s(202) },
            { T.s(126), T.s(210) },
            { T.s(119), T.s(173) },
            { T.s(120), T.s(136) },
            { T.s(142), T.s(197),
                    T.s(236) },
            { T.s(149), T.s(231) },
            { T.s(70), T.s(158) },
            { T.s(179), T.s(211) },
            { T.s(53), T.s(217) },
            { T.s(33), T.s(198) },
            { T.s(166), T.s(184) },
            { T.s(43), T.s(225) },
            { T.s(152), T.s(180),
                    T.s(162), T.s(181) },
            { T.EN ? "A flat fish buried in the sand of the outer plains, only its eyes showing."
                    : "Pez plano enterrado en la arena de la llanura exterior; solo asoman los ojos.",
                    T.EN ? "It leaps at whatever swims low over it and sucks air from the suit. R tears it off; the thruster shakes it loose."
                            : "Salta sobre lo que nada bajo y chupa el aire del traje. R la arranca; el impulsor la sacude." },
            { T.EN ? "Small big-eyed fish of the shallows and the outer plains at night, in twos and threes."
                    : "Pececillo de ojos enormes de los bajíos y las llanuras de noche, en grupos de dos o tres.",
                    T.EN ? "Light draws them: they nip and their bites drain the flashlight. In the dark they ignore you."
                            : "La luz los atrae: muerden y sus mordiscos gastan la linterna. A oscuras te ignoran." },
            { T.EN ? "A tiny jelly hanging still on the outer plains at night, nearly invisible without light."
                    : "Medusa diminuta, quieta en las llanuras exteriores de noche; casi invisible sin luz.",
                    T.EN ? "Brush it and it bursts in a blinding flash that calls the hunters. The flashlight shows it; a harpoon pops it safely."
                            : "Si la rozas estalla en un destello que ciega y atrae a los cazadores. La linterna la delata; el arpón la revienta sin peligro." },
            { T.EN ? "A curious little squid of the shallows. It stalks you and creeps closer when you look away."
                    : "Calamar pequeño y curioso de los bajíos. Te acecha y se acerca cuando no lo miras.",
                    T.EN ? "Up close it squirts ink in your mask. Vehicles scare it off."
                            : "De cerca te echa tinta en la máscara. Los vehículos lo espantan." } };
    static final int N = NOMBRE.length;
    /** the notes re-wrapped to the width of the entry panel */
    static final String[][] LINEAS = new String[N][];
    static {
        for (int i = 0; i < N; i++) {
            StringBuffer sb = new StringBuffer();
            for (int k = 0; k < TEXTO[i].length; k++) {
                if (k > 0) {
                    sb.append(' ');
                }
                sb.append(TEXTO[i][k]);
            }
            LINEAS[i] = envolver(sb.toString(), 40);
        }
    }

    static String[] envolver(String s, int ancho) {
        String[] tmp = new String[12];
        int n = 0, ini = 0;
        while (ini < s.length() && n < tmp.length) {
            int fin = Math.min(s.length(), ini + ancho);
            if (fin < s.length()) {
                int esp = s.lastIndexOf(' ', fin);
                if (esp > ini) {
                    fin = esp;
                }
            }
            tmp[n++] = s.substring(ini, fin).trim();
            ini = fin + 1;
        }
        String[] r = new String[n];
        System.arraycopy(tmp, 0, r, 0, n);
        return r;
    }

    final boolean[] conocido = new boolean[N];
    int sel;
    /**
     * the open entry's thumbnail (pre-rendered offline in Blender, a small palette PNG):
     * only one is in memory, loaded when the entry is first shown and dropped on change,
     * so the bestiary costs one tiny decode per selection and nothing per frame
     */
    private Image mini;
    private int miniCod = -1;
    /** the open entry's notes, wrapped around the thumbnail (done once per selection) */
    private String[] lineas;

    static final int MX = 352, MY = 48, MW = 96, MH = 72;

    private void prepararEntrada(Graphics g) {
        if (miniCod == sel) {
            return;
        }
        miniCod = sel;
        mini = null;
        try {
            mini = Image.createImage("/mini/" + sel + ".png");
        } catch (Throwable e) {
            mini = null; // no thumbnail: the text takes the whole width
        }
        lineas = envolverPx(g, LINEAS[sel], mini != null);
    }

    /** re-wraps the notes by pixel width: narrow beside the thumbnail, full below it */
    static String[] envolverPx(Graphics g, String[] orig, boolean conMini) {
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < orig.length; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(orig[i]);
        }
        String s = sb.toString();
        String[] tmp = new String[16];
        int n = 0, ini = 0, len = s.length();
        while (ini < len && n < tmp.length) {
            int y = 84 + n * 14;
            int ancho = conMini && y < MY + MH + 2 ? MX - 6 - 202 : 452 - 6 - 202;
            int fin = ini, ultimo = -1;
            while (fin < len) {
                int esp = s.indexOf(' ', fin + 1);
                int f2 = esp < 0 ? len : esp;
                if (Iconos.ancho(g, s.substring(ini, f2)) > ancho && ultimo >= 0) {
                    break;
                }
                ultimo = f2;
                fin = f2;
                if (esp < 0) {
                    break;
                }
            }
            if (ultimo < 0) {
                ultimo = Math.min(len, ini + 1);
            }
            tmp[n++] = s.substring(ini, ultimo).trim();
            ini = ultimo + 1;
        }
        String[] r = new String[n];
        System.arraycopy(tmp, 0, r, 0, n);
        return r;
    }

    /** the PDA closed: free the thumbnail */
    void soltarMini() {
        mini = null;
        miniCod = -1;
        lineas = null;
    }

    int total() {
        int n = 0;
        for (int i = 0; i < N; i++) {
            if (conocido[i]) {
                n++;
            }
        }
        return n;
    }

    private int mejor;
    private float mejorD;

    /** keep the closest candidate within the scanner's cone */
    private void candidato(Partida p, float x, float y, float z, int codigo, float radio) {
        float ox = x - p.px, oy = y - p.py, oz = z - p.pz;
        float d = j2me.FMath.sqrt(ox * ox + oy * oy + oz * oz);
        float alcance = 10 + radio;
        if (d > alcance || d >= mejorD) {
            return;
        }
        if (d > radio + 0.5f && (ox * p.fx + oy * p.fy + oz * p.fz) < d * 0.88f) {
            return;
        }
        mejorD = d;
        mejor = codigo;
    }

    /** the code of what the scanner points at (closest in its cone), or -1 */
    int apuntado(Partida p) {
        mejor = -1;
        mejorD = 99;
        Peces pc = p.peces;
        for (int i = 0; i < Peces.N; i++) {
            if (pc.vivo[i]) {
                int e = pc.especie[i];
                int cod = e >= 18 ? PECES2 + e - 18
                        : (e == 14 ? RAYA : (e == 15 ? CABALLITO : (e == 16 ? FAROL_L : (e == 17 ? RAYA_P : PECES + e))));
                candidato(p, pc.x[i], pc.y[i], pc.z[i], cod, Peces.RADIO[e]);
            }
        }
        Depredadores d = p.depredadores;
        for (int i = 0; i < Depredadores.ND; i++) {
            if (d.dVivo[i]) {
                if (!(d.dTipo[i] == Depredadores.GUSANO && d.dOculto[i])) {
                    int t = d.dTipo[i];
                    candidato(p, d.dx[i], d.dy[i], d.dz[i], t == Depredadores.GUSANO ? GUSANO
                            : (t == Depredadores.VITREA ? LANZA : (t == Depredadores.ROEHUESOS ? ROEHUESOS : DEP + t)), 1);
                }
            }
        }
        for (int i = 0; i < Depredadores.NA; i++) {
            if (d.aVivo[i]) {
                candidato(p, d.ax[i], d.ay[i] + 0.5f, d.az[i], ACORAZADO, 1.5f);
            }
        }
        for (int i = 0; i < Depredadores.NS; i++) {
            if (d.sVivo[i]) {
                candidato(p, d.sx[i], d.sy[i], d.sz[i], ESCUPIDOR, 0.5f);
            }
        }
        if (d.cVivo) {
            candidato(p, d.cx, d.cy, d.cz, COLOSO, 20);
        }
        if (d.gVivo) {
            candidato(p, d.gx, d.gy, d.gz, GUARDIAN, 8);
        }
        if (d.mlVivo) {
            candidato(p, d.mlx, d.mly, d.mlz, MEDUSA_LUNA, 8);
        }
        if (d.eVivo) {
            candidato(p, d.ex, d.ey, d.ez, ERRANTE, 14);
        }
        if (d.vVivo) {
            for (int k = 0; k < Depredadores.NV; k += 2) {
                candidato(p, d.vsx[k], d.vsy[k], d.vsz[k], VELO, 3);
            }
        }
        Hostiles h = p.hostiles;
        for (int i = 0; i < Hostiles.NAG; i++) {
            if (h.agVivo[i]) {
                candidato(p, h.agx[i], h.agy[i], h.agz[i], AGUIJONERO, 0.4f);
            }
        }
        for (int i = 0; i < Hostiles.NMR; i++) {
            if (h.mrVivo[i]) {
                candidato(p, h.mrx[i], h.mry[i], h.mrz[i], MEDUSA_RAYO, 1);
            }
        }
        if (h.chVivo) {
            candidato(p, h.chx, h.chy, h.chz, CHILLON, 1);
        }
        for (int i = 0; i < Hostiles.NBO; i++) {
            if (h.boVivo[i]) {
                candidato(p, h.box[i], h.boy[i], h.boz[i], BOMBA, 0.6f);
            }
        }
        for (int i = 0; i < Hostiles.NRO; i++) {
            if (h.roVivo[i]) {
                candidato(p, h.rox[i], h.roy[i], h.roz[i], RONDADOR, 1);
            }
        }
        for (int i = 0; i < Hostiles.NLA; i++) {
            if (h.laVivo[i]) {
                candidato(p, h.lax[i], h.lay[i], h.laz[i], LAPA, 0.5f);
            }
        }
        for (int i = 0; i < Hostiles.NMO; i++) {
            if (h.moVivo[i]) {
                candidato(p, h.mox[i], h.moy[i], h.moz[i], MORDISQUERO, 0.4f);
            }
        }
        for (int i = 0; i < Hostiles.NDE; i++) {
            if (h.deVivo[i]) {
                candidato(p, h.dex[i], h.dey[i], h.dez[i], DESTELLADOR, 0.4f);
            }
        }
        for (int i = 0; i < Hostiles.NTI; i++) {
            if (h.tiVivo[i]) {
                candidato(p, h.tix[i], h.tiy[i], h.tiz[i], TINTERO, 0.6f);
            }
        }
        // plants: only if no animal is in the cone (animals move away, plants wait)
        if (mejor < 0) {
            Mundo m = p.mundo;
            for (int i = 0; i < m.nChunks; i++) {
                Mundo.Chunk c = m.chunks[i];
                float cxm = (c.cx + 0.5f) * Mundo.LADO - p.px, czm = (c.cz + 0.5f) * Mundo.LADO - p.pz;
                if (cxm * cxm + czm * czm > 50 * 50) {
                    continue;
                }
                for (int k = 0; k < c.n; k++) {
                    if (c.quitado[k]) {
                        continue;
                    }
                    int f = codigoFlora(c.tipo[k]);
                    if (f >= 0) {
                        candidato(p, c.x[k], c.y[k] + 0.8f * c.esc[k], c.z[k], f, 0.8f * c.esc[k]);
                    }
                }
            }
        }
        return mejor;
    }

    static int codigoFlora(int tipo) {
        if (tipo == Mundo.P_VAINAS) {
            tipo = Mundo.P_ALGA;
        }
        for (int i = 0; i < FLORA_TIPO.length; i++) {
            if (FLORA_TIPO[i] == tipo) {
                return FLORA + i;
            }
        }
        for (int i = 0; i < FLORA2_TIPO.length; i++) {
            if (FLORA2_TIPO[i] == tipo) {
                return FLORA2 + i;
            }
        }
        return -1;
    }

    /** PDA bestiary screen: up/down choose, O back */
    boolean actualizar(Entrada in) {
        if (in.pulso(Entrada.CIRCULO) || in.pulso(Entrada.TRIANGULO) || in.pulso(Entrada.L)) {
            return false;
        }
        if (in.pulso(Entrada.ABAJO)) {
            sel = (sel + 1) % N;
        }
        if (in.pulso(Entrada.ARRIBA)) {
            sel = (sel + N - 1) % N;
        }
        if (in.pulso(Entrada.DER)) {
            sel = Math.min(N - 1, sel + 10);
        }
        if (in.pulso(Entrada.IZQ)) {
            sel = Math.max(0, sel - 10);
        }
        return true;
    }

    void dibujar(Graphics g, Partida p) {
        p.panelCaja(g, 20, 20, 440, 232);
        g.setColor(0x7fe8f4);
        Iconos.texto(g, T.s(15) + total() + "/" + N, 30, 28, Graphics.TOP | Graphics.LEFT);
        int vis = 14;
        int ini = Math.max(0, Math.min(N - vis, sel - vis / 2));
        for (int k = 0; k < vis && ini + k < N; k++) {
            int i = ini + k;
            int y = 46 + k * 13;
            if (i == sel) {
                g.setColor(0x1d4a58);
                g.fillRect(26, y - 2, 160, 12);
            }
            int gr = grupo(i);
            g.setColor(conocido[i] ? colorGrupo(gr) : 0x5a7a84);
            Iconos.texto(g, conocido[i] ? NOMBRE[i] : "- - - - -", 32, y, Graphics.TOP | Graphics.LEFT);
        }
        // the entry
        g.setColor(0x0b2430);
        g.fillRect(194, 44, 258, 180);
        if (conocido[sel]) {
            g.setColor(0xffffff);
            Iconos.texto(g, NOMBRE[sel], 202, 50, Graphics.TOP | Graphics.LEFT);
            int gra = grupo(sel);
            g.setColor(colorGrupo(gra));
            Iconos.texto(g, GRUPO[gra], 202, 64, Graphics.TOP | Graphics.LEFT);
            prepararEntrada(g);
            if (mini != null) {
                g.setColor(0x2a6a7c);
                g.drawRect(MX - 1, MY - 1, MW + 1, MH + 1);
                g.drawImage(mini, MX, MY, Graphics.TOP | Graphics.LEFT);
            }
            g.setColor(0xd8ecf0);
            String[] t = lineas;
            for (int i = 0; i < t.length && 84 + i * 14 < 222; i++) {
                Iconos.texto(g, t[i], 202, 84 + i * 14, Graphics.TOP | Graphics.LEFT);
            }
        } else {
            g.setColor(0x6a8a94);
            Iconos.texto(g, T.s(163), 202, 50, Graphics.TOP | Graphics.LEFT);
            Iconos.texto(g, T.s(55), 202, 70, Graphics.TOP | Graphics.LEFT);
            Iconos.texto(g, T.s(223), 202, 84, Graphics.TOP | Graphics.LEFT);
        }
        g.setColor(0x9fc4cc);
        Iconos.texto(g, T.s(186), 30, 236, Graphics.TOP | Graphics.LEFT);
    }
}
