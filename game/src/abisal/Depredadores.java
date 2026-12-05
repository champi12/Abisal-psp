package abisal;

import javax.microedition.m3g.Fog;
import javax.microedition.m3g.Graphics3D;
import javax.microedition.m3g.Mesh;
import javax.microedition.m3g.Transform;

import j2me.FMath;

/**
 * Hostile fauna. Only a few individuals live near the player at any time; they are
 * spawned out of sight in their biome and removed when left far behind.
 *
 * Sawtooth (red plateau): lurks near the floor, charges when the diver comes close, bites
 * and swims off to circle back later. A knife hit makes it flee.
 * Ironback crab (red plateau, canyons): walks the floor, chases a diver who comes down to
 * its level and pinches. Loses interest if you swim up. A knife hit makes it back off.
 * Ash Colossus (abyss and the void): one huge leviathan roams the dark. It roars when it
 * notices the diver and then charges. The knife does nothing to it: flee upwards.
 */
public final class Depredadores {
    static final int ND = 2, NA = 3;
    static final int MERODEAR = 0, CARGAR = 1, RETIRARSE = 2, HUIR = 3;
    /** circling the diver before the next attack (each hunter its own way) */
    static final int RODEAR = 4;
    /** a mid-sized hunter lurking behind a rock, waiting to ambush */
    static final int ACECHAR = 5;
    static final String[] NOMBRE = { T.s(317), T.s(316), T.s(314), T.s(322),
            T.s(319), T.s(320), T.s(321), T.s(323) };
    static final int GUSANO = 5, VITREA = 6, ROEHUESOS = 7;

    // jointed parts: serpent segments (sawtooth, ember eel) and the crab's legs and claws
    private final Mesh[] segDiente, segAnguila, segAcechador, segMordedor, segVitrea, segHueso;
    // redesigned ambushers: the squid-like kelp lurker and the toad-like grass biter
    private final Mesh[] mCalamar, mSapo;

    // cave spitters: territorial cave fish that spit acid; a few acid blobs in flight
    static final int NS = 2, NB = 6;
    final boolean[] sVivo = new boolean[NS];
    final float[] sx = new float[NS], sy = new float[NS], sz = new float[NS];
    final float[] shx = new float[NS], shy = new float[NS], shz = new float[NS];
    final float[] sT = new float[NS], sRumbo = new float[NS];
    final int[] sVida = new int[NS];
    final boolean[] bVivo = new boolean[NB];
    /** this spit is the corrosive kind (about one in three, at random) */
    final boolean[] bCorr = new boolean[NB];
    final float[] bx = new float[NB], by = new float[NB], bz = new float[NB];
    final float[] bvx = new float[NB], bvy = new float[NB], bvz = new float[NB], bt = new float[NB];
    private final Mesh[] mEscupidor;
    private final Mesh mAcido;
    private final float[] refugio = new float[3];
    private final Mesh mCangrejo, mPata, mPinza;
    private final Mesh[] mColosoP, mErrante, segGuardian, mMedusa;

    // the Void Guardian: an armoured leviathan (~45 m) patrolling the edge of the void
    boolean gVivo;
    float gx, gy, gz, gvx, gvy, gvz, gRumbo, gT;
    int gEstado;
    boolean gAviso;
    static final float ESC_GUARDIAN = 10;

    // the moon jelly: a huge, peaceful glowing jelly that only drifts at night
    boolean mlVivo;
    float mlx, mly, mlz, mlFase, mlRumbo;
    static final float ESC_MEDUSA = 8;
    private final Mesh mCardumen;

    // reef wanderer: one huge gentle giant drifting through the kelp, meadows and plateau
    boolean eVivo;
    float ex, ey, ez, eRumbo, eFase;
    static final float ESC_ERRANTE = 2.2f;
    /** a lurker hiding in grass patch k of the wanderer's back (-1 = not on it) */
    final int[] dParche = { -1, -1 };
    /** coral left on its back to harvest (only found here), and its parasites */
    int eCoral, eCoralCut;
    private final Mesh mParasitos;

    // abyssal veil: a peaceful ribbon giant (~36 m) undulating through the abyss; the
    // prowlers keep away from it, so its glow is a safe place in the deep
    static final int NV = 12;
    static final float SEP_VELO = 3.0f;
    boolean vVivo;
    final float[] vsx = new float[NV], vsy = new float[NV], vsz = new float[NV];
    float vRumbo, vFase, vSube;
    private final Mesh[] mVelo;
    private final Mesh[] mGusano;
    private final Mesh mGusanoMound;
    private final Transform t = new Transform();
    private final Transform tp = new Transform();
    private int semilla = 4242;

    // sawtooth
    final boolean[] dVivo = new boolean[ND];
    final float[] dx = new float[ND], dy = new float[ND], dz = new float[ND];
    final float[] dvx = new float[ND], dvy = new float[ND], dvz = new float[ND];
    final float[] dRumbo = new float[ND];
    /** seconds left of a dead one's body: it rolls belly up, drifts up and fades away */
    final float[] dMuerto = new float[ND], aMuerto = new float[NA], sMuerto = new float[NS];
    float sgMuerto;
    static final float CADAVER = 6;
    final int[] dEstado = new int[ND];
    final float[] dT = new float[ND];
    /** line of sight to the diver (checked a few times a second) and time without it */
    private final boolean[] dVe = new boolean[ND];
    private final float[] dVeT = new float[ND], dSinVer = new float[ND];
    final int[] dVida = new int[ND];
    /** 0 = sawtooth (red plateau), 1 = ember eel (thermal rifts) */
    final int[] dTipo = new int[ND];
    /** a lurker waiting still in tall grass until the diver comes close */
    final boolean[] dOculto = new boolean[ND];

    // ironback crab
    final boolean[] aVivo = new boolean[NA];
    final float[] ax = new float[NA], ay = new float[NA], az = new float[NA];
    final float[] aRumbo = new float[NA];
    final int[] aEstado = new int[NA];
    final float[] aT = new float[NA];
    final float[] aFase = new float[NA];
    final int[] aVida = new int[NA];
    /** snaps in the current combo (two, then it backs off) */
    private final int[] aGolpes = new int[NA];

    // abyssal reaper: the deep zones' mid-sized hunter. Only one at a time; hard to kill but
    // not impossible, and you can always get away (rise above 100 m, outrun it in the Remora)
    // or drive it off (a flare, the vehicle's wave). Killed, another comes after 4 minutes
    /**
     * The mid-sized hunters: one for each group of zones (never the shallows, never the
     * trench, which belongs to the giants), and only one alive at a time. Rare, but you
     * cannot finish the game without meeting them: every minute spent in a group's zones
     * fills its meter, and when it is full (2.5 to 5 minutes the first time, longer after)
     * its hunter comes.
     *   0 segador (canyons, ossuary, outer shelf): circles, charges, bites hard
     *   1 fundidor (red plateau, thermal vents): armoured and slow to turn, burns; the
     *     flares do not scare it (it lives by the lava's light)
     *   2 tejedor (kelp forest, sand meadows, crystal reef): fast and poisonous, hit-and-run
     */
    static final String[] MEDIO = { T.s(324), T.s(318), T.s(325) };
    static final int[] MEDIO_VIDA = { 140, 160, 110 };
    private static final float[] MEDIO_CARGA = { 14f, 11f, 15.5f }, MEDIO_DANO = { 20, 24, 15 },
            MEDIO_RADIO = { 22, 16, 14 }, MEDIO_ESC = { 2.0f, 2.3f, 2.7f }, MEDIO_COLA = { 2.2f, 1.2f, 0.8f },
            MEDIO_TECHO = { -100, -6, -6 };
    boolean sgVivo, sgAviso;
    float sgx, sgy, sgz, sgvx, sgvy, sgvz, sgRumbo, sgT, sgFase;
    int sgEstado, sgVida, sgTipo;
    /** the rock it hides behind (x, y, z, radius) and whether this charge may still feint */
    private final float[] sgRoca = new float[4];
    private boolean sgAmago;
    private final Mesh[][] mMedio = new Mesh[3][];
    /** time spent in each group's zones, and how much it takes to bring its hunter */
    private final float[] medioT = new float[3], medioUmbral = { 150, 170, 190 };
    /** the mid hunter's line of sight to the diver and how long it has gone without it */
    private boolean sgVe = true;
    private float sgVeT, sgSinVer;
    /** set by the game: the story lets the mid hunters out (after the tejedores' fight) */
    boolean mediosLibres = true;

    /**
     * The tejedores' fight (Act I, on the way back from Contenedor 7): two of them circle and
     * lunge at each other over their territory. They ignore the diver unless it comes close.
     */
    boolean duVivo;
    float duX, duY, duZ;
    private final float[] duPx = new float[2], duPy = new float[2], duPz = new float[2], duVx = new float[2],
            duVy = new float[2], duVz = new float[2], duFase = new float[2];
    private float duAng, duT, duGolpeT;
    private int duAtaca = -1;

    void empezarDuelo(float x, float y, float z) {
        duVivo = true;
        duX = x;
        duY = y;
        duZ = z;
        duAng = 0;
        duT = 1.2f;
        duAtaca = -1;
        for (int i = 0; i < 2; i++) {
            float a = (duAng + i * 180) * FMath.RAD;
            duPx[i] = x + FMath.cos(a) * 6;
            duPz[i] = z + FMath.sin(a) * 6;
            duPy[i] = y;
            duVx[i] = duVy[i] = duVz[i] = 0;
        }
        Log.d("duelo de tejedores en " + (int) x + "," + (int) y + "," + (int) z);
    }

