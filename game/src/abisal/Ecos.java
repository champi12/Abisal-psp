package abisal;

import javax.microedition.lcdui.Graphics;
import javax.microedition.m3g.Fog;
import javax.microedition.m3g.Graphics3D;
import javax.microedition.m3g.Mesh;
import javax.microedition.m3g.Transform;

/**
 * Side quest: twelve data echoes, the emergency recorders the Halcyon crew dropped when the
 * station broke up. Each lies in a different zone, glows faintly and pings on the radar
 * when you are within 120 m. [] next to one plays its recording and gives what its
 * owner left inside. Found echoes are saved.
 */
final class Ecos {
    static final int N = 12;
    /** zone of each echo and its distance from the centre (fixed for every game) */
    private static final int[] ZONA = { Terreno.BAJIOS, Terreno.BOSQUE, Terreno.PRADERA, Terreno.MESETA,
            Terreno.TERMAL, Terreno.CANONES,
            // the second set: one warning about each zone's own killer, with what helps against it
            Terreno.MESETA, Terreno.CRISTAL, Terreno.OSARIO, Terreno.LLANURA, Terreno.BOSQUE, Terreno.ABISMO };
    final float[] x = new float[N], y = new float[N], z = new float[N];
    final boolean[] hallado = new boolean[N];
    private final Mesh malla, brillo;
    private final Transform t = new Transform();

    static final String[] TITULO = { T.s(341), T.s(342),
            T.s(343), T.s(344), T.s(345),
            T.s(346), T.s(347), T.s(348),
            T.s(349), T.s(338), T.s(339),
            T.s(340) };
    static final String[][] TEXTO = {
            { T.s(341), T.s(369),
                    T.s(363), T.s(377),
                    T.s(335) },
            { T.s(342), T.s(360),
                    T.s(359), T.s(328),
                    T.s(337) },
            { T.s(343), T.s(351),
                    T.s(376), T.s(364),
                    T.s(362) },
            { T.s(344), T.s(356),
                    T.s(378), T.s(350),
                    T.s(380) },
            { T.s(345), T.s(358),
                    T.s(383), T.s(365),
                    T.s(336) },
            { T.s(346), T.s(355),
                    T.s(385), T.s(370),
                    T.s(382) },
            { T.s(347), T.s(354),
                    T.s(372),
                    T.s(329),
                    T.s(384) },
            { T.s(348), T.s(352),
                    T.s(332),
                    T.s(374),
                    T.s(379),
                    T.EN ? "I leave you bandages: they slow the bleeding." : "Te dejo vendas: frenan el sangrado." },
            { T.s(349), T.s(353),
                    T.s(381),
                    T.s(331),
                    T.s(371) },
            { T.s(338), T.s(357),
                    T.s(373),
                    T.s(366),
                    T.s(361) },
            { T.s(339), T.s(368),
                    T.s(333),
                    T.s(334),
                    T.s(367) },
            { T.s(340), T.s(327),
                    T.s(326),
                    T.s(330),
                    T.s(375) } };
    /** what each echo leaves (item, amount, ...) */
    static final int[][] PREMIO = { { Inventario.BENGALA, 3, Inventario.BOTIQUIN, 1, Inventario.VENDA, 2 },
            { Inventario.FIBRA, 4, Inventario.BULBO, 3, Inventario.VENDA, 2 }, { Inventario.BATERIA, 2, Inventario.CABLE, 2, Inventario.VENDA, 2 },
            { Inventario.CIRCUITO, 2, Inventario.LAMINA, 2, Inventario.VENDA, 2 }, { Inventario.CRISTAL_T, 3, Inventario.KIT, 1, Inventario.VENDA, 2 },
            { Inventario.OPALO, 2, Inventario.BOYA, 1, Inventario.VENDA, 2 },
            { Inventario.BOTIQUIN, 2, Inventario.KIT, 1, Inventario.VENDA, 2 }, { Inventario.BOTIQUIN, 2, Inventario.VIDRIO, 2, Inventario.VENDA, 2 },
            { Inventario.VIROTE, 8, Inventario.BENGALA, 2, Inventario.VENDA, 2 }, { Inventario.BATERIA, 2, Inventario.CIRCUITO, 1, Inventario.VENDA, 2 },
            { Inventario.BENGALA, 2, Inventario.BOTIQUIN, 1, Inventario.VENDA, 2 },
            { Inventario.BOTIQUIN, 2, Inventario.KIT, 1, Inventario.BOYA, 1, Inventario.VENDA, 2 } };

