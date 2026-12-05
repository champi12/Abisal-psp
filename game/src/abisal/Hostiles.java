package abisal;

import javax.microedition.m3g.Fog;
import javax.microedition.m3g.Graphics3D;
import javax.microedition.m3g.Mesh;
import javax.microedition.m3g.Transform;

import j2me.FMath;

/**
 * Zone hostiles with their own attacks (none of them just bites):
 *  - needlefish (shallows, only at night): a swarm of three that dart in straight lines
 *    and sting: poison, damage over time;
 *  - lightning jelly (kelp forest, meadows): charges up when the diver is near and
 *    discharges around itself: damage and a stun (the diver moves slowly);
 *  - canyon screecher (canyons): clings to the walls, shrieks when it spots the diver
 *    (blinding the view for a few seconds) and then swoops to bite;
 *  - abyss prowler (abyss): only its glowing lure shows in the dark; when the diver comes
 *    close it lunges, bites and drains oxygen.
 */
public final class Hostiles {
    private final Transform t = new Transform(), tp = new Transform();
    private int semilla = 777;
    float tiempo;

    // needlefish swarm
    static final int NAG = 3;
    final boolean[] agVivo = new boolean[NAG];
    final float[] agx = new float[NAG], agy = new float[NAG], agz = new float[NAG];
    final float[] agvx = new float[NAG], agvy = new float[NAG], agvz = new float[NAG], agT = new float[NAG];
    final boolean[] agDardo = new boolean[NAG];
    private final Mesh mAguijonero;
    /** seconds before a new swarm may appear (after one is wiped out or leaves) */
    private float agEspera;

    // lightning jellies
    static final int NMR = 2;
    final boolean[] mrVivo = new boolean[NMR];
    final float[] mrx = new float[NMR], mry = new float[NMR], mrz = new float[NMR];
    final float[] mrCarga = new float[NMR], mrEspera = new float[NMR], mrFase = new float[NMR];
    final int[] mrVida = new int[NMR];
    private final Mesh[] mMedusaRayo;
    /** flash of a discharge (seconds), for the arcs drawn on screen */
    float descarga;

    // canyon screecher
    boolean chVivo;
    float chx, chy, chz, chvx, chvy, chvz, chT, chRumbo;
    int chEstado; // 0 perched, 1 screeching, 2 swooping, 3 leaving
    int chVida;
    private final Mesh[] mChillon;

    // abyss prowlers
    static final int NRO = 2;
    final boolean[] roVivo = new boolean[NRO];
    final float[] rox = new float[NRO], roy = new float[NRO], roz = new float[NRO], roT = new float[NRO],
            roRumbo = new float[NRO];
    final int[] roVida = new int[NRO];
    private final Mesh[] mRondador;

    // sulphur bombs (red plateau): living sacs of sulphur gas that drift towards anything
    // that moves, swell and burst. Kill them from afar (harpoon): a knife at arm's length
    // sets them off in your face
    static final int NBO = 2;
    // ink squids (the shallows' nuisance): curious little things that come close and squirt
    // ink in your mask, then dart away. Harmless, just annoying (a knife or a pulse ends them)
    static final int NTI = 2;
    final boolean[] tiVivo = new boolean[NTI];
    final float[] tix = new float[NTI], tiy = new float[NTI], tiz = new float[NTI], tiT = new float[NTI],
            tiRumbo = new float[NTI];
    private final boolean[] tiHuye = new boolean[NTI];
    /** stalking: 0 keeping its distance, 1 the final rush to squirt; its swim pulse and heading */
    private final int[] tiFaseAt = new int[NTI];
    private final float[] tiPulso = new float[NTI], tiYaw = new float[NTI];
    /** seconds before another one may turn up (only one at a time, and not right away) */
    private float tiEspera;
    private Mesh mTintero, mTinteroT;
    // sand leeches (outer plains): flat fish buried in the sand with only their eyes showing.
    // Swim low over one and it leaps and sticks to your suit, sucking air out of it until you
    // tear it off (R), shake it off with the thruster, or climb into the Remora
    static final int NLA = 2;
    static final int LA_ENTERRADA = 0, LA_SALTO = 1, LA_PEGADA = 2, LA_HUYE = 3;
    final boolean[] laVivo = new boolean[NLA];
    final float[] lax = new float[NLA], lay = new float[NLA], laz = new float[NLA], laT = new float[NLA],
            laYaw = new float[NLA];
    final int[] laEstado = new int[NLA];
    private float laSacude, laMordT;
    private Mesh mLapa;
    // biters (shallows, at night): small big-eyed fish that the flashlight draws in. They nip
    // (a little health) and their bites scramble the lamp (it drains its battery); with the
    // light off they lose interest. One blow kills one.
    static final int NMO = 3;
    final boolean[] moVivo = new boolean[NMO];
    final float[] mox = new float[NMO], moy = new float[NMO], moz = new float[NMO], moT = new float[NMO],
            moYaw = new float[NMO], moFase = new float[NMO], moM = new float[NMO];
    private float moEspera, moHx, moHz, moMordT;
    private Mesh[] mMordisquero;
    // flashers (shallows, at night): tiny jellies hanging still in the dark water, nearly
    // invisible without light. Brush one and it bursts in a blue flash: blinded for a few
    // seconds, and every hunter around comes to see. The lamp shows them from afar; a
    // harpoon pops them safely, a knife at arm's length sets them off.
    static final int NDE = 4;
    final boolean[] deVivo = new boolean[NDE];
    final float[] dex = new float[NDE], dey = new float[NDE], dez = new float[NDE], deFase = new float[NDE];
    private float deEspera;
    /** the last flash: where and for how long it still shows */
    float flT, flX, flY, flZ;
    private Mesh[] mDestellador;
    final boolean[] boVivo = new boolean[NBO];
    final float[] box = new float[NBO], boy = new float[NBO], boz = new float[NBO], boMecha = new float[NBO];
    private final Mesh mBomba;
    /** the last burst: where and for how long it still shows */
    float exT, exX, exY, exZ;
    static final float RADIO_EXPLOSION = 5.0f, MECHA = 1.7f;

    int dibujados;
    private final float[] punto = new float[2];

    /** test builds only (DESFILE=2) */
    void dibujarDesfile(Graphics3D g3d, float px, float py, float pz) {
        Mesh[][] g = { { mAguijonero }, mMedusaRayo, mChillon, mRondador, { mBomba }, mMordisquero, mDestellador };
        for (int i = 0; i < g.length; i++) {
            t.setIdentity();
            t.postTranslate(px + (i - 1.5f) * 2.6f, py - 5.2f, pz - 9);
            t.postRotate(90, 0, 1, 0);
            for (int k = 0; k < g[i].length; k++) {
                g3d.render(g[i][k], t);
            }
        }
    }

    private static Mesh[] pp(String nombre, Fog fog, int piezas, int alpha) {
        return ModeloM3G.partes("/modelos/" + nombre + ".m3g", fog, piezas, alpha, true);
    }

    Hostiles(Fog fog) {
        // Blender models (assets/modelos); the code-built ones only if a file is missing
        Mesh[] m;
        mAguijonero = (m = pp("aguijonero", fog, 1, 255)) != null ? m[0] : Modelos.aguijonero(fog);
        mMedusaRayo = (m = pp("medusa_rayo", fog, 2, 200)) != null ? m : Modelos.medusaRayo(fog);
        mChillon = (m = pp("chillon", fog, 3, 255)) != null ? m : Modelos.chillon(fog);
        mRondador = (m = pp("rondador", fog, 2, 255)) != null ? m : Modelos.rondador(fog);
        mBomba = (m = pp("bomba_azufre", fog, 1, 255)) != null ? m[0] : Modelos.acido(fog);
        Mesh[] ti = ModeloM3G.partes("/modelos/tintero.m3g", fog, 1, 255, true, Texturas.piedra(), 6f);
        Mesh[] la = ModeloM3G.partes("/modelos/lapa.m3g", fog, 1, 255, true, Texturas.piedra(), 7f);
        mLapa = la != null ? la[0] : Modelos.luzBaliza(0xb4a888);
        mMordisquero = ModeloM3G.partes("/modelos/mordisquero.m3g", fog, 2, 255, true, Texturas.piedra(), 8f);
        if (mMordisquero == null || mMordisquero[1] == null) {
            mMordisquero = new Mesh[] { Modelos.luzBaliza(0x3a4a6a), Modelos.luzBaliza(0x5a7aa0) };
        }
        mDestellador = ModeloM3G.partes("/modelos/destellador.m3g", fog, 2, 200, true, Texturas.piedra(), 8f);
        if (mDestellador == null || mDestellador[1] == null) {
            mDestellador = new Mesh[] { Modelos.luzBaliza(0x60c8ff), Modelos.luzBaliza(0x7aa0c8) };
        }
        Mesh[] ti2 = ModeloM3G.partes("/modelos/tintero.m3g", fog, 2, 255, true, Texturas.piedra(), 6f);
        if (ti2 != null && ti2.length > 1 && ti2[1] != null) {
            mTintero = ti2[0];
            mTinteroT = ti2[1];
        } else {
            mTintero = ti != null ? ti[0] : Modelos.luzBaliza(0xe07a9a);
        }
    }

    private float azar() {
        semilla = semilla * 1103515245 + 12345;
        return ((semilla >>> 8) & 0xffff) / 65535f;
    }