    private void actualizarDuelo(float dt, Partida p, float px, float py, float pz) {
        float ox = px - duX, oz = pz - duZ;
        if (ox * ox + oz * oz > 110 * 110) {
            duVivo = false;
            Log.d("duelo de tejedores: el jugador se aleja");
            return;
        }
        duAng += 40 * dt;
        duT -= dt;
        if (duT <= 0) {
            if (duAtaca < 0) {
                duAtaca = azar() < 0.5f ? 0 : 1; // one lunges at the other
                duT = 0.9f;
                Sonido.tocar(Sonido.CHILLIDO, 60);
            } else {
                duAtaca = -1;
                duT = 1.2f + azar() * 1.3f;
            }
        }
        for (int i = 0; i < 2; i++) {
            float tx, ty, tz, vel;
            int o = 1 - i;
            if (duAtaca == i) {
                tx = duPx[o] - duPx[i];
                ty = duPy[o] - duPy[i];
                tz = duPz[o] - duPz[i];
                vel = 15;
                if (tx * tx + ty * ty + tz * tz < 3.5f * 3.5f && duGolpeT <= 0) {
                    duGolpeT = 0.8f;
                    Sonido.tocar(Sonido.MORDIDA, 70);
                    duVx[o] += tx * 2;
                    duVz[o] += tz * 2;
                    duAtaca = -1;
                    duT = 0.8f + azar();
                }
            } else {
                float a = (duAng + i * 180) * FMath.RAD;
                float r = 6 + FMath.sin(duAng * 0.05f + i) * 1.5f;
                tx = duX + FMath.cos(a) * r - duPx[i];
                ty = duY + FMath.sin(duAng * 0.07f + i * 2) * 1.5f - duPy[i];
                tz = duZ + FMath.sin(a) * r - duPz[i];
                vel = 9;
            }
            float tl = FMath.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl > 0.001f) {
                float k = Math.min(1, dt * 2.5f);
                duVx[i] += (tx / tl * vel - duVx[i]) * k;
                duVy[i] += (ty / tl * vel - duVy[i]) * k;
                duVz[i] += (tz / tl * vel - duVz[i]) * k;
            }
            duPx[i] += duVx[i] * dt;
            duPy[i] += duVy[i] * dt;
            duPz[i] += duVz[i] * dt;
            float suelo = Terreno.altura(duPx[i], duPz[i]) + 2;
            if (duPy[i] < suelo) {
                duPy[i] = suelo;
            }
            duFase[i] += dt * (2 + vel * 0.6f);
            // too close: they turn on the diver for a moment and the bite is deadly
            float qx = px - duPx[i], qy = py - duPy[i], qz = pz - duPz[i];
            if (!p.enCapsula && duGolpeT <= 0 && qx * qx + qy * qy + qz * qz < 5.5f * 5.5f) {
                duGolpeT = 2;
                Sonido.tocar(Sonido.MORDIDA);
                p.danar(400, T.EN ? "Fighting tejedores" : "Tejedores en lucha");
                Log.d("duelo de tejedores: el jugador se acerco demasiado");
            }
        }
        if (duGolpeT > 0) {
            duGolpeT -= dt;
        }
    }

    /** the biggest hunter about (mid-sized, colossus or guardian), for the fish to avoid */
    boolean amenazaGrande(float[] pos) {
        if (sgVivo) {
            pos[0] = sgx;
            pos[1] = sgy;
            pos[2] = sgz;
            return true;
        }
        if (cVivo) {
            pos[0] = cx;
            pos[1] = cy;
            pos[2] = cz;
            return true;
        }
        if (gVivo) {
            pos[0] = gx;
            pos[1] = gy;
            pos[2] = gz;
            return true;
        }
        return false;
    }

    /** test builds only (DESFILE=7): the hunters come at once */
    void prisa() {
        for (int k = 0; k < 3; k++) {
            medioUmbral[k] = 5;
        }
    }

    /** the mid-sized hunter of the zone b (-1: none lives there) */
    static int medioDe(int b) {
        if (b == Terreno.CANONES || b == Terreno.OSARIO || b == Terreno.LLANURA) {
            return 0;
        }
        if (b == Terreno.MESETA || b == Terreno.TERMAL) {
            return 1;
        }
        if (b == Terreno.BOSQUE || b == Terreno.PRADERA || b == Terreno.CRISTAL) {
            return 2;
        }
        return -1;
    }
    /** the giants (colossus, guardian) do not die: worn down they sink away for a while */
    private float cEspera, gEspera;
    private boolean cAdios, gAdios;

    // ash colossus
    boolean cVivo;
    float cx, cy, cz, cvx, cvy, cvz, cRumbo;
    int cEstado;
    /** the giants can be brought down too, but it takes many blows */
    int cVida, gVida;
    float cT;
    /**
     * The giants fight back: a tail sweep at whoever is beside or behind them (cooldown),
     * feints on the charge, and now and then a fury when struck (the vehicle's wave no
     * longer always drives them off; a long cooldown between furies keeps it beatable).
     */
    private float cCola, cFuria, gCola, gFuria;
    /** the colossus' solid body in its own frame (x, y, z, radius): body, head, tail, wings */
    private static final float[] COLOSO_ESF = { 0, 1.3f, 16, 5.5f, 0, 1.3f, 9, 6.5f, 0, 1.3f, 2, 6.5f, 0, 1.3f, -5, 6f,
            0, 1.3f, -11, 5f, 0, 0.6f, -19, 2.2f, 0, 0.6f, -27, 1.8f, 0, 0.6f, -35, 1.6f,
            12, 3.4f, 4, 4, 20, 3.4f, 3, 3.5f, 26, 3.4f, 2, 3, -12, 3.4f, 4, 4, -20, 3.4f, 3, 3.5f, -26, 3.4f, 2, 3 };
    private boolean cFuriaAviso, gFuriaAviso;
    /** the reef wanderer's parasites: time to their next pinch */
    private float parT;
    boolean cAviso;

    int dibujados;
    private float tiempo;

    /** test builds only (DESFILE=2): every predator model in a row in front of (px, py, pz) */
    void dibujarDesfile(Graphics3D g3d, float px, float py, float pz) {
        Object[] g = { segDiente, segAnguila, segVitrea, segHueso, mCalamar, mSapo, mEscupidor, mCangrejo, mPata, mPinza, mErrante,
                segGuardian, mGusano, mVelo, mColosoP, mParasitos, mAcido, mGusanoMound };
        float[] esc = { 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0.12f, 1, 1, 0.3f, 0.04f, 1, 1, 0.5f };
        float[] paso = { 4.5f / 4, 4.2f / 4, 4.0f / 4, 3.8f / 4, 0, 0, 0, 0, 0, 0, 0, 0.86f, 0.6f, 3.4f, 0, 0, 0, 0 };
        for (int i = 0; i < g.length; i++) {
            float x = px + ((i % 6) - 2.5f) * 2.6f, y = py + 1.2f - (i / 6) * 2.2f, z = pz - 9;
            Mesh[] ms = g[i] instanceof Mesh[] ? (Mesh[]) g[i] : new Mesh[] { (Mesh) g[i] };
            for (int k = 0; k < ms.length; k++) {
                t.setIdentity();
                t.postTranslate(x, y, z);
                t.postRotate(90, 0, 1, 0); // side view
                t.postScale(esc[i], esc[i], esc[i]);
                t.postTranslate(0, 0, -paso[i] * k);
                if (ms[k] != null) {
                    g3d.render(ms[k], t);
                }
            }
        }
    }

    private static Mesh[] pp(String nombre, Fog fog, int piezas, int alpha) {
        return ModeloM3G.partes("/modelos/" + nombre + ".m3g", fog, piezas, alpha, true);
    }

    Depredadores(Fog fog) {
        // the mid-sized hunters (block models with the stone pixel art)
        String[] mmed = { "segador", "fundidor", "tejedor" };
        for (int k = 0; k < 3; k++) {
            mMedio[k] = ModeloM3G.partes("/modelos/" + mmed[k] + ".m3g", fog, 2, 255, true, Texturas.piedra(), 2f);
        }
        // every predator is a Blender model (assets/modelos), cut into the same parts as the
        // code-built one, which is only made when the file is missing
        Mesh[] m;
        segDiente = (m = pp("serpiente_diente", fog, 4, 255)) != null ? m : Modelos.serpiente(fog, 0);
        segAnguila = (m = pp("serpiente_anguila", fog, 4, 255)) != null ? m : Modelos.serpiente(fog, 1);
        // the new zones' hunters: a glass spear-eel (it is almost invisible) and the bone gnawer
        segVitrea = (m = pp("serpiente_vitrea", fog, 4, 150)) != null ? m : segAnguila;
        segHueso = (m = pp("serpiente_hueso", fog, 4, 255)) != null ? m : segDiente;
        segAcechador = null;
        segMordedor = null;
        mCalamar = (m = pp("calamar", fog, 7, 255)) != null ? m : Modelos.calamar(fog);
        mSapo = (m = pp("sapo", fog, 4, 255)) != null ? m : Modelos.sapo(fog);
        mEscupidor = (m = pp("escupidor", fog, 3, 255)) != null ? m : Modelos.escupidor(fog);
        mAcido = (m = pp("acido", fog, 1, 255)) != null ? m[0] : Modelos.acido(fog);
        m = pp("acorazado", fog, 3, 255);
        mCangrejo = m != null ? m[0] : Modelos.acorazadoCuerpo(fog);
        mPata = m != null ? m[1] : Modelos.acorazadoPata(fog);
        mPinza = m != null ? m[2] : Modelos.acorazadoPinza(fog);
        // the colossus' outer wings are separate parts: they beat slowly
        mColosoP = (m = pp("coloso", fog, 5, 255)) != null ? m
                : Modelos.constructor(20, fog).buildPartes(fog, 255, true, 0,
                        new float[][] { { 8, 99, -99, 99, -99, 99 }, { -99, -8, -99, 99, -99, 99 },
                                { -3, 3, -99, 99, -99, -15 }, { -3, 3, -99, -3, 13, 99 } }); // wings, tail, lures
        m = pp("errante", fog, 6, 255);
        if (m != null) {
            Modelos.calcularParchesErrante();
        }
        mErrante = m != null ? m : Modelos.errante(fog);
        segGuardian = (m = pp("guardian", fog, 8, 255)) != null ? m : Modelos.guardian(fog);
        mMedusa = (m = pp("medusa", fog, 2, 175)) != null ? m
                : Modelos.constructor(4, fog).buildPartes(fog, 175, true, 0,
                        new float[][] { { -99, 99, -99, -0.05f, -99, 99 } });
        mCardumen = (m = pp("cardumen", fog, 1, 255)) != null ? m[0] : Modelos.cardumen(fog);
        mParasitos = (m = pp("parasitos", fog, 1, 255)) != null ? m[0] : Modelos.parasitos(fog);
        mGusano = (m = pp("gusano", fog, 4, 255)) != null ? m : Modelos.gusanoArena(fog);
        mGusanoMound = (m = pp("monton_arena", fog, 1, 255)) != null ? m[0] : Modelos.montonArena(fog);
        mVelo = (m = pp("velo", fog, 3, 255)) != null ? m
                : new Mesh[] { Modelos.veloParte(fog, 0), Modelos.veloParte(fog, 1), Modelos.veloParte(fog, 2) };
    }

    private float azar() {
        semilla = semilla * 1103515245 + 12345;
        return ((semilla >>> 8) & 0xffff) / 65535f;
    }

    /** a spawn point 40-70 m from the player in one of the given biomes, or false */
    private boolean puntoEn(float px, float pz, float dmin, float dmax, int bioA, int bioB, float[] out) {
        for (int intento = 0; intento < 4; intento++) {
            float a = azar() * 6.2832f;
            float d = dmin + azar() * (dmax - dmin);
            float x = px + FMath.cos(a) * d;
            float z = pz + FMath.sin(a) * d;
            int b = Terreno.bioma(x, z);
            // never right next to another hunter: they spread out instead of arriving in a pile
            if ((b == bioA || b == bioB) && !hayCazador(x, z, 16)) {
                out[0] = x;
                out[1] = z;
                return true;
            }
        }
        return false;
    }

    private final float[] punto = new float[2];
    private final float[] tmp = new float[3];

    /** a live hunter (eel, crab, mid-sized) within r metres of (x, z), horizontally */
    private boolean hayCazador(float x, float z, float r) {
        float r2 = r * r;
        for (int i = 0; i < ND; i++) {
            if (dVivo[i] && (dx[i] - x) * (dx[i] - x) + (dz[i] - z) * (dz[i] - z) < r2) {
                return true;
            }
        }
        for (int i = 0; i < NA; i++) {
            if (aVivo[i] && (ax[i] - x) * (ax[i] - x) + (az[i] - z) * (az[i] - z) < r2) {
                return true;
            }
        }
        return sgVivo && (sgx - x) * (sgx - x) + (sgz - z) * (sgz - z) < r2;
    }

    /** a live hunter within r metres of (x, y, z): the sulphur bombs go off for them too */
    boolean cazadorCerca(float x, float y, float z, float r) {
        float r2 = r * r;
        for (int i = 0; i < ND; i++) {
            if (dVivo[i] && !dOculto[i] && dist2(dx[i] - x, dy[i] - y, dz[i] - z) < r2) {
                return true;
            }
        }
        for (int i = 0; i < NA; i++) {
            if (aVivo[i] && dist2(ax[i] - x, ay[i] + 0.5f - y, az[i] - z) < r2) {
                return true;
            }
        }
        return sgVivo && dist2(sgx - x, sgy - y, sgz - z) < (r + MEDIO_ESC[sgTipo]) * (r + MEDIO_ESC[sgTipo]);
    }

    private static float dist2(float a, float b, float c) {
        return a * a + b * b + c * c;
    }

    /**
     * The creatures among themselves, a couple of times per second: an inflated urchin pricks
     * the hunter that brushes it (the hunters do not go for urchins or bombs: those are what
     * hit back), and two ironbacks that come too close fight until the weaker backs off.
     */
    private float entreT;

    private void entreSi(float dt, Partida p) {
        entreT -= dt;
        if (entreT > 0) {
            return;
        }
        entreT = 0.5f;
        Peces pc = p.peces;
        for (int i = 0; i < ND; i++) {
            if (dVivo[i] && !dOculto[i] && pc.pinchaErizo(dx[i], dy[i], dz[i])) {
                dVida[i] -= 6;
                dEstado[i] = HUIR;
                dT[i] = 4;
                if (dVida[i] <= 0) {
                    dVivo[i] = false;
                    dMuerto[i] = CADAVER;
                    Log.d(NOMBRE[dTipo[i]] + " muerto por un erizo");
                }
            }
        }
        if (sgVivo && pc.pinchaErizo(sgx, sgy, sgz)) {
            sgVida -= 6;
        }
        for (int i = 0; i < NA; i++) {
            if (!aVivo[i]) {
                continue;
            }
            for (int j = i + 1; j < NA; j++) {
                if (!aVivo[j]) {
                    continue;
                }
                float ox = ax[j] - ax[i], oz = az[j] - az[i];
                if (ox * ox + oz * oz < 3.2f * 3.2f) {
                    // a fight: pincers up, face to face, both get hurt
                    aRumbo[i] = FMath.atan2(oz, ox) / FMath.RAD;
                    aRumbo[j] = aRumbo[i] + 180;
                    aEstado[i] = CARGAR;
                    aEstado[j] = CARGAR;
                    aT[i] = aT[j] = 1.6f;
                    aVida[i] -= 4 + (int) (azar() * 6);
                    aVida[j] -= 4 + (int) (azar() * 6);
                    int debil = aVida[i] < aVida[j] ? i : j;
                    if (aVida[debil] < 25) {
                        aEstado[debil] = HUIR;
                        aT[debil] = 6;
                        aRumbo[debil] += 180;
                    }
                    for (int q = 0; q < 2; q++) {
                        int k = q == 0 ? i : j;
                        if (aVida[k] <= 0) {
                            aVivo[k] = false;
                            aMuerto[k] = CADAVER;
                            Log.d("acorazado muerto en una pelea");
                        }
                    }
                    if (p.py < -3 && dist2(ax[i] - p.px, ay[i] - p.py, az[i] - p.pz) < 30 * 30) {
                        Sonido.tocar(Sonido.GOLPE_ROCA);
                    }
                }
            }
        }
    }

    /**
     * A burning flare within r metres: the hunters that live by the dark (sawtooth, ember eel,
     * kelp lurker, grass biter, glass spear, bone gnawers) flee from its light. The guardian
     * and the sand worm do not care.
     */
    void espantar(float x, float y, float z, float r) {
        float r2 = r * r;
        for (int i = 0; i < ND; i++) {
            if (!dVivo[i] || dTipo[i] == 4 || dTipo[i] == GUSANO || dEstado[i] == HUIR) {
                continue;
            }
            float ox = dx[i] - x, oy = dy[i] - y, oz = dz[i] - z;
            if (ox * ox + oy * oy + oz * oz < r2) {
                dEstado[i] = HUIR;
                dT[i] = 6;
                dOculto[i] = false;
                Log.d(NOMBRE[dTipo[i]] + " huye de la bengala");
            }
        }
        if (sgVivo && sgEstado != HUIR && sgTipo != 1) {
            float ox = sgx - x, oy = sgy - y, oz = sgz - z;
            if (ox * ox + oy * oy + oz * oz < (r + 6) * (r + 6)) {
                sgEstado = HUIR;
                sgT = 8;
                Log.d(MEDIO[sgTipo] + " huye de la bengala");
            }
        }
    }

    void actualizar(float dt, Partida p) {
        tiempo += dt;
        float px = p.px, py = p.py, pz = p.pz;
        int bio = Terreno.bioma(px, pz);
        boolean bajoAgua = py < -3;

        // ---------------------------------------------------------- sawtooth
        for (int i = 0; i < ND; i++) {
            if (dMuerto[i] > 0) {
                dMuerto[i] -= dt;
                dy[i] += (1.2f - dMuerto[i] * 0.1f) * dt; // gas in the gut: it rises, slowly
                continue;
            }
            if (!dVivo[i]) {
                boolean termal = bio == Terreno.TERMAL;
                boolean pasto = bio == Terreno.BOSQUE || bio == Terreno.PRADERA;
                boolean escondido = false;
                boolean hay = false;
                int otro = 1 - i;
                if (eVivo && dParche[otro] < 0 && azar() < 0.03f) {
                    float ox = px - ex, oz = pz - ez;
                    if (ox * ox + oz * oz < 90 * 90) {
                        // a grass biter crouched in one of the patches on its back
                        int k = (int) (azar() * Modelos.PARCHES) % Modelos.PARCHES;
                        dVivo[i] = true;
                        dTipo[i] = 3;
                        dVida[i] = 30;
                        dOculto[i] = true;
                        dParche[i] = k;
                        dEstado[i] = MERODEAR;
                        posParche(i);
                        Log.d("mordedor escondido en el lomo del errante");
                        continue;
                    }
                }
                if (bio == Terreno.PRADERA && (i & 1) == 1 && azar() < 0.05f
                        && puntoEn(px, pz, 14, 40, bio, bio, punto)) {
                    // a sand worm buried in the open dunes, waiting
                    dVivo[i] = true;
                    dParche[i] = -1;
                    dTipo[i] = GUSANO;
                    dVida[i] = 30;
                    dx[i] = punto[0];
                    dz[i] = punto[1];
                    dy[i] = Terreno.altura(dx[i], dz[i]) - 0.6f;
                    dOculto[i] = true;
                    dEstado[i] = MERODEAR;
                    dRumbo[i] = azar() * 360;
                    Log.d("gusano de arena enterrado en " + (int) dx[i] + "," + (int) dz[i]);
                    continue;
                }
                // the new zones' hunters keep their hours: the glass spear hunts by day, when
                // the light through the reef hides it; the bone gnawers come out at night
                boolean cristal = bio == Terreno.CRISTAL, osario = bio == Terreno.OSARIO;
                float prob = cristal ? (Peces.noche ? 0 : 0.015f) : (osario ? (Peces.noche ? 0.025f : 0.004f) : 0);
                if (prob > 0 && azar() < prob && puntoEn(px, pz, 35, 60, bio, bio, punto)) {
                    dVivo[i] = true;
                    dParche[i] = -1;
                    dTipo[i] = cristal ? VITREA : ROEHUESOS;
                    dVida[i] = cristal ? 60 : 50;
                    dx[i] = punto[0];
                    dz[i] = punto[1];
                    dy[i] = Terreno.altura(dx[i], dz[i]) + 3;
                    dOculto[i] = false;
                    dEstado[i] = MERODEAR;
                    dRumbo[i] = azar() * 360;
                    Log.d(NOMBRE[dTipo[i]] + " aparece en " + (int) dx[i] + "," + (int) dy[i] + "," + (int) dz[i]);
                    continue;
                }
                if (pasto && azar() < 0.02f && p.mundo.hierbaCercana(px, pz, 22, 60, tmp)
                        && !(dVivo[otro] && Math.abs(dx[otro] - tmp[0]) + Math.abs(dz[otro] - tmp[2]) < 6)) {
                    // a lurker crouched inside a clump of tall grass
                    punto[0] = tmp[0];
                    punto[1] = tmp[2];
                    hay = escondido = true;
                } else if ((bio == Terreno.MESETA || termal || (bio == Terreno.BOSQUE && i == 0))
                        && azar() < (bio == Terreno.BOSQUE ? (Peces.noche ? 0.02f : 0.003f) : 0.01f)
                        && puntoEn(px, pz, pasto ? 30 : 45, pasto ? 50 : 70, bio, bio, punto)) {
                    hay = true;
                }
                if (hay) {
                    dVivo[i] = true;
                    dParche[i] = -1;
                    // in the grass hides the small grass biter; the kelp lurker roams the groves
                    dTipo[i] = escondido ? 3 : (termal ? 1 : (pasto ? 2 : 0));
                    // more blows to bring down than before: they are hunters, not fish
                    dVida[i] = escondido ? 30 : (termal ? 50 : (pasto ? 60 : 70));
                    dx[i] = punto[0];
                    dz[i] = punto[1];
                    dy[i] = Terreno.altura(dx[i], dz[i]) + (escondido ? 0.3f : 3);
                    dOculto[i] = escondido;
                    dEstado[i] = MERODEAR;
                    dRumbo[i] = azar() * 360;
                    Log.d(NOMBRE[dTipo[i]] + " aparece en " + (int) dx[i] + "," + (int) dy[i] + "," + (int) dz[i]);
                }
                continue;
            }
            if (dParche[i] >= 0) {
                if (!eVivo) {
                    dVivo[i] = false;
                    dParche[i] = -1;
                    continue;
                }
                posParche(i);
                float ox = px - dx[i], oy = py - dy[i], oz = pz - dz[i];
                if (bajoAgua && ox * ox + oy * oy + oz * oz < 7 * 7) {
                    dParche[i] = -1;
                    dOculto[i] = false;
                    dEstado[i] = CARGAR;
                    p.avisar(T.s(288));
                } else {
                    continue;
                }
            }
            float ox = px - dx[i], oy = py - dy[i], oz = pz - dz[i];
            float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
            if (d > 130 || (dOculto[i] && d > 70)) {
                dVivo[i] = false; // hidden ones left behind make room for others
                continue;
            }
            if (dTipo[i] == VITREA && Peces.noche) {
                // the glass spear only hunts by day: at nightfall it leaves the reef
                if (d > 30) {
                    dVivo[i] = false;
                    continue;
                }
                if (dEstado[i] != HUIR) {
                    dEstado[i] = HUIR;
                    dT[i] = 8;
                }
            }
            if (dTipo[i] == GUSANO && dOculto[i]) {
                // buried: it bursts out of the sand when something swims over it
                if (bajoAgua && ox * ox + oz * oz < 14 * 14 && oy < 14 && oy > -3) {
                    dOculto[i] = false;
                    dEstado[i] = CARGAR;
                    dy[i] = Terreno.altura(dx[i], dz[i]) + 0.3f;
                    dvy[i] = 6;
                    p.avisar(T.s(287));
                    Sonido.tocar(Sonido.RUGIDO);
                    Log.d("gusano de arena ataca");
                }
                continue;
            }
            float vel;
            float tx, ty, tz;
            dT[i] -= dt;
            // what it can see: rock in between hides the diver (and so does being behind it)
            dVeT[i] -= dt;
            if (dVeT[i] <= 0) {
                dVeT[i] = 0.25f + azar() * 0.1f;
                dVe[i] = d < 45 && !p.mundo.tapado(dx[i], dy[i], dz[i], px, py, pz);
            }
            if (dEstado[i] == CARGAR || dEstado[i] == RODEAR) {
                dSinVer[i] = dVe[i] || d < 6 ? 0 : dSinVer[i] + dt;
                if (dSinVer[i] > 3) {
                    dEstado[i] = MERODEAR;
                    dSinVer[i] = 0;
                    Log.d(NOMBRE[dTipo[i]] + " pierde de vista al jugador");
                }
            }
            switch (dEstado[i]) {
            case CARGAR:
                vel = dTipo[i] == 1 ? 10 : (dTipo[i] == 2 ? 11 : (dTipo[i] == 3 ? 9.5f : (dTipo[i] == GUSANO ? 12
                        : (dTipo[i] == VITREA ? 13 : (dTipo[i] == ROEHUESOS ? 9 : 8.5f)))));
                tx = ox;
                ty = oy;
                tz = oz;
                if (!bajoAgua || d > 45) {
                    dEstado[i] = MERODEAR;
                } else if (dTipo[i] == 0 && d < 8 && d > 4 && azar() < dt * 1.2f) {
                    // the sawtooth feints: it breaks off a charge at the last moment and
                    // circles again, so you never know which run is the real one
                    dEstado[i] = RODEAR;
                    dT[i] = 1.5f + azar() * 1.5f;
                } else if (d < (p.enRemora ? 3.6f : 2.2f)) {
                    // aboard, the hull keeps it at arm's length: it bites the hull from there
                    // (before it could never get close enough and just circled the Remora)
                    p.danar(dTipo[i] == 1 ? 18 : (dTipo[i] == 2 ? 16 : (dTipo[i] == 3 ? 10 : (dTipo[i] == GUSANO ? 14
                            : (dTipo[i] == VITREA ? 20 : (dTipo[i] == ROEHUESOS ? 15 : 22))))),
                            T.s(311) + NOMBRE[dTipo[i]]);
                    if (dTipo[i] == 1 && !p.enRemora) {
                        p.quemar(4); // the ember eel's bite is hot
                    }
                    if (dTipo[i] == 0 && !p.enRemora) {
                        // the sawtooth's teeth tear: the wound keeps bleeding
                        p.sangrar(14);
                        p.avisar(T.EN ? "The sawtooth tore you open: you are bleeding" : "El dientesierra te desgarra: sangras");
                    }
                    if (dTipo[i] == VITREA && !p.enRemora) {
                        // the glass spear runs you through: the wound keeps bleeding
                        p.sangrar(10);
                        p.avisar(T.s(308));
                    } else if (dTipo[i] == ROEHUESOS) {
                        // the gnawers hunt as a pack: the bite calls the next one in
                        int otro = 1 - i;
                        if (dVivo[otro] && dTipo[otro] == ROEHUESOS) {
                            dEstado[otro] = CARGAR;
                        }
                    }
                    dEstado[i] = RETIRARSE;
                    // hit and run: each one backs off for its own time
                    dT[i] = dTipo[i] == 0 ? 4 : (dTipo[i] == VITREA ? 2.5f : (dTipo[i] == 2 ? 6 : 5));
                    if (dTipo[i] == VITREA) {
                        // the glass spear slashes past and keeps going: no turning back
                    } else if (d > 0.01f) {
                        dvx[i] = -ox / d * 7;
                        dvy[i] = -oy / d * 3 + 1;
                        dvz[i] = -oz / d * 7;
                    }
                }
                break;
            case RETIRARSE:
            case HUIR:
                vel = dEstado[i] == HUIR ? 9 : (dTipo[i] == VITREA ? 12 : 6);
                tx = -ox;
                ty = 0.3f;
                tz = -oz;
                if (dT[i] <= 0) {
                    if (dEstado[i] == HUIR) {
                        dEstado[i] = MERODEAR;
                    } else if (dTipo[i] == 3) {
                        // the grass biter goes back to lying in wait
                        dEstado[i] = MERODEAR;
                        dOculto[i] = true;
                    } else if (dTipo[i] == 1 || dTipo[i] == GUSANO) {
                        // the ember eel returns to its vent and only strikes again up close
                        dEstado[i] = MERODEAR;
                    } else {
                        // the rest circle you before the next run
                        dEstado[i] = RODEAR;
                        dT[i] = dTipo[i] == VITREA ? 5 + azar() * 2 : (dTipo[i] == 2 ? 6 + azar() * 3
                                : (dTipo[i] == ROEHUESOS ? 3 + azar() * 2 : 3 + azar() * 2));
                    }
                }
                break;
            case RODEAR: {
                // a ring around the diver, each kind at its distance; then the next attack
                float radio = dTipo[i] == VITREA ? 20 : (dTipo[i] == 2 ? 14 : (dTipo[i] == ROEHUESOS ? 9 : 12));
                vel = dTipo[i] == VITREA ? 8 : (dTipo[i] == 2 ? 3 : 5.5f);
                dRumbo[i] += (dTipo[i] == ROEHUESOS && (i & 1) == 1 ? -35 : 35) * dt;
                float rx2 = px + FMath.cos(dRumbo[i] * FMath.RAD) * radio;
                float rz2 = pz + FMath.sin(dRumbo[i] * FMath.RAD) * radio;
                tx = rx2 - dx[i];
                ty = (py - dy[i]) * 0.4f;
                tz = rz2 - dz[i];
                if (!bajoAgua || d > 60) {
                    dEstado[i] = MERODEAR;
                } else if (dT[i] <= 0) {
                    dEstado[i] = CARGAR;
                    Sonido.tocar(dTipo[i] == VITREA ? Sonido.SILBIDO : (dTipo[i] == ROEHUESOS ? Sonido.HUESO
                            : Sonido.MORDIDA), 70);
                }
                break;
            }
            default:
                // the kelp lurker creeps low and strikes only from close by; hidden in the
                // grass it does not move at all
                boolean acecha = dTipo[i] >= 2 && dTipo[i] != ROEHUESOS;
                vel = dOculto[i] ? 0 : (acecha ? 1.2f : 2.2f);
                dRumbo[i] += (azar() - 0.5f) * 60 * dt;
                tx = FMath.cos(dRumbo[i] * FMath.RAD);
                tz = FMath.sin(dRumbo[i] * FMath.RAD);
                ty = (Terreno.altura(dx[i], dz[i]) + (acecha ? 1.5f : 3) - dy[i]) * 0.3f;
                if (bajoAgua && d < (dOculto[i] ? 9 : (dTipo[i] == 1 ? 11 : (acecha ? 14 : 28)))
                        && (d < 6 || dVe[i] && mira(dvx[i], dvz[i], ox, oz, d))) {
                    if (dOculto[i]) {
                        dOculto[i] = false;
                        p.avisar(T.s(289));
                    }
                    dEstado[i] = CARGAR;
                    // each hunter announces itself its own way
                    Sonido.tocar(dTipo[i] == VITREA ? Sonido.SILBIDO : (dTipo[i] == ROEHUESOS ? Sonido.HUESO
                            : (dTipo[i] == 1 ? Sonido.CHILLIDO : Sonido.MORDIDA)), dTipo[i] == 1 ? 60 : 80);
                    Log.d(NOMBRE[dTipo[i]] + " carga contra el jugador (" + (int) d + " m)");
                }
                break;
            }
            float tl = FMath.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl > 0.001f) {
                float k = Math.min(1, dt * 2.2f);
                dvx[i] += (tx / tl * vel - dvx[i]) * k;
                dvy[i] += (ty / tl * vel - dvy[i]) * k;
                dvz[i] += (tz / tl * vel - dvz[i]) * k;
            }
            dx[i] += dvx[i] * dt;
            dy[i] += dvy[i] * dt;
            dz[i] += dvz[i] * dt;
            tmp[0] = dx[i];
            tmp[1] = dy[i];
            tmp[2] = dz[i];
            if (p.mundo.empujarCerca(tmp, 0.8f)) {
                dx[i] = tmp[0];
                dy[i] = tmp[1];
                dz[i] = tmp[2];
            }
            tmp[0] = dx[i];
            tmp[1] = dy[i];
            tmp[2] = dz[i];
            Terreno.apoyar(tmp, 0.8f, dt);
            dx[i] = tmp[0];
            dy[i] = tmp[1];
            dz[i] = tmp[2];
            if (dy[i] > -2) {
                dy[i] = -2;
            }
        }

        // ---------------------------------------------------------- ironback crab
        for (int i = 0; i < NA; i++) {
            if (aMuerto[i] > 0) {
                aMuerto[i] -= dt;
                ay[i] += 0.5f * dt;
                continue;
            }
            if (!aVivo[i]) {
                // ironbacks walk the cold outer shelf (the canyons keep their spitters and screechers)
                if (bio == Terreno.LLANURA && azar() < 0.012f
                        && puntoEn(px, pz, 35, 60, Terreno.LLANURA, Terreno.LLANURA, punto)) {
                    aVivo[i] = true;
                    aVida[i] = 60;
                    ax[i] = punto[0];
                    az[i] = punto[1];
                    ay[i] = Terreno.altura(ax[i], az[i]);
                    aRumbo[i] = azar() * 360;
                    aEstado[i] = MERODEAR;
                    Log.d("acorazado aparece en " + (int) ax[i] + "," + (int) az[i]);
                }
                continue;
            }
            float ox = px - ax[i], oz = pz - az[i];
            float dh = FMath.sqrt(ox * ox + oz * oz);
            if (dh > 110) {
                aVivo[i] = false;
                continue;
            }
            boolean aSuNivel = py < ay[i] + 4.5f;
            aT[i] -= dt;
            float vel = 1.0f;
            if (aEstado[i] == HUIR) {
                aRumbo[i] = FMath.atan2(-oz, -ox) / FMath.RAD;
                vel = 2.6f;
                if (aT[i] <= 0) {
                    aEstado[i] = MERODEAR;
                }
            } else if (aEstado[i] == RETIRARSE) {
                // after a combo it backs off a few steps, claws up
                aRumbo[i] = FMath.atan2(-oz, -ox) / FMath.RAD;
                vel = 1.6f;
                if (aT[i] <= 0) {
                    aEstado[i] = MERODEAR;
                }
            } else if (aSuNivel && dh < 8) {
                aEstado[i] = CARGAR;
                float hacia = FMath.atan2(oz, ox) / FMath.RAD;
                if (aT[i] > 0) {
                    // between snaps it scuttles sideways round you, crab-like
                    aRumbo[i] = hacia + ((i & 1) == 0 ? 80 : -80);
                    vel = 1.8f;
                } else {
                    aRumbo[i] = hacia;
                    vel = dh > 1.8f ? 2.2f : 0;
                    if (dh < (p.enRemora ? 3.6f : 2.4f)) {
                        p.danar(12, T.s(313));
                        aT[i] = 1.6f;
                        if (++aGolpes[i] >= 2) {
                            aGolpes[i] = 0;
                            aEstado[i] = RETIRARSE;
                            aT[i] = 3;
                        }
                    }
                }
            } else {
                aEstado[i] = MERODEAR;
                aRumbo[i] += (azar() - 0.5f) * 40 * dt;
            }
            float nx = ax[i] + FMath.cos(aRumbo[i] * FMath.RAD) * vel * dt;
            float nz = az[i] + FMath.sin(aRumbo[i] * FMath.RAD) * vel * dt;
            int b = Terreno.bioma(nx, nz);
            if (b == Terreno.LLANURA) {
                ax[i] = nx;
                az[i] = nz;
                // walk around rocks instead of through them
                tmp[0] = ax[i];
                tmp[1] = ay[i] + 0.3f;
                tmp[2] = az[i];
                p.mundo.empujarCerca(tmp, 0.9f);
                ax[i] = tmp[0];
                az[i] = tmp[2];
            } else {
                aRumbo[i] += 180;
            }
            ay[i] = Terreno.altura(ax[i], az[i]);
            aFase[i] += dt * vel * 4;
        }

        // ---------------------------------------------------------- ash colossus
        boolean abismo = bio == Terreno.ABISMO || bio == Terreno.VACIO;
        if (cEspera > 0) {
            cEspera -= dt;
        }
        if (!cVivo) {
            if (abismo && cEspera <= 0 && azar() < 0.004f && puntoEn(px, pz, 140, 180, Terreno.ABISMO, Terreno.VACIO, punto)) {
                cVivo = true;
                cVida = 220;
                cx = punto[0];
                cz = punto[1];
                cy = Math.max(py - 10, Terreno.altura(cx, cz) + 20);
                cEstado = MERODEAR;
                cAviso = false;
                cRumbo = azar() * 360;
                Log.d("coloso de ceniza aparece en " + (int) cx + "," + (int) cy + "," + (int) cz);
            }
        } else {
            float ox = px - cx, oy = py - cy, oz = pz - cz;
            float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
            if (d > 260 || (!abismo && d > 180)) {
                cVivo = false;
                Log.d("coloso de ceniza se pierde en la oscuridad");
            } else {
                cT -= dt;
                cCola -= dt;
                cFuria -= dt;
                if (cFuriaAviso) {
                    cFuriaAviso = false;
                    p.avisar(T.s(297));
                }
                // tail sweep: whoever is beside or behind it within reach gets lashed
                float cv = FMath.sqrt(cvx * cvx + cvz * cvz);
                float frente = cv > 0.1f && d > 0.1f ? -(cvx * ox + cvz * oz) / (cv * d) : 1;
                if (bajoAgua && !cAdios && cCola <= 0 && d < 20 && frente > -0.25f) {
                    p.danar(28, T.s(299));
                    if (d > 0.1f) {
                        p.vx += ox / d * 9;
                        p.vz += oz / d * 9;
                        p.vy += 3;
                    }
                    cCola = 7;
                    Sonido.tocar(Sonido.GOLPE);
                    Sonido.tocar(Sonido.RUGIDO, 70);
                    // the lash swings its body round towards you
                    cvx = cvx * 0.3f - ox / d * 5;
                    cvz = cvz * 0.3f - oz / d * 5;
                }
                float vel;
                float tx, ty, tz;
                if (cEstado == CARGAR) {
                    vel = cFuria > 22 ? 15 : 12; // in a fury it comes faster
                    tx = ox;
                    ty = oy;
                    tz = oz;
                    if (!bajoAgua || d > 110) {
                        cEstado = MERODEAR;
                    } else if (d < 30 && d > 15 && cFuria <= 22 && azar() < dt * 0.7f) {
                        // a feint: it swerves past and comes round again
                        float lado = azar() < 0.5f ? 1 : -1;
                        cvx = -oz / d * 12 * lado;
                        cvz = ox / d * 12 * lado;
                        cEstado = MERODEAR;
                        cT = 3;
                        Log.d("coloso de ceniza amaga");
                    } else if (dCabeza(px, py, pz) < 9) {
                        p.danar(55, T.s(300));
                        cEstado = RETIRARSE;
                        cT = 10;
                    }
                } else if (cEstado == RETIRARSE) {
                    vel = 7;
                    tx = -ox;
                    ty = cAdios ? -0.4f : 0;
                    tz = -oz;
                    if (cT <= 0) {
                        if (cAdios) {
                            cVivo = false;
                            cAdios = false;
                            cEspera = 300;
                            Log.d("coloso de ceniza desaparece herido (vuelve en 5 min)");
                        }
                        cEstado = MERODEAR;
                    }
                } else {
                    vel = 5;
                    cRumbo += 8 * dt;
                    // wide circles that slowly close in on whatever it has sensed
                    tx = FMath.cos(cRumbo * FMath.RAD) + (d > 0.1f ? ox / d * 0.6f : 0);
                    tz = FMath.sin(cRumbo * FMath.RAD) + (d > 0.1f ? oz / d * 0.6f : 0);
                    ty = (py - cy) * 0.05f;
                    if (bajoAgua && d < 95 && !cAviso) {
                        cAviso = true;
                        Sonido.tocar(Sonido.RUGIDO);
                        p.avisar(T.s(284));
                    }
                    if (bajoAgua && d < 65 && !cAdios && cT <= 0) {
                        cEstado = CARGAR;
                        Sonido.tocar(Sonido.RUGIDO);
                        Log.d("coloso de ceniza carga (" + (int) d + " m)");
                    }
                }
                float tl = FMath.sqrt(tx * tx + ty * ty + tz * tz);
                if (tl > 0.001f) {
                    float k = Math.min(1, dt * 0.8f);
                    cvx += (tx / tl * vel - cvx) * k;
                    cvy += (ty / tl * vel - cvy) * k;
                    cvz += (tz / tl * vel - cvz) * k;
                }
                cx += cvx * dt;
                cy += cvy * dt;
                cz += cvz * dt;
                float suelo = Terreno.altura(cx, cz) + 12;
                if (cy < suelo) {
                    cy = suelo;
                }
                if (cy > -15) {
                    cy = -15;
                }
            }
        }

        actualizarEscupidores(dt, p, px, py, pz, bajoAgua);
        actualizarGuardian(dt, p, px, py, pz, bio, bajoAgua);
        actualizarSegador(dt, p, px, py, pz, bio, bajoAgua);
        entreSi(dt, p);
        actualizarMedusa(dt, p, px, py, pz, bio);
        actualizarVelo(dt, px, py, pz, bio);

        // ---------------------------------------------------------- reef wanderer
        boolean suyo = bio == Terreno.BOSQUE || bio == Terreno.PRADERA || bio == Terreno.MESETA;
        if (!eVivo) {
            if (suyo && azar() < 0.003f && puntoEn(px, pz, 70, 110, bio, bio, punto)) {
                eVivo = true;
                ex = punto[0];
                ez = punto[1];
                ey = Terreno.altura(ex, ez) + 16;
                eRumbo = azar() * 360;
                eCoral = Math.max(0, 5 - eCoralCut);
                parVivo[0] = parVivo[1] = true;
                Log.d("errante de arrecife aparece en " + (int) ex + "," + (int) ey + "," + (int) ez);
            }
        } else {
            float ox = px - ex, oz = pz - ez;
            if (ox * ox + oz * oz > 260 * 260) {
                eVivo = false;
            } else {
                // its parasites defend their garden: they pinch a diver who comes close
                if (parT > 0) {
                    parT -= dt;
                }
                for (int q = 0; q < NPARASITOS && parT <= 0 && bajoAgua && !p.enRemora; q++) {
                    if (!parVivo[q]) {
                        continue;
                    }
                    posParasito(q);
                    float qx = px - parPos[0], qy = py - parPos[1], qz = pz - parPos[2];
                    if (qx * qx + qy * qy + qz * qz < 3.2f * 3.2f) {
                        p.danar(6, T.s(312));
                        parT = 1.4f;
                        Sonido.tocar(Sonido.MORDIDA, 60);
                    }
                }
                // a slow cruise in wide curves, turning back at the edge of its waters
                eFase += dt;
                eRumbo += FMath.sin(eFase * 0.07f) * 2.5f * dt;
                float r = eRumbo * FMath.RAD;
                float nx = ex + FMath.cos(r) * 0.7f * dt, nz = ez + FMath.sin(r) * 0.7f * dt;
                int b = Terreno.bioma(nx, nz);
                if (b != Terreno.BOSQUE && b != Terreno.PRADERA && b != Terreno.MESETA) {
                    eRumbo += 40 * dt;
                } else {
                    ex = nx;
                    ez = nz;
                }
                float meta = Math.min(-10, Terreno.altura(ex, ez) + 20);
                ey += (meta - ey) * Math.min(1, dt * 0.2f);
            }
        }
    }

    /** knife attack in front of the diver; true if something was hit */
    /**
     * Knife hit on a predator in front. Returns a message for the HUD, or null if there was
     * nothing to hit. The sawtooth flees when wounded and dies after 4 hits; the ironback
     * crab snaps back with its pincers when struck and dies after 3.
     */
    /** true while a harpoon bolt is the one hitting: no bite or pincer back at the diver */
    boolean aDistancia;

    /** health points the current hit takes (creatures have 10 per old "hit") */
    int dano = 10;

    String golpear(Partida p, float px, float py, float pz, float fx, float fy, float fz) {
        for (int i = 0; i < NS; i++) {
            if (sVivo[i] && delante(sx[i] - px, sy[i] - py, sz[i] - pz, fx, fy, fz, 2.4f)) {
                if ((sVida[i] -= dano) <= 0) {
                    sVivo[i] = false;
                    sMuerto[i] = CADAVER;
                    return T.s(282);
                }
                sT[i] = 0.3f; // it answers at once
                return T.s(295);
            }
        }
        for (int i = 0; i < ND; i++) {
            if (dVivo[i] && delante(dx[i] - px, dy[i] - py, dz[i] - pz, fx, fy, fz, 2.8f)) {
                String nom = NOMBRE[dTipo[i]];
                if ((dVida[i] -= dano) <= 0) {
                    dVivo[i] = false;
                    dMuerto[i] = CADAVER;
                    dParche[i] = -1;
                    Log.d(nom + " abatido");
                    return T.s(283) + nom;
                }
                if (dTipo[i] == 1 && !aDistancia) {
                    // the eel bites back before it slips away
                    p.danar(6, T.s(307));
                }
                dEstado[i] = HUIR;
                dT[i] = 8;
                Log.d("cuchillazo a " + nom + ": huye, vida " + dVida[i]);
                return T.s(296) + nom;
            }
        }
        for (int i = 0; i < NA; i++) {
            if (aVivo[i] && delante(ax[i] - px, ay[i] + 0.5f - py, az[i] - pz, fx, fy, fz, 2.6f)) {
                if ((aVida[i] -= dano) <= 0) {
                    aVivo[i] = false;
                    aMuerto[i] = CADAVER;
                    Log.d("acorazado abatido");
                    return T.s(281);
                }
                // armoured: it answers the blow with its pincers before backing off
                if (azar() < 0.6f && !aDistancia) {
                    p.danar(8, T.s(313));
                }
                aEstado[i] = HUIR;
                aT[i] = 4;
                Log.d("cuchillazo a un acorazado: contraataca, vida " + aVida[i]);
                return T.s(294);
            }
        }
        if (gVivo && delante(gx - px, gy - py, gz - pz, fx, fy, fz, 6)) {
            if ((gVida -= dano) <= 0) {
                gVida = 0;
                gAdios = true;
                gEstado = RETIRARSE;
                gT = 10;
                Log.d("guardian del vacio herido: se retira");
                return T.s(302);
            }
            gEstado = RETIRARSE;
            gT = 6;
            return T.s(293) + (gVida + 9) / 10 + ")";
        }
        if (sgVivo && delante(sgx - px, sgy - py, sgz - pz, fx, fy, fz, 2.2f * MEDIO_ESC[sgTipo])) {
            return herirSegador(p, dano, !aDistancia);
        }
        if (cVivo && delante(cx - px, cy - py, cz - pz, fx, fy, fz, 10)) {
            if ((cVida -= dano) <= 0) {
                cVida = 0;
                cAdios = true;
                cEstado = RETIRARSE;
                cT = 10;
                Log.d("coloso de ceniza herido: se retira");
                return T.s(298);
            }
            cEstado = RETIRARSE;
            cT = 6;
            return T.s(292) + (cVida + 9) / 10 + ")";
        }
        int q = parasitoDelante(px, py, pz, fx, fy, fz);
        if (q >= 0) {
            parVivo[q] = false;
            return T.s(291);
        }
        return null;
    }

    /** the wanderer's parasite groups: alive or squashed (they come back with a new wanderer) */
    final boolean[] parVivo = { true, true };

    private final float[] parPos = new float[3];

    /** world position of parasite group q into parPos */
    private void posParasito(int q) {
        float th = (90 - eRumbo) * FMath.RAD;
        float co = FMath.cos(th), si = FMath.sin(th);
        float a = eFase * (0.3f + q * 0.1f) + q * 2.1f;
        float lx = FMath.sin(a) * 1.6f, lz = -2 + q * 4f + FMath.cos(a * 0.7f) * 1.5f;
        parPos[0] = ex + (lx * co + lz * si) * ESC_ERRANTE;
        parPos[1] = ey + 3.35f * ESC_ERRANTE;
        parPos[2] = ez + (-lx * si + lz * co) * ESC_ERRANTE;
    }

    private int parasitoDelante(float px, float py, float pz, float fx, float fy, float fz) {
        if (!eVivo) {
            return -1;
        }
        for (int q = 0; q < NPARASITOS; q++) {
            if (!parVivo[q]) {
                continue;
            }
            posParasito(q);
            if (delante(parPos[0] - px, parPos[1] - py, parPos[2] - pz, fx, fy, fz, 3)) {
                return q;
            }
        }
        return -1;
    }

    /**
     * The Remora's defence pulse: an electric discharge that wounds and scares everything
     * hostile within r metres. Returns how many creatures it reached.
     */
    int pulso(float px, float py, float pz, float r) {
        int n = 0;
        float r2 = r * r;
        // the cave spitters too (they used to shrug the vehicle's weapon off)
        for (int i = 0; i < NS; i++) {
            float ox = sx[i] - px, oy = sy[i] - py, oz = sz[i] - pz;
            if (sVivo[i] && ox * ox + oy * oy + oz * oz < r2) {
                n++;
                sVida[i] -= dano;
                if (sVida[i] <= 0) {
                    sVivo[i] = false;
                    sMuerto[i] = CADAVER;
                }
            }
        }
        for (int i = 0; i < ND; i++) {
            float ox = dx[i] - px, oy = dy[i] - py, oz = dz[i] - pz;
            if (dVivo[i] && ox * ox + oy * oy + oz * oz < r2) {
                n++;
                dVida[i] -= dano;
                if (dVida[i] <= 0) {
                    dVivo[i] = false;
                    dMuerto[i] = CADAVER;
                } else {
                    dEstado[i] = HUIR;
                    dT[i] = 10;
                }
            }
        }
        for (int i = 0; i < NA; i++) {
            float ox = ax[i] - px, oy = ay[i] - py, oz = az[i] - pz;
            if (aVivo[i] && ox * ox + oy * oy + oz * oz < r2) {
                n++;
                aVida[i] -= dano;
                if (aVida[i] <= 0) {
                    aVivo[i] = false;
                    aMuerto[i] = CADAVER;
                } else {
                    aEstado[i] = HUIR;
                    aT[i] = 6;
                }
            }
        }
        if (gVivo) {
            float gox = gx - px, goy = gy - py, goz = gz - pz;
            if (gox * gox + goy * goy + goz * goz < (r + 20) * (r + 20)) {
                n++;
                if (gFuria <= 0 && azar() < 0.5f) {
                    gEstado = CARGAR;
                    gFuria = 30;
                    gFuriaAviso = true;
                } else {
                    gEstado = RETIRARSE;
                    gT = 5;
                }
                gVida -= dano;
                if (gVida <= 0) {
                    gVida = 0;
                    gAdios = true;
                    gT = 10;
                    Log.d("guardian del vacio herido: se retira");
                }
            }
        }
        float ox = cx - px, oy = cy - py, oz = cz - pz;
        if (cVivo && ox * ox + oy * oy + oz * oz < (r + 12) * (r + 12)) {
            // the shock wounds it; it breaks off... or, now and then, it flies into a fury
            n++;
            if (cFuria <= 0 && azar() < 0.5f) {
                cEstado = CARGAR;
                cFuria = 30;
                cFuriaAviso = true;
            } else {
                cEstado = RETIRARSE;
                cT = 4;
            }
            cVida -= dano;
            if (cVida <= 0) {
                cVida = 0;
                cAdios = true;
                cT = 10;
                Log.d("coloso de ceniza herido: se retira");
            }
        }
        if (sgVivo) {
            float sox = sgx - px, soy = sgy - py, soz = sgz - pz;
            float rr = r + 1.8f * MEDIO_ESC[sgTipo];
            if (sox * sox + soy * soy + soz * soz < rr * rr) {
                n++;
                sgVida -= dano;
                if (sgVida <= 0) {
                    sgVivo = false;
                    sgMuerto = CADAVER;
                    Log.d(MEDIO[sgTipo] + " abatido por la onda");
                } else {
                    sgEstado = HUIR;
                    sgT = 7;
                }
            }
        }
        Log.d("pulso de la remora: " + n + " criaturas alcanzadas");
        return n;
    }

    /**
     * The nearest threat to the diver, for the warning sounds: o[0] distance (m), o[1] 1 if
     * it is charging at you, o[2] 1 if it is a big one (growls) or 0 a small one (clicks).
     * Only fills o when it finds something nearer than o[0] already holds.
     */
    void amenaza(float px, float py, float pz, float[] o) {
        for (int i = 0; i < NS; i++) {
            if (sVivo[i]) {
                amenazaDe(o, sx[i] - px, sy[i] - py, sz[i] - pz, false, false);
            }
        }
        for (int i = 0; i < ND; i++) {
            if (dVivo[i]) {
                amenazaDe(o, dx[i] - px, dy[i] - py, dz[i] - pz, dEstado[i] == CARGAR, true);
            }
        }
        for (int i = 0; i < NA; i++) {
            if (aVivo[i]) {
                amenazaDe(o, ax[i] - px, ay[i] - py, az[i] - pz, aEstado[i] == CARGAR, false);
            }
        }
        if (sgVivo) {
            amenazaDe(o, sgx - px, sgy - py, sgz - pz, sgEstado == CARGAR, true);
        }
        if (gVivo) {
            amenazaDe(o, gx - px, gy - py, gz - pz, gEstado == CARGAR, true);
        }
        if (cVivo) {
            amenazaDe(o, cx - px, cy - py, cz - pz, cEstado == CARGAR, true);
        }
        if (duVivo) {
            amenazaDe(o, duX - px, duY - py, duZ - pz, false, true);
        }
    }

    static void amenazaDe(float[] o, float ox, float oy, float oz, boolean carga, boolean grande) {
        float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
        if (carga && d < 30) {
            o[1] = 1; // a charge is worth a warning even when something else is nearer
        }
        if (d < o[0]) {
            o[0] = d;
            o[2] = grande ? 1 : 0;
        }
    }

    /** true if a creature is close enough to be hit with the knife */
    boolean alAlcance(float px, float py, float pz, float fx, float fy, float fz) {
        if (sgVivo && delante(sgx - px, sgy - py, sgz - pz, fx, fy, fz, 2.2f * MEDIO_ESC[sgTipo])) {
            return true;
        }
        for (int i = 0; i < NS; i++) {
            if (sVivo[i] && delante(sx[i] - px, sy[i] - py, sz[i] - pz, fx, fy, fz, 2.4f)) {
                return true;
            }
        }
        for (int i = 0; i < ND; i++) {
            if (dVivo[i] && delante(dx[i] - px, dy[i] - py, dz[i] - pz, fx, fy, fz, 2.8f)) {
                return true;
            }
        }
        for (int i = 0; i < NA; i++) {
            // the big crabs are wide and sit on the floor: a reach sized for a fish made them
            // impossible to hit when you stab down from above
            if (aVivo[i] && delante(ax[i] - px, ay[i] + 0.7f - py, az[i] - pz, fx, fy, fz, 3.8f)) {
                return true;
            }
        }
        return (gVivo && delante(gx - px, gy - py, gz - pz, fx, fy, fz, 6))
                || (cVivo && delante(cx - px, cy - py, cz - pz, fx, fy, fz, 10))
                || parasitoDelante(px, py, pz, fx, fy, fz) >= 0;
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

    void dibujar(Graphics3D g3d, float px, float pz, float fx, float fz, float lejos) {
        dibujados = 0;
        for (int i = 0; i < ND; i++) {
            if ((!dVivo[i] && dMuerto[i] <= 0) || !visible(dx[i] - px, dz[i] - pz, fx, fz, lejos, 3)) {
                continue;
            }
            if (!dVivo[i]) {
                orientar(i, 0, dx[i], dy[i], dz[i], 0, 0, 0);
                cadaver(dMuerto[i]);
                // a still body: the swimming wave frozen in place (time stopped for it)
                float reloj = tiempo;
                tiempo = 0;
                dibujarSerpiente(g3d, dTipo[i], false, i);
                tiempo = reloj;
                continue;
            }
            if (dTipo[i] == GUSANO && dOculto[i]) {
                // buried: a mound of sand tells you something is down there
                t.setIdentity();
                t.postTranslate(dx[i], dy[i] + 0.15f, dz[i]);
                g3d.render(mGusanoMound, t);
                dibujados++;
                continue;
            }
            orientar(i, 160, dx[i], dy[i], dz[i], dvx[i], dvy[i], dvz[i]);
            dibujarSerpiente(g3d, dTipo[i], dEstado[i] == CARGAR, i);
            dibujados++;
        }
        for (int i = 0; i < NA; i++) {
            if ((!aVivo[i] && aMuerto[i] <= 0) || !visible(ax[i] - px, az[i] - pz, fx, fz, lejos, 2)) {
                continue;
            }
            t.setIdentity();
            t.postTranslate(ax[i], ay[i] + FMath.sin(aFase[i]) * 0.05f, az[i]);
            t.postRotate(90 - aRumbo[i], 0, 1, 0);
            if (!aVivo[i]) {
                cadaver(aMuerto[i]);
                dibujarCangrejo(g3d, 0, -1);
                continue;
            }
            t.postRotate(FMath.sin(aFase[i]) * 4, 0, 0, 1); // waddle
            if (aEstado[i] == CARGAR && aT[i] > 1.2f) {
                // just pinched: lunge forward and dip
                float k = (aT[i] - 1.2f) / 0.4f;
                t.postTranslate(0, 0, 0.35f * k);
                t.postRotate(-14 * k, 1, 0, 0);
            }
            dibujarCangrejo(g3d, aFase[i], aEstado[i] == CARGAR && aT[i] > 1.2f ? (aT[i] - 1.2f) / 0.4f : -1);
            dibujados++;
        }
        dibujarEscupidores(g3d, px, pz, fx, fz, lejos);
        if (gVivo && visible(gx - px, gz - pz, fx, fz, lejos + 50, 50)) {
            orientar(ND, 40, gx, gy, gz, gvx, gvy, gvz);
            t.postScale(ESC_GUARDIAN, ESC_GUARDIAN, ESC_GUARDIAN);
            dibujarSerpiente(g3d, 4, gEstado == CARGAR, 0);
            dibujados++;
        }
        if (mlVivo && visible(mlx - px, mlz - pz, fx, fz, lejos + 30, 30)) {
            t.setIdentity();
            t.postTranslate(mlx, mly, mlz);
            t.postRotate(mlRumbo, 0, 1, 0);
            t.postScale(ESC_MEDUSA, ESC_MEDUSA, ESC_MEDUSA);
            dibujarMedusa(g3d, mlFase);
            dibujados++;
        }
        if (vVivo && visible(vsx[NV / 2] - px, vsz[NV / 2] - pz, fx, fz, lejos + 25, 25)) {
            dibujarVelo(g3d);
            dibujados++;
        }
        if (eVivo && visible(ex - px, ez - pz, fx, fz, lejos + 35, 35)) {
            t.setIdentity();
            t.postTranslate(ex, ey, ez);
            t.postRotate(90 - eRumbo, 0, 1, 0);
            t.postScale(ESC_ERRANTE, ESC_ERRANTE, ESC_ERRANTE); // ~30 m: room for its garden
            float brazada = FMath.sin(eFase * 0.9f);
            t.postRotate(brazada * 2, 1, 0, 0);
            g3d.render(mErrante[5], t);
            // flippers: slow strokes; fluke: up and down
            for (int k = 0; k < 4; k++) {
                float lado = (k & 1) == 0 ? 1 : -1;
                float zc = k < 2 ? 4 : -4;
                tp.set(t);
                tp.postTranslate(3.2f * lado, -0.5f, zc);
                tp.postRotate(brazada * (k < 2 ? 18 : 10) * lado, 0, 0, 1);
                tp.postTranslate(-3.2f * lado, 0.5f, -zc);
                g3d.render(mErrante[k], tp);
            }
            tp.set(t);
            tp.postTranslate(0, 0, -10);
            tp.postRotate(FMath.sin(eFase * 0.9f - 1) * 14, 1, 0, 0);
            tp.postTranslate(0, 0, 10);
            g3d.render(mErrante[4], tp);
            // its parasites: small red crabs scuttling over the reef garden
            for (int q = 0; q < NPARASITOS; q++) {
                if (!parVivo[q]) {
                    continue;
                }
                float a = eFase * (0.3f + q * 0.1f) + q * 2.1f;
                tp.set(t);
                tp.postTranslate(FMath.sin(a) * 1.6f, 3.35f, -2 + q * 4f + FMath.cos(a * 0.7f) * 1.5f);
                tp.postRotate(a * 57.29578f, 0, 1, 0);
                g3d.render(mParasitos, tp);
            }
            // a school of silverlings circles over its reef (not while you stand on it: they
            // swam right through the camera and the clipping cost frames)
            boolean encima = (ex - px) * (ex - px) + (ez - pz) * (ez - pz) < 22 * 22;
            for (int q = 0; q < (encima ? 0 : 2); q++) {
                float a = eFase * 0.5f + q * FMath.PI;
                tp.set(t);
                tp.postTranslate(FMath.cos(a) * 6, 5 + q, FMath.sin(a) * 7);
                tp.postRotate(-a * 57.29578f, 0, 1, 0);
                g3d.render(mCardumen, tp);
            }
            dibujados++;
        }
        if ((sgVivo || sgMuerto > 0) && visible(sgx - px, sgz - pz, fx, fz, lejos + 6, 6)) {
            Mesh[] mm = mMedio[sgTipo];
            if (mm != null) {
                orientar(ND + 1, 110, sgx, sgy, sgz, sgVivo ? sgvx : 0, sgVivo ? sgvy : 0, sgVivo ? sgvz : 0);
                if (!sgVivo) {
                    cadaver(sgMuerto);
                }
                float e = MEDIO_ESC[sgTipo], cz = MEDIO_COLA[sgTipo];
                t.postScale(e, e, e);
                // the body sways a little, the tail beats from its joint
                t.postRotate(FMath.sin(sgFase) * (sgTipo == 1 ? 3 : 6), 0, 1, 0);
                g3d.render(mm[0], t);
                tp.set(t);
                tp.postTranslate(0, 0, -cz);
                tp.postRotate(FMath.sin(sgFase - 0.8f) * (sgTipo == 1 ? 10 : 28), 0, 1, 0);
                tp.postTranslate(0, 0, cz);
                g3d.render(mm[1], tp);
                dibujados++;
            }
        }
        if (duVivo && mMedio[2] != null) {
            Mesh[] mm = mMedio[2];
            float e = MEDIO_ESC[2], cz2 = MEDIO_COLA[2];
            for (int i = 0; i < 2; i++) {
                if (!visible(duPx[i] - px, duPz[i] - pz, fx, fz, lejos + 6, 6)) {
                    continue;
                }
                orientar(ND + 3 + i, 160, duPx[i], duPy[i], duPz[i], duVx[i], duVy[i], duVz[i]);
                t.postScale(e, e, e);
                t.postRotate(FMath.sin(duFase[i]) * 8, 0, 1, 0);
                g3d.render(mm[0], t);
                tp.set(t);
                tp.postTranslate(0, 0, -cz2);
                tp.postRotate(FMath.sin(duFase[i] - 0.8f) * 30, 0, 1, 0);
                tp.postTranslate(0, 0, cz2);
                g3d.render(mm[1], tp);
                dibujados++;
            }
        }
        if (cVivo && visible(cx - px, cz - pz, fx, fz, lejos + 40, 40)) {
            orientar(ND + 2, 35, cx, cy, cz, cvx, cvy, cvz);
            dibujarColoso(g3d);
            dibujados++;
        }
    }

    /** distance from (x, y, z) to the colossus' head (16 m ahead of its centre) */
    private float dCabeza(float x, float y, float z) {
        float cv = FMath.sqrt(cvx * cvx + cvz * cvz);
        float hx = cv > 0.1f ? cvx / cv : 0, hz = cv > 0.1f ? cvz / cv : 1;
        float ox = x - (cx + hx * 16), oy = y - (cy + 1.3f), oz = z - (cz + hz * 16);
        return FMath.sqrt(ox * ox + oy * oy + oz * oz);
    }

    private static boolean visible(float ox, float oz, float fx, float fz, float lejos, float radio) {
        return ox * ox + oz * oz < (lejos + radio) * (lejos + radio) && (ox * fx + oz * fz) > -radio - 2;
    }

    /** place the model (facing +Z) at a point, looking along its velocity */
    /** smoothed heading and pitch of each drawn creature (slots: the eels/sharks, then the
     * guardian, the mid-sized hunter and the colossus): they turn through the water at a
     * limited rate instead of snapping round when their velocity reverses */
    private final float[] oYaw = new float[ND + 5], oPitch = new float[ND + 5], oT = new float[ND + 5];

    private void orientar(float x, float y, float z, float vx, float vy, float vz) {
        orientar(-1, 0, x, y, z, vx, vy, vz);
    }

    /** a flash in the dark (the flasher): every hunter within r metres comes to look */
    void alertar(float x, float y, float z, float r) {
        for (int i = 0; i < ND; i++) {
            float ox = dx[i] - x, oy = dy[i] - y, oz = dz[i] - z;
            if (dVivo[i] && !dOculto[i] && dEstado[i] != HUIR && ox * ox + oy * oy + oz * oz < r * r) {
                dEstado[i] = CARGAR;
                dT[i] = 4;
            }
        }
    }

    /** true if a creature heading (vx, vz) has the point (ox, oz) at distance d in front: its back is blind */
    private static boolean mira(float vx, float vz, float ox, float oz, float d) {
        float v = FMath.sqrt(vx * vx + vz * vz);
        if (v < 0.3f || d < 0.1f) {
            return true;
        }
        return (vx * ox + vz * oz) / (v * d) > -0.35f;
    }

    /** a dead body: rolls over belly up in its first second, then shrinks away at the end */
    private void cadaver(float quedan) {
        float k = Math.min(1, (CADAVER - quedan) / 1.2f);
        k = k * k * (3 - 2 * k);
        t.postRotate(180 * k, 0, 0, 1);
        float e = Math.min(1, quedan / 1.5f);
        if (e < 1) {
            e = Math.max(0.01f, e);
            t.postScale(e, e, e);
        }
    }

    /** slot < 0: no smoothing. giro: degrees per second */
    private void orientar(int slot, float giro, float x, float y, float z, float vx, float vy, float vz) {
        t.setIdentity();
        t.postTranslate(x, y, z);
        float h = FMath.sqrt(vx * vx + vz * vz);
        float yawObj = h > 0.01f ? FMath.atan2(vx, vz) / FMath.RAD : (slot >= 0 ? oYaw[slot] : 0);
        float pitchObj = h > 0.01f ? -FMath.atan2(vy, h) / FMath.RAD : 0;
        if (slot < 0) {
            if (h > 0.01f) {
                t.postRotate(yawObj, 0, 1, 0);
                t.postRotate(pitchObj, 1, 0, 0);
            }
            return;
        }
        float dt = tiempo - oT[slot];
        oT[slot] = tiempo;
        if (dt < 0 || dt > 0.5f) {
            // first frame seen (or after a long gap): face the way it swims at once
            oYaw[slot] = yawObj;
            oPitch[slot] = pitchObj;
        } else {
            float d = yawObj - oYaw[slot];
            while (d > 180) {
                d -= 360;
            }
            while (d < -180) {
                d += 360;
            }
            float paso = giro * dt;
            // ease in: a wide turn starts slowly and speeds up, a small one just settles
            float m = Math.min(Math.abs(d), Math.max(paso * 0.25f, Math.min(paso, Math.abs(d) * 4 * dt)));
            oYaw[slot] += d > 0 ? m : -m;
            oPitch[slot] += (pitchObj - oPitch[slot]) * Math.min(1, dt * 3);
        }
        t.postRotate(oYaw[slot], 0, 1, 0);
        t.postRotate(oPitch[slot], 1, 0, 0);
    }

    /**
     * A serpent from its chain of segments, starting from the transform t (the creature's
     * centre, facing +Z): a wave travels from the head to the tail.
     */
    /** the Void Guardian: head, six segments and tail in a chain; slow, wide undulation */
    private void dibujarGuardian(Graphics3D g3d, boolean carga) {
        float frec = carga ? 3.2f : 1.6f, amp = carga ? 14 : 9;
        t.postTranslate(0, 0, 2.6f);
        t.postRotate(FMath.sin(tiempo * frec) * amp * 0.3f, 0, 1, 0);
        g3d.render(segGuardian[0], t);
        for (int k = 0; k < 6; k++) {
            g3d.render(segGuardian[1 + k], t);
            t.postTranslate(0, 0, -0.8f);
            t.postRotate(FMath.sin(tiempo * frec - (k + 1) * 0.8f) * amp * (0.5f + k * 0.12f), 0, 1, 0);
            t.postRotate(FMath.sin(tiempo * frec * 0.5f - k) * 2, 1, 0, 0);
        }
        g3d.render(segGuardian[7], t);
    }

    private void dibujarSerpiente(Graphics3D g3d, int tipo, boolean carga, int i) {
        if (tipo == 4) {
            dibujarGuardian(g3d, carga);
            return;
        }
        if (tipo == 2) {
            dibujarCalamar(g3d, carga, i);
            return;
        }
        if (tipo == 3) {
            dibujarSapo(g3d, carga, i);
            return;
        }
        if (tipo == GUSANO) {
            dibujarGusano(g3d, carga, i);
            return;
        }
        float frec = carga ? 9 : 5, amp = carga ? 22 : 14;
        Mesh[] seg = tipo == 4 ? segGuardian : (tipo == VITREA ? segVitrea : (tipo == ROEHUESOS ? segHueso
                : (tipo == 1 ? segAnguila : (tipo == 2 ? segAcechador : (tipo == 3 ? segMordedor : segDiente)))));
        float largo = tipo == VITREA ? 4.0f : (tipo == ROEHUESOS ? 3.8f : (tipo == 1 ? 4.2f : (tipo >= 2 ? 3.6f : 4.5f)));

        t.postRotate(FMath.sin(tiempo * 2 + i) * 3, 0, 0, 1);
        t.postTranslate(0, 0, largo / 2);
        // the head swings a little against the body
        t.postRotate(FMath.sin(tiempo * frec + i * 2) * amp * 0.35f, 0, 1, 0);
        for (int k = 0; k < 4; k++) {
            g3d.render(seg[k], t);
            t.postTranslate(0, 0, -largo / 4);
            t.postRotate(FMath.sin(tiempo * frec + i * 2 - (k + 1) * 1.1f) * amp * (0.5f + k * 0.25f), 0, 1, 0);
        }
    }

    /**
     * The crab from its parts at transform t. Tripod gait: legs 0, 2, 4 swing together and
     * 1, 3, 5 half a cycle later; a leg lifts while it swings forward. ataque in 0..1 raises
     * and snaps the claws (-1 = not attacking).
     */
    private void dibujarCangrejo(Graphics3D g3d, float f, float ataque) {
        g3d.render(mCangrejo, t);
        for (int k = 0; k < 6; k++) {
            float lado = k < 3 ? 1 : -1;
            float a = (k % 3) * 32 - 32;
            float fase = f * 1.6f + (k & 1) * FMath.PI + (k < 3 ? 0 : FMath.PI);
            float paso = FMath.sin(fase) * 16;
            float alza = Math.max(0, FMath.cos(fase)) * 18;
            tp.set(t);
            tp.postTranslate(0, 0.45f, 0);
            tp.postRotate((lado > 0 ? 90 + a : -90 - a) + paso * lado, 0, 1, 0);
            tp.postTranslate(0, 0, 0.6f);
            tp.postRotate(-alza, 1, 0, 0);
            g3d.render(mPata, tp);
        }
        for (int sd = -1; sd <= 1; sd += 2) {
            float alzar = ataque >= 0 ? 35 * ataque : 6 + FMath.sin(f * 0.8f + sd) * 6;
            tp.set(t);
            tp.postTranslate(sd * 0.45f, 0.5f, 0.5f);
            tp.postRotate(sd * -20 + FMath.sin(f * 0.8f + sd * 1.3f) * 8, 0, 1, 0);
            tp.postRotate(-alzar, 1, 0, 0);
            g3d.render(mPinza, tp);
        }
    }

    /**
     * true if (x, y, z) is standing or swimming low over the wanderer's back (its reef
     * garden), in its local frame.
     */
    static final int NPARASITOS = 2;

    /** true if one of the wanderer's two parasite groups is right next to (x, y, z) */
    boolean parasitoCerca(float x, float y, float z) {
        if (!eVivo) {
            return false;
        }
        for (int q = 0; q < NPARASITOS; q++) {
            if (!parVivo[q]) {
                continue;
            }
            posParasito(q);
            float dx = x - parPos[0], dy = y - parPos[1], dz = z - parPos[2];
            if (dx * dx + dy * dy + dz * dz < 2.2f * 2.2f) {
                return true;
            }
        }
        return false;
    }

    boolean sobreErrante(float x, float y, float z) {
        if (!eVivo) {
            return false;
        }
        float r = eRumbo * FMath.RAD;
        float ox = x - ex, oz = z - ez;
        float largo = ox * FMath.cos(r) + oz * FMath.sin(r); // along the body
        float ancho = -ox * FMath.sin(r) + oz * FMath.cos(r);
        float e = ESC_ERRANTE;
        float alto = y - ey;
        // (the back's top is now solid at 4.6 units: standing on it is from there up)
        return largo > -6 * e && largo < 8 * e && ancho > -2.6f * e && ancho < 2.6f * e && alto > 2.6f * e
                && alto < 4.6f * e + 3;
    }

    /**
     * Pushes q out of a box of the wanderer, in its own frame: along the body from z0 to z1,
     * half width w, from y0 to y1 above its centre (model units, scaled), with margin rj.
     */
    private void empujarCajaErrante(float[] q, float z0, float z1, float w, float y0, float y1, float rj,
            float ax, float az) {
        float e = ESC_ERRANTE;
        float ox = q[0] - ex, oy = q[1] - ey, oz = q[2] - ez;
        float lz = ox * ax + oz * az;          // along the body
        float lx = -ox * az + oz * ax;         // across
        float pz0 = lz - (z0 * e - rj), pz1 = z1 * e + rj - lz;
        float px0 = lx + (w * e + rj), px1 = w * e + rj - lx;
        float py0 = oy - (y0 * e - rj), py1 = y1 * e + rj - oy;
        if (pz0 <= 0 || pz1 <= 0 || px0 <= 0 || px1 <= 0 || py0 <= 0 || py1 <= 0) {
            return; // outside
        }
        // out through the nearest face
        float m = Math.min(Math.min(Math.min(pz0, pz1), Math.min(px0, px1)), Math.min(py0, py1));
        if (m == py1) {
            oy += py1;
        } else if (m == py0) {
            oy -= py0;
        } else if (m == px1) {
            lx += px1;
        } else if (m == px0) {
            lx -= px0;
        } else if (m == pz1) {
            lz += pz1;
        } else {
            lz -= pz0;
        }
        q[0] = ex + lz * ax - lx * az;
        q[1] = ey + oy;
        q[2] = ez + lz * az + lx * ax;
    }

    /** the reef wanderer is solid: push (q) out of its body */
    void empujarErrante(float[] q, float rj) {
        if (!eVivo) {
            return;
        }
        float dx0 = q[0] - ex, dz0 = q[2] - ez;
        float lejos = 16 * ESC_ERRANTE + rj;
        if (dx0 * dx0 + dz0 * dz0 > lejos * lejos) {
            return;
        }
        // the body: oriented boxes that follow the block model (its hull is boxy, up to
        // 4.6 units above the centre: the old chain of spheres stopped well below the back
        // and the diver could drop into it from above)
        float r = eRumbo * FMath.RAD;
        float ax = FMath.cos(r), az = FMath.sin(r);
        empujarCajaErrante(q, -6.5f, 7.5f, 3.45f, -2.4f, 4.6f, rj, ax, az);
        empujarCajaErrante(q, -9.5f, 10.4f, 2.5f, -1.6f, 3.4f, rj, ax, az);
        // the four flippers: three spheres along each, out to the tip, and the fluke
        float lxv = -az, lzv = ax; // its left side
        for (int k = 0; k < 4; k++) {
            float lado = (k & 1) == 0 ? 1 : -1;
            for (int j = 0; j < 3; j++) {
                float lz = k < 2 ? 3.6f - j * 0.4f : -4.2f - j * 0.4f;
                float lx = (k < 2 ? 4.6f + j * 1.7f : 4.0f + j * 0.9f) * lado;
                float wx = ex + (az * 0 + ax * lz + lxv * lx) * ESC_ERRANTE;
                float wz = ez + (az * lz + lzv * lx) * ESC_ERRANTE;
                empujarEsfera(q, wx, ey - (0.7f + j * 0.2f) * ESC_ERRANTE, wz, 0.9f * ESC_ERRANTE + rj);
            }
        }
        for (int j = 0; j < 3; j++) {
            float lz = -10.8f - j * 0.7f, lx = (j - 1) * 2.2f;
            empujarEsfera(q, ex + (ax * lz + lxv * lx) * ESC_ERRANTE, ey, ez + (az * lz + lzv * lx) * ESC_ERRANTE,
                    0.9f * ESC_ERRANTE + rj);
        }
    }

    /** gallery: one animated creature at the origin (0-2 serpents, 3 reef wanderer, 4 crab) */
    void dibujarMuestra(Graphics3D g3d, Transform base, int cual, float tiempo) {
        this.tiempo = tiempo;
        t.set(base);
        if (cual == 3) {
            eFase = tiempo;
            t.postScale(ESC_ERRANTE, ESC_ERRANTE, ESC_ERRANTE);
            g3d.render(mErrante[5], t);
            float brazada = FMath.sin(eFase * 0.9f);
            for (int k = 0; k < 4; k++) {
                float lado = (k & 1) == 0 ? 1 : -1;
                float zc = k < 2 ? 4 : -4;
                tp.set(t);
                tp.postTranslate(3.2f * lado, -0.5f, zc);
                tp.postRotate(brazada * (k < 2 ? 18 : 10) * lado, 0, 0, 1);
                tp.postTranslate(-3.2f * lado, 0.5f, -zc);
                g3d.render(mErrante[k], tp);
            }
            g3d.render(mErrante[4], t);
        } else if (cual == 4) {
            dibujarCangrejo(g3d, tiempo * 3, -1);
        } else if (cual == 7) {
            dibujarColoso(g3d);
        } else if (cual == 8) {
            t.postScale(ESC_GUARDIAN, ESC_GUARDIAN, ESC_GUARDIAN);
            dibujarSerpiente(g3d, 4, false, 0);
        } else if (cual == 9) {
            t.postScale(ESC_MEDUSA, ESC_MEDUSA, ESC_MEDUSA);
            dibujarMedusa(g3d, tiempo);
        } else if (cual == 6) {
            g3d.render(mEscupidor[2], t);
            float hincha = 1 + Math.max(0, FMath.sin(tiempo * 2)) * 0.4f;
            tp.set(t);
            tp.postTranslate(0, 0, 0.38f);
            tp.postScale(hincha, hincha, 1);
            tp.postTranslate(0, 0, -0.38f);
            g3d.render(mEscupidor[0], tp);
            tp.set(t);
            tp.postTranslate(0, 0, -0.34f);
            tp.postRotate(FMath.sin(tiempo * 5) * 22, 0, 1, 0);
            tp.postTranslate(0, 0, 0.34f);
            g3d.render(mEscupidor[1], tp);
        } else {
            dibujarSerpiente(g3d, cual == 5 ? 3 : cual, false, 0);
        }
    }

    /** kelp lurker: the mantle leads, six arms trail and wave (they whip when it charges) */
    private void dibujarCalamar(Graphics3D g3d, boolean carga, int i) {
        float frec = carga ? 7 : 2.5f;
        t.postRotate(FMath.sin(tiempo * 1.3f + i) * 4, 0, 0, 1);
        g3d.render(mCalamar[6], t);
        for (int k = 0; k < 6; k++) {
            float a = k * 1.047f;
            tp.set(t);
            tp.postTranslate(0, 0, -0.55f);
            float ola = FMath.sin(tiempo * frec - k * 0.9f + i) * (carga ? 25 : 14);
            tp.postRotate(ola * FMath.cos(a), 0, 1, 0);
            tp.postRotate(ola * FMath.sin(a), 1, 0, 0);
            tp.postTranslate(0, 0, 0.55f);
            g3d.render(mCalamar[k], tp);
        }
    }

    /** grass biter: it hops, paddles with its leg fins and snaps its big jaw */
    /** the sand worm: four jaws that open wide when it strikes, a ringed body that lashes */
    private void dibujarGusano(Graphics3D g3d, boolean carga, int i) {
        float frec = carga ? 8 : 4, amp = carga ? 20 : 10;
        tp.set(t);
        g3d.render(mGusano[0], t); // head
        // the jaws: four petals opening around the mouth
        float abre = carga ? 25 + FMath.sin(tiempo * 12) * 15 : 6;
        for (int k = 0; k < 4; k++) {
            tp.set(t);
            tp.postRotate(k * 90 + 45, 0, 0, 1);
            tp.postTranslate(0, 0.18f, 0.35f);
            tp.postRotate(-abre, 1, 0, 0);
            g3d.render(mGusano[1], tp);
        }
        for (int k = 0; k < 5; k++) {
            t.postTranslate(0, 0, -0.55f);
            t.postRotate(FMath.sin(tiempo * frec + i - k * 0.9f) * amp * (0.4f + k * 0.15f), 0, 1, 0);
            t.postRotate(FMath.sin(tiempo * frec * 0.7f - k) * 4, 1, 0, 0);
            g3d.render(mGusano[k < 4 ? 2 : 3], t);
        }
    }

    private void dibujarSapo(Graphics3D g3d, boolean carga, int i) {
        float salto = carga ? Math.abs(FMath.sin(tiempo * 6 + i)) * 0.4f : 0;
        t.postTranslate(0, salto, 0);
        t.postRotate(carga ? -salto * 30 : FMath.sin(tiempo * 1.5f + i) * 3, 1, 0, 0);
        g3d.render(mSapo[3], t);
        float boca = carga ? 25 + FMath.sin(tiempo * 14) * 20 : Math.max(0, FMath.sin(tiempo * 0.8f + i)) * 18;
        tp.set(t);
        tp.postTranslate(0, -0.1f, 0.2f);
        tp.postRotate(boca, 1, 0, 0);
        tp.postTranslate(0, 0.1f, -0.2f);
        g3d.render(mSapo[0], tp);
        float aleta = FMath.sin(tiempo * (carga ? 12 : 3) + i) * 25;
        for (int k = 1; k <= 2; k++) {
            float lado = k == 1 ? 1 : -1;
            tp.set(t);
            tp.postTranslate(0.25f * lado, -0.1f, 0);
            tp.postRotate(aleta * lado, 0, 0, 1);
            tp.postTranslate(-0.25f * lado, 0.1f, 0);
            g3d.render(mSapo[k], tp);
        }
    }

    /**
     * Cave spitters and their acid. A spitter guards one cave or tunnel (only some have
     * one): it hovers by its home, faces an intruder within 14 m and spits a blob of
     * acid every 2.5 s; up close it backs off. Acid hurts on contact.
     */
    private void actualizarEscupidores(float dt, Partida p, float px, float py, float pz, boolean bajoAgua) {
        for (int i = 0; i < NS; i++) {
            if (sMuerto[i] > 0) {
                sMuerto[i] -= dt;
                sy[i] = Math.min(-1, sy[i] + 0.6f * dt);
                continue;
            }
            if (!sVivo[i]) {
                if (azar() < 0.02f && p.mundo.refugioCercano(px, pz, 45, refugio)) {
                    // only some caves are guarded, always the same ones
                    if (Terreno.azar((int) refugio[0], (int) refugio[2], 909) > 0.75f) {
                        continue;
                    }
                    boolean ocupado = false;
                    for (int q = 0; q < NS; q++) {
                        ocupado |= sVivo[q] && Math.abs(shx[q] - refugio[0]) + Math.abs(shz[q] - refugio[2]) < 3;
                    }
                    if (ocupado || (refugio[0] - px) * (refugio[0] - px) + (refugio[2] - pz) * (refugio[2] - pz) < 15 * 15) {
                        continue;
                    }
                    sVivo[i] = true;
                    shx[i] = sx[i] = refugio[0];
                    shz[i] = sz[i] = refugio[2];
                    shy[i] = sy[i] = refugio[1] + 1.4f;
                    sVida[i] = 20;
                    sT[i] = 1;
                    Log.d("escupidor de cueva en " + (int) sx[i] + "," + (int) sy[i] + "," + (int) sz[i]);
                }
                continue;
            }
            float ox = px - sx[i], oy = py - sy[i], oz = pz - sz[i];
            float d2 = ox * ox + oy * oy + oz * oz;
            float hx = px - shx[i], hz = pz - shz[i];
            if (hx * hx + hz * hz > 70 * 70) {
                sVivo[i] = false;
                continue;
            }
            sT[i] = Math.max(0, sT[i] - dt); // never negative: a far spitter's mouth would scale huge
            float objetivo = FMath.atan2(ox, oz) * 57.29578f;
            if (d2 < 14 * 14 && bajoAgua) {
                // face the intruder; back off when too close
                sRumbo[i] += Peces.angulo(objetivo - sRumbo[i]) * Math.min(1, dt * 4);
                if (d2 < 3 * 3) {
                    float d = FMath.sqrt(d2);
                    sx[i] -= ox / d * 2.5f * dt;
                    sz[i] -= oz / d * 2.5f * dt;
                }
                if (sT[i] <= 0) {
                    sT[i] = 2.5f;
                    // only when it can see you: not through the cave walls
                    if (p.mundo.lineaLibre(sx[i], sy[i], sz[i], px, py, pz)) {
                        escupir(i, px, py, pz);
                    } else {
                        sT[i] = 0.8f;
                    }
                }
            } else {
                // idle: drift around its home
                sRumbo[i] += 25 * dt;
                float r = sRumbo[i] * FMath.RAD;
                sx[i] += (shx[i] + FMath.sin(r) * 2.5f - sx[i]) * Math.min(1, dt * 0.8f);
                sz[i] += (shz[i] + FMath.cos(r) * 2.5f - sz[i]) * Math.min(1, dt * 0.8f);
                sy[i] += (shy[i] + FMath.sin(tiempo + i) * 0.4f - sy[i]) * Math.min(1, dt);
            }
            tmp[0] = sx[i];
            tmp[1] = sy[i];
            tmp[2] = sz[i];
            if (p.mundo.empujarCerca(tmp, 0.4f)) {
                sx[i] = tmp[0];
                sy[i] = tmp[1];
                sz[i] = tmp[2];
            }
            // PARCHE: no dejar que el escupidor baje del suelo
            tmp[0] = sx[i];
            tmp[1] = sy[i];
            tmp[2] = sz[i];
            Terreno.apoyar(tmp, 0.5f, dt);
            sx[i] = tmp[0];
            sy[i] = tmp[1];
            sz[i] = tmp[2];
            // PARCHE: no alejarse demasiado de su cueva
            float dxh = sx[i] - shx[i], dzh = sz[i] - shz[i];
            if (dxh * dxh + dzh * dzh > 30 * 30) {
                sx[i] += (shx[i] - sx[i]) * Math.min(1, dt * 2);
                sz[i] += (shz[i] - sz[i]) * Math.min(1, dt * 2);
            }
        }
        for (int b = 0; b < NB; b++) {
            if (!bVivo[b]) {
                continue;
            }
            bt[b] -= dt;
            float nx = bx[b] + bvx[b] * dt, ny = by[b] + bvy[b] * dt, nz = bz[b] + bvz[b] * dt;
            // the whole step is checked, not only where it lands: a fast blob used to skip
            // through the thin cave walls between two frames
            if (!p.mundo.lineaLibre(bx[b], by[b], bz[b], nx, ny, nz)) {
                bVivo[b] = false;
                continue;
            }
            bx[b] = nx;
            by[b] = ny;
            bz[b] = nz;
            float ox = px - bx[b], oy = py - by[b], oz = pz - bz[b];
            if (ox * ox + oy * oy + oz * oz < 0.9f * 0.9f) {
                bVivo[b] = false;
                p.danar(7, T.s(309));
                if (bCorr[b]) {
                    p.corroer(10);
                }
            } else if (bt[b] <= 0 || by[b] < Terreno.altura(bx[b], bz[b]) || p.mundo.enRoca(bx[b], by[b], bz[b])) {
                bVivo[b] = false; // splashes on the floor or a wall
            }
        }
    }

    private void escupir(int i, float px, float py, float pz) {
        for (int b = 0; b < NB; b++) {
            if (!bVivo[b]) {
                float ox = px - sx[i], oy = py - sy[i], oz = pz - sz[i];
                float d = Math.max(0.1f, FMath.sqrt(ox * ox + oy * oy + oz * oz));
                bVivo[b] = true;
                bCorr[b] = azar() < 0.34f;
                bx[b] = sx[i] + ox / d * 0.6f;
                by[b] = sy[i] + oy / d * 0.6f;
                bz[b] = sz[i] + oz / d * 0.6f;
                bvx[b] = ox / d * 8;
                bvy[b] = oy / d * 8;
                bvz[b] = oz / d * 8;
                bt[b] = 2.5f;
                Sonido.tocar(Sonido.ESCUPIR);
                return;
            }
        }
    }

    private void dibujarEscupidores(Graphics3D g3d, float px, float pz, float fx, float fz, float lejos) {
        for (int i = 0; i < NS; i++) {
            if (!sVivo[i] && sMuerto[i] > 0 && visible(sx[i] - px, sz[i] - pz, fx, fz, lejos, 2)) {
                t.setIdentity();
                t.postTranslate(sx[i], sy[i], sz[i]);
                t.postRotate(sRumbo[i], 0, 1, 0);
                cadaver(sMuerto[i]);
                g3d.render(mEscupidor[2], t);
                g3d.render(mEscupidor[0], t);
                g3d.render(mEscupidor[1], t);
                continue;
            }
            if (!sVivo[i] || !visible(sx[i] - px, sz[i] - pz, fx, fz, lejos, 2)) {
                continue;
            }
            t.setIdentity();
            t.postTranslate(sx[i], sy[i], sz[i]);
            t.postRotate(sRumbo[i], 0, 1, 0);
            g3d.render(mEscupidor[2], t);
            // the mouth swells just before it spits
            float hincha = sT[i] < 0.5f ? 1 + Math.max(0, 0.5f - sT[i]) * 0.8f : 1;
            tp.set(t);
            tp.postTranslate(0, 0, 0.38f);
            tp.postScale(hincha, hincha, 1);
            tp.postTranslate(0, 0, -0.38f);
            g3d.render(mEscupidor[0], tp);
            tp.set(t);
            tp.postTranslate(0, 0, -0.34f);
            tp.postRotate(FMath.sin(tiempo * 5 + i) * 22, 0, 1, 0);
            tp.postTranslate(0, 0, 0.34f);
            g3d.render(mEscupidor[1], tp);
            dibujados++;
        }
        for (int b = 0; b < NB; b++) {
            if (bVivo[b]) {
                t.setIdentity();
                t.postTranslate(bx[b], by[b], bz[b]);
                t.postRotate(tiempo * 300, 0, 1, 0);
                g3d.render(mAcido, t);
            }
        }
    }

    /** world position of grass patch dParche[i] on the wanderer's back */
    private void posParche(int i) {
        int k = dParche[i];
        float th = (90 - eRumbo) * FMath.RAD;
        float co = FMath.cos(th), si = FMath.sin(th);
        float lx = Modelos.PARCHE_X[k], lz = Modelos.PARCHE_Z[k];
        dx[i] = ex + (lx * co + lz * si) * ESC_ERRANTE;
        dz[i] = ez + (-lx * si + lz * co) * ESC_ERRANTE;
        dy[i] = ey + (Modelos.PARCHE_Y[k] + 0.2f) * ESC_ERRANTE;
        dRumbo[i] = eRumbo;
    }

    /**
     * The diver cannot swim through creatures: push (q) out of their bodies. The big ones also
     * record how far they shoved you in `emp`, so the caller can turn a wall into a real push.
     */
    void empujarCriaturas(float[] q, float rj, float[] emp, boolean nave) {
        // the small predators never shove the Remora around (it wobbled when one charged):
        // aboard, the hull pushes THEM aside and they bounce off; on foot they block the diver
        for (int i = 0; i < ND; i++) {
            if (dVivo[i]) {
                float r = (dTipo[i] == 3 ? 0.35f : 0.6f) + rj;
                if (nave) {
                    apartarDe(q, i, r);
                } else {
                    empujarEsfera(q, dx[i], dy[i], dz[i], r);
                }
            }
        }
        for (int i = 0; i < NA; i++) {
            if (aVivo[i]) {
                if (nave) {
                    // the crab is shoved along the floor, the hull keeps going
                    tmp[0] = ax[i];
                    tmp[1] = ay[i] + 0.5f;
                    tmp[2] = az[i];
                    empujarEsfera(tmp, q[0], q[1], q[2], 0.9f + rj);
                    ax[i] = tmp[0];
                    az[i] = tmp[2];
                } else {
                    empujarEsfera(q, ax[i], ay[i] + 0.5f, az[i], 0.9f + rj);
                }
            }
        }
        for (int i = 0; i < NS; i++) {
            if (sVivo[i]) {
                if (nave) {
                    tmp[0] = sx[i];
                    tmp[1] = sy[i];
                    tmp[2] = sz[i];
                    empujarEsfera(tmp, q[0], q[1], q[2], 0.45f + rj);
                    sx[i] = tmp[0];
                    sy[i] = tmp[1];
                    sz[i] = tmp[2];
                } else {
                    empujarEsfera(q, sx[i], sy[i], sz[i], 0.45f + rj);
                }
            }
        }
        if (cVivo) {
            // the colossus is 34 m from mouth to rump, wings 58 m across and a long tail: a
            // chain of spheres along its heading (one sphere in the middle let you swim into
            // its head and tail, or be shoved inside it by its own charge)
            float cv = FMath.sqrt(cvx * cvx + cvz * cvz);
            float hx = cv > 0.1f ? cvx / cv : FMath.sin(cRumbo * FMath.RAD);
            float hz = cv > 0.1f ? cvz / cv : FMath.cos(cRumbo * FMath.RAD);
            for (int k = 0; k < COLOSO_ESF.length; k += 4) {
                float lx = COLOSO_ESF[k], ly = COLOSO_ESF[k + 1], lz = COLOSO_ESF[k + 2];
                empujarConImpulso(q, cx + hx * lz + hz * lx, cy + ly, cz + hz * lz - hx * lx, COLOSO_ESF[k + 3] + rj, emp);
            }
        }
        if (sgVivo) {
            empujarConImpulso(q, sgx, sgy, sgz, 1.1f * MEDIO_ESC[sgTipo] + rj, emp);
        }
        if (gVivo) {
            // the guardian is a 45 m chain, not a ball: several spheres along its heading, or
            // you swim straight through most of its body
            float hr = gRumbo * FMath.RAD;
            float hx = FMath.sin(hr), hz = FMath.cos(hr);
            for (int k = -3; k <= 4; k++) {
                empujarConImpulso(q, gx + hx * k * 6f, gy, gz + hz * k * 6f, 3.8f + rj, emp);
            }
        }
        if (mlVivo) {
            empujarConImpulso(q, mlx, mly + 2, mlz, 6.5f + rj, emp);
        }
        if (vVivo) {
            float hx = q[0] - vsx[NV / 2], hz = q[2] - vsz[NV / 2];
            if (hx * hx + hz * hz < 30 * 30) {
                for (int k = 0; k < NV; k++) {
                    empujarConImpulso(q, vsx[k], vsy[k] + ondaVelo(k), vsz[k], (k == 0 ? 2.2f : 1.6f) + rj, emp);
                }
            }
        }
    }

    /** creature i is inside the hull sphere (q, r): move it out and let it bounce off */
    private void apartarDe(float[] q, int i, float r) {
        float ox = dx[i] - q[0], oy = dy[i] - q[1], oz = dz[i] - q[2];
        float d2 = ox * ox + oy * oy + oz * oz;
        if (d2 >= r * r || d2 < 1e-4f) {
            return;
        }
        float d = FMath.sqrt(d2);
        float nx = ox / d, ny = oy / d, nz = oz / d;
        dx[i] = q[0] + nx * r;
        dy[i] = q[1] + ny * r;
        dz[i] = q[2] + nz * r;
        // remove the speed going into the hull and bounce a little
        float vn = dvx[i] * nx + dvy[i] * ny + dvz[i] * nz;
        if (vn < 0) {
            dvx[i] -= nx * vn * 1.4f;
            dvy[i] -= ny * vn * 1.4f;
            dvz[i] -= nz * vn * 1.4f;
        }
    }

    /** vertical wave along the veil's body (m) */
    private float ondaVelo(int k) {
        return FMath.sin(vFase * 1.2f - k * 0.65f) * (0.3f + k * 0.12f);
    }

    /** true if (x, y, z) is within its calming glow */
    boolean cercaVelo(float x, float y, float z) {
        if (!vVivo) {
            return false;
        }
        for (int k = 0; k < NV; k += 3) {
            float dx = x - vsx[k], dy = y - vsy[k], dz = z - vsz[k];
            if (dx * dx + dy * dy + dz * dz < 22 * 22) {
                return true;
            }
        }
        return false;
    }

    private void actualizarVelo(float dt, float px, float py, float pz, int bio) {
        if (!vVivo) {
            if ((bio == Terreno.ABISMO || bio == Terreno.VACIO) && azar() < 0.003f
                    && puntoEn(px, pz, 70, 110, Terreno.ABISMO, Terreno.ABISMO, punto)) {
                vVivo = true;
                vRumbo = azar() * 360;
                float y = Terreno.altura(punto[0], punto[1]) + 24;
                float r = vRumbo * FMath.RAD;
                for (int k = 0; k < NV; k++) {
                    vsx[k] = punto[0] - FMath.cos(r) * SEP_VELO * k;
                    vsz[k] = punto[1] - FMath.sin(r) * SEP_VELO * k;
                    vsy[k] = y;
                }
                Log.d("velo abisal aparece en " + (int) vsx[0] + "," + (int) y + "," + (int) vsz[0]);
            }
            return;
        }
        float ox = px - vsx[0], oz = pz - vsz[0];
        if (ox * ox + oz * oz > 280 * 280) {
            vVivo = false;
            return;
        }
        vFase += dt;
        // the head cruises in long lazy curves, rising and sinking; it stays over the abyss
        vRumbo += FMath.sin(vFase * 0.05f) * 6 * dt;
        float r = vRumbo * FMath.RAD;
        float nx = vsx[0] + FMath.cos(r) * 2.2f * dt, nz = vsz[0] + FMath.sin(r) * 2.2f * dt;
        int b = Terreno.bioma(nx, nz);
        if (b != Terreno.ABISMO && b != Terreno.VACIO) {
            vRumbo += 30 * dt;
        } else {
            vsx[0] = nx;
            vsz[0] = nz;
        }
        float meta = Terreno.altura(vsx[0], vsz[0]) + 22 + FMath.sin(vFase * 0.11f) * 8;
        vsy[0] += (meta - vsy[0]) * Math.min(1, dt * 0.25f);
        // the rest of the body follows like a chain: each segment SEP_VELO behind the last
        for (int k = 1; k < NV; k++) {
            float dx = vsx[k] - vsx[k - 1], dy = vsy[k] - vsy[k - 1], dz = vsz[k] - vsz[k - 1];
            float d = FMath.sqrt(dx * dx + dy * dy + dz * dz);
            if (d > SEP_VELO) {
                float f = SEP_VELO / d;
                vsx[k] = vsx[k - 1] + dx * f;
                vsy[k] = vsy[k - 1] + dy * f;
                vsz[k] = vsz[k - 1] + dz * f;
            }
        }
    }

    private void dibujarVelo(Graphics3D g3d) {
        for (int k = 0; k < NV; k++) {
            // heading of this segment: towards the one in front (the head looks ahead)
            float ax = k == 0 ? vsx[0] - vsx[1] : vsx[k - 1] - vsx[k];
            float az = k == 0 ? vsz[0] - vsz[1] : vsz[k - 1] - vsz[k];
            float ay = (k == 0 ? vsy[0] - vsy[1] : vsy[k - 1] - vsy[k]) + ondaVelo(k - 1) - ondaVelo(k);
            float yaw = FMath.atan2(ax, az) * 57.29578f;
            float pitch = -FMath.atan2(ay, FMath.sqrt(ax * ax + az * az)) * 57.29578f;
            t.setIdentity();
            t.postTranslate(vsx[k], vsy[k] + ondaVelo(k), vsz[k]);
            t.postRotate(yaw, 0, 1, 0);
            t.postRotate(pitch, 1, 0, 0);
            // the wings ripple: each segment rolls a little, out of phase with the next
            t.postRotate(FMath.cos(vFase * 1.2f - k * 0.65f) * 9, 0, 0, 1);
            float ancho = k == 0 ? 1 : 1.05f - k * 0.05f;
            t.postScale(ancho, 1, 1);
            g3d.render(mVelo[k == 0 ? 0 : (k == NV - 1 ? 2 : 1)], t);
        }
    }

    static void empujarEsfera(float[] q, float x, float y, float z, float r) {
        float dx = q[0] - x, dy = q[1] - y, dz = q[2] - z;
        float d2 = dx * dx + dy * dy + dz * dz;
        if (d2 < r * r && d2 > 1e-4f) {
            float d = FMath.sqrt(d2);
            q[0] = x + dx / d * r;
            q[1] = y + dy / d * r;
            q[2] = z + dz / d * r;
        }
    }

    /** push (q) out of a sphere and add the resulting shove to emp (may be null) */
    static void empujarConImpulso(float[] q, float x, float y, float z, float r, float[] emp) {
        float ox = q[0], oy = q[1], oz = q[2];
        empujarEsfera(q, x, y, z, r);
        if (emp != null) {
            emp[0] += q[0] - ox;
            emp[1] += q[1] - oy;
            emp[2] += q[2] - oz;
        }
    }

    /** the Ash Colossus from transform t: wings, whip tail and lure tendrils animated */
    private void dibujarColoso(Graphics3D g3d) {
            // slow, heavy wing beat from the shoulders, the body rising and falling with it
        float ala = FMath.sin(tiempo * 0.8f) * 16;
        t.postTranslate(0, -ala * 0.05f, 0);
        g3d.render(mColosoP[4], t);
        // whip tail: a slow S lash from its root
        tp.set(t);
        tp.postTranslate(0, 0, -9);
        tp.postRotate(FMath.sin(tiempo * 0.9f - 1) * 14, 0, 1, 0);
        tp.postRotate(FMath.sin(tiempo * 0.8f) * 5, 1, 0, 0);
        tp.postTranslate(0, 0, 9);
        g3d.render(mColosoP[2], tp);
        // lure tendrils: they sway under the mouth, lagging behind its movement
        tp.set(t);
        tp.postTranslate(0, -1.5f, 15);
        tp.postRotate(FMath.sin(tiempo * 1.3f) * 10 + (cEstado == CARGAR ? -25 : 0), 1, 0, 0);
        tp.postRotate(FMath.sin(tiempo * 0.9f + 2) * 8, 0, 0, 1);
        tp.postTranslate(0, 1.5f, -15);
        g3d.render(mColosoP[3], tp);
        tp.set(t);
        tp.postTranslate(8, 0, 0);
        tp.postRotate(ala, 0, 0, 1);
        tp.postTranslate(-8, 0, 0);
        g3d.render(mColosoP[0], tp);
        tp.set(t);
        tp.postTranslate(-8, 0, 0);
        tp.postRotate(-ala, 0, 0, 1);
        tp.postTranslate(8, 0, 0);
        g3d.render(mColosoP[1], tp);
    }

    /** a mid-sized hunter's hunt: circles, charges, bites, backs off; gives up or flees */
    private void actualizarSegador(float dt, Partida p, float px, float py, float pz, int bio, boolean bajoAgua) {
        if (duVivo) {
            actualizarDuelo(dt, p, px, py, pz);
        }
        int grupo = medioDe(bio);
        if (!mediosLibres || duVivo) {
            grupo = -1; // the story keeps them away for now
        }
        if (grupo >= 0 && bajoAgua && !p.enCapsula) {
            medioT[grupo] += dt;
        }
        if (sgMuerto > 0) {
            sgMuerto -= dt;
            sgy += 0.9f * dt;
            return;
        }
        if (!sgVivo) {
            if (grupo >= 0 && bajoAgua && medioT[grupo] >= medioUmbral[grupo]
                    && puntoEn(px, pz, 50, 80, bio, bio, punto)) {
                sgVivo = true;
                sgTipo = grupo;
                sgVida = MEDIO_VIDA[grupo];
                sgx = punto[0];
                sgz = punto[1];
                sgy = Math.min(MEDIO_TECHO[grupo] - 2, Math.max(Terreno.altura(sgx, sgz) + 3, py + (azar() - 0.5f) * 8));
                sgvx = sgvy = sgvz = 0;
                sgEstado = MERODEAR;
                sgT = 6 + azar() * 4;
                sgAviso = false;
                sgVe = true;
                sgSinVer = 0;
                sgRumbo = azar() * 360;
                medioT[grupo] = 0;
                medioUmbral[grupo] = 300 + azar() * 240; // the next one takes longer
                Log.d(MEDIO[grupo] + " aparece en " + (int) sgx + "," + (int) sgy + "," + (int) sgz);
            }
            return;
        }
        float ox = px - sgx, oy = py - sgy, oz = pz - sgz;
        float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
        // you can always get away: far enough (the Remora outruns it), out of its zones,
        // or up above its ceiling (the reaper never rises over 100 m)
        if (d > 150 || (grupo != sgTipo && d > 45) || py > MEDIO_TECHO[sgTipo] + 5 || !bajoAgua && d > 30) {
            sgVivo = false;
            if (d < 120) {
                p.avisar((T.EN ? "The " : "El ") + MEDIO[sgTipo] + T.s(275));
            }
            Log.d(MEDIO[sgTipo] + " abandona la caza");
            return;
        }
        sgT -= dt;
        // hiding works: behind rock long enough, it loses the trail and gives up
        sgVeT -= dt;
        if (sgVeT <= 0) {
            sgVeT = 0.3f;
            sgVe = d < 6 || d < 60 && !p.mundo.tapado(sgx, sgy, sgz, px, py, pz);
        }
        if (sgEstado != ACECHAR) {
            sgSinVer = sgVe ? 0 : sgSinVer + dt;
            if (sgSinVer > 2 && sgEstado == CARGAR) {
                sgEstado = MERODEAR;
                sgT = 4;
            }
            if (sgSinVer > 6 && d > 15) {
                sgVivo = false;
                p.avisar((T.EN ? "The " : "El ") + MEDIO[sgTipo] + (T.EN ? " has lost sight of you" : " te ha perdido de vista"));
                Log.d(MEDIO[sgTipo] + " pierde de vista al jugador");
                return;
            }
        }
        float vel, tx, ty, tz;
        if (sgEstado == CARGAR) {
            vel = MEDIO_CARGA[sgTipo];
            tx = ox;
            ty = oy;
            tz = oz;
            if (!bajoAgua || d > 95) {
                sgEstado = MERODEAR;
                sgT = 6;
            } else if (sgAmago && d < 10 && d > 5 && azar() < dt * 2.5f) {
                // a feint: it breaks off at the last moment and swerves away
                sgAmago = false;
                sgEstado = MERODEAR;
                sgT = 1.5f + azar() * 1.5f;
                float lx = -oz / Math.max(0.1f, d), lz = ox / Math.max(0.1f, d);
                float lado = azar() < 0.5f ? 1 : -1;
                sgvx += lx * lado * 8;
                sgvz += lz * lado * 8;
            } else if (sgTipo == 1 && d < 9 && azar() < dt * 0.5f) {
                // the smelter is heavy: sometimes it overshoots and has to turn round
                sgEstado = RETIRARSE;
                sgT = 2;
            } else if (d < (p.enRemora ? 3.8f : 2.4f) + MEDIO_ESC[sgTipo] * 0.6f) {
                p.danar(MEDIO_DANO[sgTipo], T.s(310) + MEDIO[sgTipo]);
                Sonido.tocar(Sonido.MORDIDA);
                if (sgTipo == 2 && !p.enRemora) {
                    p.envenenar(5);
                    p.avisar(T.s(305));
                } else if (sgTipo == 1) {
                    p.cegar(0.6f); // a cloud of hot ash
                    p.quemar(6);
                }
                sgEstado = RETIRARSE;
                sgT = sgTipo == 2 ? 2.5f : 4;
            }
        } else if (sgEstado == ACECHAR) {
            // tucked in behind the rock, on the far side from the diver, very still; it
            // bursts out when the diver comes close or its patience runs out
            float rx = sgRoca[0] - px, rz = sgRoca[2] - pz;
            float rl = Math.max(0.1f, FMath.sqrt(rx * rx + rz * rz));
            float hx = sgRoca[0] + rx / rl * (sgRoca[3] + 2.5f), hz = sgRoca[2] + rz / rl * (sgRoca[3] + 2.5f);
            vel = 4;
            tx = hx - sgx;
            ty = (Terreno.altura(hx, hz) + 1.5f - sgy) * 0.6f;
            tz = hz - sgz;
            if (tx * tx + tz * tz < 4) {
                vel = 0.3f;
            }
            if (d < 9 || sgT <= 0) {
                sgEstado = CARGAR;
                sgAmago = false; // an ambush is never a feint
                Sonido.tocar(Sonido.RUGIDO);
                p.avisar((T.EN ? "The " : "El ") + MEDIO[sgTipo] + T.s(278));
                Log.d(MEDIO[sgTipo] + " embosca desde una roca (" + (int) d + " m)");
            }
        } else if (sgEstado == RETIRARSE || sgEstado == HUIR) {
            vel = sgEstado == HUIR ? 10 : (sgTipo == 2 ? 10 : 7);
            tx = -ox;
            ty = 0.1f;
            tz = -oz;
            if (sgT <= 0) {
                if (sgVida <= 30) {
                    // badly hurt: it does not come back this time
                    sgVivo = false;
                    p.avisar((T.EN ? "The " : "El ") + MEDIO[sgTipo] + T.s(277));
                    Log.d(MEDIO[sgTipo] + " huye herido");
                    return;
                }
                sgEstado = MERODEAR;
                sgT = sgTipo == 2 ? 3 + azar() * 2 : 5 + azar() * 4;
            }
        } else {
            // circling the diver, then the charge
            vel = sgTipo == 1 ? 5.5f : (sgTipo == 2 ? 9 : 7.5f);
            sgRumbo += (sgTipo == 2 ? 35 : 22) * dt;
            float r = MEDIO_RADIO[sgTipo];
            float ax2 = px + FMath.cos(sgRumbo * FMath.RAD) * r, az2 = pz + FMath.sin(sgRumbo * FMath.RAD) * r;
            tx = ax2 - sgx;
            ty = (py - 2 - sgy) * 0.5f;
            tz = az2 - sgz;
            if (bajoAgua && d < 90 && !sgAviso) {
                sgAviso = true;
                Sonido.tocar(sgTipo == 1 ? Sonido.RUGIDO : Sonido.CHILLIDO);
                p.avisar(sgTipo == 1 ? T.s(286)
                        : T.s(290));
            }
            if (sgT <= 0 && d < 70) {
                if (azar() < 0.4f && p.mundo.rocaCercana(sgx, sgz, 0, 30, sgRoca)) {
                    // it slips away behind a rock and waits there to ambush
                    sgEstado = ACECHAR;
                    sgT = 8 + azar() * 6;
                    Log.d(MEDIO[sgTipo] + " se oculta tras una roca");
                } else {
                    sgEstado = CARGAR;
                    sgAmago = azar() < 0.45f; // some runs are only feints
                    Sonido.tocar(Sonido.RUGIDO);
                    Log.d(MEDIO[sgTipo] + " carga (" + (int) d + " m)");
                }
            }
        }
        float tl = FMath.sqrt(tx * tx + ty * ty + tz * tz);
        if (tl > 0.001f) {
            float k = Math.min(1, dt * (sgTipo == 1 ? 1.2f : 2f)); // the smelter turns slowly
            sgvx += (tx / tl * vel - sgvx) * k;
            sgvy += (ty / tl * vel - sgvy) * k;
            sgvz += (tz / tl * vel - sgvz) * k;
        }
        sgx += sgvx * dt;
        sgy += sgvy * dt;
        sgz += sgvz * dt;
        // rocks and arches are solid for it too: it slides along them instead of through
        tmp[0] = sgx;
        tmp[1] = sgy;
        tmp[2] = sgz;
        if (p.mundo.empujarCerca(tmp, 1.1f * MEDIO_ESC[sgTipo])) {
            sgx = tmp[0];
            sgy = tmp[1];
            sgz = tmp[2];
        }
        tmp[0] = sgx;
        tmp[1] = sgy;
        tmp[2] = sgz;
        Terreno.apoyar(tmp, (sgTipo == 1 ? 1.0f : 1.5f) * MEDIO_ESC[sgTipo], dt);
        sgx = tmp[0];
        sgy = tmp[1];
        sgz = tmp[2];
        if (sgy > MEDIO_TECHO[sgTipo]) {
            sgy = MEDIO_TECHO[sgTipo];
        }
        sgFase += dt * (2 + vel * 0.6f);
    }

    /** a blow to the reaper (knife, harpoon: 1; the vehicle's wave: 2...); returns a message */
    private String herirSegador(Partida p, int dano, boolean contacto) {
        if (!contacto && aDistancia && sgEstado != CARGAR && azar() < 0.35f) {
            // it sees the bolt coming and twists aside (not mid-charge: committed to the bite)
            float l = FMath.sqrt(sgvx * sgvx + sgvz * sgvz);
            float lx = l > 0.1f ? -sgvz / l : 1, lz = l > 0.1f ? sgvx / l : 0;
            float lado = azar() < 0.5f ? 1 : -1;
            sgvx += lx * lado * 9;
            sgvz += lz * lado * 9;
            return (T.EN ? "The " : "El ") + MEDIO[sgTipo] + T.s(276);
        }
        sgVida -= dano;
        String nom = MEDIO[sgTipo];
        if (sgVida <= 0) {
            sgVivo = false;
            sgMuerto = CADAVER;
            Log.d(nom + " abatido");
            return T.s(280) + nom + "!";
        }
        if (sgVida <= 30) {
            sgEstado = HUIR;
            sgT = 5;
            return (T.EN ? "The " : "El ") + nom + T.s(277);
        }
        if (contacto && azar() < 0.5f) {
            p.danar(10, (T.EN ? "The " : "El ") + nom + T.s(279));
        }
        sgEstado = RETIRARSE;
        sgT = 3;
        return T.s(306) + nom + " (" + (sgVida + 9) / 10 + ")";
    }

    /**
     * The Void Guardian patrols the abyss edge and the void. Like the colossus it notices
     * the diver from afar and charges; the Remora's pulse drives it off for a while.
     */
    private void actualizarGuardian(float dt, Partida p, float px, float py, float pz, int bio, boolean bajoAgua) {
        // the void's edge, whatever zone runs into it (the trench, the outer shelf, the ossuary...)
        boolean borde = bio == Terreno.VACIO || Terreno.radio(px, pz) > Terreno.BORDE - 260;
        if (gEspera > 0) {
            gEspera -= dt;
        }
        if (!gVivo) {
            if (borde && gEspera <= 0 && azar() < 0.004f && puntoEn(px, pz, 150, 200, bio, Terreno.VACIO, punto)) {
                gVivo = true;
                gVida = 180;
                gx = punto[0];
                gz = punto[1];
                gy = Math.max(py - 15, Terreno.altura(gx, gz) + 25);
                gEstado = MERODEAR;
                gAviso = false;
                gRumbo = azar() * 360;
                Log.d("guardian del vacio aparece en " + (int) gx + "," + (int) gy + "," + (int) gz);
            }
            return;
        }
        float ox = px - gx, oy = py - gy, oz = pz - gz;
        float d = FMath.sqrt(ox * ox + oy * oy + oz * oz);
        if (d > 300 || (!borde && d > 200)) {
            gVivo = false;
            Log.d("el guardian del vacio vuelve a la oscuridad");
            return;
        }
        gT -= dt;
        float vel, tx, ty, tz;
        gCola -= dt;
        gFuria -= dt;
        {
            // its tail end lashes whoever is beside or behind it
            float gv = FMath.sqrt(gvx * gvx + gvz * gvz);
            float frente = gv > 0.1f && d > 0.1f ? -(gvx * ox + gvz * oz) / (gv * d) : 1;
            if (bajoAgua && !gAdios && gCola <= 0 && d < 28 && frente > -0.25f) {
                p.danar(32, T.s(303));
                if (d > 0.1f) {
                    p.vx += ox / d * 10;
                    p.vz += oz / d * 10;
                    p.vy += 3;
                }
                gCola = 8;
                Sonido.tocar(Sonido.GOLPE);
                Sonido.tocar(Sonido.RUGIDO, 70);
            }
        }
        if (gFuriaAviso) {
            gFuriaAviso = false;
            p.avisar(T.s(301));
        }
        if (gEstado == CARGAR) {
            vel = gFuria > 22 ? 17 : 14;
            tx = ox;
            ty = oy;
            tz = oz;
            if (!bajoAgua || d > 130) {
                gEstado = MERODEAR;
            } else if (d < 35 && d > 18 && gFuria <= 22 && azar() < dt * 0.6f) {
                float lado = azar() < 0.5f ? 1 : -1;
                gvx = -oz / d * 14 * lado;
                gvz = ox / d * 14 * lado;
                gEstado = MERODEAR;
                gT = 3;
                Log.d("guardian del vacio amaga");
            } else if (d < 14) {
                p.danar(45, T.s(304));
                gEstado = RETIRARSE;
                gT = 9;
            }
        } else if (gEstado == RETIRARSE || gEstado == HUIR || gAdios) {
            vel = 9;
            tx = -ox;
            ty = gAdios ? -0.3f : 0.2f;
            tz = -oz;
            if (gT <= 0) {
                if (gAdios) {
                    gVivo = false;
                    gAdios = false;
                    gEspera = 300;
                    Log.d("guardian del vacio desaparece herido (vuelve en 5 min)");
                    return;
                }
                gEstado = MERODEAR;
            }
        } else {
            vel = 6;
            gRumbo += 10 * dt;
            tx = FMath.cos(gRumbo * FMath.RAD);
            tz = FMath.sin(gRumbo * FMath.RAD);
            ty = (py - gy) * 0.04f;
            if (bajoAgua && d < 110 && !gAviso) {
                gAviso = true;
                Sonido.tocar(Sonido.RUGIDO);
                p.avisar(T.s(285));
            }
            if (bajoAgua && d < 75 && gT <= 0) {
                gEstado = CARGAR;
                Sonido.tocar(Sonido.RUGIDO);
                Log.d("guardian del vacio carga (" + (int) d + " m)");
            }
        }
        float tl = FMath.sqrt(tx * tx + ty * ty + tz * tz);
        if (tl > 0.001f) {
            float k = Math.min(1, dt * 0.9f);
            gvx += (tx / tl * vel - gvx) * k;
            gvy += (ty / tl * vel - gvy) * k;
            gvz += (tz / tl * vel - gvz) * k;
        }
        gx += gvx * dt;
        gy += gvy * dt;
        gz += gvz * dt;
        tmp[0] = gx;
        tmp[1] = gy;
        tmp[2] = gz;
        Terreno.apoyar(tmp, 10, dt);
        gx = tmp[0];
        gy = tmp[1];
        gz = tmp[2];
        if (gy > -40) {
            gy = -40;
        }
    }

    /** the moon jelly drifts at night over the shallows, kelp and meadows, then fades away */
    private void actualizarMedusa(float dt, Partida p, float px, float py, float pz, int bio) {
        boolean noche = p.luzDia() < 0.3f;
        boolean suya = bio == Terreno.BAJIOS || bio == Terreno.BOSQUE || bio == Terreno.PRADERA;
        if (!mlVivo) {
            if (noche && suya && azar() < 0.004f && puntoEn(px, pz, 60, 90, bio, bio, punto)) {
                mlVivo = true;
                mlx = punto[0];
                mlz = punto[1];
                mly = Math.min(-14, Terreno.altura(mlx, mlz) + 22);
                mlRumbo = azar() * 360;
                Log.d("medusa luna aparece en " + (int) mlx + "," + (int) mly + "," + (int) mlz);
            }
            return;
        }
        float ox = px - mlx, oz = pz - mlz;
        if (!noche || ox * ox + oz * oz > 220 * 220) {
            mlVivo = false;
            return;
        }
        mlFase += dt;
        mlRumbo += 3 * dt;
        float r = mlRumbo * FMath.RAD;
        mlx += FMath.cos(r) * 0.8f * dt;
        mlz += FMath.sin(r) * 0.8f * dt;
        float meta = Math.min(-14, Terreno.altura(mlx, mlz) + 22);
        mly += (meta - mly + FMath.sin(mlFase * 0.5f) * 3) * Math.min(1, dt * 0.2f);
    }

    /** the jelly from transform t: the bell pulses, the tentacles trail behind each pulse */
    private void dibujarMedusa(Graphics3D g3d, float f) {
        float pulso = FMath.sin(f * 1.1f);
        tp.set(t);
        t.postScale(1 + 0.12f * pulso, 1 - 0.14f * pulso, 1 + 0.12f * pulso);
        g3d.render(mMedusa[1], t);
        tp.postRotate(FMath.sin(f * 1.1f - 1.5f) * 10, 1, 0, 0);
        tp.postRotate(FMath.sin(f * 0.7f) * 7, 0, 0, 1);
        tp.postScale(1, 1 + 0.1f * FMath.sin(f * 1.1f - 1), 1);
        g3d.render(mMedusa[0], tp);
    }
}