    Ecos(Fog fog) {
        Mesh e3 = ModeloM3G.malla("/modelos/eco.m3g", fog, 255, true);
        malla = e3 != null ? e3 : Modelos.ecoDatos(fog);
        brillo = Modelos.luzBaliza(0xc080ff);
        // one point per zone, at a fixed heading from the zone's centre
        float[] pt = new float[2];
        for (int i = 0; i < N; i++) {
            Terreno.buscarPunto(ZONA[i], 40 + i * 67, 0.35f, -5000, pt);
            x[i] = pt[0];
            z[i] = pt[1];
            y[i] = Terreno.altura(pt[0], pt[1]) + 0.2f;
            Log.d("eco de datos " + (i + 1) + " en " + (int) x[i] + "," + (int) y[i] + "," + (int) z[i]);
        }
    }

    int hallados() {
        int n = 0;
        for (int i = 0; i < N; i++) {
            if (hallado[i]) {
                n++;
            }
        }
        return n;
    }

    /** the unfound echo within reach of the diver, or -1 */
    int cerca(float px, float py, float pz) {
        for (int i = 0; i < N; i++) {
            if (!hallado[i]) {
                float dx = x[i] - px, dy = y[i] + 0.5f - py, dz = z[i] - pz;
                if (dx * dx + dy * dy + dz * dz < 4.5f * 4.5f) {
                    return i;
                }
            }
        }
        return -1;
    }

    /** [] on an echo: its recording and its reward; returns the text to show */
    String[] abrir(Partida p, int i) {
        hallado[i] = true;
        int[] r = PREMIO[i];
        for (int k = 0; k < r.length; k += 2) {
            for (int q = 0; q < r[k + 1]; q++) {
                if (!p.inv.meter(r[k])) {
                    break;
                }
            }
        }
        Log.d("eco de datos " + (i + 1) + " encontrado (" + hallados() + "/" + N + ")");
        return TEXTO[i];
    }

    void dibujar(Graphics3D g3d, float px, float pz, float lejos, float tiempo) {
        for (int i = 0; i < N; i++) {
            if (hallado[i]) {
                continue;
            }
            float dx = x[i] - px, dz = z[i] - pz;
            float d2 = dx * dx + dz * dz;
            if (d2 > 140 * 140) {
                continue;
            }
            if (d2 < (lejos + 3) * (lejos + 3)) {
                t.setIdentity();
                t.postTranslate(x[i], y[i] + 0.1f * j2me.FMath.sin(tiempo * 1.3f + i), z[i]);
                t.postRotate(tiempo * 30 + i * 60, 0, 1, 0);
                g3d.render(malla, t);
            }
            // a violet pulse, fog-free: found from afar when you know where to look
            if (((int) (tiempo * 1.2f) + i) % 3 == 0) {
                t.setIdentity();
                t.postTranslate(x[i], y[i] + 0.9f, z[i]);
                float k = 0.5f + j2me.FMath.sqrt(d2) / 90;
                t.postScale(k, k, k);
                g3d.render(brillo, t);
            }
        }
    }

    /** radar: unfound echoes within range ping in violet */
    void radar(Graphics g, Partida p, int cx, int cy, int r, float rango) {
        float sy = j2me.FMath.sin(p.yaw * j2me.FMath.RAD), cyw = j2me.FMath.cos(p.yaw * j2me.FMath.RAD);
        for (int i = 0; i < N; i++) {
            if (hallado[i]) {
                continue;
            }
            float ox = x[i] - p.px, oz = z[i] - p.pz;
            float ad = -(ox * sy + oz * cyw), de = ox * cyw - oz * sy;
            if (ad * ad + de * de > rango * rango) {
                continue;
            }
            int bx = cx + (int) (de / rango * (r - 2)), by = cy - (int) (ad / rango * (r - 2));
            g.setColor(0xc080ff);
            g.fillRect(bx - 1, by - 1, 3, 3);
        }
    }
}