    private boolean puntoEn(float px, float pz, float dmin, float dmax, int bioA, int bioB) {
        for (int intento = 0; intento < 4; intento++) {
            float a = azar() * 6.2832f;
            float d = dmin + azar() * (dmax - dmin);
            float x = px + FMath.cos(a) * d, z = pz + FMath.sin(a) * d;
            int b = Terreno.bioma(x, z);
            if (b == bioA || b == bioB) {
                punto[0] = x;
                punto[1] = z;
                return true;
            }
        }
        return false;
    }

    private final float[] tmp = new float[3];

    // dead bodies: seconds left floating belly up (still, no animation) before they fade
    final float[] laM = new float[NLA], tiM = new float[NTI], agM = new float[NAG], mrM = new float[NMR],
            roM = new float[NRO];
    float chM;

    private static void cadaverSube(float[] m, float[] y, float dt) {
        for (int i = 0; i < m.length; i++) {
            if (m[i] > 0) {
                m[i] -= dt;
                y[i] = Math.min(-1, y[i] + 0.5f * dt);
            }
        }
    }

    /** a dead body at t: rolls over belly up in its first second, shrinks away at the end */
    private void cadaver(float quedan) {
        float k = Math.min(1, (Depredadores.CADAVER - quedan) / 1.2f);
        k = k * k * (3 - 2 * k);
        t.postRotate(180 * k, 0, 0, 1);
        float e = Math.min(1, quedan / 1.5f);
        if (e < 1) {
            e = Math.max(0.01f, e);
            t.postScale(e, e, e);
        }
    }

    void actualizar(float dt, Partida p) {
        tiempo += dt;
        cadaverSube(laM, lay, dt);
        cadaverSube(tiM, tiy, dt);
        cadaverSube(agM, agy, dt);
        cadaverSube(mrM, mry, dt);
        cadaverSube(roM, roy, dt);
        if (chM > 0) {
            chM -= dt;
            chy = Math.min(-1, chy + 0.5f * dt);
        }
        float px = p.px, py = p.py, pz = p.pz;
        int bio = Terreno.bioma(px, pz);
        boolean bajo = py < -3;
        if (descarga > 0) {
            descarga -= dt;
        }
        actualizarAguijoneros(dt, p, px, py, pz, bio, bajo);
        actualizarMedusas(dt, p, px, py, pz, bio, bajo);
        actualizarChillon(dt, p, px, py, pz, bio, bajo);
        actualizarRondadores(dt, p, px, py, pz, bio, bajo);
        actualizarBombas(dt, p, px, py, pz, bio, bajo);
        actualizarTinteros(dt, p, px, py, pz, bio, bajo);
        actualizarLapas(dt, p, px, py, pz, bio, bajo);
        cadaverSube(moM, moy, dt);
        actualizarMordisqueros(dt, p, px, py, pz, bio, bajo);
        actualizarDestelladores(dt, p, px, py, pz, bio, bajo);
        if (flT > 0) {
            flT -= dt;
        }
    }

    private void actualizarMordisqueros(float dt, Partida p, float px, float py, float pz, int bio, boolean bajo) {
        boolean hay = false;
        for (int i = 0; i < NMO; i++) {
            hay |= moVivo[i] || moM[i] > 0;
        }
        if (moEspera > 0) {
            moEspera -= dt;
        }
        if (moMordT > 0) {
            moMordT -= dt;
        }
        if (!hay) {
            if (moEspera <= 0 && Peces.noche && bajo && (bio == Terreno.BAJIOS || bio == Terreno.LLANURA) && azar() < 0.006f
                    && puntoEn(px, pz, 18, 30, bio, bio)) {
                moHx = punto[0];
                moHz = punto[1];
                float y = Math.min(-2, Terreno.altura(moHx, moHz) + 2);
                int n = 2 + (azar() < 0.5f ? 1 : 0);
                for (int i = 0; i < n; i++) {
                    moVivo[i] = true;
                    mox[i] = moHx + (i - 1) * 1.2f;
                    moz[i] = moHz + (i % 2) * 1.0f;
                    moy[i] = y + i * 0.3f;
                    moT[i] = i * 0.6f;
                    moYaw[i] = azar() * 360;
                }
                moEspera = 60;
                Log.d("mordisqueros aparecen (noche, " + (bio == Terreno.LLANURA ? "llanuras" : "bajios") + ")");
            }
            return;
        }
        boolean luz = p.linternaEncendida() && !p.enRemora;
        for (int i = 0; i < NMO; i++) {
            if (!moVivo[i]) {
                continue;
            }
            float ox = px - mox[i], oy = py - moy[i], oz = pz - moz[i];
            float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
            if (d > 60 || !Peces.noche) {
                moVivo[i] = false;
                continue;
            }
            moT[i] -= dt;
            float tx, ty, tz, vel;
            if (luz && d < 36 && moT[i] <= 0) {
                // drawn to the lamp: straight at the mask, with a little zigzag
                vel = 4.2f;
                tx = ox + FMath.sin(tiempo * 5 + i) * 0.8f;
                ty = oy;
                tz = oz + FMath.cos(tiempo * 5 + i) * 0.8f;
                if (d < 0.9f && moMordT <= 0) {
                    // a nip, and the lamp flickers (one bite of the group at a time)
                    moMordT = 3;
                    p.danar(2, T.EN ? "Biter" : "Mordisquero");
                    p.carga[0] = Math.max(0, p.carga[0] - 4);
                    p.avisar(T.EN ? "A biter nips you: the flashlight flickers" : "Un mordisquero te muerde: la linterna parpadea");
                    Sonido.tocar(Sonido.MORDIDA);
                    Log.d("mordisquero muerde, linterna " + (int) p.carga[0]);
                    moT[i] = 5 + azar() * 2;
                }
            } else if (moT[i] > 0 && d < 6) {
                // after a bite: dart back out of reach before the next run
                vel = 5;
                tx = -ox;
                ty = 0.3f;
                tz = -oz;
            } else {
                // in the dark: they mill about where they turned up
                vel = 1.1f;
                tx = moHx + FMath.cos(tiempo * 0.4f + i * 2.1f) * 4 - mox[i];
                tz = moHz + FMath.sin(tiempo * 0.4f + i * 2.1f) * 4 - moz[i];
                ty = (Math.min(-2, Terreno.altura(mox[i], moz[i]) + 2.5f)) - moy[i];
            }
            float tl = FMath.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl > 0.01f) {
                mox[i] += tx / tl * vel * dt;
                moy[i] += ty / tl * vel * dt;
                moz[i] += tz / tl * vel * dt;
                float yawObj = FMath.atan2(tx, tz) / FMath.RAD;
                float dy = yawObj - moYaw[i];
                while (dy > 180) {
                    dy -= 360;
                }
                while (dy < -180) {
                    dy += 360;
                }
                moYaw[i] += dy * Math.min(1, dt * 6);
            }
            moFase[i] += dt * (4 + vel * 2);
            tmp[0] = mox[i];
            tmp[1] = Math.min(-1.2f, moy[i]);
            tmp[2] = moz[i];
            p.mundo.empujarCerca(tmp, 0.2f);
            Terreno.apoyar(tmp, 0.4f, dt);
            mox[i] = tmp[0];
            moy[i] = tmp[1];
            moz[i] = tmp[2];
        }
    }

    private void actualizarDestelladores(float dt, Partida p, float px, float py, float pz, int bio, boolean bajo) {
        if (deEspera > 0) {
            deEspera -= dt;
        }
        for (int i = 0; i < NDE; i++) {
            if (!deVivo[i]) {
                if (deEspera <= 0 && Peces.noche && bajo && bio == Terreno.LLANURA && azar() < 0.004f
                        && puntoEn(px, pz, 15, 35, bio, bio)) {
                    deVivo[i] = true;
                    dex[i] = punto[0];
                    dez[i] = punto[1];
                    float s = Terreno.altura(dex[i], dez[i]);
                    // somewhere between the sand and the diver's depth: right in the way
                    dey[i] = Math.min(-1.5f, s + 1.2f + azar() * Math.max(0.5f, py - s - 1));
                    deFase[i] = azar() * 6;
                    deEspera = 4;
                    Log.d("destellador en " + (int) dex[i] + "," + (int) dey[i] + "," + (int) dez[i]);
                }
                continue;
            }
            float ox = px - dex[i], oy = py - dey[i], oz = pz - dez[i];
            float d2 = ox * ox + oy * oy + oz * oz;
            if (d2 > 70 * 70 || !Peces.noche) {
                deVivo[i] = false;
                continue;
            }
            deFase[i] += dt;
            dey[i] += FMath.sin(deFase[i] * 0.7f) * 0.05f * dt; // it barely drifts
            if (d2 < 1.1f * 1.1f && !p.enRemora) {
                destellar(i, p);
            }
        }
    }

    /** a flasher bursts: blinding light, and the hunters around come to look */
    private void destellar(int i, Partida p) {
        deVivo[i] = false;
        flT = 0.6f;
        flX = dex[i];
        flY = dey[i];
        flZ = dez[i];
        float ox = p.px - dex[i], oy = p.py - dey[i], oz = p.pz - dez[i];
        if (ox * ox + oy * oy + oz * oz < 6 * 6 && !p.enRemora) {
            p.cegar(3);
            p.avisar(T.EN ? "A flasher bursts in your face: blinded!" : "Un destellador estalla en tu cara: ¡te ciega!");
        }
        p.depredadores.alertar(dex[i], dey[i], dez[i], 40);
        Sonido.tocar(Sonido.DESCARGA);
        Log.d("destellador estalla");
    }

    /** a leech is stuck to the diver */
    boolean lapaPegada() {
        for (int i = 0; i < NLA; i++) {
            if (laVivo[i] && laEstado[i] == LA_PEGADA) {
                return true;
            }
        }
        return false;
    }

    /** R with a leech on: torn off and killed */
    boolean arrancarLapa(Partida p) {
        for (int i = 0; i < NLA; i++) {
            if (laVivo[i] && laEstado[i] == LA_PEGADA) {
                laVivo[i] = false;
                laM[i] = Depredadores.CADAVER;
                laEstado[i] = LA_HUYE;
                // the body drifts off in front of the mask, not inside the camera
                lax[i] = p.px + p.fx * 1.1f;
                lay[i] = p.py - 0.3f;
                laz[i] = p.pz + p.fz * 1.1f;
                p.avisar(T.EN ? "You tear the sand leech off your suit" : "Te arrancas la lapa de arena del traje");
                Sonido.tocar(Sonido.CORTAR);
                return true;
            }
        }
        return false;
    }

    private void actualizarLapas(float dt, Partida p, float px, float py, float pz, int bio, boolean bajo) {
        if (laMordT > 0) {
            laMordT -= dt;
        }
        for (int i = 0; i < NLA; i++) {
            if (laM[i] > 0) {
                continue;
            }
            if (!laVivo[i]) {
                if (bio == Terreno.LLANURA && bajo && azar() < 0.005f
                        && puntoEn(px, pz, 18, 45, Terreno.LLANURA, Terreno.LLANURA)) {
                    laVivo[i] = true;
                    lax[i] = punto[0];
                    laz[i] = punto[1];
                    lay[i] = Terreno.altura(lax[i], laz[i]);
                    laEstado[i] = LA_ENTERRADA;
                    laYaw[i] = azar() * 360;
                }
                continue;
            }
            float ox = px - lax[i], oy = py - lay[i], oz = pz - laz[i];
            float dh = FMath.sqrt(ox * ox + oz * oz);
            if (dh > 80 && laEstado[i] != LA_PEGADA) {
                laVivo[i] = false;
                continue;
            }
            switch (laEstado[i]) {
            case LA_ENTERRADA:
                // something swims low overhead: it leaps
                if (dh < 3.2f && oy > 0 && oy < 4.5f && !p.enRemora && bajo) {
                    laEstado[i] = LA_SALTO;
                    laT[i] = 1.2f;
                    Sonido.tocar(Sonido.SALPICON);
                }
                break;
            case LA_SALTO: {
                laT[i] -= dt;
                float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
                if (d < 0.9f && !p.enRemora) {
                    laEstado[i] = LA_PEGADA;
                    laSacude = 0;
                    laMordT = 1.5f;
                    p.avisar(T.EN ? "A sand leech is stuck to you! (R) tear it off" : "¡Se te pegó una lapa de arena! (R) arráncala");
                    Sonido.tocar(Sonido.MORDIDA);
                } else if (laT[i] <= 0 || p.enRemora) {
                    laEstado[i] = LA_HUYE; // missed: back into the sand a bit further on
                    laT[i] = 3;
                } else if (d > 0.01f) {
                    lax[i] += ox / d * 9 * dt;
                    lay[i] += oy / d * 9 * dt;
                    laz[i] += oz / d * 9 * dt;
                }
                laYaw[i] = FMath.atan2(ox, oz) / FMath.RAD;
                break;
            }
            case LA_PEGADA:
                // it rides on the suit, just below the chest, and drinks its air
                lax[i] = px - p.fx * 0.2f;
                lay[i] = py - 0.6f;
                laz[i] = pz - p.fz * 0.2f;
                p.o2 = Math.max(0, p.o2 - 1.6f * dt);
                if (laMordT <= 0) {
                    laMordT = 2.5f;
                    p.danar(3, T.EN ? "Sand leech" : "Lapa de arena");
                }
                // the thruster's pull shakes it off; the Remora's hatch scrapes it away
                laSacude += p.impulsando ? dt : -dt * 0.3f;
                if (laSacude < 0) {
                    laSacude = 0;
                }
                if (laSacude > 1.8f || p.enRemora || !bajo) {
                    laEstado[i] = LA_HUYE;
                    laT[i] = 3;
                    p.avisar(T.EN ? "The sand leech lets go" : "La lapa de arena se suelta");
                }
                break;
            default:
                // swims off low and buries itself again
                laT[i] -= dt;
                lax[i] -= ox / Math.max(0.1f, dh) * 3 * dt;
                laz[i] -= oz / Math.max(0.1f, dh) * 3 * dt;
                float suelo = Terreno.altura(lax[i], laz[i]);
                lay[i] += (suelo - lay[i]) * Math.min(1, dt * 2);
                laYaw[i] = FMath.atan2(-ox, -oz) / FMath.RAD;
                if (laT[i] <= 0) {
                    laEstado[i] = LA_ENTERRADA;
                    lay[i] = suelo;
                }
                break;
            }
        }
    }

    // ------------------------------------------------------------------ ink squids

    private void actualizarTinteros(float dt, Partida p, float px, float py, float pz, int bio, boolean bajo) {
        if (tiEspera > 0) {
            tiEspera -= dt;
        }
        boolean alguno = false;
        for (int i = 0; i < NTI; i++) {
            alguno |= tiVivo[i] || tiM[i] > 0;
        }
        for (int i = 0; i < NTI; i++) {
            if (!tiVivo[i]) {
                // only one at a time, and a while after the last one left
                if (!alguno && tiEspera <= 0 && bio == Terreno.BAJIOS && bajo && !p.enRemora && azar() < 0.004f
                        && puntoEn(px, pz, 15, 30, Terreno.BAJIOS, Terreno.BAJIOS)) {
                    tiVivo[i] = true;
                    alguno = true;
                    tix[i] = punto[0];
                    tiz[i] = punto[1];
                    tiy[i] = Math.min(-1.5f, Terreno.altura(tix[i], tiz[i]) + 1.5f + azar() * 2);
                    tiT[i] = 4 + azar() * 4;
                    tiHuye[i] = false;
                    tiFaseAt[i] = 0;
                    tiYaw[i] = FMath.atan2(px - tix[i], pz - tiz[i]) / FMath.RAD;
                }
                continue;
            }
            float ox = px - tix[i], oy = py - tiy[i], oz = pz - tiz[i];
            float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
            if (d > 70) {
                tiVivo[i] = false;
                tiEspera = 60;
                continue;
            }
            tiT[i] -= dt;
            // a vehicle is a big noisy thing: it darts off from it, aboard or parked nearby
            float rdx = p.rx - tix[i], rdz = p.rz - tiz[i];
            boolean nave = p.enRemora ? d < 25
                    : p.inv.tiene[Inventario.H_REMORA] && rdx * rdx + rdz * rdz < 7 * 7;
            if (nave && !tiHuye[i]) {
                tiHuye[i] = true;
                tiT[i] = 6;
            }
            // is the diver looking at it? (it freezes under a stare)
            float mira = d > 0.1f ? -(ox * p.fx + oy * p.fy + oz * p.fz) / d : 1;
            boolean visto = mira > 0.82f;
            float vel, tx, ty, tz;
            if (tiHuye[i]) {
                vel = 7.5f;
                tx = -ox;
                ty = 0.25f;
                tz = -oz;
                if (tiT[i] <= 0) {
                    // gone for good, or back to stalking you later
                    if (azar() < 0.6f || p.enRemora) {
                        tiVivo[i] = false;
                        tiEspera = 60 + azar() * 60;
                    }
                    tiHuye[i] = false;
                    tiFaseAt[i] = 0;
                    tiT[i] = 20;
                }
            } else if (tiFaseAt[i] == 1) {
                // the rush: straight in, arms spread, and the ink at arm's length
                vel = 6;
                tx = ox;
                ty = oy;
                tz = oz;
                if (d < 1.6f && bajo && !p.enRemora) {
                    p.entintar(3.5f);
                    Sonido.tocar(Sonido.SALPICON);
                    tiHuye[i] = true;
                    tiT[i] = 6;
                } else if (tiT[i] <= 0 || visto && d > 4) {
                    tiFaseAt[i] = 0; // caught in the act: it hangs back again
                    tiT[i] = 3;
                }
            } else {
                // stalking: hovers 5-8 m away, drifting round you; it creeps in only while
                // you look elsewhere, and under your eyes it barely moves (or backs off)
                tiRumbo[i] += 25 * dt;
                float rodeo = 6.5f;
                float cx = px - FMath.cos(tiRumbo[i] * FMath.RAD) * rodeo, cz = pz - FMath.sin(tiRumbo[i] * FMath.RAD) * rodeo;
                if (visto) {
                    vel = d < 4.5f ? 1.0f : 0.25f;
                    tx = d < 4.5f ? -ox : cx - tix[i];
                    ty = 0;
                    tz = d < 4.5f ? -oz : cz - tiz[i];
                } else {
                    vel = 2.4f;
                    tx = ox * 0.7f + (cx - tix[i]) * 0.3f;
                    ty = oy;
                    tz = oz * 0.7f + (cz - tiz[i]) * 0.3f;
                    if (d < 3.6f && tiT[i] <= 0 && bajo && !p.enRemora) {
                        tiFaseAt[i] = 1;
                        tiT[i] = 2.5f;
                    }
                }
            }
            // it swims in pulses, like a squid: fast at the squeeze of the mantle, gliding after
            tiPulso[i] += dt * (tiHuye[i] || tiFaseAt[i] == 1 ? 3.2f : 1.4f);
            float impulso = 0.45f + 0.9f * Math.max(0, FMath.sin(tiPulso[i] * 6.2832f));
            float tl = FMath.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl > 0.01f) {
                float v = vel * impulso;
                tix[i] += tx / tl * v * dt;
                tiy[i] += ty / tl * v * dt;
                tiz[i] += tz / tl * v * dt;
                tmp[0] = tix[i];
                tmp[1] = tiy[i];
                tmp[2] = tiz[i];
                if (p.mundo.empujarCerca(tmp, 0.5f)) {
                    tix[i] = tmp[0];
                    tiy[i] = tmp[1];
                    tiz[i] = tmp[2];
                }
            }
            // heading: it keeps its eyes on you, turning smoothly (and jets off mantle-first)
            float obj = FMath.atan2(ox, oz) / FMath.RAD;
            float dy = obj - tiYaw[i];
            while (dy > 180) {
                dy -= 360;
            }
            while (dy < -180) {
                dy += 360;
            }
            tiYaw[i] += dy * Math.min(1, dt * 3);
            tmp[0] = tix[i];
            tmp[1] = tiy[i];
            tmp[2] = tiz[i];
            Terreno.apoyar(tmp, 0.6f, dt);
            tix[i] = tmp[0];
            tiy[i] = tmp[1];
            tiz[i] = tmp[2];
            if (tiy[i] > -1) {
                tiy[i] = -1;
            }
        }
    }

    // ------------------------------------------------------------------ sulphur bombs

    private void actualizarBombas(float dt, Partida p, float px, float py, float pz, int bio, boolean bajo) {
        if (exT > 0) {
            exT -= dt;
        }
        for (int i = 0; i < NBO; i++) {
            if (!boVivo[i]) {
                // they rise from the sulphur seams in the warm afternoon and at night
                if (bio == Terreno.MESETA && azar() < 0.006f && puntoEn(px, pz, 30, 50, Terreno.MESETA, Terreno.MESETA)) {
                    boVivo[i] = true;
                    box[i] = punto[0];
                    boz[i] = punto[1];
                    boy[i] = Terreno.altura(box[i], boz[i]) + 2 + azar() * 3;
                    boMecha[i] = -1;
                    Log.d("bomba de azufre en " + (int) box[i] + "," + (int) boy[i] + "," + (int) boz[i]);
                }
                continue;
            }
            float ox = px - box[i], oy = py - boy[i], oz = pz - boz[i];
            float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
            if (d > 110) {
                boVivo[i] = false;
                continue;
            }
            if (boMecha[i] >= 0) {
                // the fuse: it swells for a moment, then bursts
                boMecha[i] += dt;
                if (boMecha[i] > MECHA) {
                    explotar(i, p);
                }
                continue;
            }
            if (p.depredadores.cazadorCerca(box[i], boy[i], boz[i], 2.6f)) {
                // a hunter brushed it: it bursts on whoever is there (perhaps on the one chasing you)
                boMecha[i] = 0;
                Sonido.tocar(Sonido.HINCHAR);
                continue;
            }
            float vel = 0;
            if (bajo && d < 32) {
                vel = d < 10 ? 3.4f : 2.2f; // it smells you and drifts in, faster when close
                if (d < 3.2f) {
                    boMecha[i] = 0;
                    Sonido.tocar(Sonido.HINCHAR);
                    p.avisar(T.s(567));
                }
            }
            if (vel > 0 && d > 0.01f) {
                box[i] += ox / d * vel * dt;
                boy[i] += oy / d * vel * dt;
                boz[i] += oz / d * vel * dt;
            } else {
                boy[i] += FMath.sin(tiempo * 0.8f + i * 2) * 0.3f * dt;
            }
        }
    }

    /** bomb i bursts: everything within the radius takes the blast (the diver, or the hull) */
    private void explotar(int i, Partida p) {
        boVivo[i] = false;
        exT = 0.5f;
        exX = box[i];
        exY = boy[i];
        exZ = boz[i];
        Sonido.tocar(Sonido.EXPLOSION);
        float ox = p.px - box[i], oy = p.py - boy[i], oz = p.pz - boz[i];
        float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
        if (d < RADIO_EXPLOSION) {
            float k = 1 - d / RADIO_EXPLOSION;
            p.danar(12 + 26 * k, T.s(561));
            p.cegar(1.2f);
            p.quemar(4 + 6 * k); // burning sulphur sticks to the suit
            if (d > 0.01f) {
                // the blast throws you away from it
                p.vx += ox / d * 9 * k;
                p.vy += oy / d * 9 * k + 2;
                p.vz += oz / d * 9 * k;
            }
        }
        // the blast hurts every creature in it too, not only the diver
        int antes = p.depredadores.dano;
        p.depredadores.dano = 35;
        int n = p.depredadores.pulso(box[i], boy[i], boz[i], RADIO_EXPLOSION);
        p.depredadores.dano = antes;
        if (n > 0) {
            Log.d("la bomba alcanza a " + n + " criaturas");
        }
        Log.d("bomba de azufre estalla a " + (int) d + " m");
    }

    // ------------------------------------------------------------------ needlefish

    /** the swarm's home in the shallows and how long it has been chasing */
    private float agHx, agHz, agCaza;

    private void actualizarAguijoneros(float dt, Partida p, float px, float py, float pz, int bio, boolean bajo) {
        boolean hay = false;
        for (int i = 0; i < NAG; i++) {
            hay |= agVivo[i] || agM[i] > 0;
        }
        if (agEspera > 0) {
            agEspera -= dt;
        }
        if (!hay) {
            if (agEspera <= 0 && Peces.noche && bio == Terreno.BAJIOS && azar() < 0.006f
                    && puntoEn(px, pz, 30, 45, bio, bio)) {
                float y = Math.min(-2, Terreno.altura(punto[0], punto[1]) + 3);
                for (int i = 0; i < NAG; i++) {
                    agVivo[i] = true;
                    agx[i] = punto[0] + (i - 1) * 1.5f;
                    agz[i] = punto[1] + (i % 2) * 1.2f;
                    agy[i] = y + i * 0.4f;
                    agT[i] = 1 + i * 0.7f;
                    agDardo[i] = false;
                }
                agHx = punto[0];
                agHz = punto[1];
                agCaza = 0;
                Log.d("aguijoneros aparecen (noche, bajios)");
                agEspera = 75; // the next swarm only after a while
            }
            return;
        }
        for (int i = 0; i < NAG; i++) {
            if (!agVivo[i]) {
                continue;
            }
            float ox = px - agx[i], oy = py - agy[i], oz = pz - agz[i];
            float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
            // a territorial swarm: it gives up when you leave its patch of shallows,
            // or after chasing you for a while, and swims back home
            float hx = agHx - agx[i], hz = agHz - agz[i];
            float dCasa = FMath.sqrt(hx * hx + hz * hz);
            float ph = px - agHx, pzh = pz - agHz;
            boolean fuera = ph * ph + pzh * pzh > 35 * 35 || bio != Terreno.BAJIOS
                    || agCaza > 50;
            if (d > 55 || !Peces.noche) {
                agVivo[i] = false;
                continue;
            }
            if (fuera) {
                agDardo[i] = false;
                float k = Math.min(1, dt * 2);
                float hl = Math.max(0.1f, dCasa);
                agvx[i] += (hx / hl * 5 - agvx[i]) * k;
                agvz[i] += (hz / hl * 5 - agvz[i]) * k;
                agvy[i] *= 1 - k;
                agx[i] += agvx[i] * dt;
                agz[i] += agvz[i] * dt;
                if (dCasa < 3) {
                    agVivo[i] = false; // back in its hiding place
                }
                continue;
            }
            if (i == 0) {
                agCaza += dt;
            }
            agT[i] -= dt;
            if (agDardo[i]) {
                // the dart: straight and fast; a sting on contact
                if (d < (p.enRemora ? 2.2f : 0.8f)) {
                    boolean casco = p.enRemora;
                    if (!casco) {
                        p.envenenar(6); // the hull keeps the poison out
                    }
                    p.danar(3, casco ? T.s(565) : T.s(564));
                    if (!casco) {
                        p.sangrar(8); // the sting stays in the wound
                    }
                    agDardo[i] = false;
                    agT[i] = 2.5f;
                } else if (agT[i] <= 0) {
                    agDardo[i] = false;
                    agT[i] = 1.5f + azar();
                }
            } else {
                // circling at a distance, then a dart when its turn comes
                float a = tiempo * 0.9f + i * 2.1f;
                float tx = px + FMath.cos(a) * 7 - agx[i], ty = py + FMath.sin(a * 1.3f) - agy[i],
                        tz = pz + FMath.sin(a) * 7 - agz[i];
                float tl = Math.max(0.1f, FMath.sqrt(tx * tx + ty * ty + tz * tz));
                float k = Math.min(1, dt * 2);
                agvx[i] += (tx / tl * 4 - agvx[i]) * k;
                agvy[i] += (ty / tl * 4 - agvy[i]) * k;
                agvz[i] += (tz / tl * 4 - agvz[i]) * k;
                if (bajo && d < 14 && agT[i] <= 0) {
                    agDardo[i] = true;
                    agT[i] = 1.2f;
                    agvx[i] = ox / d * 16;
                    agvy[i] = oy / d * 16;
                    agvz[i] = oz / d * 16;
                    Sonido.tocar(Sonido.TAJO);
                }
            }
            agx[i] += agvx[i] * dt;
            agy[i] += agvy[i] * dt;
            agz[i] += agvz[i] * dt;
            tmp[0] = agx[i];
            tmp[1] = agy[i];
            tmp[2] = agz[i];
            if (p.mundo.empujarCerca(tmp, 0.4f)) {
                agx[i] = tmp[0];
                agy[i] = tmp[1];
                agz[i] = tmp[2];
            }
            tmp[0] = agx[i];
            tmp[1] = Math.min(-1.5f, agy[i]);
            tmp[2] = agz[i];
            Terreno.apoyar(tmp, 0.5f, dt);
            agx[i] = tmp[0];
            agy[i] = tmp[1];
            agz[i] = tmp[2];
        }
    }

    // ------------------------------------------------------------------ lightning jellies

    private void actualizarMedusas(float dt, Partida p, float px, float py, float pz, int bio, boolean bajo) {
        for (int i = 0; i < NMR; i++) {
            if (mrM[i] > 0) {
                continue;
            }
            if (!mrVivo[i]) {
                // the kelp forest's own: by day they drift in the light between the stalks
                boolean suya = bio == Terreno.BOSQUE && !Peces.noche;
                if (suya && azar() < 0.005f && puntoEn(px, pz, 30, 55, Terreno.BOSQUE, Terreno.BOSQUE)) {
                    mrVivo[i] = true;
                    mrx[i] = punto[0];
                    mrz[i] = punto[1];
                    mry[i] = Math.min(-4, Terreno.altura(mrx[i], mrz[i]) + 5 + azar() * 6);
                    mrCarga[i] = 0;
                    mrEspera[i] = 0;
                    mrVida[i] = 20;
                    Log.d("medusa rayo aparece en " + (int) mrx[i] + "," + (int) mry[i] + "," + (int) mrz[i]);
                }
                continue;
            }
            float ox = px - mrx[i], oy = py - mry[i], oz = pz - mrz[i];
            float d2 = ox * ox + oy * oy + oz * oz;
            if (d2 > 120 * 120) {
                mrVivo[i] = false;
                continue;
            }
            mrFase[i] += dt;
            // a slow drift
            mrx[i] += FMath.sin(mrFase[i] * 0.3f + i) * 0.3f * dt;
            mrz[i] += FMath.cos(mrFase[i] * 0.25f + i) * 0.3f * dt;
            mry[i] += FMath.sin(mrFase[i] * 0.8f) * 0.25f * dt;
            if (mrEspera[i] > 0) {
                mrEspera[i] -= dt;
                mrCarga[i] = 0;
            } else if (bajo && d2 < 6 * 6) {
                // the diver is close: it charges up (it glows brighter), then discharges
                mrCarga[i] += dt;
                if (mrCarga[i] > 1.4f) {
                    mrCarga[i] = 0;
                    mrEspera[i] = 6;
                    descarga = 0.4f;
                    Sonido.tocar(Sonido.DESCARGA);
                    if (d2 < 6.5f * 6.5f) {
                        p.aturdir(3);
                        p.danar(8, T.s(557));
                    }
                }
            } else {
                mrCarga[i] = Math.max(0, mrCarga[i] - dt);
            }
        }
    }

    // ------------------------------------------------------------------ canyon screecher

    private void actualizarChillon(float dt, Partida p, float px, float py, float pz, int bio, boolean bajo) {
        if (chM > 0) {
            return;
        }
        if (!chVivo) {
            // the screecher hunts in the dark: rare by day, common at night
            if (bio == Terreno.CANONES && azar() < (Peces.noche ? 0.008f : 0.0015f)
                    && puntoEn(px, pz, 40, 60, Terreno.CANONES, Terreno.CANONES)) {
                chVivo = true;
                chx = punto[0];
                chz = punto[1];
                chy = Terreno.altura(chx, chz) + 1.5f;
                chEstado = 0;
                chVida = 30;
                chRumbo = azar() * 360;
                Log.d("chillon de canon aparece en " + (int) chx + "," + (int) chy + "," + (int) chz);
            }
            return;
        }
        float ox = px - chx, oy = py - chy, oz = pz - chz;
        float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
        if (d > 140) {
            chVivo = false;
            return;
        }
        chT -= dt;
        float vel = 0, tx = 0, ty = 0, tz = 0;
        switch (chEstado) {
        case 0: // perched: it waits until the diver is in sight
            if (bajo && d < 25) {
                chEstado = 1;
                chT = 1.0f;
                Sonido.tocar(Sonido.CHILLIDO);
                p.cegar(p.enRemora ? 1.5f : 4);
                p.avisar(T.s(566));
            }
            break;
        case 1: // screeching
            if (chT <= 0) {
                chEstado = 2;
                chT = 6;
            }
            break;
        case 2: // swooping at the diver
            vel = 9;
            tx = ox;
            ty = oy;
            tz = oz;
            if (d < 1.8f) {
                p.danar(10, T.s(562));
                chEstado = 3;
                chT = 5;
            } else if (chT <= 0) {
                chEstado = 3;
                chT = 4;
            }
            break;
        default: // leaving, then perches again further on
            vel = 6;
            tx = -ox;
            ty = 0.5f;
            tz = -oz;
            if (chT <= 0) {
                chEstado = 0;
                chy = Terreno.altura(chx, chz) + 1.5f;
            }
            break;
        }
        if (vel > 0) {
            float tl = Math.max(0.01f, FMath.sqrt(tx * tx + ty * ty + tz * tz));
            float k = Math.min(1, dt * 2.5f);
            chvx += (tx / tl * vel - chvx) * k;
            chvy += (ty / tl * vel - chvy) * k;
            chvz += (tz / tl * vel - chvz) * k;
            chRumbo = FMath.atan2(chvx, chvz) * 57.29578f;
        } else {
            chvx = chvy = chvz = 0;
            chRumbo += Peces.angulo(FMath.atan2(ox, oz) * 57.29578f - chRumbo) * Math.min(1, dt * 2);
        }
        chx += chvx * dt;
        chy += chvy * dt;
        chz += chvz * dt;
        tmp[0] = chx;
        tmp[1] = chy;
        tmp[2] = chz;
        if (p.mundo.empujarCerca(tmp, 0.6f)) {
            chx = tmp[0];
            chy = tmp[1];
            chz = tmp[2];
        }
        tmp[0] = chx;
        tmp[1] = Math.min(-3, chy);
        tmp[2] = chz;
        Terreno.apoyar(tmp, 0.8f, dt);
        chx = tmp[0];
        chy = tmp[1];
        chz = tmp[2];
    }

    // ------------------------------------------------------------------ abyss prowlers

    private void actualizarRondadores(float dt, Partida p, float px, float py, float pz, int bio, boolean bajo) {
        for (int i = 0; i < NRO; i++) {
            if (roM[i] > 0) {
                continue;
            }
            if (!roVivo[i]) {
                if (bio == Terreno.ABISMO && azar() < 0.005f && puntoEn(px, pz, 25, 45, Terreno.ABISMO, Terreno.ABISMO)) {
                    roVivo[i] = true;
                    rox[i] = punto[0];
                    roz[i] = punto[1];
                    roy[i] = Terreno.altura(rox[i], roz[i]) + 2;
                    roT[i] = 0;
                    roVida[i] = 30;
                    roRumbo[i] = azar() * 360;
                    Log.d("rondador abisal acecha en " + (int) rox[i] + "," + (int) roy[i] + "," + (int) roz[i]);
                }
                continue;
            }
            float ox = px - rox[i], oy = py - roy[i], oz = pz - roz[i];
            float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
            if (d > 100) {
                roVivo[i] = false;
                continue;
            }
            roT[i] -= dt;
            roRumbo[i] += Peces.angulo(FMath.atan2(ox, oz) * 57.29578f - roRumbo[i]) * Math.min(1, dt * 0.8f);
            if (p.depredadores.cercaVelo(rox[i], roy[i], roz[i])) {
                // the veil's glow keeps the prowlers off: they back away into the dark
                float hl = Math.max(0.1f, d);
                rox[i] -= ox / hl * 3 * dt;
                roy[i] -= oy / hl * 3 * dt;
                roz[i] -= oz / hl * 3 * dt;
                roT[i] = Math.max(roT[i], 1);
            }
            if (bajo && d < 8 && roT[i] <= 0) {
                // the lunge: a short, very fast snap
                float paso = Math.min(d - 1.2f, 10 * dt);
                rox[i] += ox / d * paso;
                roy[i] += oy / d * paso;
                roz[i] += oz / d * paso;
            tmp[0] = rox[i];
            tmp[1] = roy[i];
            tmp[2] = roz[i];
            if (p.mundo.empujarCerca(tmp, 0.7f)) {
                rox[i] = tmp[0];
                roy[i] = tmp[1];
                roz[i] = tmp[2];
            }
                if (d < 1.9f) {
                    p.danar(12, T.s(563));
                    p.robarOxigeno(15);
                    roT[i] = 5;
                }
            }
        }
    }

    // ------------------------------------------------------------------ combat, collisions

    /** the Remora's defence pulse: everything hostile within r metres */
    int pulso(float px, float py, float pz, float r) {
        int n = 0;
        float r2 = r * r;
        for (int i = 0; i < NLA; i++) {
            float ox = lax[i] - px, oy = lay[i] - py, oz = laz[i] - pz;
            if (laVivo[i] && laEstado[i] != LA_PEGADA && ox * ox + oy * oy + oz * oz < r2) {
                laVivo[i] = false;
                laM[i] = Depredadores.CADAVER;
                n++;
            }
        }
        for (int i = 0; i < NTI; i++) {
            float ox = tix[i] - px, oy = tiy[i] - py, oz = tiz[i] - pz;
            if (tiVivo[i] && ox * ox + oy * oy + oz * oz < r2) {
                tiVivo[i] = false;
                tiM[i] = Depredadores.CADAVER;
                n++;
            }
        }
        for (int i = 0; i < NAG; i++) {
            float ox = agx[i] - px, oy = agy[i] - py, oz = agz[i] - pz;
            if (agVivo[i] && ox * ox + oy * oy + oz * oz < r2) {
                agVivo[i] = false; // small fish do not survive the shock
                agM[i] = Depredadores.CADAVER;
                n++;
            }
        }
        for (int i = 0; i < NMR; i++) {
            float ox = mrx[i] - px, oy = mry[i] - py, oz = mrz[i] - pz;
            if (mrVivo[i] && ox * ox + oy * oy + oz * oz < r2) {
                mrCarga[i] = 0;
                mrEspera[i] = 10; // drained: it cannot discharge for a while
                if ((mrVida[i] -= dano) <= 0) {
                    mrVivo[i] = false;
                    mrM[i] = Depredadores.CADAVER;
                }
                n++;
            }
        }
        float ox = chx - px, oy = chy - py, oz = chz - pz;
        if (chVivo && ox * ox + oy * oy + oz * oz < r2) {
            chEstado = 3;
            chT = 8;
            if ((chVida -= dano) <= 0) {
                chVivo = false;
                chM = Depredadores.CADAVER;
            }
            n++;
        }
        for (int i = 0; i < NMO; i++) {
            float qx = mox[i] - px, qy = moy[i] - py, qz = moz[i] - pz;
            if (moVivo[i] && qx * qx + qy * qy + qz * qz < r2) {
                moVivo[i] = false;
                moM[i] = Depredadores.CADAVER;
                n++;
            }
        }
        for (int i = 0; i < NDE; i++) {
            float qx = dex[i] - px, qy = dey[i] - py, qz = dez[i] - pz;
            if (deVivo[i] && qx * qx + qy * qy + qz * qz < r2) {
                deVivo[i] = false; // drained by the pulse before it can flash
                n++;
            }
        }
        for (int i = 0; i < NBO; i++) {
            float qx = box[i] - px, qy = boy[i] - py, qz = boz[i] - pz;
            if (boVivo[i] && qx * qx + qy * qy + qz * qz < r2) {
                boVivo[i] = false; // the pulse pops it harmlessly
                exT = 0.5f;
                exX = box[i];
                exY = boy[i];
                exZ = boz[i];
                n++;
            }
        }
        for (int i = 0; i < NRO; i++) {
            float qx = rox[i] - px, qy = roy[i] - py, qz = roz[i] - pz;
            if (roVivo[i] && qx * qx + qy * qy + qz * qz < r2) {
                roT[i] = 8;
                if ((roVida[i] -= dano) <= 0) {
                    roVivo[i] = false;
                    roM[i] = Depredadores.CADAVER;
                }
                n++;
            }
        }
        return n;
    }

    /** knife hit: returns a message, or null if nothing was in reach */
    boolean aDistancia;

    /** health points the current hit takes (creatures have 10 per old "hit") */
    int dano = 10;

    String golpear(Partida p, float px, float py, float pz, float fx, float fy, float fz) {
        for (int i = 0; i < NMO; i++) {
            if (moVivo[i] && delante(mox[i] - px, moy[i] - py, moz[i] - pz, fx, fy, fz, 2.2f)) {
                moVivo[i] = false;
                moM[i] = Depredadores.CADAVER;
                return T.EN ? "You kill a biter" : "Matas un mordisquero";
            }
        }
        for (int i = 0; i < NDE; i++) {
            if (deVivo[i] && delante(dex[i] - px, dey[i] - py, dez[i] - pz, fx, fy, fz, aDistancia ? 2.6f : 2.2f)) {
                if (aDistancia) {
                    deVivo[i] = false; // a bolt: it pops without a flash
                    return T.EN ? "The harpoon pops a flasher" : "El arpón revienta un destellador";
                }
                destellar(i, p); // a blade at arm's length: it goes off in your face
                return T.EN ? "The flasher bursts!" : "¡El destellador estalla!";
            }
        }
        for (int i = 0; i < NTI; i++) {
            if (tiVivo[i] && delante(tix[i] - px, tiy[i] - py, tiz[i] - pz, fx, fy, fz, 2.4f)) {
                tiVivo[i] = false;
                tiM[i] = Depredadores.CADAVER;
                return T.s(553);
            }
        }
        for (int i = 0; i < NBO; i++) {
            if (boVivo[i] && delante(box[i] - px, boy[i] - py, boz[i] - pz, fx, fy, fz, aDistancia ? 2.6f : 2.2f)) {
                explotar(i, p); // a blade or a bolt: it bursts right there
                return aDistancia ? T.s(558) : T.s(559);
            }
        }
        for (int i = 0; i < NAG; i++) {
            if (agVivo[i] && delante(agx[i] - px, agy[i] - py, agz[i] - pz, fx, fy, fz, 2.2f)) {
                agVivo[i] = false;
                agM[i] = Depredadores.CADAVER;
                return T.s(552);
            }
        }
        for (int i = 0; i < NMR; i++) {
            if (mrVivo[i] && delante(mrx[i] - px, mry[i] - py, mrz[i] - pz, fx, fy, fz, 2.4f)) {
                // touching it with a metal blade: a shock back
                if (!aDistancia) {
                    p.aturdir(1.5f);
                }
                if ((mrVida[i] -= dano) <= 0) {
                    mrVivo[i] = false;
                    mrM[i] = Depredadores.CADAVER;
                    return T.s(554);
                }
                return T.s(560);
            }
        }
        if (chVivo && delante(chx - px, chy - py, chz - pz, fx, fy, fz, 2.6f)) {
            if ((chVida -= dano) <= 0) {
                chVivo = false;
                chM = Depredadores.CADAVER;
                return T.s(550);
            }
            chEstado = 3;
            chT = 6;
            return T.s(555);
        }
        for (int i = 0; i < NRO; i++) {
            if (roVivo[i] && delante(rox[i] - px, roy[i] - py, roz[i] - pz, fx, fy, fz, 2.6f)) {
                if ((roVida[i] -= dano) <= 0) {
                    roVivo[i] = false;
                    roM[i] = Depredadores.CADAVER;
                    return T.s(551);
                }
                roT[i] = 3;
                return T.s(556);
            }
        }
        return null;
    }

    /** the nearest small threat for the warning sounds (see Depredadores.amenaza) */
    void amenaza(float px, float py, float pz, float[] o) {
        for (int i = 0; i < NAG; i++) {
            if (agVivo[i]) {
                Depredadores.amenazaDe(o, agx[i] - px, agy[i] - py, agz[i] - pz, agDardo[i], false);
            }
        }
        for (int i = 0; i < NMR; i++) {
            if (mrVivo[i]) {
                Depredadores.amenazaDe(o, mrx[i] - px, mry[i] - py, mrz[i] - pz, false, false);
            }
        }
        if (chVivo) {
            Depredadores.amenazaDe(o, chx - px, chy - py, chz - pz, chEstado == 2, false);
        }
        for (int i = 0; i < NRO; i++) {
            if (roVivo[i]) {
                Depredadores.amenazaDe(o, rox[i] - px, roy[i] - py, roz[i] - pz, false, true);
            }
        }
        for (int i = 0; i < NTI; i++) {
            if (tiVivo[i]) {
                Depredadores.amenazaDe(o, tix[i] - px, tiy[i] - py, tiz[i] - pz, tiFaseAt[i] == 1, false);
            }
        }
        for (int i = 0; i < NLA; i++) {
            if (laVivo[i] && laEstado[i] != LA_PEGADA) {
                Depredadores.amenazaDe(o, lax[i] - px, lay[i] - py, laz[i] - pz, laEstado[i] == LA_SALTO, false);
            }
        }
        for (int i = 0; i < NMO; i++) {
            if (moVivo[i]) {
                Depredadores.amenazaDe(o, mox[i] - px, moy[i] - py, moz[i] - pz, false, false);
            }
        }
        for (int i = 0; i < NDE; i++) {
            if (deVivo[i]) {
                Depredadores.amenazaDe(o, dex[i] - px, dey[i] - py, dez[i] - pz, false, false);
            }
        }
        for (int i = 0; i < NBO; i++) {
            if (boVivo[i]) {
                Depredadores.amenazaDe(o, box[i] - px, boy[i] - py, boz[i] - pz, boMecha[i] > 0, false);
            }
        }
    }

    boolean alAlcance(float px, float py, float pz, float fx, float fy, float fz) {
        for (int i = 0; i < NMO; i++) {
            if (moVivo[i] && delante(mox[i] - px, moy[i] - py, moz[i] - pz, fx, fy, fz, 2.2f)) {
                return true;
            }
        }
        for (int i = 0; i < NDE; i++) {
            if (deVivo[i] && delante(dex[i] - px, dey[i] - py, dez[i] - pz, fx, fy, fz, 2.2f)) {
                return true;
            }
        }
        for (int i = 0; i < NBO; i++) {
            if (boVivo[i] && delante(box[i] - px, boy[i] - py, boz[i] - pz, fx, fy, fz, 2.2f)) {
                return true;
            }
        }
        for (int i = 0; i < NAG; i++) {
            if (agVivo[i] && delante(agx[i] - px, agy[i] - py, agz[i] - pz, fx, fy, fz, 2.2f)) {
                return true;
            }
        }
        for (int i = 0; i < NMR; i++) {
            if (mrVivo[i] && delante(mrx[i] - px, mry[i] - py, mrz[i] - pz, fx, fy, fz, 2.4f)) {
                return true;
            }
        }
        if (chVivo && delante(chx - px, chy - py, chz - pz, fx, fy, fz, 2.6f)) {
            return true;
        }
        for (int i = 0; i < NRO; i++) {
            if (roVivo[i] && delante(rox[i] - px, roy[i] - py, roz[i] - pz, fx, fy, fz, 2.6f)) {
                return true;
            }
        }
        return false;
    }

    private static boolean delante(float ox, float oy, float oz, float fx, float fy, float fz, float r) {
        float d2 = ox * ox + oy * oy + oz * oz;
        if (d2 > r * r) {
            return false;
        }
        float d = FMath.sqrt(d2);
        // only in front: about 50 degrees either side, a little wider when it is right on you
        // (never at the sides or behind)
        float dot = ox * fx + oy * fy + oz * fz;
        return dot > d * (d < 1.4f ? 0.34f : 0.64f);
    }

    void empujar(float[] q, float rj) {
        for (int i = 0; i < NMR; i++) {
            if (mrVivo[i]) {
                Depredadores.empujarEsfera(q, mrx[i], mry[i], mrz[i], 0.6f + rj);
            }
        }
        if (chVivo) {
            Depredadores.empujarEsfera(q, chx, chy, chz, 0.6f + rj);
        }
        // the stingers swarm: without this they flew straight through the diver
        for (int i = 0; i < NAG; i++) {
            if (agVivo[i]) {
                Depredadores.empujarEsfera(q, agx[i], agy[i], agz[i], 0.5f + rj);
            }
        }
        for (int i = 0; i < NRO; i++) {
            if (roVivo[i]) {
                Depredadores.empujarEsfera(q, rox[i], roy[i], roz[i], 0.7f + rj);
            }
        }
        for (int i = 0; i < NBO; i++) {
            if (boVivo[i]) {
                Depredadores.empujarEsfera(q, box[i], boy[i], boz[i], 0.5f + rj);
            }
        }
    }

    // ------------------------------------------------------------------ drawing

    /** set by Partida every frame: the flasher only shows up in the lamp's beam */
    boolean luzEncendida;

    void dibujar(Graphics3D g3d, float px, float pz, float fx, float fz, float lejos) {
        dibujados = 0;
        for (int i = 0; i < NMO; i++) {
            boolean muerto = !moVivo[i] && moM[i] > 0;
            if ((!moVivo[i] && !muerto) || !visible(mox[i] - px, moz[i] - pz, fx, fz, lejos)) {
                continue;
            }
            t.setIdentity();
            t.postTranslate(mox[i], moy[i], moz[i]);
            t.postRotate(moYaw[i], 0, 1, 0);
            if (muerto) {
                cadaver(moM[i]);
                t.postScale(1.4f, 1.4f, 1.4f);
                g3d.render(mMordisquero[0], t);
                g3d.render(mMordisquero[1], t);
                continue;
            }
            t.postRotate(FMath.sin(moFase[i]) * 6, 0, 1, 0);
            t.postScale(1.4f, 1.4f, 1.4f);
            g3d.render(mMordisquero[0], t);
            tp.set(t);
            tp.postTranslate(0, 0, -0.1f);
            tp.postRotate(FMath.sin(moFase[i] - 0.9f) * 30, 0, 1, 0);
            tp.postTranslate(0, 0, 0.1f);
            g3d.render(mMordisquero[1], tp);
            dibujados++;
        }
        for (int i = 0; i < NDE; i++) {
            if (!deVivo[i]) {
                continue;
            }
            float ox = dex[i] - px, oz = dez[i] - pz;
            float d2 = ox * ox + oz * oz;
            // nearly invisible in the dark: only the lamp shows it from afar
            if (d2 > (luzEncendida ? 20 * 20 : 3.5f * 3.5f) || !visible(ox, oz, fx, fz, lejos)) {
                continue;
            }
            float pulso = FMath.sin(deFase[i] * 1.6f);
            t.setIdentity();
            t.postTranslate(dex[i], dey[i], dez[i]);
            t.postRotate(deFase[i] * 10, 0, 1, 0);
            tp.set(t);
            t.postScale(1.3f + 0.08f * pulso, 1.3f - 0.1f * pulso, 1.3f + 0.08f * pulso);
            g3d.render(mDestellador[0], t);
            tp.postScale(1.3f, 1.3f + 0.08f * pulso, 1.3f);
            tp.postRotate(FMath.sin(deFase[i] * 0.9f) * 8, 1, 0, 0);
            g3d.render(mDestellador[1], tp);
            dibujados++;
        }
        if (flT > 0 && visible(flX - px, flZ - pz, fx, fz, lejos)) {
            // the flash: the bell blown up into a ball of blue light
            float k = 1 - flT / 0.6f;
            t.setIdentity();
            t.postTranslate(flX, flY, flZ);
            t.postScale(1 + 9 * k, 1 + 9 * k, 1 + 9 * k);
            g3d.render(mDestellador[0], t);
        }
        for (int i = 0; i < NLA; i++) {
            if (!laVivo[i] && laM[i] > 0 && visible(lax[i] - px, laz[i] - pz, fx, fz, lejos)) {
                t.setIdentity();
                t.postTranslate(lax[i], lay[i], laz[i]);
                t.postRotate(laYaw[i], 0, 1, 0);
                cadaver(laM[i]);
                t.postScale(1.3f, 1.3f, 1.3f);
                g3d.render(mLapa, t);
                continue;
            }
            if (!laVivo[i] || laEstado[i] == LA_PEGADA || !visible(lax[i] - px, laz[i] - pz, fx, fz, lejos)) {
                continue;
            }
            t.setIdentity();
            if (laEstado[i] == LA_ENTERRADA) {
                // under the sand: only the top of the head and the eyes break the surface
                t.postTranslate(lax[i], lay[i] - 0.03f, laz[i]);
                t.postRotate(laYaw[i], 0, 1, 0);
                t.postScale(1.3f, 0.5f, 1.3f);
            } else {
                t.postTranslate(lax[i], lay[i] + 0.1f, laz[i]);
                t.postRotate(laYaw[i], 0, 1, 0);
                // flat body rippling like a flag as it swims or leaps (sucker forward when leaping)
                if (laEstado[i] == LA_SALTO) {
                    t.postRotate(-70, 1, 0, 0);
                }
                t.postRotate(FMath.sin(tiempo * 12 + i) * 10, 0, 0, 1);
                t.postScale(1.3f, 1.3f, 1.3f);
            }
            g3d.render(mLapa, t);
            dibujados++;
        }
        for (int i = 0; i < NTI; i++) {
            if (!tiVivo[i] && tiM[i] > 0 && visible(tix[i] - px, tiz[i] - pz, fx, fz, lejos)) {
                t.setIdentity();
                t.postTranslate(tix[i], tiy[i], tiz[i]);
                t.postRotate(tiYaw[i], 0, 1, 0);
                cadaver(tiM[i]);
                t.postScale(1.7f, 1.7f, 1.7f);
                g3d.render(mTintero, t);
                if (mTinteroT != null) {
                    tp.set(t);
                    tp.postTranslate(0, 0, 0.22f);
                    tp.postScale(0.9f, 0.9f, 1.1f); // the arms hang limp, drawn together
                    g3d.render(mTinteroT, tp);
                }
                continue;
            }
            if (!tiVivo[i] || !visible(tix[i] - px, tiz[i] - pz, fx, fz, lejos)) {
                continue;
            }
            t.setIdentity();
            t.postTranslate(tix[i], tiy[i], tiz[i]);
            if (mTinteroT == null) {
                float a = FMath.atan2(px - tix[i], pz - tiz[i]) / FMath.RAD;
                t.postRotate(tiHuye[i] ? a : a + 180, 0, 1, 0);
                float e = 1.6f * (1 + 0.08f * FMath.sin(tiempo * 6 + i));
                t.postScale(e, e, e);
                g3d.render(mTintero, t);
                dibujados++;
                continue;
            }
            // eyes on you; the mantle squeezes and the arms close at each stroke, then open
            t.postRotate(tiYaw[i], 0, 1, 0);
            t.postRotate(FMath.sin(tiempo * 1.3f + i) * 6, 0, 0, 1);
            float ciclo = FMath.sin(tiPulso[i] * 6.2832f);
            float apriete = Math.max(0, ciclo);
            t.postScale(1.7f * (1 - 0.1f * apriete), 1.7f * (1 - 0.1f * apriete), 1.7f * (1 + 0.08f * apriete));
            g3d.render(mTintero, t);
            tp.set(t);
            tp.postTranslate(0, 0, 0.22f);
            // arms: spread wide while hovering (and in the rush), drawn together at the stroke
            float abre = tiFaseAt[i] == 1 ? 1.35f : 1.15f - 0.35f * apriete;
            tp.postScale(abre, abre, 1.05f + 0.25f * apriete);
            tp.postRotate(FMath.sin(tiempo * 2.1f + i) * 10, 0, 0, 1);
            g3d.render(mTinteroT, tp);
            dibujados++;
        }
        for (int i = 0; i < NBO; i++) {
            if (!boVivo[i] || !visible(box[i] - px, boz[i] - pz, fx, fz, lejos)) {
                continue;
            }
            t.setIdentity();
            t.postTranslate(box[i], boy[i], boz[i]);
            t.postRotate(tiempo * 20 + i * 90, 0, 1, 0);
            float e = 1 + 0.06f * FMath.sin(tiempo * 3 + i);
            if (boMecha[i] >= 0) {
                // swelling and shaking before it bursts
                float k = boMecha[i] / MECHA;
                e = 1 + 0.9f * k + FMath.sin(tiempo * 50) * 0.08f * k;
            }
            t.postScale(e, e, e);
            g3d.render(mBomba, t);
            dibujados++;
        }
        if (exT > 0 && visible(exX - px, exZ - pz, fx, fz, lejos)) {
            // the burst: a cloud of the same skin blown outwards
            float k = 1 - exT / 0.5f;
            t.setIdentity();
            t.postTranslate(exX, exY, exZ);
            t.postScale(1 + 6 * k, 1 + 5 * k, 1 + 6 * k);
            g3d.render(mBomba, t);
        }
        for (int i = 0; i < NAG; i++) {
            boolean muerto = !agVivo[i] && agM[i] > 0;
            if ((!agVivo[i] && !muerto) || !visible(agx[i] - px, agz[i] - pz, fx, fz, lejos)) {
                continue;
            }
            t.setIdentity();
            t.postTranslate(agx[i], agy[i], agz[i]);
            float h = FMath.sqrt(agvx[i] * agvx[i] + agvz[i] * agvz[i]);
            t.postRotate(FMath.atan2(agvx[i], agvz[i]) * 57.29578f, 0, 1, 0);
            if (muerto) {
                cadaver(agM[i]);
                g3d.render(mAguijonero, t);
                continue;
            }
            t.postRotate(-FMath.atan2(agvy[i], Math.max(0.01f, h)) * 57.29578f, 1, 0, 0);
            t.postRotate(FMath.sin(tiempo * 14 + i) * 8, 0, 1, 0);
            g3d.render(mAguijonero, t);
            dibujados++;
        }
        for (int i = 0; i < NMR; i++) {
            if (!mrVivo[i] && mrM[i] > 0 && visible(mrx[i] - px, mrz[i] - pz, fx, fz, lejos)) {
                // a dead jelly: the bell turned over, the tentacles hanging still
                t.setIdentity();
                t.postTranslate(mrx[i], mry[i], mrz[i]);
                t.postRotate(mrFase[i] * 15, 0, 1, 0);
                cadaver(mrM[i]);
                g3d.render(mMedusaRayo[1], t);
                g3d.render(mMedusaRayo[0], t);
                continue;
            }
            if (!mrVivo[i] || !visible(mrx[i] - px, mrz[i] - pz, fx, fz, lejos)) {
                continue;
            }
            float f = mrFase[i];
            float pulso = FMath.sin(f * 2);
            t.setIdentity();
            t.postTranslate(mrx[i], mry[i], mrz[i]);
            t.postRotate(f * 15, 0, 1, 0);
            tp.set(t);
            // charging: the bell trembles and swells
            float carga = mrCarga[i] / 1.4f;
            float temblor = carga > 0 ? FMath.sin(tiempo * 40) * 0.05f * carga : 0;
            t.postScale(1 + 0.1f * pulso + 0.25f * carga + temblor, 1 - 0.12f * pulso, 1 + 0.1f * pulso + 0.25f * carga);
            g3d.render(mMedusaRayo[1], t);
            tp.postRotate(FMath.sin(f * 2 - 1.2f) * 12, 1, 0, 0);
            tp.postRotate(FMath.cos(f * 1.5f) * 10, 0, 0, 1);
            g3d.render(mMedusaRayo[0], tp);
            dibujados++;
        }
        if (!chVivo && chM > 0 && visible(chx - px, chz - pz, fx, fz, lejos)) {
            t.setIdentity();
            t.postTranslate(chx, chy, chz);
            t.postRotate(chRumbo, 0, 1, 0);
            cadaver(chM);
            g3d.render(mChillon[2], t);
            g3d.render(mChillon[0], t);
            g3d.render(mChillon[1], t);
        }
        if (chVivo && visible(chx - px, chz - pz, fx, fz, lejos)) {
            t.setIdentity();
            t.postTranslate(chx, chy, chz);
            t.postRotate(chRumbo, 0, 1, 0);
            boolean vuela = chEstado >= 2;
            float aleteo = vuela ? FMath.sin(tiempo * 7) * 30 : (chEstado == 1 ? FMath.sin(tiempo * 30) * 8 : 15);
            if (chEstado == 1) {
                t.postRotate(-20, 1, 0, 0); // rearing up to shriek
            }
            g3d.render(mChillon[2], t);
            tp.set(t);
            tp.postTranslate(0.3f, 0, 0);
            tp.postRotate(aleteo, 0, 0, 1);
            tp.postTranslate(-0.3f, 0, 0);
            g3d.render(mChillon[0], tp);
            tp.set(t);
            tp.postTranslate(-0.3f, 0, 0);
            tp.postRotate(-aleteo, 0, 0, 1);
            tp.postTranslate(0.3f, 0, 0);
            g3d.render(mChillon[1], tp);
            dibujados++;
        }
        for (int i = 0; i < NRO; i++) {
            if (!roVivo[i] && roM[i] > 0 && visible(rox[i] - px, roz[i] - pz, fx, fz, lejos)) {
                t.setIdentity();
                t.postTranslate(rox[i], roy[i], roz[i]);
                t.postRotate(roRumbo[i], 0, 1, 0);
                cadaver(roM[i]);
                g3d.render(mRondador[1], t);
                g3d.render(mRondador[0], t);
                continue;
            }
            if (!roVivo[i] || !visible(rox[i] - px, roz[i] - pz, fx, fz, lejos)) {
                continue;
            }
            t.setIdentity();
            t.postTranslate(rox[i], roy[i] + FMath.sin(tiempo * 0.7f + i) * 0.15f, roz[i]);
            t.postRotate(roRumbo[i], 0, 1, 0);
            g3d.render(mRondador[1], t);
            // the lure sways slowly like a bait
            tp.set(t);
            tp.postTranslate(0, 0.45f, 0.2f);
            tp.postRotate(FMath.sin(tiempo * 1.2f + i) * 15, 0, 1, 0);
            tp.postRotate(FMath.sin(tiempo * 0.9f + i) * 10, 1, 0, 0);
            tp.postTranslate(0, -0.45f, -0.2f);
            g3d.render(mRondador[0], tp);
            dibujados++;
        }
    }

    private static boolean visible(float ox, float oz, float fx, float fz, float lejos) {
        float d2 = ox * ox + oz * oz;
        return d2 < (lejos + 3) * (lejos + 3) && (d2 < 9 || ox * fx + oz * fz > -3);
    }

    /** gallery: 0 needlefish, 1 lightning jelly, 2 screecher, 3 prowler */
    void dibujarMuestra(Graphics3D g3d, Transform base, int cual, float reloj) {
        tiempo = reloj;
        if (cual == 0) {
            t.set(base);
            t.postRotate(FMath.sin(reloj * 14) * 8, 0, 1, 0);
            g3d.render(mAguijonero, t);
        } else if (cual == 1) {
            mrVivo[0] = true;
            mrx[0] = mry[0] = mrz[0] = 0;
            mrFase[0] = reloj;
            dibujarUno(g3d, base, 1);
        } else if (cual == 2) {
            chEstado = ((int) reloj / 3) % 3;
            dibujarUno(g3d, base, 2);
        } else {
            dibujarUno(g3d, base, 3);
        }
    }

    private void dibujarUno(Graphics3D g3d, Transform base, int cual) {
        t.set(base);
        if (cual == 1) {
            float f = mrFase[0];
            float pulso = FMath.sin(f * 2);
            tp.set(t);
            t.postScale(1 + 0.1f * pulso, 1 - 0.12f * pulso, 1 + 0.1f * pulso);
            g3d.render(mMedusaRayo[1], t);
            tp.postRotate(FMath.sin(f * 2 - 1.2f) * 12, 1, 0, 0);
            g3d.render(mMedusaRayo[0], tp);
        } else if (cual == 2) {
            float aleteo = FMath.sin(tiempo * 7) * 30;
            g3d.render(mChillon[2], t);
            tp.set(t);
            tp.postTranslate(0.3f, 0, 0);
            tp.postRotate(aleteo, 0, 0, 1);
            tp.postTranslate(-0.3f, 0, 0);
            g3d.render(mChillon[0], tp);
            tp.set(t);
            tp.postTranslate(-0.3f, 0, 0);
            tp.postRotate(-aleteo, 0, 0, 1);
            tp.postTranslate(0.3f, 0, 0);
            g3d.render(mChillon[1], tp);
        } else {
            g3d.render(mRondador[1], t);
            tp.set(t);
            tp.postTranslate(0, 0.45f, 0.2f);
            tp.postRotate(FMath.sin(tiempo * 1.2f) * 15, 0, 1, 0);
            tp.postTranslate(0, -0.45f, -0.2f);
            g3d.render(mRondador[0], tp);
        }
    }
}
