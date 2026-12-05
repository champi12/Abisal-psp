package abisal;

import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.m3g.Background;
import javax.microedition.m3g.Camera;
import javax.microedition.m3g.Fog;
import javax.microedition.m3g.Graphics3D;
import javax.microedition.m3g.Light;
import javax.microedition.m3g.Mesh;
import javax.microedition.m3g.Transform;

/**
 * One game in progress: the diver, survival meters, the world, the fish, the HUD and the
 * devlog overlay.
 */
public final class Partida {
    static final float FOV = 65;
    static final float FOCAL = (Juego.H / 2f) / (float) Math.tan(Math.toRadians(FOV / 2));

    // survival tuning
    static final float O2_MAX = 45;          // seconds of air in the basic tank
    static final float O2_RECARGA = 15;      // per second at the surface
    static final float HAMBRE = 0.06f;       // food points per second
    static final float SED = 0.08f;          // water points per second
    static final float VEL = 3.6f;           // swim speed, m/s
    static final float VEL_LATERAL = 2.6f;
    static final float VEL_VERTICAL = 3.0f;

    private final Graphics3D g3d = Graphics3D.getInstance();
    private final Camera cam = new Camera();
    private final Camera camManos = new Camera();
    private final Light sol = new Light();
    private final Light amb = new Light();
    private final Background fondo = new Background();
    final Fog fog = new Fog();
    private final Transform tc = new Transform();
    private final Transform tl = new Transform();
    private final Transform t = new Transform();

    final Mundo mundo;
    final Peces peces;
    final Depredadores depredadores;
    /** story missions and their places; the escape pod's cabin */
    final Historia historia;
    final Capsula interior;
    /** inside the pod (the fabricator and the PDA return to the cabin) */
    boolean enCapsula;
    // first-minutes tutorial: one hint at a time until the player has done it
    private int tutorial;
    private boolean tutPda, tutSuperficie;
    private float tutX, tutZ;
    static final String[] TUTORIAL = { T.s(976),
            T.s(938),
            T.s(891),
            T.s(824) };

    /** seconds the current hint has been on screen: none stays longer than 20 s */
    private float tutT;
    private int tutVisto = -1;
    private String[] tutLin;
    /** the mission note: the mission last shown and how long its note stays up */
    private String misionVista;
    private float notaT;
    private String[] notaLin;
    private int tutLinI = -1;

    private void actualizarTutorial() {
        historia.tutorialListo = historia.etapa >= 1 || tutorial >= TUTORIAL.length;
        // a new mission shows as a note on screen for a few seconds
        if (historia.tutorialListo || historia.etapa > 0) {
            String m = historia.mision();
            if (!m.equals(misionVista)) {
                misionVista = m;
                notaT = 7;
                notaLin = Bestiario.envolver(m, 52);
            }
        }
        if (notaT > 0) {
            notaT -= 1f / Juego.FPS;
        }
        if (historia.etapa >= 2 || tutorial >= TUTORIAL.length) {
            tutorial = TUTORIAL.length;
            return;
        }
        if (tutorial != tutVisto) {
            tutVisto = tutorial;
            tutT = 0;
        }
        tutT += 1f / Juego.FPS;
        if (tutT > 20) {
            tutorial++;
            return;
        }
        switch (tutorial) {
        case 0:
            if ((px - tutX) * (px - tutX) + (pz - tutZ) * (pz - tutZ) > 12 * 12) {
                tutorial++;
            }
            break;
        case 1:
            // the two starter outcrops are the knife's recipe: the step ends with both in hand
            if (inv.cant[Inventario.CUARZO] > 0 && inv.cant[Inventario.TITANIO] > 0) {
                tutorial++;
            }
            break;
        case 2:
            // the O2 lesson: it only starts draining once this step is on screen
            if (fuera) {
                tutSuperficie = true;
            }
            if (tutSuperficie) {
                tutorial++;
            }
            break;
        case 3:
            if (tutPda) {
                tutorial++;
            }
            break;
        default:
            tutorial++;
            break;
        }
    }

    /** zone hostiles with special attacks */
    final Hostiles hostiles;
    /** status effects (seconds left) */
    float veneno, aturdido, ceguera, vision, mareo, boya;
    /**
     * More states: burns (lava, sulphur), bleeding (the glass spear), a corroded suit that
     * leaks air (the spitter's acid), food poisoning (too much raw fish: dizzy, the controls
     * the wrong way round) and two good ones from raw fish (agile fins, slow lungs).
     * The antidote cures every bad one.
     */
    float quemado, sangrado, corrosion, intox, agil, pulmones;
    /** raw fish eaten lately (one forgotten every two minutes) */
    private float crudos, crudosT;

    /** time of the last blow (causaMuerte only counts if it was recent) */
    private float causaT = -99;

    /** what actually killed the diver: a recent blow, or what was draining the health */
    private String causaReal() {
        if (causaMuerte != null && tiempo - causaT < 5) {
            return causaMuerte;
        }
        if (o2 <= 0) {
            return T.s(1079);
        }
        if (veneno > 0) {
            return T.s(901);
        }
        if (quemado > 0) {
            return T.s(955);
        }
        if (sangrado > 0) {
            return T.s(1072);
        }
        if (agua <= 0 && comida <= 0) {
            return T.s(931);
        }
        if (agua <= 0) {
            return T.s(884);
        }
        if (comida <= 0) {
            return T.s(937);
        }
        return causaMuerte != null && tiempo - causaT < 20 ? causaMuerte : T.s(1087);
    }

    // ------------------------------------------------------------------ hand equipment
    // One thing in the left hand at a time, chosen in the PDA; L uses it (the flashlight
    // too: equip it, then L switches it on and off). When something runs out the hand is
    // left empty.
    static final int EQ_NADA = 0, EQ_LINTERNA = 1, EQ_BOYA = 2, EQ_BENGALA = 3, EQ_SOLDADOR = 4, EQ_IMPULSOR = 5,
            EQ_ESCANER = 6;
    static final String[] EQ_NOMBRE = { T.s(1154), T.s(667), T.s(607), T.s(845), T.s(699),
            T.s(662), T.s(646) };
    int equipo;
    /** the right hand's tool (welder, thruster, scanner) used with R; EQ_NADA: the weapon */
    int herr;

    static boolean deDerecha(int e) {
        return e == EQ_SOLDADOR || e == EQ_IMPULSOR || e == EQ_ESCANER;
    }

    /** the right hand holds the weapon (no tool in it) and the weapon is owned */
    boolean armaLista() {
        return herr == EQ_NADA && armaEnMano();
    }
    private float impBurbuja;
    /** hand scanner: what it is pointed at (Bestiario code, -1 none) and the progress */
    int escObjetivo = -1;
    float escProgreso;
    private int escTic;
    final Bestiario bestiario = new Bestiario();
    final Mapa mapa = new Mapa();
    /** seconds since the last automatic save */
    private float autoT;
    Ecos ecos;
    private String[] ecoTexto;
    /** right hand: 0 knife, 1 discharge rod */
    static final int ARMA_CUCHILLO = 0, ARMA_VARA = 1, ARMA_ARPON = 2;
    static final String[] ARMA_NOMBRE = { T.s(639), T.s(711), T.s(594) };
    int arma;
    private float varaT;
    /** the rod's discharge burst in the water: where, and for how long it shows */
    private float descargaX, descargaY, descargaZ, descargaT;

    /** the hand lamp only shines while it is in the left hand (it kept lighting with the
     *  welder or the scanner in hand, and without draining its battery) */
    boolean linternaEncendida() {
        return linterna && equipo == EQ_LINTERNA && carga[0] > 0;
    }

    boolean armaEnMano() {
        return arma == ARMA_VARA ? inv.tiene[Inventario.H_VARA]
                : (arma == ARMA_ARPON ? inv.tiene[Inventario.H_ARPON] : inv.tiene[Inventario.H_CUCHILLO]);
    }

    /** the knife is the one that cuts coral and kelp */
    boolean cuchilloEnMano() {
        return inv.tiene[Inventario.H_CUCHILLO] && herr == EQ_NADA && (arma == ARMA_CUCHILLO || !armaEnMano());
    }

    /** the thruster is battery powered now: no heat state, it drains carga[3] */
    boolean impulsando;
    /** flares thrown: position, velocity, seconds of light left */
    static final int NBG = 3;
    final float[] bgX = new float[NBG], bgY = new float[NBG], bgZ = new float[NBG], bgVX = new float[NBG],
            bgVY = new float[NBG], bgVZ = new float[NBG], bgT = new float[NBG];
    static final float BENGALA_T = 90;
    private final Light luzBengala = new Light(), luzBengala2 = new Light();
    private float soldarSon, chispaT;

    boolean equipable(int e) {
        switch (e) {
        case EQ_BOYA:
            return inv.cant[Inventario.BOYA] > 0;
        case EQ_BENGALA:
            return inv.cant[Inventario.BENGALA] > 0;
        case EQ_SOLDADOR:
            return inv.tiene[Inventario.H_SOLDADOR];
        case EQ_IMPULSOR:
            return inv.tiene[Inventario.H_IMPULSOR];
        case EQ_LINTERNA:
            return inv.tiene[Inventario.H_LINTERNA];
        case EQ_ESCANER:
            return inv.tiene[Inventario.H_ESCANER];
        default:
            return true;
        }
    }

    void equipar(int e) {
        if (deDerecha(e)) {
            herr = e;
            avisar(T.s(903) + EQ_NOMBRE[e] + (T.EN ? " in the right hand (R)" : " en la mano derecha (R)"));
            Sonido.tocar(Sonido.CLICK);
            return;
        }
        equipo = e;
        linterna = false;
        if (e != EQ_NADA) {
            avisar(T.s(903) + EQ_NOMBRE[e] + T.s(786));
        } else {
            avisar(T.s(972));
        }
        Sonido.tocar(Sonido.CLICK);
    }

    /** L with something in the left hand (pressed or held, depending on the item) */
    private void usarEquipo(Entrada in, float dt) {
        impulsando = false;
        if (estado != JUEGO) {
            return;
        }
        if (enRemora) {
            if (in.pulso(Entrada.L)) {
                faros = !faros;
                Sonido.tocar(Sonido.CLICK);
                Log.d("faros de la remora " + (faros ? "encendidos" : "apagados"));
            }
            return;
        }
        if (equipo != EQ_NADA && !equipable(equipo) && boya <= 0) {
            equipo = EQ_NADA; // used up: the hand stays empty
            linterna = false;
        }
        if (herr != EQ_NADA && !equipable(herr)) {
            herr = EQ_NADA;
        }
        usarItem(equipo, in.pulso(Entrada.L), in.tiene(Entrada.L), dt);
        if (herr != EQ_NADA) {
            usarItem(herr, in.pulso(Entrada.R), in.tiene(Entrada.R), dt);
        } else {
            escProgreso = 0;
            escObjetivo = -1;
        }
    }

    /** one hand's item: pressed or held, depending on the item */
    private void usarItem(int item, boolean pulso, boolean mantener, float dt) {
        // a tool with no charge does nothing
        int ci = cargaDeItem(item);
        if (ci >= 0 && carga[ci] <= 0) {
            if (pulso) {
                avisar(T.s(1061));
            }
            if (item == EQ_LINTERNA) {
                linterna = false;
            } else {
                impulsando = false;
                escProgreso = 0;
                escObjetivo = -1;
            }
            return;
        }
        if (item == EQ_ESCANER && !mantener) {
            escProgreso = 0;
            escObjetivo = -1;
        }
        switch (item) {
        case EQ_NADA:
            if (pulso) {
                avisar(T.s(971));
            }
            break;
        case EQ_LINTERNA:
            if (pulso) {
                linterna = !linterna;
                accionIzq(ACC_CLIC, 0.2f);
                Sonido.tocar(Sonido.CLICK);
                Log.d("linterna " + (linterna ? "encendida" : "apagada"));
            }
            break;
        case EQ_BOYA:
            if (pulso) {
                inflarBoya();
            }
            break;
        case EQ_BENGALA:
            if (pulso) {
                lanzarBengala();
            }
            break;
        case EQ_SOLDADOR:
            if (mantener) {
                soldar(pulso, dt);
            }
            break;
        case EQ_IMPULSOR:
            // battery powered now: no heat, it just drains its charge (usable in bursts)
            if (mantener && !fuera) {
                impulsando = true;
            }
            break;
        case EQ_ESCANER:
            if (mantener) {
                escanear(dt);
            }
            break;
        default:
            break;
        }
    }

    /** hand scanner: hold L on a creature or plant for a moment to record it */
    private void escanear(float dt) {
        if (--escTic <= 0) {
            escTic = 4;
            int o = bestiario.apuntado(this);
            if (o != escObjetivo) {
                escObjetivo = o;
                escProgreso = 0;
                if (o >= 0) {
                    Log.d("escaner apunta a: " + Bestiario.NOMBRE[o]);
                }
            }
        }
        if (escObjetivo < 0) {
            return;
        }
        if (bestiario.conocido[escObjetivo]) {
            return;
        }
        escProgreso += dt;
        if (escProgreso >= 1.6f) {
            bestiario.conocido[escObjetivo] = true;
            avisar(T.s(913) + Bestiario.NOMBRE[escObjetivo] + T.s(787));
            Sonido.tocar(Sonido.ESCANER);
            Log.d("escaner: " + Bestiario.NOMBRE[escObjetivo] + " (" + bestiario.total() + "/" + Bestiario.N + ")");
        }
    }

    private void lanzarBengala() {
        if (fuera) {
            avisar(T.s(941));
            return;
        }
        if (accIzqT > 0 || bengalaPend > 0) {
            return;
        }
        // the arm swings back and throws: the flare leaves the hand mid-swing
        accionIzq(ACC_LANZAR, 0.55f);
        bengalaPend = 0.2f;
    }

    private float bengalaPend;

    private void soltarBengala() {
        int b = 0;
        for (int i = 0; i < NBG; i++) {
            if (bgT[i] <= 0) {
                b = i;
                break;
            }
            if (bgT[i] < bgT[b]) {
                b = i;
            }
        }
        inv.cant[Inventario.BENGALA]--;
        bgX[b] = px + fx * 0.8f;
        bgY[b] = py + fy * 0.8f - 0.2f;
        bgZ[b] = pz + fz * 0.8f;
        bgVX[b] = fx * 9;
        bgVY[b] = fy * 9 + 1;
        bgVZ[b] = fz * 9;
        bgT[b] = BENGALA_T;
        Sonido.tocar(Sonido.TAJO);
        avisar(T.s(844) + inv.cant[Inventario.BENGALA] + T.s(797));
        if (inv.cant[Inventario.BENGALA] <= 0) {
            equipo = EQ_NADA;
        }
    }

    private void actualizarBengalas(float dt) {
        if (bengalaPend > 0) {
            bengalaPend -= dt;
            if (bengalaPend <= 0 && inv.cant[Inventario.BENGALA] > 0) {
                soltarBengala();
            }
        }
        for (int i = 0; i < NBG; i++) {
            if (bgT[i] <= 0) {
                continue;
            }
            bgT[i] -= dt;
            // its light drives off the hunters of the dark (data echo 11 says so)
            depredadores.espantar(bgX[i], bgY[i], bgZ[i], 12);
            // thrown, slowed by the water, then it sinks slowly and rests on the floor
            float k = Math.min(1, dt * 1.6f);
            bgVX[i] -= bgVX[i] * k;
            bgVZ[i] -= bgVZ[i] * k;
            bgVY[i] += (-0.5f - bgVY[i]) * k;
            bgX[i] += bgVX[i] * dt;
            bgY[i] += bgVY[i] * dt;
            bgZ[i] += bgVZ[i] * dt;
            float suelo = Terreno.altura(bgX[i], bgZ[i]) + 0.1f;
            if (bgY[i] < suelo) {
                bgY[i] = suelo;
                bgVX[i] = bgVY[i] = bgVZ[i] = 0;
            }
            if (bgY[i] > -0.3f) {
                bgY[i] = -0.3f;
            }
            col[0] = bgX[i];
            col[1] = bgY[i];
            col[2] = bgZ[i];
            if (mundo.empujarCerca(col, 0.1f)) {
                bgX[i] = col[0];
                bgY[i] = col[1];
                bgZ[i] = col[2];
                bgVX[i] = bgVZ[i] = 0;
            }
        }
    }

    /** welding the Remora's hull: close to it, R held */
    /** hull a broken-down Remora needs before she can be boarded again */
    static final float REMORA_USABLE = 30;

    private void soldar(boolean pulso, float dt) {
        float dx = rx - px, dy = ry - py, dz = rz - pz;
        float d = j2me.FMath.sqrt(dx * dx + dy * dy + dz * dz);
        if (!inv.tiene[Inventario.H_REMORA] || d > 5.5f) {
            if (pulso) {
                avisar(T.s(825));
            }
            return;
        }
        // the torch has to point at the hull: turning away stops the weld
        if (d > 1.2f && (dx * fx + dy * fy + dz * fz) / d < 0.75f) {
            if (pulso) {
                avisar(T.EN ? "Point the welder at the Remora's hull" : "Apunta el soldador al casco de la Rémora");
            }
            return;
        }
        if (rCasco >= 100) {
            if (pulso) {
                avisar(T.s(895));
            }
            return;
        }
        rCasco = Math.min(100, rCasco + 7 * dt);
        chispaT = 0.15f;
        soldarSon -= dt;
        if (soldarSon <= 0) {
            soldarSon = 0.35f;
            Sonido.tocar(Sonido.CORTAR);
        }
        if (rCasco >= 100) {
            rAveriada = false;
            avisar(T.s(863));
            Sonido.tocar(Sonido.FABRICAR);
        } else if (rAveriada && rCasco >= REMORA_USABLE) {
            // patched enough to sail: the rest of the hull can be welded later
            rAveriada = false;
            avisar(T.EN ? "The Remora runs again (hull " + (int) rCasco + "%): you can board her"
                    : "La Rémora vuelve a funcionar (casco " + (int) rCasco + "%): ya puedes subir");
            Sonido.tocar(Sonido.FABRICAR);
        }
    }

    private void inflarBoya() {
        if (fuera) {
            avisar(T.s(942));
            return;
        }
        if (boya > 0) {
            return;
        }
        if (inv.cant[Inventario.BOYA] <= 0) {
            equipo = EQ_NADA;
            return;
        }
        inv.cant[Inventario.BOYA]--;
        boya = 7;
        // the burst as it inflates: a cloud of bubbles all around
        for (int q = 0; q < 14; q++) {
            float a = q * 0.449f;
            float rr = 0.8f + Terreno.azar(q, burSemilla, 15) * 1.2f;
            emitirBurbuja(px + j2me.FMath.cos(a) * rr, py - 0.5f + Terreno.azar(q, burSemilla, 16),
                    pz + j2me.FMath.sin(a) * rr, 4 + Terreno.azar(q, burSemilla, 17) * 3);
        }
        burSemilla++;
        Sonido.tocar(Sonido.BURBUJAS);
        avisar(T.s(847));
        Log.d("boya inflada a " + (int) -py + " m");
    }

    void envenenar(float s) {
        if (veneno <= 0) {
            Sonido.tocar(Sonido.VENENO);
        }
        // the poison lasts longer than it used to (x1.6)
        veneno = Math.max(veneno, s * 1.6f);
    }

    static final String[] ESTADO_NOMBRE = { T.s(887), T.s(1008), T.s(1049), T.s(1071),
            T.s(936), T.s(822), T.s(966), T.s(1093), T.s(1188), T.s(999) };
    static final int[] ESTADO_COLOR = { 0xd070ff, 0xffa040, 0xff4040, 0xb8ff40, 0xa0ff80, 0x8ae0ff, 0xd0a0ff,
            0x6affc0, 0x80ffff, 0x80c0ff };

    /** the Albatros bridge deckhouse's solid parts, in the wreck's model units (x0..z1) */
    static final float[] PUENTE_CAJAS = {
            -2.0f, -1.82f, 2.5f, 5.5f, 7.5f, 11.9f,    // sides
            1.82f, 2.0f, 2.5f, 5.5f, 7.5f, 11.9f,
            -2.15f, 2.15f, 5.32f, 5.6f, 7.35f, 12.05f, // roof
            -2.0f, 2.0f, 2.5f, 5.5f, 11.72f, 11.9f,    // front (the windows are too small to swim through)
            -2.0f, -0.8f, 2.5f, 5.5f, 7.5f, 7.68f,     // back wall, either side of the door
            0.8f, 2.0f, 2.5f, 5.5f, 7.5f, 7.68f,
            -0.8f, 0.8f, 4.8f, 5.5f, 7.5f, 7.68f,      // over the door
            -1.6f, 1.6f, 2.5f, 3.5f, 10.9f, 11.7f };   // the console
    static final float PECIO_ESC = 1.5f;

    /** push q out of a box given in the wreck's own frame (turned 35 deg, scaled 1.5) */
    private void cajaPecio(float[] q, float x0, float x1, float y0, float y1, float z0, float z1, float rj) {
        float ca = j2me.FMath.cos(35 * j2me.FMath.RAD), sa = j2me.FMath.sin(35 * j2me.FMath.RAD);
        float adx = q[0] - pecioX, adz = q[2] - pecioZ;
        float x = (adx * ca - adz * sa) / PECIO_ESC, z = (adx * sa + adz * ca) / PECIO_ESC;
        float y = (q[1] - (pecioY - 0.6f)) / PECIO_ESC;
        float r = rj / PECIO_ESC;
        float p0 = x - (x0 - r), p1 = x1 + r - x, p2 = y - (y0 - r), p3 = y1 + r - y, p4 = z - (z0 - r), p5 = z1 + r - z;
        if (p0 <= 0 || p1 <= 0 || p2 <= 0 || p3 <= 0 || p4 <= 0 || p5 <= 0) {
            return;
        }
        float m = Math.min(Math.min(Math.min(p0, p1), Math.min(p2, p3)), Math.min(p4, p5));
        if (m == p0) {
            x -= p0;
        } else if (m == p1) {
            x += p1;
        } else if (m == p3) {
            y += p3;
        } else if (m == p2) {
            y -= p2;
        } else if (m == p4) {
            z -= p4;
        } else {
            z += p5;
        }
        x *= PECIO_ESC;
        z *= PECIO_ESC;
        q[0] = pecioX + x * ca + z * sa;
        q[1] = pecioY - 0.6f + y * PECIO_ESC;
        q[2] = pecioZ - x * sa + z * ca;
    }

    /** the diver is inside the bridge deckhouse (where the black box is) */
    boolean dentroPuente() {
        float ca = j2me.FMath.cos(35 * j2me.FMath.RAD), sa = j2me.FMath.sin(35 * j2me.FMath.RAD);
        float adx = px - pecioX, adz = pz - pecioZ;
        float x = (adx * ca - adz * sa) / PECIO_ESC, z = (adx * sa + adz * ca) / PECIO_ESC;
        float y = (py - (pecioY - 0.6f)) / PECIO_ESC;
        return x > -1.85f && x < 1.85f && z > 7.6f && z < 11.8f && y > 2.3f && y < 5.6f;
    }

    /** an ink squid's squirt: a dark cloud over the mask for a few seconds */
    float tinta;

    void entintar(float s) {
        tinta = Math.max(tinta, s);
        avisar(T.s(1088));
    }

    /** the uranium cells halve every tool's battery drain */
    private float pilas() {
        return inv.tiene[Inventario.H_PILAS] ? 0.5f : 1;
    }

    void quemar(float s) {
        if (quemado <= 0 && !enRemora) {
            avisar(T.s(1081));
        }
        if (!enRemora) {
            quemado = Math.max(quemado, s);
        }
    }

    /** a bandage on (seconds left), and how recently the vehicle took a blow for the diver */
    float vendaT, vehiculoT;

    void sangrar(float s) {
        // the vehicle's hull took the hit: even if it broke and threw the diver out, no wound
        if (!enRemora && vehiculoT <= 0) {
            sangrado = Math.max(sangrado, s);
        }
    }

    void corroer(float s) {
        if (!enRemora) {
            if (corrosion <= 0) {
                avisar(T.s(902));
            }
            corrosion = Math.max(corrosion, s);
        }
    }

    /** cures every bad state (the antidote) */
    void curarEstados() {
        veneno = quemado = sangrado = intox = 0; // (not the suit's corrosion: that is the suit)
        mareo = Math.min(mareo, 1);
        crudos = 0;
    }

    /** a raw fish eaten: three in a short while and the stomach turns */
    private void comerCrudo() {
        crudos++;
        crudosT = 0;
        if (crudos >= 3) {
            crudos = 0;
            intox = 30;
            avisar(T.s(878));
            Sonido.tocar(Sonido.VENENO);
        }
    }

    void aturdir(float s) {
        aturdido = Math.max(aturdido, s);
    }

    void cegar(float s) {
        ceguera = Math.max(ceguera, s);
    }

    void robarOxigeno(float s) {
        if (!enRemora) {
            o2 = Math.max(0, o2 - s);
            avisar(T.s(1075) + (int) s + " s de O2)");
        }
    }

    /** the diver's own base (habitat module) */
    boolean hayBase;
    float baseX, baseY, baseZ;
    private Mesh luzCosecha, luzRecarga;
    private Mesh baseMalla, boyaMalla, balizaCian, balizaRoja, granjaMalla, recargaMalla, balizaVerde, postBaliza;
    private float latidoT, sismoT, latidoGlobalT = 30, latidoCercaK, salpicT;
    // the Remora minisub: parked somewhere, or driven by the player
    /** the Remora: [0] propeller (spins), [1] the rest */
    private final Mesh[] remoraP;
    /** the Batel, the deep sub that replaces the Remora once built */
    private final Mesh[] batelP;
    private float helice, heliceVel;
    private boolean humRemora;
    /** true while X is held inside the Remora: the propeller loop follows it */
    private boolean marchaRemora;
    // a few small bubbles from the propeller while it spins
    static final int NBUR = 32;
    private final float[] burX = new float[NBUR], burY = new float[NBUR], burZ = new float[NBUR],
            burT = new float[NBUR];
    private float burEmitir, burSubida[] = new float[NBUR];
    private int burSemilla;

    /** a bubble at (x, y, z) rising at sube m/s (reuses the oldest slot if all are busy) */
    private void emitirBurbuja(float x, float y, float z, float sube) {
        int mejor = 0;
        for (int i = 0; i < NBUR; i++) {
            if (burT[i] <= 0) {
                mejor = i;
                break;
            }
            if (burT[i] < burT[mejor]) {
                mejor = i;
            }
        }
        burT[mejor] = 2;
        burX[mejor] = x;
        burY[mejor] = y;
        burZ[mejor] = z;
        burSubida[mejor] = sube;
    }

    private int ticBurbuja;

    private void dibujarBurbujas() {
        // Bubbles are tiny and translucent: each one is drawn on alternate frames. That halves
        // the draw calls (they were up to 44 per frame, ~10 ms on the GE) and the rise still
        // reads perfectly smooth.
        for (int i = 0; i < NBUR; i++) {
            if (burT[i] > 0) {
                burT[i] -= dtDibujo;
                burY[i] += burSubida[i] * dtDibujo;
                burX[i] += j2me.FMath.sin(tiempo * 3 + i) * 0.2f * dtDibujo;
                if (((i + ticBurbuja) & 1) != 0) {
                    continue;
                }
                t.setIdentity();
                t.postTranslate(burX[i], burY[i], burZ[i]);
                float k = 0.6f + (2 - burT[i]) * 0.3f;
                t.postScale(k, k, k);
                g3d.render(burbuja, t);
            }
        }
        ticBurbuja ^= 1;
    }
    private Mesh burbuja;
    private final Mesh manoCuchillo, manoLinterna, manoBoya, manoVacia, haz, haz2, hazRemora;

    // ------------------------------------------------------------------ in-engine scenes
    /**
     * Short scenes played with the game's own camera: the diver's controls and air stop, the
     * world goes on. 1: reaching into Contenedor 7 for the beacon module (first person);
     * 2: the tejedores' fight, seen from where the diver stops, ending in black.
     */
    static final int CINE_CONTENEDOR = 1, CINE_DUELO = 2, CINE_REMORA = 3, CINE_BALIZA = 4, CINE_LUGAR = 5;
    /** the launched surface beacon's model: buoy, red light, blue light */
    private Mesh[] mBoyaSup;
    /** the Remora was just built: it is presented the moment the diver leaves the pod */
    boolean cineRemoraPend;
    int cine;
    private float cinePx, cinePy, cinePz;
    private float cineT, cineDur, cineYaw0, cinePitch0, cineOx, cineOy, cineOz, cineMx, cineMy, cineMz;
    private boolean cineMano;
    /** where the diver comes back after dying near the fight (not the pod) */
    /**
     * The story checkpoint: set where each scene ends (air refilled and the game saved).
     * Dying sends you back there, with everything you carried, until you reach the pod
     * again; from then on it is the pod as always.
     */
    boolean hayReap;
    float reapX, reapY, reapZ, reapYaw;

    /** a checkpoint here: full air, the place to come back to, and a save */
    private void puntoControl() {
        o2 = o2Max();
        hayReap = true;
        reapX = px;
        reapY = py;
        reapZ = pz;
        reapYaw = yaw;
        Guardado.guardar(this);
        avisar(T.EN ? "Checkpoint: game saved" : "Punto de control: partida guardada");
        Log.d("punto de control en " + (int) px + "," + (int) py + "," + (int) pz);
    }
    private Mesh mModulo;
    private final Transform tp2 = new Transform();
    private Mesh manoDerVacia, manoArpon, manoArponVacio, saeta;
    /** the hands are the Blender model: drawn last, over a cleared depth buffer */
    private boolean manosM3G;
    private final Background soloProfundidad = new Background();
    private Mesh manoBengala, manoSoldador, chispa, bengalaLuz, manoVara, chispaAzul, manoEscaner;
    private Mesh[] manoImpulsorP;
    private float propSpin;
    /** knife swing animation, seconds left */
    float tajo;
    static final float TAJO = 0.45f;
    /** a swing whose effect has not landed yet; a short kick of the view on impact */
    boolean golpePendiente;
    float golpeCam;
    boolean enRemora;
    /** the Remora's headlights: their own switch (L while aboard), on by default */
    boolean faros = true;
    /** Remora defence pulse: seconds until it can fire again, and the screen flash */
    float pulsoCarga, destello;
    /** vehicle steering: turn rate with inertia, and the roll it produces */
    float giroVel, alabeo;
    float rx = 6, ry = -2.5f, rz = 7, rRumbo = 150;
    /** the Remora's hull (0-100): it takes the damage while you are aboard */
    float rCasco = 100;
    /** broken down: it cannot be boarded until repaired with a repair kit */
    boolean rAveriada;
    /** seconds the "exit" hint stays on screen after boarding */
    float bordoT;

    /** headlights actually lit: they flicker when the hull is badly damaged */
    boolean farosActivos() {
        if (!faros) {
            return false;
        }
        if (rCasco < 30) {
            int k = (int) (tiempo * 11);
            return (k % 7) != 0 && (k % 11) != 3;
        }
        return true;
    }
    static final float REMORA_VEL = 8.0f;

    /** crush depth: the Remora 300 m, 450 m with the depth module (the ossuary); the Batel,
     *  built with ivory and uranium, 900 m (the bottom of the trench) */
    float remoraMax() {
        return inv.tiene[Inventario.H_BATEL] ? 900 : (inv.tiene[Inventario.H_PROFUNDIDAD] ? 450 : 300);
    }
    /** red flash when hurt */
    float golpeT;
    String causaMuerte;
    /** test options (pause menu) */
    int zonaViaje = 1;
    static final int SENAL = 99;
    static final int[] ORDEN_VIAJE = { Terreno.BAJIOS, Terreno.BOSQUE, Terreno.PRADERA, Terreno.MESETA,
            Terreno.CANONES, Terreno.TERMAL, Terreno.ABISMO, Terreno.LLANURA, Terreno.CRISTAL, Terreno.OSARIO, SENAL };
    boolean o2Infinito;
    final Inventario inv = new Inventario();
    private final Mesh capsula;
    /** the Albatros, the rescue ship wrecked on the outer shelf: a fixed landmark */
    private final Mesh pecio;
    final float pecioX, pecioY, pecioZ;
    private boolean pecioLeido;
    /** the engine room of the Albatros holds a second page */
    private boolean pecioMaquinas;
    private final Mesh superficie;
    private final Mesh oceano;
    private final Mesh olasAbajo;
    static final float VEL_OLA = 1.6f;

    /** height of the swell at a point: two crossing wave trains (same as the mesh) */
    static float ola(float x, float z, float t) {
        float u = x - t * VEL_OLA;
        return j2me.FMath.sin(u * (6.2831855f / 24)) * 0.45f
                + j2me.FMath.sin((u + z) * (6.2831855f / 16)) * 0.22f;
    }

    /**
     * The open sea as a wavy mesh that tiles every 48 m (the wave periods divide it) and
     * spans 144 m; it is scrolled with the swell. abajo: the translucent underside.
     */
    private static Mesh crearOlas(Fog fog, boolean abajo) {
        MB b = new MB();
        b.scale = 1f / 32f;
        b.jitter = abajo ? 14 : 8;
        b.suave = true;
        int n = abajo ? 16 : 30;
        float c = abajo ? 6 : 10;
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                float x0 = i * c, z0 = j * c;
                float h00 = ola(x0, z0, 0), h10 = ola(x0 + c, z0, 0);
                float h01 = ola(x0, z0 + c, 0), h11 = ola(x0 + c, z0 + c, 0);
                int base = abajo ? 0xa8eef6 : 0x1f6c8c;
                int cima = abajo ? 0xe0fcff : 0x4a9cb8;
                int c00 = Terreno.mezcla(base, cima, (h00 + 0.67f) / 1.34f);
                int c10 = Terreno.mezcla(base, cima, (h10 + 0.67f) / 1.34f);
                int c01 = Terreno.mezcla(base, cima, (h01 + 0.67f) / 1.34f);
                int c11 = Terreno.mezcla(base, cima, (h11 + 0.67f) / 1.34f);
                b.triCol(x0, h00, z0, c00, x0, h01, z0 + c, c01, x0 + c, h11, z0 + c, c11);
                b.triCol(x0, h00, z0, c00, x0 + c, h11, z0 + c, c11, x0 + c, h10, z0, c10);
            }
        }
        return abajo ? b.build(fog, 120, true, 0) : b.build(fog);
    }
    /** head above the water: sky and an opaque sea instead of the underwater world */
    boolean fuera;

    // diver
    float px = 0, py = -2.5f, pz = 10;
    float vx, vy, vz;
    float yaw = 150, pitch = -4;
    float o2 = O2_MAX, salud = 100, comida = 75, agua = 85;
    float tiempo;
    int muertes;

    // view direction (updated each frame)
    float fx, fy, fz;
    float lejos = 70;

    // ui state
    static final int JUEGO = 0, PDA = 1, PAUSA = 2, MUERTO = 3, FABRICADOR = 4, LEYENDO = 5, INTERIOR = 6,
            FINAL = 7, BESTIARIO = 8, MAPA = 9, ECO = 10;

    /** the crew's logs, found in the station wreckage (original story) */
    static final String[][] REGISTROS = {
            { T.s(1011),
                    T.s(964),
                    T.s(1177),
                    T.s(827) },
            { T.s(1022),
                    T.s(947),
                    T.s(898),
                    T.s(1137) },
            { T.s(1026),
                    T.s(994),
                    T.s(1157),
                    T.s(1153) },
            { T.s(1027),
                    T.s(961),
                    "que el pulso. No es geología. Es un organismo...",
                    T.s(1187) },
            { T.s(1028),
                    T.s(1089),
                    T.s(1083),
                    T.s(965) },
            { T.s(1029),
                    T.s(1060),
                    T.s(1131),
                    T.s(1098) },
            { T.s(1030), T.s(1096),
                    T.s(1138),
                    T.s(980) },
            { T.s(1031), T.s(962),
                    T.s(1158),
                    T.s(1180) },
            { T.s(1032), T.s(959),
                    T.s(1126),
                    T.s(1186) },
            { T.s(1012), T.s(1005),
                    T.s(1160),
                    T.s(1128) },
            { T.s(1013), T.s(954),
                    T.s(872),
                    T.s(1178) },
            { T.s(1014), T.s(1058),
                    T.s(984) },
            { T.s(1015), T.s(933),
                    T.s(1182),
                    T.s(1127) },
            { T.s(1016), T.s(1059),
                    T.s(988),
                    T.s(1121) },
            { T.s(1017), T.s(883),
                    T.s(1151),
                    T.s(1185) },
            { T.s(1018), T.s(904),
                    T.s(987),
                    T.s(958) },
            { T.s(1019), T.s(893),
                    T.s(1145),
                    T.s(826), T.s(876) },
            { T.s(1020), T.s(995),
                    T.s(1147),
                    T.s(1156) },
            { T.s(1021), T.s(960),
                    T.s(1149),
                    T.s(1181) },
            { T.s(1023), T.s(963),
                    T.s(1136),
                    T.s(897) },
            { T.s(1024), T.s(939),
                    T.s(1134),
                    T.s(1141),
                    T.s(986),
                    T.s(1189) },
            { T.s(1025), T.s(900),
                    T.s(1135),
                    T.s(1057),
                    T.s(1183) } };
    /**
     * Which zone each crew log belongs to. A wreck hands out the first unread log of the zone
     * it lies in, so the story can be found in any order, any wreck can be revisited, and a
     * zone never runs dry while it still has pages left. The Albatros log (-1) is only read
     * inside the wreck itself.
     */
    static final int[] REGISTRO_ZONA = { Terreno.BAJIOS, Terreno.BAJIOS, Terreno.BOSQUE, Terreno.BOSQUE,
            Terreno.PRADERA, Terreno.PRADERA, Terreno.MESETA, Terreno.MESETA, Terreno.CANONES, Terreno.CANONES,
            Terreno.TERMAL, Terreno.TERMAL, Terreno.ABISMO, Terreno.ABISMO, Terreno.LLANURA, Terreno.LLANURA,
            Terreno.CRISTAL, Terreno.CRISTAL, Terreno.OSARIO, Terreno.OSARIO, -1, -1 };

    /** first unread log of that zone, or -1 if it has none left */
    private int registroDeZona(int bio) {
        for (int i = 0; i < REGISTROS.length && i < REGISTRO_ZONA.length; i++) {
            if (REGISTRO_ZONA[i] == bio && mundo.recogidos.get("R" + i) == null) {
                return i;
            }
        }
        return -1;
    }

    /** first unread log anywhere (used when the local zone is exhausted) */
    private int registroSinLeer() {
        for (int i = 0; i < REGISTROS.length && i < REGISTRO_ZONA.length; i++) {
            if (REGISTRO_ZONA[i] != -1 && mundo.recogidos.get("R" + i) == null) {
                return i;
            }
        }
        return -1;
    }

    int leyendo;
    int selFab;
    boolean linterna;
    /** one charge per battery tool: 0 lamp, 1 scanner, 2 welder, 3 thruster, 4 radar, 5 rod */
    final float[] carga = { 100, 100, 100, 100, 100, 100 };
    /** 0..1 radiation dose actually reaching the diver right now, and its warning latch */
    float rad;
    private boolean radAviso;

    /** which charge slot a tool (Inventario.H_*) uses, or -1 if it needs no battery */
    private static int cargaDe(int h) {
        switch (h) {
        case Inventario.H_LINTERNA:
            return 0;
        case Inventario.H_ESCANER:
            return 1;
        case Inventario.H_SOLDADOR:
            return 2;
        case Inventario.H_IMPULSOR:
            return 3;
        case Inventario.H_VARA:
            return 5;
        default:
            return -1;
        }
    }

    /** which charge slot a hand item uses, or -1 */
    private static int cargaDeItem(int e) {
        switch (e) {
        case EQ_LINTERNA:
            return 0;
        case EQ_ESCANER:
            return 1;
        case EQ_SOLDADOR:
            return 2;
        case EQ_IMPULSOR:
            return 3;
        default:
            return -1;
        }
    }

    /** the battery of what is in hand: the right tool first, else the left item */
    private int cargaIdx() {
        int c = cargaDeItem(herr);
        return c >= 0 ? c : cargaDeItem(equipo);
    }
    private final Light foco = new Light();
    private final Transform tf = new Transform();
    int estado = JUEGO;
    int selPda;
    int selPausa;
    /** state to come back to when the pause menu closes (the pod counts) */
    private int estadoAntes = JUEGO;

    /**
     * Test build or public build. The test one (default) keeps the debug options in the pause
     * menu: travel, infinite oxygen, +3 h, free kit and mission skip. The public build is made
     * with PRUEBA=0 ./build.sh, which writes Abisal-Prueba: 0 in the manifest.
     */
    static final boolean PRUEBA;
    static {
        String v = null;
        try {
            v = j2me.VM.getAppProperty("Abisal-Prueba");
        } catch (Throwable e) {
        }
        PRUEBA = v == null || !v.equals("0");
    }

    /** which pause entries are reachable: 0 continue, 1 look mode, 2..6 cheats, 7 quit */
    private static boolean opcionPausa(int i) {
        return PRUEBA || i == 0 || i == 1 || i == 7;
    }
    boolean verDevlog;
    String aviso;
    float avisoT;
    int biomaActual = -1;
    String rotulo;
    float rotuloT;
    final int[] sel = new int[2];
    private final float[] col = new float[3];
    /** how far the giants shoved the diver this frame (turns into a water push) */
    private final float[] emp = new float[3];
    boolean salirAlTitulo;

    // particles (marine snow) relative to the camera
    static final int NP = 24;
    final float[] sx = new float[NP], sy = new float[NP], sz = new float[NP];

    // stats: per-frame time split, averaged over the 10 s log window
    long sumLogica, sum3d, sum2d, sumPresentar;
    int nTiempos;
    long ms3d, ms2d;

    void registrarTiempos(long logica, long presentar) {
        sumLogica += logica;
        sum3d += ms3d;
        sum2d += ms2d;
        sumPresentar += presentar;
        nTiempos++;
        long trabajo = logica + ms3d + ms2d;
        if (trabajo > peorFrame) {
            peorFrame = trabajo;
        }
        if (logica > peorLogica) {
            peorLogica = logica;
        }
        if (trabajo > 33) {
            lentos++;
        }
    }

    long peorFrame, peorLogica;
    int lentos;
    private int gcCuenta0, gcMs0, gcKb0;

    // the interaction prompt scans every prop: refresh it a few times a second only
    private String accionCache;
    private int accionTic;

    // stats
    int fpsCuenta;
    long fpsT0 = System.currentTimeMillis();
    int fps;
    long msFrame;
    float logT;

    Partida() {
        this(false);
    }

    float o2Max() {
        return inv.tiene[Inventario.H_TANQUE2] ? 120 : (inv.tiene[Inventario.H_TANQUE] ? 75 : O2_MAX);
    }

    Partida(boolean continuar) {
        long t0 = System.currentTimeMillis();
        Log.d("nueva partida: preparando escena; " + Log.memoria());
        cam.setPerspective(FOV, (float) Juego.W / Juego.H, 0.25f, 120);
        sol.setMode(Light.DIRECTIONAL);
        sol.setColor(0xfff4e0);
        amb.setMode(Light.AMBIENT);
        amb.setColor(0xa6c2cc);
        fondo.setColorClearEnable(false);
        fog.setMode(Fog.LINEAR);
        ajustarAgua();
        // the hands and tools are a Blender model (assets/modelos/manos.py) with the same
        // measures as the code-built ones, so every arm animation works unchanged. It is the
        // biggest file: loaded first, while the heap is still in one piece (later, after
        // the scenery, the loader's buffer found no hole big enough)
        Mesh[] mm = ModeloM3G.partesPrimerPlano("/modelos/manos.m3g", fog, 14);
        mundo = new Mundo(fog);
        capsula = m3g("capsula", fog) != null ? m3gUltima : Modelos.capsula(fog);
        pecio = m3gPanel("pecio", fog) != null ? m3gUltima : Modelos.pecio(fog);
        // fixed spot on the outer shelf, on the far side from the shallows
        float[] pp = new float[2];
        Terreno.buscarPunto(Terreno.LLANURA, 20, 0.45f, -1000, pp);
        pecioX = pp[0];
        pecioZ = pp[1];
        pecioY = Terreno.altura(pecioX, pecioZ);
        Log.d("pecio Albatros en " + (int) pecioX + "," + (int) pecioY + "," + (int) pecioZ);
        superficie = crearSuperficie(fog);
        oceano = crearOlas(fog, false);
        olasAbajo = crearOlas(fog, true);
        peces = new Peces(fog);
        peces.mundo = null; // set once the world exists (below)
        Mesh[] vp = ModeloM3G.partes("/modelos/remora.m3g", fog, 2, 255, true);
        remoraP = vp != null ? vp : Modelos.remoraPartes(fog);
        vp = ModeloM3G.partes("/modelos/batel.m3g", fog, 2, 255, true);
        batelP = vp != null ? vp : Modelos.batelPartes(fog);
        burbuja = Modelos.burbuja(fog);
        baseMalla = m3gPanel("habitat", fog) != null ? m3gUltima : Modelos.habitat(fog);
        granjaMalla = m3gPanel("modulo_granja", fog) != null ? m3gUltima : Modelos.moduloGranja(fog);
        recargaMalla = m3gPanel("modulo_recarga", fog) != null ? m3gUltima : Modelos.moduloRecarga(fog);
        boyaMalla = m3gPanel("boya_inflada", fog) != null ? m3gUltima : Modelos.boyaInflada(fog);
        ecos = new Ecos(fog);
        balizaCian = Modelos.luzBaliza(0x5ff0ff);
        balizaVerde = Modelos.luzBaliza(COLOR_SENAL);
        postBaliza = m3gPanel("poste_baliza", fog) != null ? m3gUltima : Modelos.postBaliza(fog);
        balizaRoja = Modelos.luzBaliza(0xff4030);
        luzCosecha = Modelos.luzBaliza(0x9aff6a);
        luzRecarga = Modelos.luzBaliza(0xffa040);
        manosM3G = mm != null;
        manoCuchillo = mm != null ? mm[0] : Modelos.manoCuchillo(fog);
        manoLinterna = mm != null ? mm[1] : Modelos.manoLinterna(fog);
        manoBoya = mm != null ? mm[2] : Modelos.manoBoya(fog, true);
        manoDerVacia = mm != null ? mm[4] : Modelos.manoDerVacia(fog);
        manoArpon = mm != null ? mm[5] : Modelos.manoArpon(fog, true);
        manoArponVacio = mm != null ? mm[6] : Modelos.manoArpon(fog, false);
        saeta = mm != null ? mm[13] : Modelos.saetaArpon(fog);
        manoBengala = mm != null ? mm[7] : Modelos.manoBengala(fog);
        manoSoldador = mm != null ? mm[8] : Modelos.manoSoldador(fog);
        manoImpulsorP = mm != null ? new Mesh[] { mm[9], mm[10] } : Modelos.manoImpulsor(fog);
        manoEscaner = mm != null ? mm[11] : Modelos.manoEscaner(fog);
        chispa = Modelos.luzBaliza(0xffe8a0);
        chispaAzul = Modelos.luzBaliza(0x80e0ff);
        manoVara = mm != null ? mm[12] : Modelos.manoVara(fog);
        bengalaLuz = Modelos.luzBaliza(0xff5030);
        luzBengala.setMode(Light.OMNI);
        luzBengala.setColor(0xff7050);
        luzBengala.setIntensity(3.0f);
        // a wide, soft falloff: the light is per vertex and the floor's cells are 4 m, so a
        // tight light left whole triangles dark right next to the flare
        luzBengala.setAttenuation(1, 0.03f, 0.008f);
        luzBengala2.setMode(Light.OMNI);
        luzBengala2.setColor(0xff7050);
        luzBengala2.setAttenuation(1, 0.03f, 0.008f);
        manoVacia = mm != null ? mm[3] : Modelos.manoBoya(fog, false);
        haz = Modelos.hazLinterna(fog);
        haz2 = Modelos.hazLinterna2(fog);
        hazRemora = Modelos.hazRemora(fog);
        depredadores = new Depredadores(fog);
        historia = new Historia(fog);
        Inventario.partida = this;
        historia.lugarPecio(pecioX, pecioY, pecioZ);
        historia.mCaja = mundo.modelos[Mundo.P_CAJA] != null ? mundo.modelos[Mundo.P_CAJA][0] : null;
        Mesh[] mod = ModeloM3G.partes("/modelos/modulo_baliza.m3g", fog, 1, 255, true, Texturas.piedra(), 8f);
        mModulo = mod != null && mod[0] != null ? mod[0] : Modelos.luzBaliza(0xe86a18);
        mBoyaSup = ModeloM3G.partes("/modelos/baliza_superficial.m3g", fog, 3, 255, true, Texturas.piedra(), 8f);
        if (mBoyaSup == null || mBoyaSup[0] == null || mBoyaSup[1] == null || mBoyaSup[2] == null) {
            mBoyaSup = new Mesh[] { Modelos.luzBaliza(0xf07018), Modelos.luzBaliza(0xff3020), Modelos.luzBaliza(0x30a0ff) };
        }
        hostiles = new Hostiles(fog);
        interior = new Capsula(fog);
        peces.mundo = mundo;
        foco.setMode(Light.SPOT);
        foco.setColor(0xfff2d0);
        foco.setIntensity(1.6f);
        foco.setSpotAngle(28);
        foco.setSpotExponent(6);
        foco.setAttenuation(1, 0.02f, 0.0025f);
        Log.d("capsula, superficie y peces listos; vivos " + Log.vivo() + " KB; " + Log.memoria());
        boolean cargada = continuar && Guardado.cargar(this);
        if (equipo == EQ_NADA && inv.tiene[Inventario.H_LINTERNA]) {
            equipo = EQ_LINTERNA; // games from before 0.22: the lamp in the hand, as before
        }
        tutX = px;
        tutZ = pz;
        if (cargada && (inv.tiene[Inventario.H_CUCHILLO] || historia.etapa >= 2)) {
            tutorial = TUTORIAL.length; // a game already under way: no hints
        }
        probarLugar();
        mundo.cargarTodo(px, pz);
        for (int i = 0; i < NP; i++) {
            sx[i] = (Terreno.azar(i, 1, 300) - 0.5f) * 24;
            sy[i] = (Terreno.azar(i, 2, 300) - 0.5f) * 14;
            sz[i] = (Terreno.azar(i, 3, 300) - 0.5f) * 24;
        }
        if (cargada) {
            avisar(T.s(1001) + (1 + (int) (tiempo / 1200)) + ".");
        } else {
            avisar(T.s(886));
        }
        // clear the loading garbage now, behind the loading screen: otherwise the heap starts
        // the game almost full and the first collection is a pause in the middle of play
        System.gc();
        Log.d("partida lista en " + (System.currentTimeMillis() - t0) + " ms");
    }

    /** the underside of the sea surface: a big translucent sheet that follows the camera */
    private static Mesh crearSuperficie(Fog fog) {
        // seen from below: a bright translucent sheet broken into ripples of light
        MB b = new MB();
        b.scale = 1f / 64f;
        b.jitter = 18;
        int n = 8;
        float s = 160;
        float c = 2 * s / n;
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                float x0 = -s + i * c;
                float z0 = -s + j * c;
                b.color = ((i + j) & 1) == 0 ? 0xb8f2fa : 0x8fdcea;
                b.quad(x0, 0, z0, x0, 0, z0 + c, x0 + c, 0, z0 + c, x0 + c, 0, z0);
            }
        }
        return b.build(fog, 170, true, 0);
    }

    /** seen from above: the opaque open sea, hiding everything below it */
    private static Mesh crearOceano(Fog fog) {
        MB b = new MB();
        b.scale = 1f / 32f;
        b.jitter = 10;
        int n = 12;
        float s = 300;
        float c = 2 * s / n;
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                float x0 = -s + i * c;
                float z0 = -s + j * c;
                b.color = ((i * 7 + j * 3) % 3) == 0 ? 0x1f6c8c : 0x24789a;
                b.quad(x0, 0, z0, x0, 0, z0 + c, x0 + c, 0, z0 + c, x0 + c, 0, z0);
            }
        }
        return b.build(fog);
    }

    /** place the habitat module on the floor here (one base; it can be moved) */
    private void colocarBase() {
        if (fuera || enRemora) {
            avisar(T.s(864));
            return;
        }
        float suelo = Terreno.altura(px, pz);
        if (-suelo > 260) {
            avisar(T.s(879));
            return;
        }
        if (px * px + pz * pz < 20 * 20) {
            avisar(T.s(877));
            return;
        }
        inv.cant[Inventario.HABITAT]--;
        if (hayBase) {
            avisar(T.s(837));
        } else {
            avisar(T.s(836));
        }
        hayBase = true;
        baseX = px + fx * 4;
        baseZ = pz + fz * 4;
        baseY = Terreno.altura(baseX, baseZ) - 0.2f;
        Sonido.tocar(Sonido.FABRICAR);
        Log.d("base colocada en " + (int) baseX + "," + (int) baseY + "," + (int) baseZ);
        estado = JUEGO;
    }

    /** base modules: harvest waiting in the algae farm, and its growth timer */
    int cosecha;
    float granjaT;
    static final float CRECER = 150;
    static final int COSECHA_MAX = 6;
    /** module offsets from the habitat centre (x): farm east, recharge room west */
    static final float MOD_DX = 6.6f;

    /** entering the base: harvest the farm, the recharge room heals and fixes the Remora */
    private void alEntrarBase() {
        if (inv.tiene[Inventario.H_GRANJA] && cosecha > 0) {
            int dados = 0;
            while (cosecha > 0) {
                if (!inv.meter((dados & 1) == 0 ? Inventario.BULBO : Inventario.AGUA)) {
                    break;
                }
                cosecha--;
                dados++;
            }
            avisar(dados > 0 ? T.s(928) + dados + T.s(788) : T.s(927));
        }
        if (inv.tiene[Inventario.H_RECARGA]) {
            salud = 100;
            for (int i = 0; i < carga.length; i++) {
                carga[i] = 100; // the recharge room tops up every tool
            }
            float dx = rx - baseX, dz = rz - baseZ;
            if (inv.tiene[Inventario.H_REMORA] && dx * dx + dz * dz < 40 * 40 && rCasco < 100) {
                rCasco = 100;
                rAveriada = false;
                avisar(T.s(1052));
            } else {
                avisar(T.s(1053));
            }
        }
    }

    /** what the base's modules have waiting, for the hatch prompt (rebuilt only on change) */
    private String textoBase() {
        int clave = (inv.tiene[Inventario.H_GRANJA] ? cosecha + 1 : 0) * 2 + (inv.tiene[Inventario.H_RECARGA] ? 1 : 0);
        if (clave != baseClave || baseTexto == null) {
            baseClave = clave;
            StringBuffer sb = new StringBuffer(T.s(1108));
            if (inv.tiene[Inventario.H_GRANJA]) {
                sb.append(cosecha > 0 ? T.s(783) + cosecha + T.s(795) + (cosecha > 1 ? "s" : "") : T.s(782));
            }
            if (inv.tiene[Inventario.H_RECARGA]) {
                sb.append(T.s(785));
            }
            baseTexto = sb.toString();
        }
        return baseTexto;
    }

    private int baseClave = -1;
    private String baseTexto;
    /** the "your base has things waiting" notice is given once per approach */
    private boolean baseAvisada;

    /** approaching the base: say what the farm and the recharge room have for you */
    private void avisoBase() {
        if (!hayBase) {
            return;
        }
        float dx = px - baseX, dz = pz - baseZ;
        float d2 = dx * dx + dz * dz;
        if (d2 > 45 * 45) {
            baseAvisada = false;
            return;
        }
        if (baseAvisada || d2 > 30 * 30) {
            return;
        }
        baseAvisada = true;
        boolean granja = inv.tiene[Inventario.H_GRANJA], recarga = inv.tiene[Inventario.H_RECARGA];
        if (!granja && !recarga) {
            return;
        }
        boolean danado = salud < 100 || (inv.tiene[Inventario.H_REMORA] && rCasco < 100);
        if (granja && cosecha > 0) {
            avisar(T.s(840) + cosecha + T.s(794) + (cosecha > 1 ? "s" : "")
                    + T.s(795) + (cosecha > 1 ? "s" : "") + T.s(815));
        } else if (recarga && danado) {
            avisar(T.s(838));
        } else if (granja) {
            avisar(T.s(839));
        }
    }

    /** at the base's hatch and facing the base */
    boolean entrarBase() {
        return cercaBase() && mirando(baseX, baseY, baseZ, 3.4f);
    }

    boolean cercaBase() {
        if (!hayBase) {
            return false;
        }
        float dx = px - baseX, dz = pz - baseZ, dy = py - baseY;
        return dx * dx + dz * dz < 5.5f * 5.5f && dy > -1 && dy < 7;
    }

    /** the console woke up from sleep: pause the game (the cabin keeps its own state) */
    void alReanudar() {
        Log.d("consola reanudada tras suspension");
        if (estado == JUEGO) {
            estado = PAUSA;
            selPausa = 0;
        }
        avisar(T.s(869));
    }

    private void comer(float c, float a, float sal, String msg) {
        inv.cant[selPda]--;
        comida = Math.min(100, comida + c);
        agua = Math.max(0, Math.min(100, agua + a));
        salud = Math.max(1, Math.min(100, salud + sal));
        avisar(msg);
        Sonido.tocar(Sonido.COMER);
    }

    void abrirPda() {
        tutPda = true;
        estado = PDA;
        Sonido.tocar(Sonido.PDA);
        menuPda = -1; // the cursor stays where you left it
        listarPda();
    }

    void avisar(String s) {
        // a warning repeated every frame (hull, oxygen...) only refreshes the one on screen:
        // no new log line, no Memory Stick write
        if (avisoT > 0 && s.equals(aviso)) {
            avisoT = 4;
            return;
        }
        aviso = s;
        avisoT = 4;
        Log.d("aviso: " + s);
    }

    // ------------------------------------------------------------------ update

    /** seconds until the next safe-moment collection */
    private float gcT = 2;

    /** damage from a creature's charge: it lands after the animation, not on the same frame */
    private float danoPendT;
    private int danoPendCant;
    private String danoPendCausa;

    /** the last update's time step, for animations done while drawing */
    private float dtDibujo = 1 / 30f;

    void actualizar(Entrada in, float dt) {
        dtDibujo = dt;
        // collect while the diver is safe (pod, menus, death screen): out of the swimming frames
        if (estado != JUEGO) {
            gcT -= dt;
            if (gcT <= 0) {
                gcT = 4;
                System.gc();
            }
        }
        if (enCapsula) {
            // inside the pod or the base time goes on: the day turns, hunger and thirst grow
            tiempo += dt;
            o2 = o2Max();
            comida = Math.max(0, comida - HAMBRE * dt);
            agua = Math.max(0, agua - SED * dt);
            if (comida > 20 && agua > 20) {
                // no free healing: medkits and the anemone are the only way back up
                salud = Math.min(100, salud);
            } else if (comida <= 0 || agua <= 0) {
                salud = Math.max(1, salud - 0.6f * dt);
            }
        }
        long t0 = System.currentTimeMillis();
        // the devlog panel (with the fps counter) only exists on the test build
        if (in.pulso(Entrada.DEVLOG) && Log.activo()) {
            verDevlog = !verDevlog;
            Log.d("panel devlog " + (verDevlog ? "abierto" : "cerrado"));
        }
        // START pauses anywhere: in the water, inside the pod, even at the fabricator
        if (in.pulso(Entrada.START) && (estado == JUEGO || estado == INTERIOR || estado == FABRICADOR)) {
            estadoAntes = estado;
            estado = PAUSA;
            selPausa = 0;
            Sonido.pararTodo();
            return;
        }
        if (estado == FABRICADOR) {
            actualizarFabricador(in);
            return;
        }
        if (estado == INTERIOR) {
            o2 = o2Max();
            interior.actualizar(this, in, dt);
            return;
        }
        if (estado == FINAL) {
            if (historia.eligiendo) {
                // the choice at the Petrel: board it, or stay
                if (in.pulso(Entrada.X)) {
                    historia.elegir(this, true);
                } else if (in.pulso(Entrada.CIRCULO)) {
                    historia.elegir(this, false);
                }
                return;
            }
            if (in.pulso(Entrada.X)) {
                estado = JUEGO;
            }
            return;
        }
        if (estado == LEYENDO) {
            int n = registrosLeidos();
            if (in.pulso(Entrada.X) || in.pulso(Entrada.CIRCULO) || in.pulso(Entrada.TRIANGULO)) {
                estado = enCapsula ? INTERIOR : JUEGO;
            } else if (in.pulso(Entrada.DER) && n > 0) {
                leyendo = otroRegistro(leyendo, 1);
            } else if (in.pulso(Entrada.IZQ) && n > 0) {
                leyendo = otroRegistro(leyendo, -1);
            }
            return;
        }
        if (estado == PDA) {
            actualizarPda(in);
            return;
        }
        if (estado == BESTIARIO) {
            if (!bestiario.actualizar(in)) {
                bestiario.soltarMini();
                estado = PDA;
            }
            return;
        }
        if (estado == MAPA) {
            if (!mapa.actualizar(in)) {
                estado = PDA;
            }
            return;
        }
        if (estado == ECO) {
            if (in.pulso(Entrada.X) || in.pulso(Entrada.CIRCULO) || in.pulso(Entrada.CUADRADO)) {
                estado = JUEGO;
            }
            return;
        }
        if (estado == PAUSA) {
            actualizarPausa(in);
            return;
        }
        if (estado == MUERTO) {
            if (in.pulso(Entrada.X)) {
                reaparecer();
            }
            return;
        }
        if (cine > 0) {
            actualizarCine(dt);
            return;
        }
        if (in.pulso(Entrada.START)) {
            estado = PAUSA;
            selPausa = 0;
            Sonido.pararTodo(); // silence the world while the menu is up
            return;
        }
        if (in.pulso(Entrada.TRIANGULO)) {
            abrirPda();
            return;
        }
        historia.actualizar(this);
        actualizarTutorial();
        if (!enCapsula) {
            avisoAmenaza(dt);
        }
        depredadores.mediosLibres = historia.mediosLibres();
        if (pruebaEscena && tiempoPrueba++ > 300) {
            pruebaEscena = false;
            Log.d("prueba: [] en el punto -> " + historia.interactuar(this));
            return;
        }
        if (pruebaBestiario) {
            pruebaBestiario = false;
            estado = BESTIARIO;
            return;
        }
        if (pruebaBaliza) {
            // test (BALIZA=1): at the surface over the crest, the launch scene straight away
            pruebaBaliza = false;
            historia.etapa = 5;
            px = historia.lanzaX;
            pz = historia.lanzaZ;
            py = 0;
            fuera = true;
            empezarCine(CINE_BALIZA);
            return;
        }
        if (pruebaCueva == 1) {
            // test (CUEVA=1): in front of the nearest cave's mouth, looking in
            float[] cv = new float[5];
            if (mundo.cuevaCercana(px, pz, 400, cv)) {
                float ro = cv[3] * j2me.FMath.RAD;
                float mx = j2me.FMath.sin(ro), mz = j2me.FMath.cos(ro);
                // CUEVA=2: from inside, at the back, facing the way out
                float k = pruebaCuevaDentro ? -1.2f : 9;
                px = cv[0] + mx * k * cv[4];
                pz = cv[2] + mz * k * cv[4];
                py = Math.min(-2, Terreno.alturaMalla(px, pz) + 1.2f);
                yaw = j2me.FMath.atan2(mx, mz) * 57.29578f + (pruebaCuevaDentro ? 180 : 0);
                pitch = -6;
                pruebaCueva = 2;
                Log.d("prueba: delante de una cueva en " + (int) cv[0] + "," + (int) cv[2] + " rot " + (int) cv[3]);
            }
        }
        if (cineRemoraPend && !enCapsula && !enRemora && inv.tiene[Inventario.H_REMORA]) {
            cineRemoraPend = false;
            empezarCine(CINE_REMORA);
            return;
        }
        if (historia.duelo == 1 && !fuera && !enRemora && !enCapsula && py < -3) {
            // the module is in the bag: a little way from the container the fight begins
            float ox = px - historia.lx[0], oz = pz - historia.lz[0];
            if (ox * ox + oz * oz > 16 * 16) {
                empezarCine(CINE_DUELO);
                return;
            }
        }
        if (interior.botiquinT > 0) {
            interior.botiquinT -= dt;
        }
        tiempo += dt;
        // look: analog stick, or the d-pad in "cruceta" mode (for a broken stick)
        float lx = in.ax;
        float ly = in.ay;
        if (Opciones.cruceta) {
            lx = (in.tiene(Entrada.DER) ? 0.8f : 0) - (in.tiene(Entrada.IZQ) ? 0.8f : 0);
            ly = (in.tiene(Entrada.ABAJO) ? 0.8f : 0) - (in.tiene(Entrada.ARRIBA) ? 0.8f : 0);
        }
        if (enRemora) {
            // a vehicle: the turn rate builds up and dies down, and the hull rolls into turns
            giroVel += (-lx * 55 - giroVel) * Math.min(1, dt * 2.2f);
            yaw += giroVel * dt;
            pitch -= ly * 40 * dt;
            alabeo += (giroVel * 0.25f - alabeo) * Math.min(1, dt * 3);
        } else {
            giroVel = 0;
            alabeo = 0;
            if (intox > 0) {
                // food poisoning: the world spins the wrong way
                lx = -lx;
                ly = -ly;
            }
            yaw -= lx * 110 * dt;
            pitch -= ly * 80 * dt;
        }
        if (pitch > 80) {
            pitch = 80;
        }
        if (pitch < -80) {
            pitch = -80;
        }
        // tutorial assist (gentle, never blocks input): if you wander off with no look input,
        // the view eases towards the ore you still need so you can see where to go
        if (tutorial == 1 && historia.etapa < 2 && Math.abs(lx) < 0.15f && Math.abs(ly) < 0.15f && !enRemora) {
            boolean faltaCuarzo = inv.cant[Inventario.CUARZO] == 0;
            if (faltaCuarzo || inv.cant[Inventario.TITANIO] == 0) {
                float tx = faltaCuarzo ? Mundo.INICIO_X[0] : Mundo.INICIO_X[1];
                float tz = faltaCuarzo ? Mundo.INICIO_Z[0] : Mundo.INICIO_Z[1];
                float dx = tx - px, dz = tz - pz;
                float d2 = dx * dx + dz * dz;
                if (d2 > 18 * 18) {
                    float rumboObj = j2me.FMath.atan2(-dx, -dz) * 57.29578f;
                    float dif = Peces.angulo(rumboObj - yaw);
                    yaw += Math.max(-28 * dt, Math.min(28 * dt, dif));
                    float dh = j2me.FMath.sqrt(d2);
                    float objPitch = j2me.FMath.atan2(Terreno.altura(tx, tz) - py, Math.max(1, dh)) * 57.29578f;
                    pitch += Math.max(-18 * dt, Math.min(18 * dt, objPitch - pitch));
                    if (pitch > 80) {
                        pitch = 80;
                    }
                    if (pitch < -80) {
                        pitch = -80;
                    }
                }
            }
        }
        float cy = j2me.FMath.cos(yaw * j2me.FMath.RAD);
        float syw = j2me.FMath.sin(yaw * j2me.FMath.RAD);
        float cp = j2me.FMath.cos(pitch * j2me.FMath.RAD);
        float sp = j2me.FMath.sin(pitch * j2me.FMath.RAD);
        fx = -syw * cp;
        fy = sp;
        fz = -cy * cp;
        // swim: X / up = forward along the view, circle / down = back, left/right = strafe,
        // R = up, L = down
        float ax = 0, ay = 0, az = 0;
        float aletas = enRemora && motorCortado > 0 ? 0 : enRemora
                ? REMORA_VEL / VEL * (inv.tiene[Inventario.H_TURBO] ? 1.2f : 1)
                        * (inv.tiene[Inventario.H_BATEL] ? 0.85f : 1) // the Batel is heavier: slower than the Remora
                : (inv.tiene[Inventario.H_ALETAS] ? 1.15f : 1f) * (agil > 0 ? 1.25f : 1f);
        boolean cr = Opciones.cruceta;
        // you swim where you look: X only (up/down by looking up/down, like the original)
        float adelante = aletas * (in.tiene(Entrada.X) ? 1 : 0) * (aturdido > 0 ? 0.3f : 1);
        // the swimming strokes: a soft whoosh of water every stroke
        if (adelante > 0 && !enRemora && !fuera && py < -1.5f) {
            brazadaT -= dt;
            if (brazadaT <= 0) {
                brazadaT = 1.05f;
                // (no stroke sound for now: the user will provide one)
            }
        } else {
            brazadaT = 0.3f;
        }
        // the propeller loop follows the throttle: released X = silent, at once
        marchaRemora = enRemora && in.tiene(Entrada.X);
        ax += fx * adelante * VEL;
        ay += fy * adelante * VEL;
        az += fz * adelante * VEL;
        if (impulsando) {
            // the hand thruster pulls you along the view, faster than the fins (but not a blur)
            ax = fx * VEL * 2.2f;
            ay = fy * VEL * 2.2f;
            az = fz * VEL * 2.2f;
        }
        float lado = cr || enRemora ? 0 : (in.tiene(Entrada.DER) ? 1 : 0) - (in.tiene(Entrada.IZQ) ? 1 : 0);
        ax += cy * lado * VEL_LATERAL;
        az += -syw * lado * VEL_LATERAL;

        // the electric rod locks you in place: no swimming until the next discharge is ready
        if (varaT > 0 && arma == ARMA_VARA && armaEnMano()) {
            ax = ay = az = 0;
        }
        // water: velocity eases towards the target (inertia), then drifts to a stop
        // the sub is heavier: slower to get going and to stop
        if (boya > 0 && !enRemora) {
            ay = 9; // the inflated buoy hauls the diver up
        }
        float k = Math.min(1, dt * (enRemora ? 1.0f : 2.5f));
        vx += (ax - vx) * k;
        vy += (ay - vy) * k;
        vz += (az - vz) * k;
        float viejoX = px, viejoZ = pz;
        px += vx * dt;
        py += vy * dt;
        pz += vz * dt;
        // collisions: sea floor, the surface and the capsule hull
        float alzado = enRemora ? 1.5f : 0.9f;
        float suelo = Terreno.alturaMalla(px, pz) + alzado;
        if (!fuera && py < suelo) {
            // a cliff face or a rock step (floor rising steeper than ~50 degrees): it stops
            // the swim like a wall, sliding along it when possible, instead of lifting the
            // diver or the sub up its face in one go
            float viejoSuelo = Terreno.alturaMalla(viejoX, viejoZ) + alzado;
            float mx = px - viejoX, mz = pz - viejoZ;
            float lim = 0.05f + j2me.FMath.sqrt(mx * mx + mz * mz) * 1.2f;
            if (suelo - viejoSuelo > lim) {
                float sx = Terreno.alturaMalla(px, viejoZ) + alzado;
                float sz = Terreno.alturaMalla(viejoX, pz) + alzado;
                if (sx - viejoSuelo <= Math.abs(mx) * 1.2f + 0.05f) {
                    pz = viejoZ;
                    vz = 0;
                    suelo = sx;
                } else if (sz - viejoSuelo <= Math.abs(mz) * 1.2f + 0.05f) {
                    px = viejoX;
                    vx = 0;
                    suelo = sz;
                } else {
                    px = viejoX;
                    pz = viejoZ;
                    vx = vz = 0;
                    suelo = viejoSuelo;
                }
            }
        }
        if (enRemora) {
            // the sub is ~5 m long: keep its nose and tail out of the slopes too
            float hx = -j2me.FMath.sin(yaw * j2me.FMath.RAD) * 2.4f;
            float hz = -j2me.FMath.cos(yaw * j2me.FMath.RAD) * 2.4f;
            float extremos = Math.max(Terreno.altura(px + hx, pz + hz), Terreno.altura(px - hx, pz - hz)) + 0.9f;
            if (extremos - py > 0.3f && (px != viejoX || pz != viejoZ)) {
                // the nose has met a wall: stop there instead of being hoisted up it
                float antes = Math.max(Terreno.altura(viejoX + hx, viejoZ + hz), Terreno.altura(viejoX - hx, viejoZ - hz)) + 0.9f;
                if (extremos > antes + 0.02f) {
                    px = viejoX;
                    pz = viejoZ;
                    vx = vz = 0;
                    extremos = antes;
                    suelo = Terreno.alturaMalla(px, pz) + alzado;
                }
            }
            if (extremos > py) {
                // turning against a slope: lift at the sub's climbing pace, not in one jump
                suelo = Math.max(suelo, Math.min(extremos, py + 3 * dt));
            }
        }
        if (py < suelo) {
            py = suelo;
            if (vy < 0) {
                vy = 0;
            }
        }
        // The surface has two clear states and nothing in between, so the camera is never
        // a few centimetres from the water plane (on real hardware the surface triangles
        // then pass right through the eye):
        //  - under water the camera stays at or below -0.7 m; rising past it (not diving)
        //    jumps to the surface;
        //  - at the surface the head is at +0.5 m; L, or swimming steeply downwards, dives
        //    straight back to -0.8 m.
        if (fuera) {
            boolean bucear = ay < -1.5f;
            if (bucear) {
                fuera = false;
                py = -0.8f;
                vy = -1;
                transicion("bajo el agua");
            } else {
                // ride the swell
                py = 0.5f + ola(px, pz, tiempo);
                vy = 0;
            }
        } else if (py > -0.7f) {
            boolean subir = ay >= -0.3f;
            if (subir) {
                fuera = true;
                py = 0.5f;
                vy = 0;
                transicion("cabeza fuera del agua");
            } else {
                py = -0.7f;
                if (vy > 0) {
                    vy = 0;
                }
            }
        }
        float cdx = px;
        float cdz = pz;
        float cd = j2me.FMath.sqrt(cdx * cdx + cdz * cdz);
        // the pod's hull ends about 0.4 m under the surface: the solid part follows it (it used
        // to reach 2.6 m down, an invisible wall when swimming under the pod), and its lower
        // half curves in, so it is narrower there
        float fondoCap = enRemora ? -1.7f : -0.95f;
        float rCap = py < -0.2f ? (enRemora ? 3.5f : 2.5f) : (enRemora ? 4.4f : 3.0f);
        if (cd < rCap && py > fondoCap && cd > 0.01f) {
            px = cdx / cd * rCap;
            pz = cdz / cd * rCap;
        }
        // the parked Remora is solid for the diver: a capsule along its 5 m hull, so the
        // camera never gets inside the nose or the tail
        if (!enRemora && inv.tiene[Inventario.H_REMORA]) {
            float hr = rRumbo * j2me.FMath.RAD;
            float nx = -j2me.FMath.sin(hr), nz = -j2me.FMath.cos(hr); // its nose direction
            float ox = px - rx, oy = py - ry, oz = pz - rz;
            float tq = Math.max(-2.3f, Math.min(2.3f, ox * nx + oz * nz));
            float qx = rx + nx * tq, qz = rz + nz * tq;
            float dx = px - qx, dy = oy, dz = pz - qz;
            float d2 = dx * dx + dy * dy + dz * dz;
            float rr = 1.0f + 0.75f;
            if (d2 < rr * rr && d2 > 1e-4f) {
                float d = j2me.FMath.sqrt(d2);
                px = qx + dx / d * rr;
                py = ry + dy / d * rr;
                pz = qz + dz / d * rr;
                if (dy > 0 && vy < 0) {
                    vy = 0;
                }
            }
            // the two side thruster pods stick out 1.6 m: short capsules of their own
            for (int ld = -1; ld <= 1; ld += 2) {
                float cx = rx - nz * 1.35f * ld - nx * 0.3f, cz = rz + nx * 1.35f * ld - nz * 0.3f;
                float qx2 = px - cx, qz2 = pz - cz;
                float tp = Math.max(-0.9f, Math.min(0.9f, qx2 * nx + qz2 * nz));
                float sx = cx + nx * tp, sz = cz + nz * tp;
                float ex = px - sx, ey = py - (ry - 0.1f), ez = pz - sz;
                float e2 = ex * ex + ey * ey + ez * ez;
                float re = 0.35f + 0.75f;
                if (e2 < re * re && e2 > 1e-4f) {
                    float d = j2me.FMath.sqrt(e2);
                    px = sx + ex / d * re;
                    py = ry - 0.1f + ey / d * re;
                    pz = sz + ez / d * re;
                }
            }
        }
        col[0] = px;
        col[1] = py;
        col[2] = pz;
        // the Remora is ~5 m long: it does not fit into caves or tunnels
        mundo.empujar(col, enRemora ? 1.8f : 0.7f);
        historia.empujar(col, enRemora ? 1.8f : 0.7f);
        depredadores.empujarErrante(col, enRemora ? 1.8f : 0.7f);
        if (hayBase) {
            // the habitat: a cylinder 6 m across and 4.8 m tall
            float r = 3.1f + (enRemora ? 1.8f : 0.6f);
            float dx = col[0] - baseX, dz = col[2] - baseZ;
            float top = baseY + 4.8f;
            float d2 = dx * dx + dz * dz;
            if (col[1] < top && d2 < r * r && d2 > 1e-4f) {
                float d = j2me.FMath.sqrt(d2);
                if (top - col[1] < r - d) {
                    col[1] = top;
                } else {
                    col[0] = baseX + dx / d * r;
                    col[2] = baseZ + dz / d * r;
                }
            }
            // the modules: smaller cylinders on each side
            for (int m = 0; m < 2; m++) {
                if (!inv.tiene[m == 0 ? Inventario.H_GRANJA : Inventario.H_RECARGA]) {
                    continue;
                }
                float mx = baseX + (m == 0 ? MOD_DX : -MOD_DX);
                float rm = 2.2f + (enRemora ? 1.8f : 0.6f);
                float ex = col[0] - mx, ez = col[2] - baseZ;
                float tm = baseY + 3.2f;
                float e2 = ex * ex + ez * ez;
                if (col[1] < tm && e2 < rm * rm && e2 > 1e-4f) {
                    float d = j2me.FMath.sqrt(e2);
                    if (tm - col[1] < rm - d) {
                        col[1] = tm;
                    } else {
                        col[0] = mx + ex / d * rm;
                        col[2] = baseZ + ez / d * rm;
                    }
                }
            }
        }
        emp[0] = emp[1] = emp[2] = 0;
        depredadores.empujarCriaturas(col, enRemora ? 1.8f : 0.5f, emp, enRemora);
        hostiles.empujar(col, enRemora ? 1.8f : 0.5f);
        peces.empujar(col, enRemora ? 1.8f : 0.5f, vx, vz, enRemora);
        // a giant hitting you is felt: the shove becomes a push through the water
        if (emp[0] * emp[0] + emp[2] * emp[2] > 1e-4f) {
            float kk = enRemora ? 2.2f : 3.0f;
            vx += Math.max(-7, Math.min(7, emp[0] * kk));
            vz += Math.max(-7, Math.min(7, emp[2] * kk));
            if (emp[1] > 0.01f) {
                vy += Math.min(4, emp[1] * kk * 0.5f);
            }
        }
        // the Albatros hull is solid: you enter through the torn gash, the plates stop you.
        // It only ever pushes OUT of the shell, so it can never trap you inside.
        float adx = col[0] - pecioX, adz = col[2] - pecioZ;
        if (adx * adx + adz * adz < 50 * 50) {
            float pca = j2me.FMath.cos(35 * j2me.FMath.RAD), psa = j2me.FMath.sin(35 * j2me.FMath.RAD);
            float shx = adx * pca - adz * psa;
            float shz = adx * psa + adz * pca;
            float shy = col[1] - pecioY;
            float prad = j2me.FMath.sqrt(shx * shx + shy * shy);
            if (prad > 0.4f && prad < 6.1f && Math.abs(shz) > 7f && Math.abs(shz) < 28f) {
                // out radially (across the hull) only: the position along the hull stays put
                // (it used to be scaled too, and threw the diver 15 m towards the bow)
                float rk = 6.15f / prad;
                col[0] = pecioX + shx * rk * pca + shz * psa;
                col[1] = pecioY + shy * rk;
                col[2] = pecioZ - shx * rk * psa + shz * pca;
            }
        }
        if (adx * adx + adz * adz < 40 * 40) {
            // the bridge deckhouse: hollow, entered by its back door (pecio.py PX0..PZ1)
            float[] c = PUENTE_CAJAS;
            for (int kp = 0; kp < c.length; kp += 6) {
                cajaPecio(col, c[kp], c[kp + 1], c[kp + 2], c[kp + 3], c[kp + 4], c[kp + 5], enRemora ? 1.8f : 0.45f);
            }
        }
        px = col[0];
        pz = col[2];
        if (col[1] > py) {
            // resting on top of a rock or wreck: stop sinking into it instead of sliding off
            py = col[1];
            if (vy < 0) {
                vy = 0;
            }
        } else if (col[1] < py) {
            // a cave or tunnel roof from inside
            py = col[1];
            if (vy > 0) {
                vy = 0;
            }
        }
        // never end up below the sea floor: a cave/tunnel push must not sink the diver
        float sueloFinal = Terreno.alturaMalla(px, pz) + (enRemora ? 1.5f : 0.9f);
        if (py < sueloFinal) {
            py = sueloFinal;
            if (vy < 0) {
                vy = 0;
            }
        }
        supervivencia(dt);
        radiacion(dt);
        entradaZona(dt);
        if (-py > maxProf) {
            maxProf = -py;
        }
        if (inv.tiene[Inventario.H_REMORA] && rx == 6 && rz == 7 && !enRemora && ry == -2.5f) {
            ry = Math.max(-4, Terreno.altura(rx, rz) + 2);
        }
        // world streaming and life
        mundo.actualizar(px, pz);
        // autosave every 5 minutes, never in danger (low air or health)
        autoT += dt;
        if (autoT > 300 && estado == JUEGO && o2 > 15 && salud > 30) {
            autoT = 0;
            if (Guardado.guardar(this)) {
                avisar(T.s(1002));
            }
        }
        // the propeller loop follows the throttle, not the hull's inertia: releasing X cuts it
        if (enRemora) {
            if (marchaRemora && !humRemora) {
                Sonido.remoraGoEmpezar();
                humRemora = true;
            } else if (!marchaRemora && humRemora) {
                Sonido.remoraGoParar();
                humRemora = false;
            }
        } else if (humRemora) {
            Sonido.remoraGoParar();
            humRemora = false;
        }
        // each battery tool drains its own charge (slowly: a charge lasts a long dive)
        if (equipo == EQ_LINTERNA && linterna) {
            // ~14 min of light; the upgrade ~21 min
            carga[0] = Math.max(0, carga[0] - (inv.tiene[Inventario.H_LINTERNA2] ? 0.08f : 0.12f) * dt * pilas());
            if (carga[0] <= 0) {
                linterna = false;
                avisar(T.s(841));
            }
        }
        if (herr == EQ_ESCANER && escObjetivo >= 0 && escProgreso > 0) {
            carga[1] = Math.max(0, carga[1] - 0.45f * dt * pilas());
        }
        if (herr == EQ_SOLDADOR && chispaT > 0) {
            carga[2] = Math.max(0, carga[2] - 0.3f * dt * pilas());
        }
        if (herr == EQ_IMPULSOR && impulsando) {
            carga[3] = Math.max(0, carga[3] - 0.3f * dt * pilas());
        }
        mundo.prepararCerca(px, pz);
        mapa.marcar(px, pz);
        mapa.preparar();
        peces.amenaza(depredadores.amenazaGrande(amPos), amPos[0], amPos[1], amPos[2]);
        peces.actualizar(dt, px, py, pz);
        depredadores.actualizar(dt, this);
        Peces.noche = luzDia() < 0.3f;
        hostiles.actualizar(dt, this);
        if (veneno > 0) {
            veneno -= dt;
            salud -= 2 * dt;

        }
        if (aturdido > 0) {
            aturdido -= dt;
        }
        if (quemado > 0) {
            quemado -= dt;
            salud -= 1.5f * dt;
        }
        if (tinta > 0) {
            tinta -= dt;
        }
        if (sangrado > 0) {
            sangrado -= dt;
            // a bandage does not close the wound, it slows the bleeding right down
            salud -= (vendaT > 0 ? 0.25f : 1.2f) * dt;
        }
        if (vendaT > 0) {
            vendaT -= dt;
        }
        if (vehiculoT > 0) {
            vehiculoT -= dt;
        }
        if (corrosion > 0) {
            corrosion -= dt;
            if (!enRemora && !fuera && !o2Infinito) {
                o2 = Math.max(0, o2 - 1.2f * dt); // the acid ate through the suit: air leaks
            }
        }
        if (intox > 0) {
            intox -= dt;
            mareo = Math.max(mareo, 1.5f);
        }
        if (agil > 0) {
            agil -= dt;
        }
        if (pulmones > 0) {
            pulmones -= dt;
        }
        if (crudos > 0) {
            crudosT += dt;
            if (crudosT > 120) {
                crudosT = 0;
                crudos--;
            }
        }
        if (ceguera > 0) {
            ceguera -= dt;
        }
        if (vision > 0) {
            vision -= dt;
        }
        if (mareo > 0) {
            mareo -= dt;
        }
        if (boya > 0) {
            boya -= dt;
            if (fuera) {
                boya = 0;
            }
        }
        if (bordoT > 0) {
            bordoT -= dt;
        }
        avisoBase();
        // the algae farm grows on its own, also while you are away or in the cabin
        if (hayBase && inv.tiene[Inventario.H_GRANJA] && cosecha < COSECHA_MAX) {
            granjaT += dt;
            if (granjaT >= CRECER) {
                granjaT = 0;
                cosecha++;
            }
        }
        if (golpeT > 0) {
            golpeT -= dt;
        }
        if (tajo > 0) {
            tajo -= dt;
            // the strike lands at 55% of the swing (end of the downward chop)
            if (golpePendiente && (TAJO - tajo) / TAJO >= 0.55f) {
                golpePendiente = false;
                ejecutarGolpe();
            }
        }
        // biome banner
        int bio = Terreno.bioma(px, pz);
        if (bio != biomaActual) {
            biomaActual = bio;
            rotulo = Mundo.nombreBioma(bio);
            rotuloT = 3;
            Log.d("entrando en bioma: " + rotulo + " (prof " + (int) -py + " m)");
        }
        // interaction
        if (in.pulso(Entrada.CUADRADO)) {
            interactuar();
        }
        // R on foot: attack with the right hand (aboard, R fires the vehicle's weapon)
        if (!enRemora && (herr == EQ_NADA || hostiles.lapaPegada()) && in.pulso(Entrada.R)) {
            atacar();
        }
        // hot vents: their plume scalds a diver (the Remora's hull shrugs it off)
        mundo.reloj = tiempo;
        if (calorT > 0) {
            calorT -= dt;
        }
        if (!enRemora && calorT <= 0 && (bio == Terreno.TERMAL) && mundo.cercaFumarola(px, py, pz)) {
            calorT = 0.8f;
            danar(6, T.s(1080));
        }
        // the reef wanderer's parasites nip whoever gets right next to them
        if (!enRemora && calorT <= 0 && depredadores.parasitoCerca(px, py, pz)) {
            calorT = 3;
            danar(4, T.s(1076));
        }
        // a spark ray: a shock that leaves you dizzy
        if (!enRemora && calorT <= 0 && peces.tocaRaya(px, py, pz)) {
            calorT = 2;
            aturdir(2);
            danar(4, T.s(1073));
        }
        // an inflated puffer urchin pricks whoever touches it
        if (!enRemora && calorT <= 0 && peces.pinchaErizo(px, py, pz)) {
            calorT = 1.2f;
            danar(5, T.s(1078));
        }
        // stinging thorns (checked a few times a second: it scans the props)
        if (!enRemora && calorT <= 0 && ((int) (tiempo * 10) & 1) == 0 && mundo.cercaEspino(px, py, pz)) {
            calorT = 0.9f;
            danar(5, T.s(1077));
        }
        // a living anemone: rest against it and its polyps slowly close your wounds
        if (curarT > 0) {
            curarT -= dt;
        }
        if (!enRemora && salud < 100 && curarT <= 0 && ((int) (tiempo * 10) & 1) == 0 && mundo.cercaAnemona(px, py, pz)) {
            curarT = 2.0f;
            salud = Math.min(100, salud + 4);
        }
        // the Heartbeat: near the Mother you hear it and the water trembles
        if (historia.latidoCerca(px, pz) && !fuera) {
            latidoT -= dt;
            if (latidoT <= 0) {
                latidoT = 3.2f;
                Sonido.tocar(Sonido.LATIDO);
            }
        }
        // the whole crater is alive: a deep thump, faint in the shallows and loud near the source
        if (!fuera) {
            latidoGlobalT -= dt;
            if (latidoGlobalT <= 0) {
                float cerca = historia.cercaniaLatido(px, pz);
                latidoCercaK = cerca;
                latidoGlobalT = 50 - cerca * 35; // more often the closer you are
                sismoT = 0.25f + cerca * 1.5f; // longer the closer you are
                Sonido.tocar(Sonido.LATIDO, (int) (8 + cerca * 84)); // barely there far, loud near
            }
        }
        // the Remora's weapon: R fires an electric defence pulse (8 s to recharge)
        if (pulsoCarga > 0) {
            pulsoCarga -= dt;
        }
        if (destello > 0) {
            destello -= dt;
        }
        if (alarmaT > 0) {
            alarmaT -= dt;
        }
        // the Remora's sonar pings every few seconds while you drive it; each ping throws two
        // expanding rings so you can see the pulse leave the hull
        if (enRemora && !fuera) {
            sonarT -= dt;
            if (sonarT <= 0) {
                sonarT = 6;
                sonarPulsoT = 1.6f;
                Sonido.tocar(Sonido.SONAR);
            }
        }
        if (sonarPulsoT > 0) {
            sonarPulsoT -= dt;
        }
        if (pulsoT > 0) {
            pulsoT -= dt;
        }
        if (danoPendT > 0) {
            danoPendT -= dt;
            if (danoPendT <= 0 && danoPendCant > 0) {
                danar(danoPendCant, danoPendCausa);
                Sonido.tocar(Sonido.GOLPE);
                danoPendCant = 0;
            }
        }
        usarEquipo(in, dt);
        actualizarBengalas(dt);
        if (chispaT > 0) {
            chispaT -= dt;
        }
        if (varaT > 0) {
            varaT -= dt;
        }
        if (descargaT > 0) {
            descargaT -= dt;
        }
        // keep the weapon slot on something you actually have
        if (!armaEnMano()) {
            arma = inv.tiene[Inventario.H_CUCHILLO] ? ARMA_CUCHILLO
                    : (inv.tiene[Inventario.H_VARA] ? ARMA_VARA : (inv.tiene[Inventario.H_ARPON] ? ARMA_ARPON : arma));
        }
        actualizarArpon(dt);
        if (enRemora && in.pulso(Entrada.R)) {
            boolean bat = inv.tiene[Inventario.H_BATEL];
            if (pulsoCarga > 0) {
                avisar(bat ? T.s(1041) : T.s(991));
            } else {
                disparoOnda(bat);
            }
        }
        actualizarOnda(dt);
        if (avisoT > 0) {
            avisoT -= dt;
        }
        if (rotuloT > 0) {
            rotuloT -= dt;
        }
        // periodic devlog line
        logT += dt;
        if (logT >= 10) {
            logT = 0;
            // one devlog call for the whole block: a single write instead of three
            int gcN = j2me.Pad.gcInfo(0), gcMs = j2me.Pad.gcInfo(1), gcMax = j2me.Pad.gcInfo(2),
                    gcKb = j2me.Pad.gcInfo(3);
            StringBuffer sb = new StringBuffer(400);
            sb.append("estado: fps ").append(fps).append(", pos ").append((int) px).append(',').append((int) py)
                    .append(',').append((int) pz).append(", ").append(Mundo.nombreBioma(bio)).append(", trozos ")
                    .append(mundo.nChunks).append(", tris ").append(mundo.trisDibujados).append(", objetos ")
                    .append(mundo.propsDibujados).append(", peces ").append(peces.dibujados).append(", O2 ")
                    .append((int) o2).append(", ").append(Log.memoria());
            if (nTiempos > 0) {
                sb.append("\n    tiempos por frame (ms): logica ").append(sumLogica / nTiempos).append(", 3D ")
                        .append(sum3d / nTiempos).append(", 2D ").append(sum2d / nTiempos)
                        .append(", esperar GPU+vsync ").append(sumPresentar / nTiempos)
                        .append(", trozos construidos ").append(mundo.construidos);
            }
            sb.append("\n    picos: peor frame ").append(peorFrame).append(" ms (logica ").append(peorLogica)
                    .append("), frames lentos ").append(lentos).append("; gc ").append(gcN - gcCuenta0)
                    .append(" veces, ").append(gcMs - gcMs0).append(" ms, pausa max ").append(gcMax)
                    .append(" ms, asignado ").append(gcKb - gcKb0).append(" KB");
            sb.append("\n    trozos, pasó más largo por fase (ms): alturas ").append(mundo.pasoMax[0])
                    .append(", malla ").append(mundo.pasoMax[1]).append(", subir ").append(mundo.pasoMax[2])
                    .append(", objetos ").append(mundo.pasoMax[3]).append(" | subir:");
            for (int q = 0; q < 6; q++) {
                sb.append(' ').append(MB.tPaso[q]);
                MB.tPaso[q] = 0;
            }
            for (int q = 0; q < 4; q++) {
                mundo.pasoMax[q] = 0;
            }
            Log.d(sb.toString());
            gcCuenta0 = gcN;
            gcMs0 = gcMs;
            gcKb0 = gcKb;
            peorFrame = peorLogica = 0;
            lentos = 0;
            sumLogica = sum3d = sum2d = sumPresentar = 0;
            nTiempos = 0;
        }
        msFrame = System.currentTimeMillis() - t0;
    }

    /**
     * Radiation: the thermal field and the deep trench irradiate you. A suit filters most of
     * it, the Remora hull helps a little, its plating almost all. Unshielded it drains health.
     */
    /** the zone the diver is in, and how long it has been there (borders are crossed back and forth) */
    private int zonaVista = -1, zonaCand = -1;
    private float brazadaT;
    private float zonaT;
    private final boolean[] zonaConocida = new boolean[12];

    /** entering a zone: its name with a sound, and the first time a line about its dangers */
    private void entradaZona(float dt) {
        if (enCapsula || fuera) {
            return;
        }
        int b = Terreno.bioma(px, pz);
        if (b == zonaVista) {
            zonaCand = -1;
            return;
        }
        if (b != zonaCand) {
            zonaCand = b;
            zonaT = 0;
            return;
        }
        zonaT += dt;
        if (zonaT < 2.5f) {
            return;
        }
        boolean primera = zonaVista >= 0 && b < zonaConocida.length && !zonaConocida[b];
        zonaVista = b;
        if (b < zonaConocida.length) {
            zonaConocida[b] = true;
        }
        if (b == Terreno.VACIO) {
            avisar(T.s(894));
            Sonido.tocar(Sonido.ZONA, 80);
            return;
        }
        Sonido.tocar(Sonido.ZONA, 80);
        String peligro = primera ? peligroZona(b) : null;
        avisar(peligro != null ? Mundo.nombreBioma(b) + ": " + peligro : Mundo.nombreBioma(b));
        Log.d("zona: " + Mundo.nombreBioma(b));
    }

    /** a first-visit line about each zone (what hunts there, what it takes to stay) */
    private String peligroZona(int b) {
        switch (b) {
        case Terreno.BOSQUE:
            return T.s(1132);
        case Terreno.PRADERA:
            return T.s(1155);
        case Terreno.MESETA:
            return T.s(1129);
        case Terreno.CANONES:
            return T.s(1172);
        case Terreno.TERMAL:
            return inv.tiene[Inventario.H_TRAJE_RAD] ? T.s(1170) : T.s(1171);
        case Terreno.ABISMO:
            return T.s(1173);
        case Terreno.LLANURA:
            return T.s(1146);
        case Terreno.CRISTAL:
            return T.s(1130);
        case Terreno.OSARIO:
            return T.s(1133);
        default:
            return null;
        }
    }

    /** radiation scrambling the radar; the Remora's motor cut out for a moment */
    boolean radarLoco;
    private float falloT = 2, motorCortado;

    private void radiacion(float dt) {
        if (motorCortado > 0) {
            motorCortado -= dt;
        }
        float dosis = Terreno.radiacion(px, pz, py);
        if (dosis <= 0.05f) {
            if (radAviso) {
                radAviso = false;
                avisar(T.s(932));
            }
            rad = 0;
            return;
        }
        float prot = 0;
        if (enRemora) {
            // the Batel is built with radiation-zone plating: it shrugs it off from day one
            prot = inv.tiene[Inventario.H_BATEL] ? 1f
                    : (inv.tiene[Inventario.H_ESCUDO_REMORA] ? 0.95f : 0.35f);
        } else if (inv.tiene[Inventario.H_TRAJE_RAD2]) {
            prot = 0.95f;
        } else if (inv.tiene[Inventario.H_TRAJE_RAD]) {
            prot = 0.7f;
        }
        rad = dosis * (1 - prot);
        // an unshielded Remora in strong radiation: the electronics fail (the motor cuts out
        // now and then, the hull plating heats and cracks) and the radar goes mad
        radarLoco = rad > 0.12f;
        if (enRemora && !inv.tiene[Inventario.H_BATEL] && !inv.tiene[Inventario.H_ESCUDO_REMORA] && dosis > 0.3f) {
            falloT -= dt;
            if (falloT <= 0) {
                falloT = 3 + Terreno.azar((int) tiempo, 5, 771) * 5;
                motorCortado = 0.8f + Terreno.azar((int) tiempo, 6, 772) * 0.8f;
                avisar(T.s(946));
                Sonido.tocar(Sonido.DESCARGA, 60);
            }
            danarCasco(0.6f * dosis * dt);
        }
        if (rad > 0.2f) {
            if (!radAviso) {
                radAviso = true;
                // with no suit, point to where its materials come from
                avisar(prot >= 0.7f ? T.s(1035)
                        : (inv.tiene[Inventario.H_TRAJE_RAD] || enRemora ? T.s(1033)
                                : T.s(1034)));
            }
            if (!o2Infinito) {
                salud = Math.max(0, salud - 3.2f * rad * dt);
            }
        }
    }

    private void supervivencia(float dt) {
        boolean enSuperficie = py > -1.0f;
        // the tutorial cannot drown you: air stays full until it teaches the O2 lesson, and
        // then it waits a moment before the meter starts running down
        boolean tutAire = historia.etapa < 2 && (tutorial <= 1 || (tutorial == 2 && tutT < 1.2f));
        if (enSuperficie) {
            if (o2 < o2Max() && o2 + O2_RECARGA * dt >= o2Max()) {
                Log.d("oxigeno recargado en superficie");
            }
            o2 = Math.min(o2Max(), o2 + O2_RECARGA * dt);
        } else {
            if (enRemora) {
                // the sub has its own air supply
                o2 = Math.min(o2Max(), o2 + O2_RECARGA * dt);
                if (-py > remoraMax()) {
                    danarCasco(4 * dt);
                    if (((int) (tiempo * 2) & 3) == 0) {
                        avisar(T.s(860));
                        alarma();
                    }
                }
            } else {
                o2 -= (o2Infinito || tutAire) ? 0 : dt * (pulmones > 0 ? 0.6f : 1);
                // the diver's own depth limit: the plain suit gives way below 260 m, the light
                // radiation suit below 400 m; only the heavy one goes all the way down
                float lim = inv.tiene[Inventario.H_TRAJE_RAD2] ? 99999 : (inv.tiene[Inventario.H_TRAJE_RAD] ? 400 : 260);
                if (-py > lim && !o2Infinito) {
                    salud -= 4 * dt;
                    golpeT = Math.max(golpeT, 0.15f);
                    if (((int) (tiempo * 2) & 3) == 0) {
                        avisar(T.s(945) + (int) lim + T.s(796));
                    }
                }
            }
            if (o2 < 10 && o2 + dt >= 10) {
                avisar(T.s(996));
            }
            if (o2 < 10 && !enRemora) {
                alarma();
            }
        }
        comida -= HAMBRE * dt;
        agua -= SED * dt;
        if (o2 <= 0) {
            o2 = 0;
            salud -= 12 * dt;
        }
        if (comida <= 0) {
            comida = 0;
            salud -= 0.5f * dt;
        }
        if (agua <= 0) {
            agua = 0;
            salud -= 0.7f * dt;
        }
        if (o2 > 0 && comida > 20 && agua > 20 && salud < 100) {
            // no automatic recovery: a wound stays until a medkit or a healing anemone
            salud = Math.min(100, salud);
        }
        if (salud <= 0) {
            salud = 0;
            causaMuerte = causaReal();
            estado = MUERTO;
            muertes++;
            Log.d("el jugador murio (muerte " + muertes + ") en " + (int) px + "," + (int) py + "," + (int) pz
                    + (causaMuerte != null ? ": " + causaMuerte : ""));
        }
    }

    /** the first frame after crossing the surface is logged too (freeze diagnosis) */
    private boolean registrarFrame;

    private void transicion(String que) {
        // log first: if anything after this hangs, the devlog says how far it got
        Log.d("superficie: " + que + " (y " + py + ")");
        registrarFrame = true;
        salpicT = 0.6f;
        Sonido.tocar(Sonido.SALPICON, 85);
    }

    boolean cercaRemora() {
        float dx = rx - px, dy = ry - py, dz = rz - pz;
        return dx * dx + dy * dy + dz * dz < 4.5f * 4.5f && mirando(rx, ry, rz, 2.0f);
    }

    /**
     * true if the view points roughly at (x, y, z) (within ~65 degrees, horizontally): you
     * board or enter only what you look at, not something behind your back. Right up
     * against it (closer than cerca metres) any direction will do.
     */
    boolean mirando(float x, float y, float z, float cerca) {
        float dx = x - px, dz = z - pz;
        float dh = j2me.FMath.sqrt(dx * dx + dz * dz);
        if (dh < cerca) {
            return true;
        }
        float hl = j2me.FMath.sqrt(fx * fx + fz * fz);
        if (hl < 0.2f) {
            return true; // looking straight up or down: no horizontal heading to compare
        }
        return (dx * fx + dz * fz) / (dh * hl) > 0.42f;
    }

    /** next to the escape pod and facing it */
    boolean cercaCapsula() {
        return px * px + pz * pz < 5.5f * 5.5f && py > -4 && mirando(0, 0, 0, 1.6f);
    }

    /** progress checklist shown in the PDA */
    /** the recipes the current mission asks for (what to make), not yet made */
    private final int[] recMision = new int[3];

    /** whether the current mission asks you to make this recipe (it is never locked then) */
    boolean pideMision(Inventario.Receta rc) {
        int e = historia.etapa;
        return e == 0 && rc.herramienta == Inventario.H_CUCHILLO
                || e == 1 && rc.item == Inventario.KIT && inv.cant[Inventario.KIT] <= 0
                || e == 1 && historia.caja == 2 && rc.herramienta == Inventario.H_LINTERNA
                || e == 2 && !historia.tomado[0] && rc.herramienta == Inventario.H_IMPULSOR
                || e == 4 && rc.herramienta == Inventario.H_REMORA
                || e == 4 && inv.tiene[Inventario.H_REMORA] && rc.herramienta == Inventario.H_RADAR
                || e == 5 && rc.herramienta == Inventario.H_SOLDADOR
                || e == 5 && rc.item == Inventario.BALIZA && inv.cant[Inventario.BALIZA] <= 0
                || (e == 6 || e == 7) && rc.item == Inventario.SENSOR && inv.cant[Inventario.SENSOR] <= 0
                || e == 13 && rc.herramienta == Inventario.H_BATEL;
    }

    private int recetasMision() {
        int n = 0;
        int e = historia.etapa;
        for (int r = 0; r < Inventario.RECETAS.length && n < recMision.length; r++) {
            Inventario.Receta rc = Inventario.RECETAS[r];
            boolean quiere = pideMision(rc);
            if (quiere && (rc.herramienta < 0 || !inv.tiene[rc.herramienta])) {
                recMision[n++] = r;
            }
        }
        return n;
    }

    /**
     * The PDA's mission panel: the mission, and when it asks you to make something, the
     * recipe with each material (OK beside the ones you already carry enough of).
     */
    private void dibujarMision(Graphics g, int y0) {
        g.setColor(0x7fe8f4);
        Iconos.texto(g, T.s(989) + T.s(967) + historia.mision(), 8, y0, Graphics.TOP | Graphics.LEFT);
        int n = recetasMision();
        int fila = 0;
        for (int k = 0; k < n && fila < 3; k++) {
            Inventario.Receta rc = Inventario.RECETAS[recMision[k]];
            int y = y0 + 11 + fila * 9;
            g.setColor(0xffd040);
            Iconos.texto(g, (T.EN ? "Make: " : "Fabricar: ") + rc.nombre, 8, y, Graphics.TOP | Graphics.LEFT);
            // the materials in a row after the name, each with how many you carry
            int x = 150;
            for (int q = 0; q + 1 < rc.ing.length; q += 2) {
                int it = rc.ing[q], falta = rc.ing[q + 1];
                boolean ok = inv.cant[it] >= falta;
                g.setColor(ok ? 0x6aff8a : 0xffffff);
                String c = Inventario.CORTO[it] + " " + Math.min(inv.cant[it], falta) + "/" + falta + (ok ? " OK" : "");
                if (x + 70 > Juego.W) {
                    fila++;
                    x = 150;
                    y += 9;
                    if (fila >= 3) {
                        break;
                    }
                }
                Iconos.texto(g, c, x, y, Graphics.TOP | Graphics.LEFT);
                x += 82;
            }
            fila++;
        }
        if (n == 0) {
            g.setColor(0x9fc4cc);
            Iconos.texto(g, T.EN ? "Follow the yellow mark on the radar" : "Sigue la marca amarilla del radar", 8, y0 + 11,
                    Graphics.TOP | Graphics.LEFT);
        }
    }

    String[] objetivos() {
        return new String[] { T.s(967) + historia.mision(),
                (inv.tiene[Inventario.H_CUCHILLO] ? "OK " : "-  ") + T.s(920),
                (ecos.hallados() == Ecos.N ? "OK " : "-  ") + T.s(890) + ecos.hallados() + "/"
                        + Ecos.N,
                (inv.tiene[Inventario.H_LINTERNA] ? "OK " : "-  ") + T.s(921),
                (inv.tiene[Inventario.H_REMORA] ? "OK " : "-  ") + T.s(870),
                (maxProf >= 460 ? "OK " : "-  ") + T.s(882) };
    }

    float maxProf;

    /** how many crew logs have been read (they are found zone by zone, in any order) */
    int registrosLeidos() {
        int n = 0;
        for (int i = 0; i < REGISTROS.length; i++) {
            if (mundo.recogidos.get("R" + i) != null) {
                n++;
            }
        }
        return n;
    }

    /** the next read log after (or before, paso -1) log i, wrapping around */
    private int otroRegistro(int i, int paso) {
        for (int k = 1; k <= REGISTROS.length; k++) {
            int j = ((i + paso * k) % REGISTROS.length + REGISTROS.length) % REGISTROS.length;
            if (mundo.recogidos.get("R" + j) != null) {
                return j;
            }
        }
        return i;
    }

    private void dibujarRegistro(Graphics g) {
        String[] r = REGISTROS[leyendo];
        panel(g, 30, 70, 420, 120);
        g.setColor(0x7fe8f4);
        Iconos.texto(g, r[0], 44, 80, Graphics.TOP | Graphics.LEFT);
        g.setColor(0xffffff);
        for (int i = 1; i < r.length; i++) {
            Iconos.texto(g, r[i], 44, 98 + (i - 1) * 16, Graphics.TOP | Graphics.LEFT);
        }
        g.setColor(0x9fc4cc);
        Iconos.texto(g, T.s(812), 436, 174, Graphics.TOP | Graphics.RIGHT);
    }

    /** damage from a creature */
    private float alarmaT, sonarT, calorT, curarT;
    /** sonar pulse wave: seconds left of the expanding rings */
    private float sonarPulsoT;
    /** the Remora's pressure pulse cooldown */
    private float pulsoT;

    /** the warning beeps, at most once every 2.5 s */
    private void alarma() {
        if (alarmaT <= 0) {
            alarmaT = 2.5f;
            Sonido.tocar(Sonido.ALARMA);
        }
    }

    void danar(float cant, String causa) {
        if (estado != JUEGO || cine > 0) {
            return;
        }
        if (enRemora) {
            // aboard, the hull takes the blow, not the diver
            vehiculoT = 1;
            danarCasco(cant * 0.8f);
            golpeT = 0.3f;
            avisar(causa + T.s(789) + (int) (cant * 0.8f) + "%)");
            Sonido.tocar(Sonido.GOLPE);
            return;
        }
        salud -= cant;
        golpeT = 0.45f;
        causaMuerte = causa;
        causaT = tiempo;
        avisar(causa + " (-" + (int) cant + ")");
        Sonido.tocar(Sonido.MORDIDA);
    }

    private void danarCasco(float d) {
        if (inv.tiene[Inventario.H_BATEL]) {
            d *= 0.6f; // the Batel's hull is heavier: same hit, less damage
        }
        float antes = rCasco;
        rCasco = Math.max(0, rCasco - d);
        // every time a new set of cracks opens (60 / 40 / 20) the hull groans and snaps
        if ((antes >= 60 && rCasco < 60) || (antes >= 40 && rCasco < 40) || (antes >= 20 && rCasco < 20)) {
            Sonido.tocar(Sonido.CASCO_ROTO, 92);
            avisar(T.s(896));
        }
        if (antes >= 30 && rCasco < 30) {
            avisar(T.s(861));
            alarma();
        }
        if (rCasco <= 0 && enRemora) {
            // it breaks down: the diver is thrown out
            rAveriada = true;
            enRemora = false;
            Sonido.remoraParar();
            Sonido.remoraGoParar();
            humRemora = false;
            rx = px;
            ry = py;
            rz = pz;
            rRumbo = yaw;
            px += j2me.FMath.cos(yaw * j2me.FMath.RAD) * 2.5f;
            pz -= j2me.FMath.sin(yaw * j2me.FMath.RAD) * 2.5f;
            heliceVel = 0;
            avisar(T.s(940));
            Sonido.tocar(Sonido.ALARMA);
            Log.d("remora averiada");
        }
    }

    /** play a crew log and hand out what was left beside it (item < 0 = nothing) */
    private void abrirRegistro(int n, int itemA, int itemB) {
        mundo.recogidos.put("R" + n, Boolean.TRUE);
        leyendo = n;
        estado = LEYENDO;
        if (itemA >= 0) {
            inv.meter(itemA);
        }
        if (itemB >= 0) {
            inv.meter(itemB);
        }
        Sonido.tocar(Sonido.RECOGER);
        Log.d("registro del Albatros leido: " + (n + 1));
    }

    private void interactuar() {
        // the Remora: get out, or get in when parked nearby (no knife swing for this)
        if (enRemora && Terreno.radiacion(px, pz, py) > 0.2f && !inv.tiene[Inventario.H_TRAJE_RAD]) {
            avisar(T.s(926));
            Sonido.tocar(Sonido.ALARMA);
            return;
        }
        if (enRemora) {
            enRemora = false;
            Sonido.remoraParar();
            Sonido.remoraGoParar();
            humRemora = false;
            rx = px;
            ry = py;
            rz = pz;
            rRumbo = yaw;
            px += j2me.FMath.cos(yaw * j2me.FMath.RAD) * 2.5f;
            pz -= j2me.FMath.sin(yaw * j2me.FMath.RAD) * 2.5f;
            avisar(T.s(1054));
            Log.d("jugador sale de la remora");
            heliceVel = 400; // still spinning fast when you step out
            return;
        }
        if (inv.tiene[Inventario.H_REMORA] && cercaRemora() && rAveriada) {
            if (inv.cant[Inventario.KIT] > 0) {
                usarKit();
            } else {
                avisar(T.s(1047));
            }
            return;
        }
        if (inv.tiene[Inventario.H_REMORA] && cercaRemora()) {
            enRemora = true;
            linterna = false; // aboard the headlights light the way: the hand lamp stops draining
            Sonido.remoraEmpezar();
            px = rx;
            py = ry;
            pz = rz;
            yaw = rRumbo;
            vx = vy = vz = 0;
            avisar(inv.tiene[Inventario.H_BATEL] ? T.s(819)
                    : T.s(818));
            bordoT = 5;
            Log.d("jugador entra en la remora");
            Sonido.tocar(Sonido.MOTOR);
            Sonido.tocar(Sonido.RECOGER);
            return;
        }
        // an air bladder: a few breaths of air, then it needs time to refill
        if (mundo.vejigaCerca(px, py, pz, sel)) {
            float falta = mundo.vejigaFalta(sel[0], sel[1]);
            if (falta > 0) {
                avisar(T.s(951) + (int) (falta + 1) + " s)");
            } else {
                o2 = Math.min(o2Max(), o2 + 20);
                mundo.vaciarVejiga(sel[0], sel[1]);
                Sonido.tocar(Sonido.BURBUJAS);
                for (int q = 0; q < 8; q++) {
                    emitirBurbuja(px + fx * 0.8f + (Terreno.azar(q, burSemilla, 21) - 0.5f) * 0.8f, py - 0.3f,
                            pz + fz * 0.8f + (Terreno.azar(q, burSemilla, 22) - 0.5f) * 0.8f, 2 + q * 0.3f);
                }
                burSemilla++;
                avisar(T.s(1043));
            }
            return;
        }
        // a data echo: its recording
        int eco = ecos.cerca(px, py, pz);
        if (eco >= 0) {
            ecoTexto = ecos.abrir(this, eco);
            estado = ECO;
            Sonido.tocar(Sonido.SONAR);
            avisar(T.s(889) + ecos.hallados() + "/" + Ecos.N + T.s(816));
            return;
        }
        // the Albatros: two rooms inside the hull, each one with its own page of the story
        float adx = px - pecioX, adz = pz - pecioZ;
        if (adx * adx + adz * adz < 42 * 42 && Math.abs(py - pecioY) < 12) {
            float ca = j2me.FMath.cos(35 * j2me.FMath.RAD), sa = j2me.FMath.sin(35 * j2me.FMath.RAD);
            // hull-local coordinates: the wreck is turned 35 degrees and scaled 1.5x
            float hx = adx * ca - adz * sa;
            float hz = adx * sa + adz * ca;
            boolean puente = dentroPuente();
            boolean maquinas = hz < -8f && hz > -26f && hx * hx < 36;
            if (puente && historia.etapa == 8) {
                historia.puentePecio(this);
            }
            if (!pecioLeido && puente) {
                pecioLeido = true;
                abrirRegistro(REGISTROS.length - 2, Inventario.CIRCUITO, Inventario.LAMINA);
                return;
            }
            if (!pecioMaquinas && maquinas) {
                pecioMaquinas = true;
                abrirRegistro(REGISTROS.length - 1, Inventario.BATERIA, Inventario.CRISTAL_T);
                return;
            }
        }
        // a supply crate: open it
        if (mundo.cajaCerca(px, py, pz, sel)) {
            abrirCaja(sel[0], sel[1]);
            return;
        }
        // one of your signal beacons: pick it up again
        int sb = balizaCerca();
        if (sb >= 0) {
            if (inv.meter(Inventario.SENAL)) {
                sbPuesta[sb] = false;
                avisar(T.s(1038));
                Sonido.tocar(Sonido.RECOGER);
            } else {
                avisar(T.s(979));
            }
            return;
        }
        // station wreckage: read the next crew log hidden in it (once per piece)
        String resto = mundo.restoCercano(px, py, pz, 4.5f);
        if (resto != null && mundo.recogidos.get(resto) == null) {
            mundo.recogidos.put(resto, Boolean.TRUE);
            // each zone keeps its own pages: a wreck only gives the unread logs of the zone
            // it lies in, so the whole story cannot be read from the wrecks of one place
            int bioR = Terreno.bioma(px, pz);
            int n = registroDeZona(bioR);
            if (n < 0) {
                mundo.recogidos.remove(resto); // still worth a look later, nothing taken
                avisar(registroSinLeer() < 0 ? T.s(1066)
                        : T.s(1067) + Mundo.nombreBioma(bioR) + T.s(798));
                return;
            }
            if (n < REGISTROS.length) {
                mundo.recogidos.put("R" + n, Boolean.TRUE);
                leyendo = n;
                estado = LEYENDO;
                Sonido.tocar(Sonido.RECOGER);
                Log.d("registro encontrado: " + (n + 1));
            } else {
                avisar(T.s(1066));
            }
            return;
        }
        // mission places (Container 7, module Tetis, the resonant crystal)
        if (historia.interactuar(this)) {
            return;
        }
        // the capsule hatch (or the base's): air, save and the fabricator
        if (cercaCapsula() || entrarBase()) {
            if (entrarBase()) {
                alEntrarBase();
            }
            o2 = o2Max();
            corrosion = 0; // the capsule's workbench patches the eaten suit
            // the save is written a few frames later, while the still cabin is on screen
            interior.guardarEn = 3;
            Sonido.tocar(Sonido.ESCOTILLA);
            estado = INTERIOR;
            enCapsula = true;
            hayReap = false; // home again: from now on a death brings you back here
            linterna = false;
            tajo = 0;
            golpePendiente = false;
            interior.entrar();
            return;
        }
        // catching a small fish with the hand: no knife swing. With a full backpack the
        // hand cannot catch it, so the swing goes ahead (the knife still works)
        int f = peces.alcanzable(px, py, pz);
        if (f >= 0 && inv.total() < inv.capacidad()) {
            int item = Peces.CAPTURA[peces.especie[f]];
            inv.meter(item);
            peces.vivo[f] = false;
            accionIzq(ACC_AGARRAR, 0.45f);
            avisar(T.s(832) + Inventario.NOMBRE[item]);
            Sonido.tocar(Sonido.GOLPE_PEZ);
            return;
        }
        // whatever is within reach in front: ore, plants, the wanderer's coral (square never
        // attacks: that is R, so a sawtooth next to an air bladder can still be fought)
        recogerDelante();
    }

    /** R on foot: the right hand's weapon (a knife swing or rod shock, or the harpoon) */
    private void atacar() {
        // a sand leech on the suit: R tears it off first, weapon or not
        if (hostiles.lapaPegada()) {
            hostiles.arrancarLapa(this);
            accionIzq(ACC_AGARRAR, 0.45f);
            return;
        }
        if (!armaEnMano()) {
            avisar(T.s(983));
            return;
        }
        if (arma == ARMA_ARPON) {
            dispararArpon();
            return;
        }
        // the hand swings: the effect happens at the moment of impact
        if (tajo <= 0) {
            tajo = TAJO;
            tajoLado = -tajoLado; // forehand, backhand, forehand...
            golpePendiente = true;
            if (armaEnMano()) {
                Sonido.tocar(Sonido.TAJO);
            }
        }
    }

    /** the warning sounds: o[0] distance, o[1] charging, o[2] big */
    private final float[] amen = new float[3];
    private float amenT, amenPrevD = 999, amenAcerca;
    private boolean amenCargaOida;

    /**
     * Without the radar you cannot see what is coming: every hunter and enemy near the diver
     * makes itself heard. The big ones growl, the small ones click; louder and more often the
     * closer they are, and a sharp screech when one charges (or closes in fast).
     */
    private void avisoAmenaza(float dt) {
        amen[0] = 999;
        amen[1] = 0;
        amen[2] = 0;
        depredadores.amenaza(px, py, pz, amen);
        hostiles.amenaza(px, py, pz, amen);
        float d = amen[0];
        // how fast the nearest one closes in (smoothed: the nearest can change from frame to frame)
        if (dt > 0 && d < 900 && amenPrevD < 900) {
            float v = (amenPrevD - d) / dt;
            v = v > 20 ? 20 : (v < -20 ? -20 : v);
            amenAcerca += (v - amenAcerca) * Math.min(1, dt * 3);
        } else {
            amenAcerca = 0;
        }
        amenPrevD = d;
        boolean carga = amen[1] > 0 || (d < 10 && amenAcerca > 3.5f);
        if (carga && !amenCargaOida) {
            amenCargaOida = true;
            int vol = (int) (100 - Math.min(d, 30) * 1.5f);
            Sonido.tocar(Sonido.EMBESTIDA, vol);
            Log.d("aviso: embestida a " + (int) d + " m");
            amenT = Math.max(amenT, 0.8f);
        } else if (!carga && (d > 14 || amenAcerca < 0.5f)) {
            amenCargaOida = false;
        }
        amenT -= dt;
        boolean grande = amen[2] > 0;
        float alcance = grande ? 36 : 18;
        if (d < alcance && amenT <= 0) {
            float k = d / alcance;
            Sonido.tocar(grande ? Sonido.GRUNIDO : Sonido.CHASQUIDO, (int) (30 + 70 * (1 - k)));
            Log.d("aviso: " + (grande ? "grunido" : "chasquido") + " a " + (int) d + " m");
            amenT = (grande ? 1.6f : 1.0f) + 4.5f * k;
        }
    }

    /** the knife (or the hand) reaches its target: cut, hit or harvest what is in front */
    private void ejecutarGolpe() {
        // the discharge rod: a shock just in front, stuns and hurts everything it touches
        if (arma == ARMA_VARA && inv.tiene[Inventario.H_VARA]) {
            boolean criatura = depredadores.alAlcance(px, py, pz, fx, fy, fz)
                    || hostiles.alAlcance(px, py, pz, fx, fy, fz) || peces.alAlcance(px, py, pz, fx, fy, fz) >= 0;
            {
                if (varaT > 0) {
                    if (criatura) {
                        avisar(T.s(1094));
                    }
                    return;
                }
                if (carga[5] <= 0) {
                    avisar(T.s(950));
                    return;
                }
                carga[5] = Math.max(0, carga[5] - 4);
                varaT = 1.4f;
                float cx = px + fx * 1.6f, cy = py + fy * 1.6f, cz = pz + fz * 1.6f;
                danoArma(DANO_VARA);
                int n = depredadores.pulso(cx, cy, cz, 2.6f) + hostiles.pulso(cx, cy, cz, 2.6f);
                danoArma(DANO_CUCHILLO);
                descargaX = cx;
                descargaY = cy;
                descargaZ = cz;
                descargaT = 0.3f;
                destello = 0.1f;
                Sonido.tocar(Sonido.DESCARGA);
                golpeCam = 0.15f;
                reboteT = 0.15f;
                boolean pez = atacarFauna(); // the fish in front takes the shock too
                peces.asustar(cx, cy, cz, 6);
                if (n > 0) {
                    avisar(T.s(881) + (n == 1 ? T.s(943) : n + " criaturas aturdidas"));
                } else if (!pez && criatura) {
                    avisar(T.s(880));
                }
                return;
            }
        }
        // knife attack on a creature in front
        if (arma == ARMA_CUCHILLO && inv.tiene[Inventario.H_CUCHILLO]) {
            String m = depredadores.golpear(this, px, py, pz, fx, fy, fz);
            if (m == null) {
                m = hostiles.golpear(this, px, py, pz, fx, fy, fz);
            }
            if (m != null) {
                avisar(m);
                Sonido.tocar(Sonido.GOLPE);
                golpeCam = 0.15f; // a small kick of the view, only when the blade connects
                reboteT = 0.15f;
                return;
            }
            if (atacarFauna()) {
                golpeCam = 0.15f;
                reboteT = 0.15f;
                return;
            }
        }
    }

    /** square: pick up or harvest what is within reach in front */
    private void recogerDelante() {
        int pc = peces.cadaverAlAlcance(px, py, pz, fx, fy, fz);
        if (pc >= 0 && Peces.CAPTURA[peces.especie[pc]] >= 0) {
            int item = Peces.CAPTURA[peces.especie[pc]];
            if (inv.meter(item)) {
                peces.muerto[pc] = 0;
                gestoRecoger(false);
                avisar("+1 " + Inventario.NOMBRE[item]);
            } else {
                avisar(T.s(979));
            }
            return;
        }
        if (depredadores.sobreErrante(px, py, pz)) {
            if (!cuchilloEnMano()) {
                avisar(inv.tiene[Inventario.H_CUCHILLO] ? T.s(907)
                        : T.s(981));
            } else if (depredadores.eCoral <= 0) {
                avisar(T.s(1100));
            } else if (inv.meter(Inventario.CORAL_E)) {
                gestoRecoger(true);
                depredadores.eCoral--;
                depredadores.eCoralCut++;
                avisar(T.s(813));
                Sonido.tocar(Sonido.CORTAR);
                golpeCam = 0.15f;
                reboteT = 0.15f;
            } else {
                avisar(T.s(979));
            }
            return;
        }
        if (mundo.alcanzable(px, py, pz, fx, fy, fz, sel)) {
            int tipo = mundo.chunks[sel[0]].tipo[sel[1]];
            int item = Mundo.DA[tipo];
            if (tipo == Mundo.P_AGUJA && Peces.noche) {
                // the lead in the needles only shows in sunlight: at night they are plain glass
                avisar(T.EN ? "At night the lead in the crystal cannot be told apart: come back by day"
                        : "De noche no se distingue el plomo del cristal: vuelve de día");
                return;
            }
            if (Mundo.CUCHILLO[tipo] && !cuchilloEnMano()) {
                avisar(inv.tiene[Inventario.H_CUCHILLO] ? T.s(906)
                        : T.s(983));
                return;
            }
            if (inv.meter(item)) {
                // the arm moves: a knife cut for what needs the blade, a grab for the rest
                gestoRecoger(Mundo.CUCHILLO[tipo]);
                mundo.recoger(sel[0], sel[1]);
                String extra = "";
                if (tipo == Mundo.P_VAINAS && inv.meter(Inventario.BULBO)) {
                    extra = T.s(814);
                }
                // a copper, quartz or titanium outcrop breaks into two pieces
                boolean doble = (tipo == Mundo.P_COBRE || tipo == Mundo.P_CUARZO || tipo == Mundo.P_ROCA)
                        && inv.meter(item);
                avisar((doble ? "+2 " : "+1 ") + Inventario.NOMBRE[item] + extra);
                boolean roca = tipo == Mundo.P_COBRE || tipo == Mundo.P_CUARZO || tipo == Mundo.P_ROCA
                        || tipo == Mundo.P_CRISTALT || tipo == Mundo.P_OPALO || tipo == Mundo.P_AZUFRE;
                Sonido.tocar(tipo == Mundo.P_AGUJA ? Sonido.CRISTAL
                        : (tipo == Mundo.P_COLMILLO ? Sonido.HUESO : (roca ? Sonido.GOLPE_ROCA : Sonido.CORTAR)));
                golpeCam = 0.1f;
            } else {
                avisar(T.s(979));
            }
        }
    }

    /** picking something up shows on the hands: the knife cuts it free, or the left hand grabs it */
    private void gestoRecoger(boolean cuchillo) {
        if (cuchillo && cuchilloEnMano()) {
            tajo = TAJO;
            tajoLado = -tajoLado;
        } else {
            accionIzq(ACC_AGARRAR, 0.45f);
        }
    }

    private static final String[] NOMBRE_PEZ = { T.s(1122), T.s(1143), T.s(1150), T.s(1169), "medusa",
            "cardumen", T.s(1159), T.s(1152), T.s(1125), T.s(1139), T.s(1184), T.s(1161), T.s(1144),
            T.s(1140), T.s(1175), T.s(1123), T.s(1142), T.s(1176),
            T.s(1163), T.s(1174), T.s(1167), T.s(1120), T.s(1164), T.s(1124), T.s(1168),
            T.s(1162), T.s(1166), T.s(1165) };

    /** knife on the peaceful fauna: most flee, the ones with stingers or horns hit back */
    private boolean atacarFauna() {
        int f = peces.golpear(px, py, pz, fx, fy, fz);
        if (f < 0) {
            return false;
        }
        int e = peces.especie[f];
        boolean muerto = !peces.vivo[f];
        Sonido.tocar(Sonido.GOLPE);
        if (!muerto && (e == 4 || e == 6 || e == 10)) {
            // it turns on you first: a visible charge, then the hit lands a moment later
            float adx = px - peces.x[f], adz = pz - peces.z[f];
            peces.dir[f] = (float) (Math.atan2(adx, adz) * 57.29578f);
            peces.velAct[f] = Math.max(peces.velAct[f] * 2.4f, 3.2f);
            peces.miedo[f] = 0;
            danoPendCant = e == 4 ? 7 : (e == 6 ? 10 : 5);
            danoPendCausa = e == 4 ? T.s(1082) : (e == 6 ? T.s(1074)
                    : T.s(949));
            danoPendT = 0.38f;
            avisar(e == 4 ? T.s(944) : (e == 6
                    ? T.s(899) : T.s(948)));
        } else if (e == 12) {
            peces.muerto[f] = 0; // burst: nothing left to float
            o2 = Math.min(o2Max(), o2 + 15);
            avisar(T.s(1044));
            Sonido.tocar(Sonido.BURBUJAS);
        } else if (muerto && Peces.CAPTURA[e] >= 0) {
            // it floats belly up: picked up with square
            avisar(T.s(823) + NOMBRE_PEZ[e] + (T.EN ? " - [] pick up" : " - [] recoger"));
        } else {
            avisar(muerto ? T.s(823) + NOMBRE_PEZ[e] : "El " + NOMBRE_PEZ[e] + T.s(277));
        }
        Log.d("cuchillazo a fauna: " + NOMBRE_PEZ[e] + (muerto ? " muere" : " herido"));
        return true;
    }

    /** the camera's height before the container's doors (the ground there may rise) */
    /** test builds: 1 looking for a cave to stand in front of, 2 done */
    private int pruebaCueva;
    private boolean pruebaCuevaDentro, pruebaBaliza;

    private float puertaY() {
        float x = historia.puertaX(1.9f), z = historia.puertaZ(1.9f);
        return Math.min(-1.5f, Math.max(historia.ly[0] + 1.4f, Terreno.altura(x, z) + 1.1f));
    }

    /** the story place whose scene is playing (CINE_LUGAR), its spot and its object */
    private int cineLugar = -1;
    private final float[] cineF = new float[3], cineP = new float[3], desdeMano = new float[1], vMano = new float[4];

    /** a story place was used from its spot: its scene, then what it does */
    void empezarCineLugar(int i) {
        cineLugar = i;
        empezarCine(CINE_LUGAR);
    }

    private static boolean cruza(float t, float dt, float marca) {
        return t >= marca && t - dt < marca;
    }

    void empezarCine(int c) {
        cine = c;
        cineT = 0;
        cineYaw0 = yaw;
        cinePitch0 = pitch;
        cineOx = cineOy = cineOz = 0;
        cineMano = false;
        vx = vy = vz = 0;
        if (c == CINE_BALIZA) {
            // the beacon is dropped on the swell a few metres ahead, then the camera rises away
            cineDur = 8;
            boyaX = px - j2me.FMath.sin(yaw * j2me.FMath.RAD) * 4;
            boyaZ = pz - j2me.FMath.cos(yaw * j2me.FMath.RAD) * 4;
            cineMx = boyaX;
            cineMy = 0.8f;
            cineMz = boyaZ;
            Sonido.tocar(Sonido.ESCOTILLA);
        } else if (c == CINE_REMORA) {
            // a slow turn around the new Remora, as if showing it off
            cineDur = 8;
            cineMx = rx;
            cineMy = ry;
            cineMz = rz;
            Sonido.tocar(Sonido.SONAR);
        } else if (c == CINE_LUGAR) {
            int i = cineLugar;
            cineDur = Historia.durEscena(i);
            historia.focoEscena(i, cineF);
            historia.puntoUso(i, cineP);
            cineMx = cineF[0];
            cineMy = cineF[1];
            cineMz = cineF[2];
            // from wherever the diver stands on the spot to the spot itself
            cinePx = cineP[0] - px;
            cinePy = cineP[1] - py;
            cinePz = cineP[2] - pz;
            historia.escena = i;
            historia.escenaT = 0;
            Sonido.tocar(i == Historia.REACTOR || i == 1 ? Sonido.ESCOTILLA : Sonido.LATIDO);
        } else if (c == CINE_CONTENEDOR) {
            cineDur = 3.6f;
            // the camera goes to the open end and looks inside
            cineMx = historia.puertaX(-1.8f);
            cineMy = historia.ly[0] + 0.9f;
            cineMz = historia.puertaZ(-1.8f);
            cinePx = historia.puertaX(1.9f) - px;
            cinePy = puertaY() - py;
            cinePz = historia.puertaZ(1.9f) - pz;
        } else {
            cineDur = 8.5f;
            // the fight stands between the diver and the pod, but always in the kelp forest
            // (it is the tejedores' ground): look towards home first, then fan out
            float l = j2me.FMath.sqrt(px * px + pz * pz);
            float base = l > 1 ? j2me.FMath.atan2(-px, -pz) : 0;
            float x = historia.lx[0], z = historia.lz[0];
            boolean ok = false;
            for (int k = 0; k < 13 && !ok; k++) {
                float a = base + ((k + 1) / 2) * (k % 2 == 0 ? -0.5f : 0.5f);
                for (int r = 24; r >= 12 && !ok; r -= 4) {
                    float cx = px + j2me.FMath.sin(a) * r, cz = pz + j2me.FMath.cos(a) * r;
                    if (Terreno.bioma(cx, cz) == Terreno.BOSQUE) {
                        x = cx;
                        z = cz;
                        ok = true;
                    }
                }
            }
            if (!ok) {
                // out of the forest already: by the container, a little towards the diver
                float ox = px - x, oz = pz - z, d = j2me.FMath.sqrt(ox * ox + oz * oz);
                if (d > 1) {
                    x += ox / d * 10;
                    z += oz / d * 10;
                }
            }
            float y = Math.min(-5, Math.max(Terreno.altura(x, z) + 4, py));
            depredadores.empezarDuelo(x, y, z);
            Log.d("duelo en " + Mundo.nombreBioma(Terreno.bioma(x, z)) + (ok ? "" : " (junto al contenedor)"));
            cineMx = x;
            cineMy = y;
            cineMz = z;
            Sonido.tocar(Sonido.RUGIDO);
        }
        Log.d("cinematica " + c + " empieza");
    }

    /** the scene's frame: the world moves, the diver does not (and breathes for free) */
    private void actualizarCine(float dt) {
        cineT += dt;
        tiempo += dt;
        peces.actualizar(dt, px, py, pz);
        depredadores.actualizar(dt, this);
        hostiles.actualizar(dt, this);
        if (cine == CINE_BALIZA) {
            float u = Math.min(1, cineT / cineDur);
            float e = u * u * (3 - 2 * u);
            if (!cineMano && cineT > 1.3f) {
                cineMano = true;
                Sonido.tocar(Sonido.SALPICON);
            }
            if (cineT > 3.5f && cineT - dt <= 3.5f) {
                Sonido.tocar(Sonido.DESCARGA); // the signal goes out
            }
            // back and up, turning a little round the buoy
            float a = (cineYaw0 + 20 * e) * j2me.FMath.RAD;
            float rad = 4 + 7 * e;
            float cx = boyaX + j2me.FMath.sin(a) * rad, cz = boyaZ + j2me.FMath.cos(a) * rad;
            cineOx = cx - px;
            cineOy = 1.2f + 6 * e - py;
            cineOz = cz - pz;
            float ox = boyaX - cx, oy = 1.0f - (py + cineOy), oz = boyaZ - cz;
            float h = j2me.FMath.sqrt(ox * ox + oz * oz);
            yaw = j2me.FMath.atan2(-ox, -oz) / j2me.FMath.RAD;
            pitch = j2me.FMath.atan2(oy, Math.max(0.5f, h)) / j2me.FMath.RAD;
            if (cineT >= cineDur) {
                terminarCine();
            }
            return;
        }
        if (cine == CINE_REMORA) {
            float u = cineT / cineDur;
            float a = (rRumbo + 140 + 250 * (u * u * (3 - 2 * u))) * j2me.FMath.RAD;
            float rad = 6.5f - 1.5f * u;
            float cx = rx + j2me.FMath.sin(a) * rad, cz = rz + j2me.FMath.cos(a) * rad;
            float cy = Math.max(Terreno.alturaMalla(cx, cz) + 1.2f, ry + 2.2f - 1.2f * u);
            cineOx = cx - px;
            cineOy = Math.min(-0.8f, cy) - py;
            cineOz = cz - pz;
            float ox = rx - cx, oy = ry + 0.3f - (py + cineOy), oz = rz - cz;
            float h = j2me.FMath.sqrt(ox * ox + oz * oz);
            yaw = j2me.FMath.atan2(-ox, -oz) / j2me.FMath.RAD;
            pitch = j2me.FMath.atan2(oy, Math.max(0.5f, h)) / j2me.FMath.RAD;
            if (cineT >= cineDur) {
                terminarCine();
            }
            return;
        }
        if (cine == CINE_LUGAR) {
            actualizarCineLugar(dt);
            return;
        }
        if (cine == CINE_DUELO) {
            // the duel's centre moves with the fighters' circle only a little: aim at it
            cineMx = depredadores.duX;
            cineMy = depredadores.duY;
            cineMz = depredadores.duZ;
        }
        float k = Math.min(1, cineT / (cine == CINE_CONTENEDOR ? 0.9f : 1.4f));
        k = k * k * (3 - 2 * k);
        if (cine == CINE_CONTENEDOR) {
            // glide to the doors, lean in while the hand reaches, then back a little
            float in = Math.max(0, Math.min(1, (cineT - 0.7f) / 0.5f)) - Math.max(0, Math.min(1, (cineT - 1.9f) / 1.0f));
            float gx = historia.puertaX(-1.8f) - historia.puertaX(1.9f), gz = historia.puertaZ(-1.8f) - historia.puertaZ(1.9f);
            float gl = j2me.FMath.sqrt(gx * gx + gz * gz);
            cineOx = cinePx * k + gx / gl * 0.6f * in;
            cineOy = cinePy * k;
            cineOz = cinePz * k + gz / gl * 0.6f * in;
        }
        float ox = cineMx - (px + cineOx), oy = cineMy - (py + cineOy), oz = cineMz - (pz + cineOz);
        float h = j2me.FMath.sqrt(ox * ox + oz * oz);
        float yawObj = j2me.FMath.atan2(-ox, -oz) / j2me.FMath.RAD;
        float pitchObj = j2me.FMath.atan2(oy, Math.max(0.5f, h)) / j2me.FMath.RAD;
        float push;
        if (cine == CINE_CONTENEDOR) {
            pitchObj = Math.max(-40, Math.min(5, pitchObj - 8));
            push = 0;
            if (cineT > 1.5f) {
                float u = Math.min(1, (cineT - 1.5f) / 1.2f);
                pitchObj += (-4 - pitchObj) * u;
            }
            if (!cineMano && cineT > 0.7f) {
                cineMano = true;
                accionIzq(ACC_AGARRAR, 1.1f);
                Sonido.tocar(Sonido.ESCOTILLA);
            }
        } else {
            push = Math.min(4, cineT * 0.5f);
            cineOy = Math.min(1.5f, cineT * 0.4f);
        }
        float dy = yawObj - cineYaw0;
        while (dy > 180) {
            dy -= 360;
        }
        while (dy < -180) {
            dy += 360;
        }
        yaw = cineYaw0 + dy * k;
        pitch = cinePitch0 + (pitchObj - cinePitch0) * k;
        if (h > 0.1f && cine == CINE_DUELO) {
            float pl = Math.min(push, Math.max(0, h - 3));
            cineOx = ox / h * pl;
            cineOz = oz / h * pl;
        }
        if (cineT >= cineDur) {
            terminarCine();
        }
    }

    /** a story place's scene: to the spot, look at the object, the hand does its work */
    private void actualizarCineLugar(float dt) {
        int i = cineLugar;
        float t = cineT;
        historia.escenaT = t;
        float k = Math.min(1, t / 1.3f);
        k = k * k * (3 - 2 * k);
        // lean towards the object while the hand works, then back a little
        float fin = Historia.itemRecibe(i) != Historia.IT_NADA ? Historia.tLlega(i) + 0.3f : 2.8f;
        float in = i == Historia.MADRE ? 0
                : Math.max(0, Math.min(1, (t - 1.1f) / 0.5f)) - Math.max(0, Math.min(1, (t - fin) / 1.0f));
        float gx = cineF[0] - cineP[0], gy = cineF[1] - cineP[1], gz = cineF[2] - cineP[2];
        float gl = j2me.FMath.sqrt(gx * gx + gy * gy + gz * gz);
        if (gl < 0.01f) {
            gl = 1;
        }
        cineOx = cinePx * k + gx / gl * 0.6f * in;
        cineOy = cinePy * k + gy / gl * 0.6f * in;
        cineOz = cinePz * k + gz / gl * 0.6f * in;
        if (i == Historia.MADRE) {
            cineOy += Math.max(0, t - 1.3f) * 0.35f; // slowly up, to see her whole
        }
        float cx = px + cineOx, cz = pz + cineOz;
        float suelo = Terreno.alturaMalla(cx, cz) + 0.8f;
        if (py + cineOy < suelo) {
            cineOy = suelo - py;
        }
        if (py + cineOy > -0.8f) {
            cineOy = -0.8f - py;
        }
        float ox = cineMx - (px + cineOx), oy = cineMy - (py + cineOy), oz = cineMz - (pz + cineOz);
        float h = j2me.FMath.sqrt(ox * ox + oz * oz);
        float yawObj = j2me.FMath.atan2(-ox, -oz) / j2me.FMath.RAD;
        float pitchObj = j2me.FMath.atan2(oy, Math.max(0.5f, h)) / j2me.FMath.RAD;
        float dy = yawObj - cineYaw0;
        while (dy > 180) {
            dy -= 360;
        }
        while (dy < -180) {
            dy += 360;
        }
        yaw = cineYaw0 + dy * k;
        pitch = cinePitch0 + (pitchObj - cinePitch0) * k;
        // the hand: reach for the object (or hold something out to it)
        if (cruza(t, dt, 1.2f) && i != Historia.MADRE) {
            accionIzq(ACC_AGARRAR, 1.1f);
        }
        if ((i == Historia.ORGANO || i == Historia.SANTUARIO) && cruza(t, dt, Historia.tVuela(i) - 0.3f)) {
            accionIzq(ACC_AGARRAR, 1.1f); // and then take what the place gives
        }
        if (i == 1 && cruza(t, dt, Historia.tVuela(1))) {
            Sonido.tocar(Sonido.DESCARGA); // the core comes loose: the module's last power dies
        }
        if (i == 2 && cruza(t, dt, Historia.tVuela(2))) {
            Sonido.tocar(Sonido.CANTO);
        }
        if (i == Historia.ORGANO && cruza(t, dt, 2.4f)) {
            Sonido.tocar(Sonido.CANTO); // the fragments wake the organ
        }
        if (i == Historia.SANTUARIO && cruza(t, dt, 3.3f)) {
            Sonido.tocar(Sonido.LATIDO);
            Sonido.tocar(Sonido.CANTO);
        }
        if (i == Historia.MADRE && (cruza(t, dt, 3.0f) || cruza(t, dt, 4.6f))) {
            Sonido.tocar(Sonido.LATIDO);
        }
        if (i == Historia.MADRE && cruza(t, dt, 5.6f)) {
            Sonido.tocar(Sonido.CANTO);
        }
        if (i == Historia.REACTOR && cruza(t, dt, 2.3f)) {
            Sonido.tocar(Sonido.DESCARGA);
        }
        if (PRUEBA && cruza(t, dt, (int) t + 0.01f)) {
            Log.d("escena " + i + " t=" + (int) t + " cam " + (int) ((px + cineOx) * 10) + "," + (int) ((py + cineOy) * 10) + ","
                    + (int) ((pz + cineOz) * 10) + " pitch " + (int) pitch + " suelo " + (int) (suelo * 10) + " foco "
                    + (int) (cineF[1] * 10));
        }
        if (cineT >= cineDur) {
            terminarCine();
        }
    }

    private void terminarCine() {
        int c = cine;
        cine = 0;
        cineOx = cineOy = cineOz = 0;
        o2 = o2Max(); // every scene gives the air back
        Log.d("cinematica " + c + " termina");
        if (c == CINE_BALIZA) {
            yaw = cineYaw0;
            pitch = cinePitch0;
            historia.boyaX = boyaX;
            historia.boyaZ = boyaZ;
            historia.boyaLanzada = true;
            historia.pantalla = Historia.DEMO ? Historia.FINAL_DEMO : Historia.FINAL;
            historia.avanzar(this, 6);
            puntoControl();
            estado = FINAL;
            Log.d("historia: baliza superficial lanzada - FINAL DEL ACTO I");
            return;
        }
        if (c == CINE_REMORA) {
            yaw = cineYaw0;
            pitch = cinePitch0;
            cineSalida = 0.6f;
            avisar(T.EN ? "The Remora is ready: [] beside it to board" : "La Rémora está lista: [] junto a ella para subir");
            return;
        }
        if (c == CINE_LUGAR) {
            int i = cineLugar;
            cineLugar = -1;
            historia.escena = -1;
            pitch = 0;
            // the diver stays on the spot the scene was played from
            px = cineP[0];
            py = Math.min(-1.5f, Math.max(cineP[1], Terreno.altura(px, cineP[2]) + 1.1f));
            pz = cineP[2];
            historia.completarLugar(this, i);
            puntoControl();
            return;
        }
        if (c == CINE_CONTENEDOR) {
            pitch = 0;
            // the diver stays where the scene left the camera, before the doors
            px = historia.puertaX(1.9f);
            py = puertaY();
            pz = historia.puertaZ(1.9f);
            historia.tomar(this, 0);
            puntoControl();
            return;
        }
        // the fight: full air, the diver comes back here if it dies, and the explanation
        pitch = 0;
        historia.duelo = 2;
        puntoControl();
        historia.panel(this, Historia.DUELO_TXT);
    }

    /** the letterbox bars; at the end of the fight they close into black */
    private float boyaX, boyaZ;

    /** after a scene that ends in black, the bars open again over the game */
    private float cineSalida;

    private void dibujarCine(Graphics g) {
        int b = 34;
        if (cineT < 0.5f) {
            b = (int) (34 * cineT / 0.5f);
        }
        if ((cine == CINE_CONTENEDOR || cine == CINE_LUGAR) && cineDur - cineT < 0.4f) {
            b = (int) (34 * Math.max(0, cineDur - cineT) / 0.4f);
        }
        g.setColor(0x000000);
        if (cine == CINE_DUELO && cineDur - cineT < 1.2f) {
            float u = 1 - Math.max(0, cineDur - cineT) / 1.2f;
            b = (int) (34 + (Juego.H / 2 + 1 - 34) * u);
        }
        g.fillRect(0, 0, Juego.W, b);
        g.fillRect(0, Juego.H - b, Juego.W, b);
        if (cine == CINE_BALIZA && cineDur - cineT < 1.0f) {
            float u = 1 - Math.max(0, cineDur - cineT) / 1.0f;
            b = (int) (34 + (Juego.H / 2 + 1 - 34) * u);
            g.fillRect(0, 0, Juego.W, b);
            g.fillRect(0, Juego.H - b, Juego.W, b);
        }
        if (cine == CINE_BALIZA && cineT > 3.5f && cineT < cineDur - 1) {
            g.setColor(0xd8d0c0);
            g.drawString(T.EN ? "The surface beacon calls into the sky of Talassa" : "La baliza superficial llama al cielo de Talassa",
                    Juego.W / 2, Juego.H - 26, Graphics.TOP | Graphics.HCENTER);
        }
        if (cine == CINE_REMORA && cineDur - cineT < 0.6f) {
            float u = 1 - Math.max(0, cineDur - cineT) / 0.6f;
            b = (int) (34 + (Juego.H / 2 + 1 - 34) * u);
            g.fillRect(0, 0, Juego.W, b);
            g.fillRect(0, Juego.H - b, Juego.W, b);
        }
        if (cine == CINE_REMORA && cineT > 1 && cineT < cineDur - 1) {
            g.setColor(0xd8d0c0);
            g.drawString(T.EN ? "REMORA - deep exploration submersible" : "RÉMORA - sumergible de exploración profunda",
                    Juego.W / 2, Juego.H - 26, Graphics.TOP | Graphics.HCENTER);
        }
        if (cine == CINE_LUGAR && cineT > 1.5f && cineT < cineDur - 0.6f) {
            g.setColor(0xd8d0c0);
            g.drawString(Historia.rotuloLugar(cineLugar), Juego.W / 2, Juego.H - 26, Graphics.TOP | Graphics.HCENTER);
        }
        if (cine == CINE_DUELO && cineT > 1.5f && cineT < cineDur - 1.5f) {
            g.setColor(0xd8d0c0);
            String txt = T.EN ? "Two tejedores fight over their ground" : "Dos tejedores pelean por su territorio";
            g.drawString(txt, Juego.W / 2, Juego.H - 26, Graphics.TOP | Graphics.HCENTER);
        }
    }

    private void reaparecer() {
        causaMuerte = null;
        // near the tejedores' fight the diver comes back where the scene ended, with
        // everything (the fight is a lesson, not a trap)
        boolean junto = hayReap;
        px = junto ? reapX : 0;
        py = junto ? reapY : -2.5f;
        pz = junto ? reapZ : 9;
        vx = vy = vz = 0;
        o2 = o2Max();
        salud = junto ? 100 : 60;
        // at a checkpoint never so hungry or thirsty that it kills you again on the spot
        comida = Math.max(comida, junto ? 50 : 30);
        agua = Math.max(agua, junto ? 50 : 30);
        // lose half of what was carried (never the story pieces)
        for (int i = 0; i < Inventario.N && !junto; i++) {
            if (!Inventario.deHistoria(i)) {
                inv.cant[i] /= 2;
            }
        }
        // a fresh start: no state carried over from the death, facing ahead of the hatch
        curarEstados();
        mareo = 0;
        corrosion = 0;
        aturdido = 0;
        ceguera = 0;
        rad = 0;
        yaw = junto ? reapYaw : 0;
        pitch = 0;
        linterna = false;
        estado = JUEGO;
        if (junto) {
            avisar(depredadores.duVivo
                    ? (T.EN ? "Go around the tejedores, keep your distance" : "Rodea a los tejedores, mantén la distancia")
                    : (T.EN ? "Back at the last checkpoint" : "De vuelta en el último punto de control"));
            Log.d("reaparicion en el punto de control");
            return;
        }
        avisar(T.s(885));
        Log.d("reaparicion en la capsula");
    }

    // ------------------------------------------------------------------ PDA
    /** PDA list: the items you carry (0..N-1) then the tools you own (1000 + tool) */
    private final int[] listaPda = new int[Inventario.N + Inventario.NH];
    private int nPda, posPda;
    /** PDA page: 0 resources, 1 supplies (food, medicine, flares), 2 equipment */
    private int pdaTab;
    static final String[] PDA_TABS = { T.s(1010), T.s(1051), T.s(888) };
    /** the small action menu over the selected entry (-1 = closed) */
    private int menuPda = -1;
    private final String[] menuOp = new String[5];
    private final int[] menuAcc = new int[5];
    private int nMenu;
    static final int A_USAR = 0, A_EQUIPAR = 1, A_TIRAR = 2, A_CANCELAR = 3, A_GUARDAR = 4, A_LINTERNA = 5;

    private void listarPda() {
        nPda = 0;
        for (int i = 0; i < Inventario.N; i++) {
            if (inv.cant[i] > 0 && catPda(i) == pdaTab) {
                listaPda[nPda++] = i;
            }
        }
        // the tools only live on the equipment page, and only those you hold and use: the
        // upgrades (tanks, fins, bigger backpack, the Remora's modules, suits, base rooms, the
        // Batel...) work by themselves from the moment they are made and take no place here
        if (pdaTab == 2) {
            for (int h = 0; h < Inventario.NH; h++) {
                if (inv.tiene[h] && (equipoDe(1000 + h) >= 0 || armaDe(1000 + h) >= 0)) {
                    listaPda[nPda++] = 1000 + h;
                }
            }
        }
        if (posPda >= nPda) {
            posPda = Math.max(0, nPda - 1);
        }
        selPda = nPda > 0 ? listaPda[posPda] : -1;
    }

    /**
     * Which PDA page an item belongs to. It is read from the recipe that produces it, so new
     * items land on the right page without keeping a second table in sync: survival recipes
     * are supplies, tool and base recipes are equipment, and anything without a recipe (raw
     * ore, plants, fish) is a resource.
     */
    private static int catPda(int it) {
        for (int r = 0; r < Inventario.RECETAS.length; r++) {
            if (Inventario.RECETAS[r].item == it) {
                int c = Inventario.RECETAS[r].cat;
                // survival and mission things (flares, air bladder, beacon) are supplies;
                // tool and base recipes are equipment; everything else is a resource
                return (c == 1 || c == 4) ? 1 : (c == 2 || c == 3 ? 2 : 0);
            }
        }
        return 0;
    }

    /**
     * A repair kit on the Remora: a patch, not a repair. +20 % hull and it runs again; only
     * the welder (later in the story) brings it back to 100 %. Aboard, or next to it.
     */
    private void usarKit() {
        if (!inv.tiene[Inventario.H_REMORA] || !(enRemora || cercaRemora())) {
            avisar(T.s(1090));
            return;
        }
        if (rCasco >= 100) {
            avisar(T.s(895));
            return;
        }
        inv.cant[Inventario.KIT]--;
        rCasco = Math.min(100, rCasco + 20);
        rAveriada = false;
        avisar(T.s(862) + (int) rCasco + T.s(799));
        Sonido.tocar(Sonido.FABRICAR);
    }

    /** what "use" means for an item, or null */
    private static String usoDe(int i) {
        if (i == Inventario.AGUA) {
            return T.s(842);
        }
        if (i == Inventario.PEZ || i == Inventario.PEZ_COCIDO || i == Inventario.SOPA
                || (i >= Inventario.LAZOFIN && i <= Inventario.HONGO)) {
            return T.s(866);
        }
        if (i == Inventario.BOTIQUIN) {
            return T.s(874);
        }
        if (i == Inventario.KIT) {
            return T.s(1000);
        }
        if (i == Inventario.VENDA) {
            return T.EN ? "Bandage" : "Vendarse";
        }
        if (i == Inventario.ANTIDOTO) {
            return T.s(1086);
        }
        if (i == Inventario.BALIZA) {
            return T.s(953);
        }
        if (i == Inventario.HABITAT || i == Inventario.SENAL) {
            return T.s(865);
        }
        return null;
    }

    /** the hand-equipment slot an entry goes to (EQ_*), or -1 */
    private static int equipoDe(int c) {
        if (c == Inventario.BOYA) {
            return EQ_BOYA;
        }
        if (c == Inventario.BENGALA) {
            return EQ_BENGALA;
        }
        if (c == 1000 + Inventario.H_SOLDADOR) {
            return EQ_SOLDADOR;
        }
        if (c == 1000 + Inventario.H_LINTERNA) {
            return EQ_LINTERNA;
        }
        if (c == 1000 + Inventario.H_ESCANER) {
            return EQ_ESCANER;
        }
        if (c == 1000 + Inventario.H_IMPULSOR) {
            return EQ_IMPULSOR;
        }
        return -1;
    }

    /** the weapon an entry is (ARMA_*), or -1 */
    private static int armaDe(int c) {
        return c == 1000 + Inventario.H_CUCHILLO ? ARMA_CUCHILLO
                : (c == 1000 + Inventario.H_VARA ? ARMA_VARA : (c == 1000 + Inventario.H_ARPON ? ARMA_ARPON : -1));
    }

    private void opcion(String s, int acc) {
        menuOp[nMenu] = s;
        menuAcc[nMenu++] = acc;
    }

    private void abrirMenuPda() {
        int c = selPda;
        nMenu = 0;
        if (c < 0) {
            return;
        }
        int eq = equipoDe(c), ar = armaDe(c);
        if (c < 1000 && usoDe(c) != null) {
            opcion(usoDe(c), A_USAR);
        }
        if (eq >= 0) {
            boolean enMano = deDerecha(eq) ? herr == eq : equipo == eq;
            opcion(enMano ? T.s(929) : (deDerecha(eq) ? T.s(909) : T.s(910)), enMano ? A_GUARDAR : A_EQUIPAR);
        }
        if (ar >= 0 && !(arma == ar && armaEnMano())) {
            opcion(T.s(909), A_EQUIPAR);
        }
        if (c < 1000 && !Inventario.deHistoria(c)) {
            opcion(T.s(1084), A_TIRAR);
        }
        if (nMenu == 0) {
            avisar(c >= 1000 ? (ar >= 0 ? T.s(1099) : T.s(934))
                    : T.s(911));
            return;
        }
        opcion(T.s(251), A_CANCELAR);
        menuPda = 0;
        Sonido.tocar(Sonido.CLICK);
    }

    private void ejecutarMenuPda(int acc) {
        int c = selPda;
        menuPda = -1;
        switch (acc) {
        case A_USAR:
            usarObjeto();
            break;
        case A_EQUIPAR:
            if (armaDe(c) >= 0) {
                arma = armaDe(c);
                herr = EQ_NADA;
                avisar(T.s(969) + ARMA_NOMBRE[arma]);
                Sonido.tocar(Sonido.CLICK);
            } else {
                equipar(equipoDe(c));
            }
            break;
        case A_GUARDAR:
            if (deDerecha(equipoDe(c))) {
                herr = EQ_NADA;
                avisar(T.EN ? "Weapon back in the right hand" : "El arma vuelve a la mano derecha");
                Sonido.tocar(Sonido.CLICK);
                break;
            }
            equipar(EQ_NADA);
            break;
        case A_TIRAR:
            inv.cant[c]--;
            avisar(T.s(1085) + Inventario.NOMBRE[c]);
            break;
        default:
            break;
        }
    }

    private void actualizarPda(Entrada in) {
        listarPda();
        if (menuPda >= 0) {
            // the action menu: up/down, X choose, O close
            if (in.pulso(Entrada.CIRCULO) || in.pulso(Entrada.TRIANGULO)) {
                menuPda = -1;
                return;
            }
            if (in.pulso(Entrada.ABAJO)) {
                menuPda = (menuPda + 1) % nMenu;
            }
            if (in.pulso(Entrada.ARRIBA)) {
                menuPda = (menuPda + nMenu - 1) % nMenu;
            }
            if (in.pulso(Entrada.X) || in.pulso(Entrada.CUADRADO)) {
                ejecutarMenuPda(menuAcc[menuPda]);
            }
            return;
        }
        if (in.pulso(Entrada.TRIANGULO) || in.pulso(Entrada.CIRCULO)) {
            estado = enCapsula ? INTERIOR : JUEGO;
            return;
        }
        if (in.pulso(Entrada.DER)) {
            pdaTab = (pdaTab + 1) % 3;
            posPda = 0;
            menuPda = -1;
            Sonido.tocar(Sonido.CLICK);
            listarPda();
            return;
        }
        if (in.pulso(Entrada.IZQ)) {
            pdaTab = (pdaTab + 2) % 3;
            posPda = 0;
            menuPda = -1;
            Sonido.tocar(Sonido.CLICK);
            listarPda();
            return;
        }
        if (nPda > 0 && in.pulso(Entrada.ABAJO)) {
            posPda = (posPda + 1) % nPda;
        }
        if (nPda > 0 && in.pulso(Entrada.ARRIBA)) {
            posPda = (posPda + nPda - 1) % nPda;
        }
        selPda = nPda > 0 ? listaPda[posPda] : -1;
        if (in.pulso(Entrada.R)) {
            if (registrosLeidos() > 0) {
                leyendo = otroRegistro(REGISTROS.length - 1, 1); // the first one read
                estado = LEYENDO;
            } else {
                avisar(T.s(833));
            }
            return;
        }
        if (in.pulso(Entrada.L)) {
            estado = BESTIARIO;
            Sonido.tocar(Sonido.PDA);
            return;
        }
        if (in.pulso(Entrada.CUADRADO)) {
            estado = MAPA;
            Sonido.tocar(Sonido.PDA);
            return;
        }
        if (in.pulso(Entrada.X)) {
            abrirMenuPda();
        }
    }

    /** "use" on the selected item (eat, drink, heal, launch, place) */
    private void usarObjeto() {
        if (selPda < 0 || selPda >= 1000 || inv.cant[selPda] <= 0) {
            return;
        }
        if (selPda == Inventario.PEZ) {
            inv.cant[selPda]--;
            comida = Math.min(100, comida + 14);
            agua = Math.min(100, agua + 4);
            avisar(T.s(868));
            Sonido.tocar(Sonido.COMER);
            comerCrudo();
        } else if (selPda == Inventario.CABALLITO_CRUDO) {
            comer(10, 8, 0, T.s(853));
            pulmones = 60;
            comerCrudo();
        } else if (selPda == Inventario.LAZOFIN_COCIDO) {
            comer(20, 16, 0, T.s(956));
        } else if (selPda == Inventario.FAROLILLO_COCIDO) {
            comer(20, 4, 0, T.s(923));
        } else if (selPda == Inventario.CARACOL_COCIDO) {
            comer(28, 2, 0, T.s(858));
        } else if (selPda == Inventario.CANDIL_COCIDO) {
            comer(22, 4, 6, T.s(857));
        } else if (selPda == Inventario.CABALLITO_COCIDO) {
            comer(20, 12, 0, T.s(852));
        } else if (selPda == Inventario.LAZOFIN) {
            comer(8, 12, 0, T.s(957));
            agil = 45;
            comerCrudo();
        } else if (selPda == Inventario.FAROLILLO) {
            comer(10, 2, 0, T.s(924));
            vision = 90;
            comerCrudo();
        } else if (selPda == Inventario.CARACOL) {
            comer(18, -6, 0, T.s(859));
            comerCrudo();
        } else if (selPda == Inventario.CAMARONES) {
            comer(16, 0, -8, T.s(856));
            quemado = Math.max(quemado, 5);
            comerCrudo();
        } else if (selPda == Inventario.CAMARONES_ASADOS) {
            comer(28, 0, 0, T.s(855));
        } else if (selPda == Inventario.CANDIL) {
            comer(12, 2, 8, T.s(1003));
        } else if (selPda == Inventario.FRUTO) {
            comer(6, 12, 0, T.s(925));
        } else if (selPda == Inventario.HONGO) {
            comer(4, 0, 25, T.s(935));
            mareo = 20;
        } else if (selPda == Inventario.PEZ_COCIDO) {
            inv.cant[selPda]--;
            comida = Math.min(100, comida + 30);
            agua = Math.min(100, agua + 2);
            avisar(T.s(867));
            Sonido.tocar(Sonido.COMER);
        } else if (selPda == Inventario.HABITAT) {
            colocarBase();
        } else if (selPda == Inventario.SENAL) {
            colocarBaliza();
        } else if (selPda == Inventario.SOPA) {
            comer(25, 25, 5, T.s(1068));
        } else if (selPda == Inventario.BATERIA) {
            int ci = cargaIdx();
            if (ci < 0 && arma == ARMA_VARA && inv.tiene[Inventario.H_VARA]) {
                ci = 5;
            }
            if (ci < 0) {
                avisar(T.s(908));
            } else if (carga[ci] > 95) {
                avisar(T.s(912));
            } else {
                inv.cant[selPda]--;
                carga[ci] = 100;
                avisar(T.s(1004));
                Sonido.tocar(Sonido.FABRICAR);
            }
        } else if (selPda == Inventario.KIT) {
            usarKit();
        } else if (selPda == Inventario.VENDA) {
            if (sangrado <= 0) {
                avisar(T.EN ? "You are not bleeding" : "No estás sangrando");
            } else {
                inv.cant[selPda]--;
                vendaT = sangrado + 30;
                avisar(T.EN ? "Bandaged: the bleeding slows down" : "Vendado: el sangrado se frena");
                Sonido.tocar(Sonido.RECOGER);
            }
        } else if (selPda == Inventario.ANTIDOTO) {
            inv.cant[selPda]--;
            curarEstados();
            salud = Math.min(100, salud + 10);
            avisar(T.s(830));
            Sonido.tocar(Sonido.RECOGER);
        } else if (selPda == Inventario.BOTIQUIN) {
            inv.cant[selPda]--;
            salud = Math.min(100, salud + 50);
            avisar(T.s(1091));
            Sonido.tocar(Sonido.RECOGER);
        } else if (selPda == Inventario.BALIZA) {
            if (fuera && historia.enCresta(px, pz)) {
                inv.cant[selPda]--;
                estado = JUEGO;
                empezarCine(CINE_BALIZA);
                Log.d("historia: baliza superficial lanzada");
                return;
            }
            avisar(fuera ? (T.EN ? "Here the crater walls block the signal: go to the shallows crest (marked)"
                    : "Aquí las paredes del cráter tapan la señal: ve a la cresta del bajío (marcada)") : T.s(952));
        } else if (selPda == Inventario.AGUA) {
            inv.cant[selPda]--;
            agua = Math.min(100, agua + 30);
            avisar(T.s(843));
            Sonido.tocar(Sonido.COMER);
        }
    }

    /** test travel: jump to a point inside the given biome, a few metres above the floor */
    /** test builds only (LUGAR=n ./build.sh): start in front of story place n, looking at it */
    private boolean desfile2;
    boolean pruebaBestiario, pruebaEscena;
    private int tiempoPrueba;

    private void probarLugar() {
        try {
            // POS="x,z,rumbo" (pruebas): start at that point of the crater, looking that way
            String bz = j2me.VM.getAppProperty("Abisal-Baliza");
            pruebaBaliza = bz != null && bz.length() > 0;
            String cu = j2me.VM.getAppProperty("Abisal-Cueva");
            if (cu != null && cu.length() > 0) {
                pruebaCueva = 1;
                pruebaCuevaDentro = cu.trim().equals("2");
            }
            String ps = j2me.VM.getAppProperty("Abisal-Pos");
            if (ps != null && ps.length() > 0) {
                ps = ps.trim();
                int c1 = ps.indexOf(','), c2 = ps.indexOf(',', c1 + 1);
                px = Float.parseFloat(ps.substring(0, c1));
                pz = Float.parseFloat(ps.substring(c1 + 1, c2));
                yaw = Float.parseFloat(ps.substring(c2 + 1));
                py = Math.min(-2, Terreno.altura(px, pz) + 2.5f);
                pitch = -8;
                tutorial = TUTORIAL.length;
                o2Infinito = true;
            }
        } catch (Throwable e) {
            Log.d("prueba: POS mal escrita: " + e);
        }
        try {
            // ESCENA=n (pruebas): on the spot of story place n, with what it needs, and [] pressed
            String es = j2me.VM.getAppProperty("Abisal-Escena");
            if (es != null && es.length() > 0) {
                int i = Integer.parseInt(es.trim());
                int[] etapas = { 2, 3, 4, 6, 7, 14, 15, 9, 10, 11, 12, 16 };
                historia.etapa = etapas[i];
                historia.radioOida = 20;
                historia.caja = 2;
                historia.radioReparada = true;
                inv.tiene[Inventario.H_CUCHILLO] = true;
                inv.tiene[Inventario.H_TRAJE_RAD2] = true;
                inv.cant[Inventario.FRAGMENTO] = 3;
                if (i == Historia.SANTUARIO) {
                    inv.cant[Inventario.DIAPASON] = 1;
                }
                if (i == Historia.MADRE) {
                    inv.cant[Inventario.LLAVE] = 1;
                }
                float[] q = new float[3];
                historia.puntoUso(i, q);
                px = q[0];
                py = q[1];
                pz = q[2];
                yaw = 0;
                pitch = 0;
                tutorial = TUTORIAL.length;
                o2Infinito = true;
                pruebaEscena = true;
                Log.d("prueba: escena del lugar " + i + " en " + (int) px + "," + (int) py + "," + (int) pz);
            }
        } catch (Throwable e) {
            Log.d("prueba: ESCENA mal escrita: " + e);
        }
        try {
            // BESTIARIO=n (pruebas): every entry known, the bestiary open on entry n
            String be = j2me.VM.getAppProperty("Abisal-Bestiario");
            if (be != null && be.length() > 0) {
                for (int i = 0; i < Bestiario.N; i++) {
                    bestiario.conocido[i] = true;
                }
                bestiario.sel = Integer.parseInt(be.trim());
                tutorial = TUTORIAL.length;
                o2Infinito = true;
                pruebaBestiario = true;
            }
        } catch (Throwable e) {
            Log.d("prueba: BESTIARIO mal escrito: " + e);
        }
        try {
            // HERRAMIENTA="arma,equipo[,horas]" (pruebas): every tool, those two in hand
            String hz = j2me.VM.getAppProperty("Abisal-Herramienta");
            if (hz != null && hz.length() > 0) {
                hz = hz.trim();
                int c1 = hz.indexOf(',');
                int c2 = hz.indexOf(',', c1 + 1);
                for (int i = 0; i < inv.tiene.length; i++) {
                    inv.tiene[i] = true;
                }
                inv.tiene[Inventario.H_LINTERNA2] = false;
                arma = Integer.parseInt(hz.substring(0, c1));
                equipo = Integer.parseInt(c2 > 0 ? hz.substring(c1 + 1, c2) : hz.substring(c1 + 1));
                if (deDerecha(equipo)) {
                    herr = equipo;
                    equipo = EQ_NADA;
                }
                if (c2 > 0) {
                    tiempo += CICLO / 24 * Integer.parseInt(hz.substring(c2 + 1));
                }
                linterna = true;
                tutorial = TUTORIAL.length;
                o2Infinito = true;
                Log.d("prueba: herramientas " + hz);
            }
        } catch (Throwable e) {
            Log.d("prueba: HERRAMIENTA mal escrita: " + e);
        }
        try {
            String d = j2me.VM.getAppProperty("Abisal-Desfile");
            if (d != null && d.trim().equals("7")) {
                // DESFILE=7: the mid-sized hunters come after 5 seconds in their zones
                depredadores.prisa();
                tutorial = TUTORIAL.length;
                o2Infinito = true;
                d = null;
            }
            if (d != null && (d.trim().equals("5") || d.trim().equals("6"))) {
                // DESFILE=5 / 6: start aboard the Remora / the Batel (to try their weapon)
                inv.tiene[Inventario.H_REMORA] = true;
                inv.tiene[Inventario.H_BATEL] = d.trim().equals("6");
                py = Math.max(py, Terreno.altura(px, pz) + 5);
                rx = px;
                ry = py;
                rz = pz;
                rRumbo = yaw;
                enRemora = true;
                Sonido.remoraEmpezar();
                tutorial = TUTORIAL.length;
                o2Infinito = true;
                d = null;
            }
            if (d != null && d.trim().equals("4")) {
                // DESFILE=4: start inside the capsule (to look at the cabin)
                enCapsula = true;
                estado = INTERIOR;
                interior.entrar();
                tutorial = TUTORIAL.length;
                d = null;
            }
            if (d != null && d.length() > 0) {
                Peces.desfile = true;
                desfile2 = d.trim().equals("2");
                // DESFILE=3: only the zones' own species (18 onwards), close up
                Peces.desfileDesde = d.trim().equals("3") ? 18 : 0;
                yaw = 0;
                pitch = 0;
                py = Math.max(py, Terreno.altura(px, pz) + 4.5f);
                tutorial = TUTORIAL.length;
                o2Infinito = true;
                Log.d("prueba: desfile de peces");
            }
        } catch (Throwable e) {
        }
        String v = null;
        try {
            v = j2me.VM.getAppProperty("Abisal-Lugar");
        } catch (Throwable e) {
        }
        if (v == null || v.length() == 0) {
            return;
        }
        int i = Integer.parseInt(v.trim());
        float d = i == Historia.MADRE ? 50 : (i == Historia.SANTUARIO ? 20 : (i == 1 ? 15 : (i == Historia.SENSOR_A ? 4 : (i == 0 ? 5 : 10))));
        float lx = historia.lx[i], ly = historia.ly[i], lz = historia.lz[i];
        px = lx + d * 0.7f;
        pz = lz + d * 0.7f;
        float suelo = Terreno.altura(px, pz);
        py = Math.min(-3, Math.max(suelo + 3, ly + (i == Historia.MADRE ? 30 : (i == Historia.SANTUARIO ? 9 : 2.5f))));
        yaw = j2me.FMath.atan2(-(lx - px), -(lz - pz)) * 57.29578f;
        pitch = j2me.FMath.atan2(ly + (i == Historia.MADRE ? 15 : 1.5f) - py, d) * 57.29578f;
        historia.tomado[Historia.SENSOR_A] = historia.tomado[Historia.SENSOR_B] = true;
        if (i == 0) {
            // test: off to the side of the container, so the scene has to bring the camera round
            px = historia.puertaX(3.5f);
            pz = historia.puertaZ(3.5f);
            py = puertaY() + 0.5f;
            yaw = j2me.FMath.atan2(-(lx - px), -(lz - pz)) * 57.29578f;
            pitch = -8;
        }
        if (i == 0 && historia.etapa < 2) {
            // the container's scene: the story as if the radio had just sent the diver here
            historia.etapa = 2;
            historia.radioOida = 2;
            historia.caja = 2;
            historia.radioReparada = true;
        }
        o2Infinito = true;
        tutorial = TUTORIAL.length; // the hint camera would turn the view away
        linterna = true;
        Log.d("prueba: delante de " + Historia.NOMBRE_LUGAR[i]);
    }

    void viajar(int zona) {
        if (zona == SENAL) {
            // test: next to the current mission signal
            if (historia.objetivo() < 0) {
                avisar(T.s(985));
                return;
            }
            float lejosObj = historia.objetivo() == Historia.MADRE ? 42 : 12;
            px = historia.objX() + lejosObj;
            pz = historia.objZ() + lejosObj;
            py = Math.min(-4, Math.max(Terreno.altura(px, pz) + 4, historia.objY() - 10));
            vx = vy = vz = 0;
            mundo.cargarTodo(px, pz);
            avisar("Viaje de prueba: junto a la señal");
            Log.d("prueba: viaje a la senal (" + (int) px + "," + (int) py + "," + (int) pz + ")");
            return;
        }
        float[] pt = new float[2];
        if (Terreno.buscarPunto(zona, yaw, 0.25f, -5000, pt)) {
            px = pt[0];
            pz = pt[1];
            py = Math.min(-4, Terreno.altura(px, pz) + 4);
            vx = vy = vz = 0;
            long t0 = System.currentTimeMillis();
            mundo.cargarTodo(px, pz);
            Log.d("prueba: viaje a " + Mundo.nombreBioma(zona) + " (" + (int) px + "," + (int) py + "," + (int) pz
                    + ") en " + (System.currentTimeMillis() - t0) + " ms");
            avisar("Viaje de prueba: " + Mundo.nombreBioma(zona) + ", " + (int) -py + " m");
            return;
        }
        avisar("No se encontró un punto en " + Mundo.nombreBioma(zona));
    }

    /** fabricator tab and the recipes shown in it */
    int tabFab;
    private final int[] listaFab = new int[Inventario.RECETAS.length];

    private int recetasDeTab() {
        int n = 0;
        for (int i = 0; i < Inventario.RECETAS.length; i++) {
            if (Inventario.RECETAS[i].cat == tabFab) {
                listaFab[n++] = i;
            }
        }
        return n;
    }

    private void actualizarFabricador(Entrada in) {
        if (in.pulso(Entrada.CIRCULO) || in.pulso(Entrada.TRIANGULO)) {
            estado = enCapsula ? INTERIOR : JUEGO;
            return;
        }
        int nt = Inventario.CATEGORIAS.length;
        if (in.pulso(Entrada.R) || in.pulso(Entrada.DER)) {
            tabFab = (tabFab + 1) % nt;
            selFab = 0;
            Sonido.tocar(Sonido.CLICK);
        }
        if (in.pulso(Entrada.L) || in.pulso(Entrada.IZQ)) {
            tabFab = (tabFab + nt - 1) % nt;
            selFab = 0;
            Sonido.tocar(Sonido.CLICK);
        }
        int n = recetasDeTab();
        if (n == 0) {
            return;
        }
        if (in.pulso(Entrada.ABAJO)) {
            selFab = (selFab + 1) % n;
        }
        if (in.pulso(Entrada.ARRIBA)) {
            selFab = (selFab + n - 1) % n;
        }
        selFab = Math.min(selFab, n - 1);
        if (in.pulso(Entrada.X)) {
            Inventario.Receta r = Inventario.RECETAS[listaFab[selFab]];
            if (inv.fabricar(r)) {
                boolean mejora = r.herramienta >= 0 && equipoDe(1000 + r.herramienta) < 0
                        && armaDe(1000 + r.herramienta) < 0;
                avisar((mejora ? T.s(974) : T.s(918)) + r.nombre);
                if (r.herramienta == Inventario.H_TANQUE || r.herramienta == Inventario.H_TANQUE2) {
                    o2 = o2Max();
                }
                if (r.herramienta == Inventario.H_REMORA || r.herramienta == Inventario.H_BATEL) {
                    // a new hull (the Batel is a new vessel built on the Remora): 100 %
                    rCasco = 100;
                    rAveriada = false;
                    if (r.herramienta == Inventario.H_REMORA) {
                        cineRemoraPend = true;
                        // there is only ever one Remora: a new one is launched beside the hatch
                        // you made it at, and nothing is left behind wherever the old one was
                        rx = px + 4;
                        rz = pz + 3;
                        ry = Math.min(-2.5f, Math.max(py, Terreno.altura(rx, rz) + 2));
                        rRumbo = yaw;
                    }
                }
                if (r.herramienta == Inventario.H_ARPON) {
                    // the harpoon comes loaded: its first ten bolts are in the box
                    inv.cant[Inventario.VIROTE] += 10;
                    avisar(T.s(919));
                }
                Log.d("fabricado: " + r.nombre);
                Sonido.tocar(Sonido.FABRICAR);
                // a new hand tool goes straight into the empty left hand
                int eq = equipoDe(r.herramienta >= 0 ? 1000 + r.herramienta : r.item);
                if (eq >= 0 && deDerecha(eq) ? herr == EQ_NADA && !armaEnMano() : eq >= 0 && equipo == EQ_NADA) {
                    if (deDerecha(eq)) {
                        herr = eq;
                    } else {
                        equipo = eq;
                    }
                    avisar(T.s(918) + r.nombre + T.s(790));
                }
            } else if (r.herramienta >= 0 && inv.tiene[r.herramienta]) {
                avisar(T.s(1101) + r.nombre);
            } else {
                avisar(T.s(922) + Inventario.ingredientes(r));
            }
        }
    }


    private void actualizarPausa(Entrada in) {
        if (in.pulso(Entrada.START) || in.pulso(Entrada.CIRCULO)) {
            estado = estadoAntes;
            return;
        }
        if (!opcionPausa(selPausa)) {
            selPausa = 0;
        }
        if (in.pulso(Entrada.ABAJO)) {
            do {
                selPausa = (selPausa + 1) % 8;
            } while (!opcionPausa(selPausa));
        }
        if (in.pulso(Entrada.ARRIBA)) {
            do {
                selPausa = (selPausa + 7) % 8;
            } while (!opcionPausa(selPausa));
        }
        if (selPausa == 2 && (in.pulso(Entrada.DER) || in.pulso(Entrada.IZQ))) {
            // order: shallows, kelp, meadows, plateau, canyons, rifts, abyss
            int pos = 0;
            for (int q = 0; q < ORDEN_VIAJE.length; q++) {
                if (ORDEN_VIAJE[q] == zonaViaje) {
                    pos = q;
                }
            }
            pos = (pos + (in.pulso(Entrada.DER) ? 1 : ORDEN_VIAJE.length - 1)) % ORDEN_VIAJE.length;
            zonaViaje = ORDEN_VIAJE[pos];
        }
        if (in.pulso(Entrada.X)) {
            if (selPausa == 0) {
                estado = estadoAntes;
                Sonido.musicaEmpezar();
                humRemora = false;
            } else if (selPausa == 1) {
                Opciones.cruceta = !Opciones.cruceta;
                Opciones.guardar();
            } else if (selPausa == 2) {
                viajar(zonaViaje);
                estado = JUEGO;
                Sonido.musicaEmpezar();
                humRemora = false;
            } else if (selPausa == 3) {
                o2Infinito = !o2Infinito;
                Log.d("prueba: oxigeno infinito " + (o2Infinito ? "SI" : "NO"));
            } else if (selPausa == 4) {
                tiempo += CICLO / 8; // +3 hours
                Log.d("prueba: hora adelantada a " + reloj());
            } else if (selPausa == 5) {
                int[] dar = { Inventario.TITANIO, Inventario.COBRE, Inventario.CUARZO, Inventario.FIBRA,
                        Inventario.CORAL, Inventario.BULBO };
                for (int i = 0; i < dar.length; i++) {
                    for (int k = 0; k < 4; k++) {
                        inv.meter(dar[i]);
                    }
                }
                inv.tiene[Inventario.H_CUCHILLO] = true;
                inv.tiene[Inventario.H_LINTERNA] = true;
                inv.tiene[Inventario.H_TANQUE] = true;
                inv.tiene[Inventario.H_ALETAS] = true;
                inv.tiene[Inventario.H_RADAR] = true;
                inv.cant[Inventario.KIT]++;
                inv.cant[Inventario.CRISTAL_T] += 3;
                inv.cant[Inventario.LAMINA] += 2;
                inv.cant[Inventario.CIRCUITO] += 1;
                inv.cant[Inventario.BATERIA] += 1;
                inv.cant[Inventario.VIDRIO] += 1;
                inv.cant[Inventario.HABITAT] += 1;
                // 0.21: the hand equipment, the new weapon and the base modules
                inv.tiene[Inventario.H_SOLDADOR] = true;
                inv.tiene[Inventario.H_IMPULSOR] = true;
                inv.tiene[Inventario.H_VARA] = true;
                inv.tiene[Inventario.H_MOCHILA] = true; // 48 slots: the test kit fits
                inv.tiene[Inventario.H_ESCANER] = true;
                inv.tiene[Inventario.H_ARPON] = true;
                inv.cant[Inventario.SENAL] += 2;
                inv.tiene[Inventario.H_GRANJA] = true;
                inv.tiene[Inventario.H_RECARGA] = true;
                inv.cant[Inventario.BOYA] += 2;
                inv.cant[Inventario.BENGALA] += 3;
                rCasco = 45; // a damaged hull, to try the welder
                // and the Remora, parked a few metres ahead
                inv.tiene[Inventario.H_REMORA] = true;
                rx = px - j2me.FMath.sin(yaw * j2me.FMath.RAD) * 3;
                rz = pz - j2me.FMath.cos(yaw * j2me.FMath.RAD) * 3;
                ry = Math.max(Terreno.altura(rx, rz) + 1.5f, Math.min(-3, py));
                rRumbo = yaw;
                avisar("Prueba: materiales, herramientas y la Rémora");
                Log.d("prueba: materiales anadidos");
            } else if (selPausa == 6) {
                // test: complete the current mission and hear the radio at once
                Historia h = historia;
                h.radioReparada = true;
                inv.tiene[Inventario.H_PROFUNDIDAD] = true;
                inv.tiene[Inventario.H_REMORA] = true;
                int e = h.etapa;
                if (e >= 2 && e <= 4) {
                    h.tomado[e - 2] = true;
                } else if (e == 6 || e == 7) {
                    h.tomado[e == 6 ? Historia.SENSOR_A : Historia.SENSOR_B] = true;
                } else if (e >= 9 && e <= 11) {
                    h.tomado[Historia.FRAG + e - 9] = true;
                    inv.cant[Inventario.FRAGMENTO]++;
                } else if (e == 12) {
                    h.tomado[Historia.ORGANO] = true;
                    inv.cant[Inventario.DIAPASON]++;
                } else if (e == 13) {
                    inv.tiene[Inventario.H_BATEL] = true;
                } else if (e == 14) {
                    h.tomado[Historia.SANTUARIO] = true;
                    inv.cant[Inventario.FRAGMENTO] = 0;
                    inv.cant[Inventario.DIAPASON] = 0;
                    inv.cant[Inventario.LLAVE]++;
                } else if (e == 15 && inv.cant[Inventario.LLAVE] == 0) {
                    inv.cant[Inventario.LLAVE]++;
                } else if (e == 16) {
                    h.tomado[Historia.REACTOR] = true;
                    inv.tiene[Inventario.H_TRAJE_RAD2] = true;
                }
                if (e < (Historia.DEMO ? Historia.FIN_DEMO : 17)) {
                    h.etapa++;
                }
                h.radioOida = h.etapa;
                avisar("Prueba: misión " + h.etapa + " - " + h.mision());
                Log.d("prueba: historia en etapa " + h.etapa);
            } else {
                salirAlTitulo = true;
                Log.d("volviendo al titulo");
            }
        }
    }

    // ------------------------------------------------------------------ drawing

    /** water colour and visibility from the depth of the camera */
    private int colorAgua;

    // ------------------------------------------------------------------ day and night

    /** a full day lasts 20 minutes; a new game starts at 09:00, in full daylight */
    static final float CICLO = 1200;
    static final float INICIO = 0.125f * CICLO;

    /** fraction of the day: 0 = sunrise (06:00), 0.25 = noon, 0.5 = sunset, 0.75 = midnight */
    float horaDia() {
        float f = ((tiempo + INICIO) % CICLO) / CICLO;
        return f < 0 ? f + 1 : f;
    }

    /** daylight 0.08 (moonlit night) .. 1 (day), smooth through dusk and dawn */
    float luzDia() {
        float s = j2me.FMath.sin(horaDia() * 2 * j2me.FMath.PI);
        float l = (s + 0.12f) / 0.42f;
        l = l < 0 ? 0 : (l > 1 ? 1 : l);
        l = l * l * (3 - 2 * l);
        return 0.02f + 0.98f * l;
    }

    String reloj() {
        float h = (6 + horaDia() * 24) % 24;
        int hh = (int) h;
        int mm = (int) ((h - hh) * 60);
        return (hh < 10 ? "0" : "") + hh + ":" + (mm < 10 ? "0" : "") + mm;
    }

    private int nocheAvisada = -1;

    private void avisoNoche(float l) {
        int noche = l < 0.3f ? 1 : 0;
        if (noche != nocheAvisada) {
            if (nocheAvisada >= 0) {
                avisar(noche == 1 ? T.s(829) : T.s(828));
            }
            nocheAvisada = noche;
        }
    }

    private int cieloArriba, cieloHorizonte;

    /** sky colours for the current daylight: day, sunset glow, night */
    private void colorCielo(float l) {
        if (l >= 0.6f) {
            cieloArriba = 0x3d8fd0;
            cieloHorizonte = 0xc4e4f0;
        } else if (l >= 0.25f) {
            float k = (l - 0.25f) / 0.35f;
            cieloArriba = Terreno.mezcla(0x34427e, 0x3d8fd0, k);
            cieloHorizonte = Terreno.mezcla(0xf0a466, 0xc4e4f0, k);
        } else {
            float k = l / 0.25f;
            cieloArriba = Terreno.mezcla(0x040818, 0x34427e, k);
            cieloHorizonte = Terreno.mezcla(0x15233f, 0xf0a466, k);
        }
    }

    /** 0 = bright daylight shallows .. 1 = night or the deep: how much a lamp shows */
    float oscuridad() {
        float tt = Math.min(1, -py / 260f);
        return Math.max((1 - luzDia()) * (1 - 0.6f * tt), tt);
    }

    private void ajustarAgua() {
        float l = luzDia();
        avisoNoche(l);
        if (fuera) {
            // open air: haze in the colour of the horizon, long view, light of the hour
            colorCielo(l);
            colorAgua = cieloHorizonte;
            lejos = 110;
            fog.setColor(colorAgua);
            fog.setLinear(30, lejos);
            sol.setIntensity(0.9f * l);
            amb.setIntensity(0.2f + 0.35f * l);
            return;
        }
        float prof = -py;
        float tt = Math.min(1, prof / 260f);
        // deep water is dark navy, not black: the relief still reads and glowing flora
        // stands out (the flashlight lights it up properly)
        colorAgua = Terreno.mezcla(0x2a8fb0, 0x010a10, j2me.FMath.sqrt(tt));
        lejos = 56 - 22 * tt;
        // NOTE: no distance scaling here: closing the fog kills the immersion. The adaptive
        // quality only drives the LOD of distant plants (see Mundo.dibujar).
        // the outer shelf reads colder and paler than the crater: less silt, more open water
        if (Terreno.bioma(px, pz) == Terreno.LLANURA) {
            colorAgua = Terreno.mezcla(colorAgua, 0x3f7f86, 0.3f);
            lejos += 8;
        }
        // night: the shallows go dark navy and visibility drops (the deep is dark anyway)
        float noche = (1 - l) * (1 - 0.6f * tt);
        colorAgua = Terreno.mezcla(colorAgua, 0x000306, noche * 0.97f);
        lejos *= 1 - 0.62f * noche;
        float luz = 1 - 0.88f * tt;
        sol.setIntensity((0.01f + 0.48f * luz) * l);
        amb.setIntensity((0.12f + 0.6f * luz) * (1 - 0.95f * noche));
        // a lamp cuts through the murk: in the dark the visible range grows and the haze
        // starts further away (the spot itself lights up what is in front)
        if (vision > 0) {
            // night vision: the dark water reads clearly for a while
            float kv = Math.min(1, vision / 5);
            amb.setIntensity(amb.getIntensity() + 0.45f * kv);
            colorAgua = Terreno.mezcla(colorAgua, 0x1a4a3a, 0.35f * kv);
        }
        float oscuro = Math.max(noche, tt);
        if ((enRemora ? farosActivos() : linternaEncendida()) && oscuro > 0.15f) {
            // the lamp lights what it touches, it does not light up the water: the haze
            // stays dark (no milky veil), but it starts much further away so everything
            // near is crisp, and surfaces get enough light to read clearly
            float k = Math.min(1, (oscuro - 0.15f) * 2);
            float extra = enRemora ? 1.2f : (inv.tiene[Inventario.H_LINTERNA2] ? 1.22f : 1.12f);
            lejos = Math.min(62, lejos * (1 + (extra - 1) * k));
            fog.setColor(colorAgua);
            fog.setLinear(lejos * (0.15f + (enRemora ? 0.45f : 0.3f) * k), lejos);
            if (enRemora) {
                amb.setIntensity(amb.getIntensity() + 0.48f * k);
            } else {
                // the lamp's spill: a soft fill around the diver (less than the Remora's)
                amb.setIntensity(amb.getIntensity() + (inv.tiene[Inventario.H_LINTERNA2] ? 0.3f : 0.22f) * k);
            }
        } else {
            fog.setColor(colorAgua);
            fog.setLinear(lejos * 0.15f, lejos);
        }
    }

    /** last mesh loaded by m3g() */
    private Mesh m3gUltima;

    /** a one-piece Blender model from assets/modelos (null if the file is missing) */
    private Mesh m3g(String nombre, Fog fog) {
        m3gUltima = ModeloM3G.malla("/modelos/" + nombre + ".m3g", fog, 255, true);
        return m3gUltima;
    }

    /** a hull-like model with the pixel-art plating box-projected over it */
    private Mesh m3gPanel(String nombre, Fog fog) {
        Mesh[] p = ModeloM3G.partes("/modelos/" + nombre + ".m3g", fog, 1, 255, true, Texturas.panel(), 2f);
        m3gUltima = p == null ? null : p[0];
        return m3gUltima;
    }

    /** frames drawn with the full scene since a menu opened (then the screen is kept) */
    private int fondoMenuFrames, fondoMenuEstado = -1;

    void dibujar(Graphics g) {
        boolean menu = estado == PDA || estado == MAPA || estado == BESTIARIO || estado == LEYENDO;
        if (estado == INTERIOR || (enCapsula && (menu || estado == FABRICADOR || estado == PAUSA))) {
            // inside the pod: its own scene while walking, a flat backdrop for the menus
            long t3d = System.currentTimeMillis();
            if (estado == INTERIOR || estado == FABRICADOR) {
                interior.dibujar(this, g, g3d);
            } else {
                fondoMenu(g);
            }
            long t2d = System.currentTimeMillis();
            ms3d = t2d - t3d;
            dibujarMenu(g);
            if (avisoT > 0 && aviso != null) {
                g.setColor(0x0b1d26);
                g.fillRect(0, Juego.H - 30, Juego.W, 13);
                g.setColor(0xffffff);
                Iconos.texto(g, aviso, Juego.W / 2, Juego.H - 28, Graphics.TOP | Graphics.HCENTER);
            }
            if (verDevlog) {
                dibujarDevlog(g);
            }
            ms2d = System.currentTimeMillis() - t2d;
            contarFrame();
            return;
        }
        if (menu) {
            // out in the water the game stays visible behind the menu, frozen: the sea is
            // drawn once (with the menu on top) and the screen is kept between frames, so
            // only the panel is redrawn after that - the menu costs no 3D at all
            long t0 = System.currentTimeMillis();
            if (estado != fondoMenuEstado) {
                fondoMenuEstado = estado; // another menu (other panel size): repaint the scene
                fondoMenuFrames = 0;
            }
            if (fondoMenuFrames < 2) {
                // two frames: one per screen buffer, both get the full picture
                j2me.Pad.conservarPantalla(true);
                fondoMenuFrames++;
                dibujarMar(g);
            } else {
                dibujarMenu(g);
                if (verDevlog) {
                    dibujarDevlog(g);
                }
                ms3d = 0;
                ms2d = System.currentTimeMillis() - t0;
            }
            contarFrame();
            return;
        }
        if (fondoMenuFrames > 0) {
            fondoMenuFrames = 0;
            fondoMenuEstado = -1;
            j2me.Pad.conservarPantalla(false);
        }
        dibujarMar(g);
        contarFrame();
    }

    /** the panel for the current menu state */
    private void dibujarMenu(Graphics g) {
        if (estado == FABRICADOR) {
            dibujarFabricador(g);
        } else if (estado == PAUSA) {
            dibujarPausa(g);
        } else if (estado == PDA) {
            dibujarPda(g);
        } else if (estado == LEYENDO) {
            dibujarRegistro(g);
        } else if (estado == BESTIARIO) {
            bestiario.dibujar(g, this);
        } else if (estado == MAPA) {
            mapa.dibujar(g, this);
        }
    }

    /** cheap backdrop for the menus: no 3D at all, just a dark gradient band */
    private void fondoMenu(Graphics g) {
        g.setColor(0x081519);
        g.fillRect(0, 0, Juego.W, Juego.H);
        g.setColor(0x0d2028);
        g.fillRect(0, 0, Juego.W, 46);
        g.fillRect(0, Juego.H - 40, Juego.W, 40);
        g.setColor(0x1d4652);
        g.drawLine(0, 45, Juego.W - 1, 45);
        g.drawLine(0, Juego.H - 41, Juego.W - 1, Juego.H - 41);
    }

    /** 0.68 .. 1: how far the world is drawn. Adaptive, so long frames fix themselves. */
    float calidad = 1f;
    private float frameMs = 33f;
    private long frameT0 = System.currentTimeMillis();
    private int ajusteTic;

    private void contarFrame() {
        fpsCuenta++;
        long ahora = System.currentTimeMillis();
        long dtF = ahora - frameT0;
        frameT0 = ahora;
        if (dtF > 0 && dtF < 400) {
            frameMs += (dtF - frameMs) * 0.12f; // smoothed frame time
        }
        if (ahora - fpsT0 >= 1000) {
            fps = (int) (fpsCuenta * 1000 / (ahora - fpsT0));
            fpsCuenta = 0;
            fpsT0 = ahora;
        }
        // adjust the draw distance at most twice a second, with room to settle
        if (++ajusteTic >= 45) {
            ajusteTic = 0;
            if (frameMs > 37f && calidad > 0.68f) {
                calidad = Math.max(0.68f, calidad - 0.06f);
            } else if (frameMs < 28f && calidad < 1f) {
                calidad = Math.min(1f, calidad + 0.04f);
            }
        }
    }

    private void dibujarMar(Graphics g) {
        ajustarAgua();
        int horizonte = Juego.H / 2 + (int) (j2me.FMath.tan(pitch * j2me.FMath.RAD) * FOCAL);
        if (fuera) {
            // sky: zenith colour fading to the horizon colour (the sea covers the rest)
            for (int y = 0; y < Juego.H; y += 24) {
                float f = (horizonte - y) / 220f;
                g.setColor(Terreno.mezcla(cieloHorizonte, cieloArriba, f));
                g.fillRect(0, y, Juego.W, 24);
            }
            float l = luzDia();
            if (l < 0.35f) {
                dibujarEstrellas(g, horizonte, (0.35f - l) / 0.35f);
            }
        } else {
            // background: the fog colour, a little lighter towards the surface when looking up
            int arriba = Terreno.mezcla(colorAgua, 0x9fe6f0, py > -40 ? 0.35f * (1 + py / 40) : 0);
            for (int y = 0; y < Juego.H; y += 24) {
                float f = (horizonte - y) / 160f;
                g.setColor(Terreno.mezcla(colorAgua, arriba, f));
                g.fillRect(0, y, Juego.W, 24);
            }
        }
        long t3d = System.currentTimeMillis();
        Log.fase(Log.F_3D);
        g3d.bindTarget(g, true, 0);
        g3d.clear(fondo);
        // a fixed, generous far plane: the fog is what hides things, never the camera clip.
        // (tying it to lejos made geometry - even the pod - vanish when night closed the fog)
        // the far plane follows the fog with a 30 m margin (the pod used to pop out at night
        // when it was exactly the fog distance); a fixed 200 m made the PSP transform and clip
        // everything up to 200 m that the fog hid anyway: 3D time went from ~9 to ~15 ms
        cam.setPerspective(FOV, (float) Juego.W / Juego.H, 0.25f, Math.min(200f, lejos + 30));
        tc.setIdentity();
        tc.postTranslate(px + cineOx, py + cineOy, pz + cineOz);
        tc.postRotate(yaw, 0, 1, 0);
        tc.postRotate(pitch, 1, 0, 0);
        if (golpeCam > 0) {
            golpeCam -= dtDibujo;
            tc.postRotate(-golpeCam * 12, 1, 0, 0);
        }
        if (mareo > 0) {
            float km = Math.min(1, mareo / 4);
            tc.postRotate(j2me.FMath.sin(tiempo * 1.7f) * 7 * km, 0, 0, 1);
            tc.postRotate(j2me.FMath.sin(tiempo * 1.1f) * 4 * km, 1, 0, 0);
        }
        if (aturdido > 0) {
            tc.postRotate(j2me.FMath.sin(tiempo * 35) * 1.5f, 0, 0, 1);
        }
        if (latidoT > 2.8f && historia.latidoCerca(px, pz)) {
            tc.postRotate((latidoT - 2.8f) * 4 * j2me.FMath.sin(tiempo * 60), 0, 0, 1);
        }
        // the far-off Heartbeat: a shiver that grows the closer you are, never a quake
        if (sismoT > 0) {
            sismoT -= dtDibujo;
            float k = Math.min(1, sismoT);
            float amp = 0.12f + latidoCercaK * 0.9f;
            tc.postRotate(j2me.FMath.sin(tiempo * 55) * amp * k, 0, 0, 1);
            tc.postRotate(j2me.FMath.sin(tiempo * 47) * amp * 0.66f * k, 1, 0, 0);
        }
        // surface splash: the camera ducks for a moment as the water closes over it
        if (salpicT > 0) {
            salpicT -= dtDibujo;
            float k = Math.min(1, salpicT / 0.6f);
            tc.postTranslate(0, -0.35f * k, 0);
            tc.postRotate(j2me.FMath.sin(tiempo * 40) * 1.2f * k, 0, 0, 1);
        }
        if (alabeo != 0) {
            tc.postRotate(alabeo, 0, 0, 1);
        }
        g3d.setCamera(cam, tc);
        g3d.resetLights();
        tl.setIdentity();
        tl.postRotate(-65, 1, 0, 0);
        tl.postRotate(25, 0, 1, 0);
        g3d.addLight(sol, tl);
        g3d.addLight(amb, null);
        if (enRemora ? farosActivos() : linternaEncendida()) {
            // the spot shines along -Z of its transform, like the camera; the Remora's
            // headlights are stronger and wider than the hand flashlight
            // the handheld lamp: brighter and wider than before, but the improved one is a
            // clear step up (stronger, wider cone and a longer throw)
            // the hand lamp is stronger than before and spreads wider (the terrain is lit per
            // vertex, so a narrow cone missed most of it); the upgrade widens it a bit more
            // full strength in the dark; in daylight it only adds a little (it burnt things white)
            float oscFoco = 0.25f + 0.75f * Math.min(1, oscuridad() * 1.4f);
            foco.setIntensity((enRemora ? 4.2f : (inv.tiene[Inventario.H_LINTERNA2] ? 11.0f : 9.2f)) * oscFoco);
            foco.setSpotAngle(enRemora ? 50 : (inv.tiene[Inventario.H_LINTERNA2] ? 47 : 41));
            foco.setSpotExponent(enRemora ? 2 : (inv.tiene[Inventario.H_LINTERNA2] ? 1.8f : 2.4f));
            foco.setAttenuation(1, enRemora ? 0.006f : (inv.tiene[Inventario.H_LINTERNA2] ? 0.003f : 0.004f),
                    enRemora ? 0.0006f : (inv.tiene[Inventario.H_LINTERNA2] ? 0.00018f : 0.0003f));
            g3d.addLight(foco, tc);
        }
        // the two nearest burning flares light up their surroundings
        int bc = -1, bc2 = -1;
        float bd = 40 * 40, bd2 = 40 * 40;
        for (int i = 0; i < NBG; i++) {
            if (bgT[i] > 0) {
                float dx = bgX[i] - px, dy = bgY[i] - py, dz = bgZ[i] - pz;
                float d2 = dx * dx + dy * dy + dz * dz;
                if (d2 < bd) {
                    bd2 = bd;
                    bc2 = bc;
                    bd = d2;
                    bc = i;
                } else if (d2 < bd2) {
                    bd2 = d2;
                    bc2 = i;
                }
            }
        }
        if (!fuera) {
            for (int q = 0; q < 2; q++) {
                int b = q == 0 ? bc : bc2;
                if (b < 0) {
                    continue;
                }
                Light l = q == 0 ? luzBengala : luzBengala2;
                tl.setIdentity();
                tl.postTranslate(bgX[b], bgY[b] + 1.2f, bgZ[b]);
                float vida = Math.min(1, bgT[b] / 8); // it dims in its last seconds
                l.setIntensity((2.4f + j2me.FMath.sin(tiempo * 23 + q) * 0.4f) * vida);
                g3d.addLight(l, tl);
            }
        }
        float hx = fx;
        float hz = fz;
        float hl = j2me.FMath.sqrt(hx * hx + hz * hz);
        if (hl > 0.01f) {
            hx /= hl;
            hz /= hl;
        }
        if (fuera) {
            // only the sea and what floats on it: nothing below the surface is visible
            mundo.trisDibujados = 0;
            mundo.propsDibujados = 0;
            peces.dibujados = 0;
            t.setIdentity();
            // the wave mesh tiles every 48 m; it scrolls with the swell
            float desp = (tiempo * VEL_OLA) % 48;
            t.postTranslate(((int) (px / 48)) * 48f + desp - 144, 0, ((int) (pz / 48)) * 48f - 144);
            g3d.render(oceano, t);
        } else {
            mundo.lod = calidad;
            mundo.dibujar(g3d, px, py, pz, hx, hz, lejos);
            // the story places: container, Tetis module, crystal, sensors, glyph stones...
            // (before the hands, which change the camera)
            if (cine == CINE_LUGAR) {
                // where the left hand holds things, for the object flying into it
                vMano[0] = -0.30f;
                vMano[1] = -0.62f;
                vMano[2] = -0.70f;
                vMano[3] = 1;
                tc.transform(vMano);
                historia.mano[0] = vMano[0];
                historia.mano[1] = vMano[1];
                historia.mano[2] = vMano[2];
            }
            historia.dibujar(g3d, px, pz, lejos, tiempo);
        }
        // the capsule floats at the surface, bobbing gently. It is only drawn while the fog can
        // still show it: drawing it at 100+ m was pure waste when it was already white haze
        if (cine == CINE_BALIZA || historia.boyaLanzada) {
            // the surface beacon: bobbing on the swell, its antenna blinking red and blue
            float bx = cine == CINE_BALIZA ? boyaX : historia.boyaX, bz = cine == CINE_BALIZA ? boyaZ : historia.boyaZ;
            float ddx = bx - px, ddz = bz - pz;
            if (ddx * ddx + ddz * ddz < (lejos + 40) * (lejos + 40)) {
                float y = j2me.FMath.sin(tiempo * 0.9f) * 0.15f;
                if (cine == CINE_BALIZA && cineT < 1.3f) {
                    float k = cineT / 1.3f;
                    y += 2.2f * (1 - k * k); // dropped from the diver's hands
                }
                t.setIdentity();
                t.postTranslate(bx, y, bz);
                t.postRotate(j2me.FMath.sin(tiempo * 0.7f) * 5, 1, 0, 0);
                t.postRotate(j2me.FMath.sin(tiempo * 0.55f) * 4, 0, 0, 1);
                t.postScale(1.4f, 1.4f, 1.4f);
                g3d.render(mBoyaSup[0], t);
                if (cine != CINE_BALIZA || cineT > 3.5f) {
                    g3d.render(mBoyaSup[1 + ((int) (tiempo * 2.5f) & 1)], t);
                }
            }
        }
        if (px * px + pz * pz < 80 * 80 && cine != CINE_REMORA) {
            t.setIdentity();
            t.postTranslate(0, j2me.FMath.sin(tiempo * 0.8f) * 0.12f + 0.3f, 0);
            t.postRotate(j2me.FMath.sin(tiempo * 0.5f) * 2, 1, 0, 0);
            g3d.render(capsula, t);
        }
        // the Albatros: half buried on the outer shelf, its bridge still holding a last message
        float pdx = pecioX - px, pdz = pecioZ - pz;
        if (pdx * pdx + pdz * pdz < (lejos + 55) * (lejos + 55)) {
            t.setIdentity();
            t.postTranslate(pecioX, pecioY - 0.6f, pecioZ);
            t.postRotate(35, 0, 1, 0);
            t.postScale(1.5f, 1.5f, 1.5f); // a freighter, not a boat: ~54 m long
            g3d.render(pecio, t);
            if (!pecioLeido && ((int) (tiempo * 2) & 1) == 0) {
                // the black box's beacon, still blinking on the console
                t.postTranslate(0.9f, 3.97f, 11.35f);
                t.postScale(0.35f, 0.35f, 0.35f);
                g3d.render(balizaRoja, t);
            }
        }
        if (!enRemora) {
            if (!manosM3G) {
                dibujarManos(dtDibujo); // the old hands: no depth test, drawn here as before
            }
        } else if (farosActivos() && !fuera && oscuridad() > 0.1f) {
            // headlights: a wide pool of light ahead of the cockpit
            t.set(tc);
            t.postTranslate(0, -0.6f, -7);
            g3d.render(hazRemora, t);
        }
        dibujarArpon();
        dibujarOnda();
        dibujarBalizas(lejos);
        ecos.dibujar(g3d, px, pz, lejos, tiempo);
        if (descargaT > 0) {
            // the rod's shock: a bright core, four jagged arcs around it and a flat flash ring
            float life = 0.3f - descargaT;
            float fade = Math.min(1f, descargaT / 0.12f);
            int seed = (int) (tiempo * 45);
            t.setIdentity();
            t.postTranslate(descargaX, descargaY, descargaZ);
            float core = (0.5f + life * 2.5f) * fade;
            t.postScale(core, core, core);
            g3d.render(chispaAzul, t);
            for (int i = 0; i < 4; i++) {
                float a = Terreno.azar(seed, i, 91) * 360;
                float len = 1.4f + Terreno.azar(seed, i, 92) * 1.8f;
                t.setIdentity();
                t.postTranslate(descargaX, descargaY, descargaZ);
                t.postRotate(a, 0, 1, 0);
                t.postRotate((Terreno.azar(seed, i, 93) - 0.5f) * 150, 0, 0, 1);
                t.postScale(0.22f * fade, len * fade, 0.22f * fade);
                g3d.render(chispaAzul, t);
            }
            t.setIdentity();
            t.postTranslate(descargaX, descargaY, descargaZ);
            float ring = (0.6f + life * 5f) * fade;
            t.postScale(ring, 0.05f, ring);
            g3d.render(chispaAzul, t);
        }
        for (int i = 0; i < NBG; i++) {
            if (bgT[i] > 0 && !fuera) {
                float dx = bgX[i] - px, dz = bgZ[i] - pz;
                if (dx * dx + dz * dz < 120 * 120) {
                    t.setIdentity();
                    t.postTranslate(bgX[i], bgY[i] + 0.15f, bgZ[i]);
                    float k = (0.75f + j2me.FMath.sin(tiempo * 19 + i) * 0.15f) * Math.min(1, bgT[i] / 8);
                    t.postScale(k, k, k);
                    g3d.render(bengalaLuz, t);
                    if (((int) (tiempo * 10) + i) % 6 == 0) {
                        emitirBurbuja(bgX[i], bgY[i] + 0.2f, bgZ[i], 1.5f);
                    }
                }
            }
        }
        if (inv.tiene[Inventario.H_REMORA] && !enRemora && !fuera) {
            // the parked Remora's beacon: a steady cyan glow and a blinking red light,
            // drawn without fog so they can be found in the dark from far away
            float dx = rx - px, dz = rz - pz;
            float d2 = dx * dx + dz * dz;
            if (d2 < 160 * 160 && d2 > 12 * 12 && oscuridad() > 0.2f) {
                t.setIdentity();
                t.postTranslate(rx, ry + 0.9f, rz);
                float k = 1 + j2me.FMath.sqrt(d2) / 40; // stays visible as it gets far
                t.postScale(k, k, k);
                g3d.render(balizaCian, t);
                if (((int) (tiempo * 1.5f) & 1) == 0 && !rAveriada) {
                    t.postTranslate(0, 0.5f, 0);
                    g3d.render(balizaRoja, t);
                }
            }
        }
        if (hayBase) {
            float dx = baseX - px, dz = baseZ - pz;
            if (dx * dx + dz * dz < (lejos + 6) * (lejos + 6) && !fuera) {
                t.setIdentity();
                t.postTranslate(baseX, baseY, baseZ);
                g3d.render(baseMalla, t);
                if (inv.tiene[Inventario.H_GRANJA]) {
                    t.postTranslate(MOD_DX, 0, 0);
                    g3d.render(granjaMalla, t);
                    // one glowing pod over the dome per harvest waiting, bobbing slowly
                    for (int k = 0; k < cosecha; k++) {
                        float a = k * 1.047f + tiempo * 0.3f;
                        tp2.set(t);
                        tp2.postTranslate(j2me.FMath.cos(a) * 1.1f, 3.5f + j2me.FMath.sin(tiempo * 1.5f + k) * 0.15f,
                                j2me.FMath.sin(a) * 1.1f);
                        tp2.postScale(0.55f, 0.55f, 0.55f);
                        g3d.render(luzCosecha, tp2);
                    }
                    t.postTranslate(-MOD_DX, 0, 0);
                }
                if (inv.tiene[Inventario.H_RECARGA]) {
                    t.postTranslate(-MOD_DX, 0, 0);
                    g3d.render(recargaMalla, t);
                    // it calls you with a blinking light when there is something to mend
                    boolean danado = salud < 100 || (inv.tiene[Inventario.H_REMORA] && rCasco < 100);
                    if (danado && ((int) (tiempo * 2) & 1) == 0) {
                        t.postTranslate(0, 3.6f, 0);
                        t.postScale(1.3f, 1.3f, 1.3f);
                        g3d.render(luzRecarga, t);
                    }
                }
            }
        }
        if (inv.tiene[Inventario.H_REMORA] && !enRemora) {
            float dx = rx - px, dz = rz - pz;
            if (dx * dx + dz * dz < lejos * lejos && (!fuera || ry > -1)) {
                // the Batel replaces the Remora once it is built: same vehicle slot, new hull
                boolean batel = inv.tiene[Inventario.H_BATEL];
                Mesh[] sub = batel ? batelP : remoraP;
                t.setIdentity();
                t.postTranslate(rx, ry + j2me.FMath.sin(tiempo * 1.2f) * 0.08f, rz);
                t.postRotate(rRumbo + 180, 0, 1, 0);
                g3d.render(sub[1], t);
                // the propeller idles slowly when parked, spins up for a while after you leave
                heliceVel += (40 - heliceVel) * Math.min(1, dtDibujo * 0.3f);
                helice = (helice + heliceVel * dtDibujo * 6) % 360;
                float propZ = batel ? 1.75f : 2.45f;
                t.postTranslate(0, 0, -propZ);
                t.postRotate(helice, 0, 0, 1);
                t.postTranslate(0, 0, propZ);
                g3d.render(sub[0], t);
                if (chispaT > 0) {
                    // sparks where the welder touches the hull
                    tp2.setIdentity();
                    tp2.postTranslate(px + fx * 1.8f, py + fy * 1.8f - 0.3f, pz + fz * 1.8f);
                    float k = 0.12f + Terreno.azar((int) (tiempo * 30), 2, 78) * 0.2f;
                    tp2.postScale(k, k, k);
                    g3d.render(chispa, tp2);
                }
                // bubbles: more while it spins fast, a trickle when idle
                burEmitir += heliceVel * dtDibujo * 0.012f;
                float hr = rRumbo * j2me.FMath.RAD;
                int guardia = 0;
                while (burEmitir >= 1 && guardia++ < 400) {
                    burEmitir -= 1;
                    float lado = (Terreno.azar(burSemilla++, 1, 9) - 0.5f) * 0.8f;
                    emitirBurbuja(rx + j2me.FMath.sin(hr) * 2.6f + j2me.FMath.cos(hr) * lado,
                            ry + (Terreno.azar(burSemilla, 2, 10) - 0.5f) * 0.6f,
                            rz + j2me.FMath.cos(hr) * 2.6f - j2me.FMath.sin(hr) * lado, 1.1f);
                }
            }
        }
        if (!fuera) {
            if (boya > 0) {
                // the inflated buoy above the head, and a stream of bubbles from it
                t.set(tc);
                t.postTranslate(-0.33f, 0.4f, -0.35f);
                t.postRotate(tiempo * 40, 0, 1, 0);
                g3d.render(boyaMalla, t);
                // the air rushing out of the buoy's valve: a dense stream of bubbles in
                // front of the face, rising faster than the diver so they stream past
                float fr = yaw * j2me.FMath.RAD;
                float fx = -j2me.FMath.sin(fr), fz = -j2me.FMath.cos(fr);
                for (int q = 0; q < 3; q++) {
                    float a = 1.0f + Terreno.azar(burSemilla++, 3, 11) * 1.4f;
                    float l = (Terreno.azar(burSemilla, 4, 12) - 0.5f) * 1.6f;
                    emitirBurbuja(px + fx * a - fz * l, py - 1.2f + Terreno.azar(burSemilla, 5, 13) * 1.2f,
                            pz + fz * a + fx * l, 11 + Terreno.azar(burSemilla, 6, 14) * 3);
                }
            }
            dibujarBurbujas();
            if (desfile2) {
                depredadores.dibujarDesfile(g3d, px, py, pz);
                hostiles.dibujarDesfile(g3d, px, py, pz);
            } else {
                peces.dibujar(g3d, px, pz, hx, hz, lejos);
            }
            depredadores.dibujar(g3d, px, pz, hx, hz, lejos);
            hostiles.luzEncendida = linternaEncendida();
            hostiles.dibujar(g3d, px, pz, hx, hz, lejos);
        }
        if (!fuera && py > -lejos) {
            t.setIdentity();
            t.postTranslate(px, 0, pz);
            g3d.render(superficie, t);
            // from below, the swell moves across the surface too
            if (py > -25) {
                float desp = (tiempo * VEL_OLA) % 48;
                t.setIdentity();
                t.postTranslate(((int) (px / 48)) * 48f + desp - 48, 0, ((int) (pz / 48)) * 48f - 48);
                g3d.render(olasAbajo, t);
            }
        }
        if (!enRemora && manosM3G && (cine == 0 || cine == CINE_CONTENEDOR || cine == CINE_LUGAR)) {
            // the hands last, over a cleared depth buffer: they never sink into a wall, and
            // their fingers and tools hide each other properly (the old boxy hands were drawn
            // with no depth test at all)
            soloProfundidad.setColorClearEnable(false);
            g3d.clear(soloProfundidad);
            // their own camera with a 5 cm near plane: the whole arm is then in front of it and
            // inside the view, so the PSP draws it without clipping it on the CPU every frame
            camManos.setPerspective(FOV, (float) Juego.W / Juego.H, 0.05f, 10f);
            g3d.setCamera(camManos, tc);
            dibujarManos(dtDibujo);
            if (cine == CINE_CONTENEDOR && cineT > 1.25f && mModulo != null) {
                // the module comes out of the container in the left hand and up into view
                float k = Math.min(1, (cineT - 1.25f) / 1.1f);
                k = k * k * (3 - 2 * k);
                t.set(tc);
                t.postTranslate(-0.30f + 0.24f * k, -0.62f + 0.44f * k, -0.70f - 0.12f * k);
                t.postRotate(-25 + 40 * k + (cineT - 1.25f) * 12, 0, 1, 0);
                t.postRotate(20 - 10 * k, 1, 0, 0);
                g3d.render(mModulo, t);
            }
            if (cine == CINE_LUGAR) {
                // what the hand holds in a story scene: the object from the place, or what is
                // given to it, coming up into view like the beacon module
                int it = Historia.itemMano(cineLugar, cineT, desdeMano);
                Mesh mi = historia.mallaItem(it);
                if (mi != null) {
                    float ts = cineT - desdeMano[0];
                    float k = Math.min(1, ts / 1.1f);
                    k = k * k * (3 - 2 * k);
                    float e = Historia.escalaMano(it);
                    if (cineLugar == Historia.MADRE && cineT > 5.6f) {
                        e *= Math.max(0, 1 - (cineT - 5.6f) / 0.8f); // the key dissolves into light
                    } else if (cineLugar == Historia.MADRE) {
                        e *= 1 + 0.08f * j2me.FMath.sin(cineT * 9); // and rings
                    }
                    if (e > 0.001f) {
                        t.set(tc);
                        t.postTranslate(-0.30f + 0.24f * k, -0.62f + 0.44f * k, -0.70f - 0.12f * k);
                        t.postRotate(-25 + 40 * k + ts * 12, 0, 1, 0);
                        t.postRotate(20 - 10 * k, 1, 0, 0);
                        t.postRotate(-90, 1, 0, 0);
                        t.postScale(e, e, e);
                        t.postTranslate(0, 0, -Historia.centroItem(it));
                        g3d.render(mi, t);
                    }
                }
            }
        }
        g3d.releaseTarget();
        if (registrarFrame) {
            registrarFrame = false;
            Log.d("superficie: primer frame dibujado tras la transicion");
        }
        long t2d = System.currentTimeMillis();
        ms3d = t2d - t3d;
        Log.fase(Log.F_2D);
        if (!fuera) {
            dibujarNieve(g);
        }
        if (cine > 0) {
            dibujarCine(g);
        } else {
            dibujarHud(g);
            if (cineSalida > 0) {
                cineSalida -= dtDibujo;
                int b = (int) ((Juego.H / 2 + 1) * Math.max(0, cineSalida) / 0.6f);
                g.setColor(0x000000);
                g.fillRect(0, 0, Juego.W, b);
                g.fillRect(0, Juego.H - b, Juego.W, b);
            }
        }
        if (estado == FABRICADOR) {
            dibujarFabricador(g);
        } else if (estado == LEYENDO) {
            dibujarRegistro(g);
        } else if (estado == BESTIARIO) {
            bestiario.dibujar(g, this);
        } else if (estado == MAPA) {
            mapa.dibujar(g, this);
        } else if (estado == ECO && ecoTexto != null) {
            panelTexto(g, ecoTexto);
        } else if (estado == PDA) {
            dibujarPda(g);
        } else if (estado == PAUSA) {
            dibujarPausa(g);
        } else if (estado == MUERTO) {
            dibujarMuerte(g);
        } else if (estado == FINAL) {
            panelTexto(g, historia.pantalla);
        }
        if (verDevlog) {
            dibujarDevlog(g);
        }
        ms2d = System.currentTimeMillis() - t2d;
    }

    /** the diver's hands in front of the camera: knife (right) and flashlight (left) */
    /** camera turn speed, smoothed, so the arms lag a little behind fast turns */
    private float giroSuave, yawAntes;

    /**
     * The diver's arms, first-person "view model" style: each arm is one mesh from the hand
     * to the elbow and is animated by rotating it around the elbow, which sits off screen
     * below and behind the view. The hand therefore moves on an arc and the arm always
     * stays attached to the body. The knife strike has the three classic phases:
     * anticipation (raise and pull back), a fast strike down and across with a short
     * lunge, and an eased recovery. Both arms bob while swimming and sway with turns.
     */
    // ------------------------------------------------------------------ supply crates
    /** what the crates hold: common things everywhere, rarer ones deeper down */
    static final int[] CAJA_COMUN = { Inventario.TITANIO, Inventario.COBRE, Inventario.CUARZO, Inventario.FIBRA,
            Inventario.BULBO, Inventario.AGUA, Inventario.PEZ_COCIDO, Inventario.BENGALA };
    static final int[] CAJA_RARA = { Inventario.LAMINA, Inventario.CABLE, Inventario.VIDRIO, Inventario.BATERIA,
            Inventario.CIRCUITO, Inventario.BOTIQUIN, Inventario.CUERDA, Inventario.BOYA };
    static final int[] CAJA_PROFUNDA = { Inventario.CRISTAL_T, Inventario.OPALO, Inventario.CIRCUITO, Inventario.KIT };

    private void abrirCaja(int ci, int k) {
        Mundo.Chunk c = mundo.chunks[ci];
        int semilla = c.cx * 31 + c.cz * 17 + k;
        float hondo = Math.min(1, -py / 300);
        StringBuffer sb = new StringBuffer(T.s(854));
        int dados = 0;
        for (int q = 0; q < 3; q++) {
            float r = Terreno.azar(semilla, q, 971);
            int[] lista = r < 0.2f * hondo ? CAJA_PROFUNDA : (r < 0.55f ? CAJA_RARA : CAJA_COMUN);
            int it = lista[(int) (Terreno.azar(semilla, q, 972) * lista.length) % lista.length];
            if (!inv.meter(it)) {
                break;
            }
            sb.append(q == 0 ? " " : ", ").append(Inventario.CORTO[it]);
            dados++;
        }
        if (dados == 0) {
            avisar(T.s(979));
            return;
        }
        mundo.recoger(ci, k);
        accionIzq(ACC_AGARRAR, 0.45f);
        Sonido.tocar(Sonido.ESCOTILLA);
        avisar(sb.toString());
        Log.d("caja abierta: " + sb);
    }

    // ------------------------------------------------------------------ signal beacons
    static final int NSENAL = 6;
    final float[] sbX = new float[NSENAL], sbY = new float[NSENAL], sbZ = new float[NSENAL];
    final boolean[] sbPuesta = new boolean[NSENAL];
    static final int COLOR_SENAL = 0x7aff7a;

    private void colocarBaliza() {
        for (int i = 0; i < NSENAL; i++) {
            if (!sbPuesta[i]) {
                sbPuesta[i] = true;
                sbX[i] = px + fx * 1.5f;
                sbZ[i] = pz + fz * 1.5f;
                sbY[i] = fuera ? Terreno.altura(sbX[i], sbZ[i]) : Math.max(Terreno.altura(sbX[i], sbZ[i]), py - 1.6f);
                inv.cant[Inventario.SENAL]--;
                estado = JUEGO;
                avisar(T.s(835) + (i + 1) + T.s(793));
                Sonido.tocar(Sonido.FABRICAR);
                return;
            }
        }
        avisar(T.s(1101) + NSENAL + T.s(792));
    }

    private int balizaCerca() {
        for (int i = 0; i < NSENAL; i++) {
            if (sbPuesta[i]) {
                float dx = sbX[i] - px, dy = sbY[i] + 0.8f - py, dz = sbZ[i] - pz;
                if (dx * dx + dy * dy + dz * dz < 2.5f * 2.5f) {
                    return i;
                }
            }
        }
        return -1;
    }

    private void dibujarBalizas(float lejos) {
        for (int i = 0; i < NSENAL; i++) {
            if (!sbPuesta[i]) {
                continue;
            }
            float dx = sbX[i] - px, dz = sbZ[i] - pz;
            float d2 = dx * dx + dz * dz;
            if (d2 < (lejos + 4) * (lejos + 4)) {
                t.setIdentity();
                t.postTranslate(sbX[i], sbY[i], sbZ[i]);
                g3d.render(postBaliza, t);
            }
            // its light, fog-free, can be seen from far away
            if (d2 < 200 * 200 && !fuera) {
                t.setIdentity();
                t.postTranslate(sbX[i], sbY[i] + 1.3f, sbZ[i]);
                float k = (0.6f + j2me.FMath.sqrt(d2) / 60) * (((int) (tiempo * 2) + i) % 4 == 0 ? 1.3f : 1);
                t.postScale(k, k, k);
                g3d.render(balizaVerde, t);
            }
        }
    }

    // ------------------------------------------------------------------ harpoon
    /** the bolt in flight: position, velocity, seconds left (0 = none); reload time */
    private float arX, arY, arZ, arVX, arVY, arVZ, arT, arpT;
    private boolean arClavado;
    static final float ARPON_RECARGA = 1.3f;
    /** rounds loaded at once: the harpoon fires two, then it has to reload */
    static final int ARPON_CARGA = 2;
    int arponEnCarga = ARPON_CARGA;

    private void dispararArpon() {
        if (arpT > 0) {
            avisar(T.s(1036));
            return;
        }
        if (inv.cant[Inventario.VIROTE] <= 0) {
            avisar(T.s(1065));
            Sonido.tocar(Sonido.CLICK);
            return;
        }
        inv.cant[Inventario.VIROTE]--;
        arponEnCarga--;
        if (arponEnCarga <= 0) {
            arponEnCarga = ARPON_CARGA;
            arpT = ARPON_RECARGA; // only after the two rounds
        }
        arX = px + fx * 0.7f;
        arY = py + fy * 0.7f - 0.15f;
        arZ = pz + fz * 0.7f;
        arVX = fx * 26;
        arVY = fy * 26;
        arVZ = fz * 26;
        arT = 1.2f;
        arClavado = false;
        reboteT = 0.2f;
        Sonido.tocar(Sonido.TAJO);
    }

    // ------------------------------------------------------------------ vehicle weapons
    /**
     * Made from what a castaway has at hand, no torpedoes:
     * - the Remora's pressure wave: it dumps its ballast tanks' compressed air all at once,
     *   a ring of bubbles that rolls 18 m ahead in a cone and batters whatever it crosses;
     * - the Batel's resonator: the ancients' bone tuning fork set in the hull, struck by the
     *   motor; its note spreads all round as a violet ring (15 m) and shakes even the giants.
     * Both hurt everything alive in their way: fish, fauna, spitters, predators, colossi.
     */
    static final float ONDA_VEL = 26, ONDA_LARGO = 18, RESON_VEL = 25, RESON_RADIO = 15;
    private final float[] amPos = new float[3];
    private float ondaT = -1, ondaX, ondaY, ondaZ, ondaFX, ondaFY, ondaFZ, ondaCargaMax = 5;
    private int ondaPaso, ondaGolpes;
    private boolean ondaBatel;
    private Mesh ondaLuz, resonLuz;

    private void disparoOnda(boolean bat) {
        ondaBatel = bat;
        // a strong weapon for a pinch, not for every fight: a long wait to recharge
        ondaCargaMax = (bat ? 18 : 12) * (inv.tiene[Inventario.H_CARGADOR] ? 0.6f : 1);
        pulsoCarga = ondaCargaMax;
        ondaT = 0;
        ondaPaso = 0;
        ondaGolpes = 0;
        if (!bat) {
            // the first rush of air also batters what clings to the hull (crabs at its side)
            ondaGolpes += golpeOnda(px, py - 0.5f, pz, 5.5f);
        }
        ondaX = px + fx * 2.5f;
        ondaY = py + fy * 2.5f;
        ondaZ = pz + fz * 2.5f;
        ondaFX = fx;
        ondaFY = fy;
        ondaFZ = fz;
        if (bat) {
            Sonido.tocar(Sonido.CANTO);
            Sonido.tocar(Sonido.CRISTAL);
        } else {
            Sonido.tocar(Sonido.BURBUJAS);
            Sonido.tocar(Sonido.GOLPE);
            // the air leaves through the bow: the hull kicks back
            vx -= fx * 2.2f;
            vz -= fz * 2.2f;
        }
    }

    /** one blow of the wave at (x, y, z) with radius r: everything alive inside is hit */
    private int golpeOnda(float x, float y, float z, float r) {
        danoArma(inv.tiene[Inventario.H_BATEL] ? DANO_BATEL : DANO_REMORA);
        int n = depredadores.pulso(x, y, z, r) + hostiles.pulso(x, y, z, r) + peces.onda(x, y, z, r);
        danoArma(DANO_CUCHILLO);
        return n;
    }

    /** health points each weapon takes from a creature (they have 20-70, the giants 180-220) */
    static final int DANO_CUCHILLO = 10, DANO_VARA = 12, DANO_ARPON = 16, DANO_REMORA = 25, DANO_BATEL = 40;

    private void danoArma(int d) {
        depredadores.dano = d;
        hostiles.dano = d;
    }

    /** the hit messages are written for the knife: other weapons name themselves */
    static String conArma(String m, int arma) {
        if (m == null || arma == ARMA_CUCHILLO) {
            return m;
        }
        String es = arma == ARMA_ARPON ? "Arponazo" : "Descarga", en = arma == ARMA_ARPON ? "Harpoon hit" : "Shock";
        if (m.startsWith("Cuchillazo")) {
            return es + m.substring(10);
        }
        if (m.startsWith("Knife blow")) {
            return en + m.substring(10);
        }
        return m;
    }

    private void actualizarOnda(float dt) {
        if (ondaT < 0) {
            return;
        }
        ondaT += dt;
        if (ondaBatel) {
            // the note spreads all round: two blows, near and far
            float rr = ondaT * RESON_VEL;
            while (ondaPaso < 2 && rr >= (ondaPaso == 0 ? 8 : RESON_RADIO)) {
                ondaGolpes += golpeOnda(ondaX, ondaY, ondaZ, ondaPaso == 0 ? 8 : RESON_RADIO);
                ondaPaso++;
            }
            if (ondaPaso == 2 && ondaT < 9) {
                avisar(ondaGolpes > 0 ? T.s(1042) + ondaGolpes + T.s(791) : T.s(1040));
                Log.d("resonador del batel: " + ondaGolpes);
                ondaT = 9; // shown until the ring fades
            }
            if (ondaT > 9 + 0.2f || (ondaPaso == 2 && rr > RESON_RADIO + 4 && ondaT < 9)) {
                ondaT = -1;
            }
        } else {
            // the bubble ring rolls ahead: three blows along the cone, each a little wider
            float d = ondaT * ONDA_VEL;
            while (ondaPaso < 3 && d >= 5 + ondaPaso * 6) {
                float s0 = 5 + ondaPaso * 6;
                ondaGolpes += golpeOnda(ondaX + ondaFX * s0, ondaY + ondaFY * s0, ondaZ + ondaFZ * s0,
                        3.2f + s0 * 0.15f);
                ondaPaso++;
            }
            if (ondaPaso == 3 && ondaT < 9) {
                avisar(ondaGolpes > 0 ? T.s(992) + ondaGolpes + T.s(791) : T.s(990));
                Log.d("onda de presion de la remora: " + ondaGolpes);
                ondaT = 9;
            }
            if (ondaT > 9 + 0.15f) {
                ondaT = -1;
            }
        }
    }

    private void dibujarOnda() {
        if (ondaT < 0) {
            return;
        }
        if (ondaLuz == null) {
            ondaLuz = Modelos.luzBaliza(0xa8f4ff);
            resonLuz = Modelos.luzBaliza(0xc080ff);
        }
        // past the last blow the ring keeps its size and fades for a moment
        float vida = ondaT >= 9 ? (ondaT - 9) / 0.2f : 0;
        if (ondaBatel) {
            float rr = (ondaT >= 9 ? RESON_RADIO + 2 : ondaT * RESON_VEL);
            float k = 1.6f * (1 - vida);
            if (k <= 0.05f) {
                return;
            }
            // a horizontal ring and a vertical one across the bow
            for (int i = 0; i < 20; i++) {
                float a = i * 0.31416f + ondaT * 2;
                float c = j2me.FMath.cos(a) * rr, sn = j2me.FMath.sin(a) * rr;
                t.setIdentity();
                t.postTranslate(ondaX + c, ondaY + j2me.FMath.sin(a * 3 + ondaT * 8) * 0.4f, ondaZ + sn);
                t.postScale(k, k, k);
                g3d.render(resonLuz, t);
                if ((i & 1) == 0) {
                    t.setIdentity();
                    t.postTranslate(ondaX + c * -ondaFZ, ondaY + sn, ondaZ + c * ondaFX);
                    t.postScale(k * 0.8f, k * 0.8f, k * 0.8f);
                    g3d.render(resonLuz, t);
                }
            }
            return;
        }
        float d = ondaT >= 9 ? ONDA_LARGO : ondaT * ONDA_VEL;
        float rr = 0.8f + d * 0.22f;
        float cx = ondaX + ondaFX * d, cy = ondaY + ondaFY * d, cz = ondaZ + ondaFZ * d;
        // two directions square to the travel: the ring's plane
        float ux = -ondaFZ, uz = ondaFX;
        float ul = j2me.FMath.sqrt(ux * ux + uz * uz);
        if (ul < 0.01f) {
            ux = 1;
            uz = 0;
            ul = 1;
        }
        ux /= ul;
        uz /= ul;
        float vx2 = ondaFY * uz, vy2 = ondaFZ * ux - ondaFX * uz, vz2 = -ondaFY * ux;
        float k = (0.9f + d * 0.05f) * (1 - vida);
        if (k <= 0.05f) {
            return;
        }
        for (int i = 0; i < 14; i++) {
            float a = i * 0.4488f + ondaT * 5;
            float c = j2me.FMath.cos(a) * rr, sn = j2me.FMath.sin(a) * rr;
            // each bubble wobbles a little: a churning ring, not a perfect circle
            float w = 1 + 0.15f * j2me.FMath.sin(i * 2.1f + ondaT * 20);
            t.setIdentity();
            t.postTranslate(cx + (ux * c + vx2 * sn) * w, cy + vy2 * sn * w, cz + (uz * c + vz2 * sn) * w);
            float kk = k * (0.7f + 0.3f * ((i * 7) % 3));
            t.postScale(kk, kk, kk);
            g3d.render(ondaLuz, t);
        }
        // the churned core of the burst
        t.setIdentity();
        t.postTranslate(cx, cy, cz);
        t.postScale(k * 2.2f, k * 2.2f, k * 2.2f);
        g3d.render(ondaLuz, t);
    }

    private void actualizarArpon(float dt) {
        if (arpT > 0) {
            arpT -= dt;
        }
        if (arT <= 0) {
            return;
        }
        arT -= dt;
        if (arClavado) {
            return; // stuck in the rock or the sand for a moment
        }
        float sx = arVX * dt, sy = arVY * dt, sz = arVZ * dt;
        arX += sx;
        arY += sy;
        arZ += sz;
        arVY -= 1.5f * dt; // a slight drop
        float l = j2me.FMath.sqrt(arVX * arVX + arVY * arVY + arVZ * arVZ);
        float dx = arVX / l, dy = arVY / l, dz = arVZ / l;
        // what it hits: checked from just behind the tip, with no answer back at the diver
        float bx = arX - dx * 0.4f, by = arY - dy * 0.4f, bz = arZ - dz * 0.4f;
        depredadores.aDistancia = true;
        hostiles.aDistancia = true;
        danoArma(DANO_ARPON);
        String m = depredadores.golpear(this, bx, by, bz, dx, dy, dz);
        if (m != null && inv.tiene[Inventario.H_ARPON2]) {
            // ivory tips: they go in deeper (a second blow on whatever was hit)
            String m2 = depredadores.golpear(this, bx, by, bz, dx, dy, dz);
            if (m2 != null) {
                m = m2;
            }
        }
        if (m == null) {
            m = hostiles.golpear(this, bx, by, bz, dx, dy, dz);
        }
        depredadores.aDistancia = false;
        hostiles.aDistancia = false;
        danoArma(DANO_CUCHILLO);
        m = conArma(m, ARMA_ARPON);
        if (m == null) {
            int f = peces.golpear(bx, by, bz, dx, dy, dz);
            if (f >= 0) {
                m = !peces.vivo[f] ? T.s(892) + NOMBRE_PEZ[peces.especie[f]]
                        : T.s(831) + NOMBRE_PEZ[peces.especie[f]] + T.s(277);
                if (!peces.vivo[f] && peces.especie[f] == 0) {
                    peces.muerto[f] = 0;
                    inv.meter(Inventario.PEZ); // a bubblefin: it comes back on the line
                }
            }
        }
        if (m != null) {
            avisar(m);
            Sonido.tocar(Sonido.GOLPE);
            arT = 0;
            return;
        }
        if (arY < Terreno.altura(arX, arZ) || mundo.enRoca(arX, arY, arZ)) {
            arClavado = true;
            arT = Math.min(arT, 2);
            Sonido.tocar(Sonido.MINERAL);
        }
    }

    private void dibujarArpon() {
        if (arT <= 0) {
            return;
        }
        t.setIdentity();
        t.postTranslate(arX, arY, arZ);
        float h = j2me.FMath.sqrt(arVX * arVX + arVZ * arVZ);
        t.postRotate(j2me.FMath.atan2(arVX, arVZ) * 57.29578f, 0, 1, 0);
        t.postRotate(-j2me.FMath.atan2(arVY, h) * 57.29578f, 1, 0, 0);
        g3d.render(saeta, t);
    }

    // ------------------------------------------------------------------ arm animation
    /** left-hand gestures: throw, switch click, reach to grab */
    static final int ACC_LANZAR = 1, ACC_CLIC = 2, ACC_AGARRAR = 3;
    private int accIzqTipo;
    private float accIzqT, accIzqDur;
    /** swimming stroke phase and how much of it shows (0 idle - 1 swimming) */
    private float brazFase, nadoAmt;
    /** hands lag behind the view when looking up or down */
    private float pitchSuave;
    /** equipment swap: hands dip out of view and come back with the new thing */
    private float bajadaT;
    private int eqVisto = -1, armaVista = -1;
    private boolean lintVisto;
    /** forehand (1) or backhand (-1) knife swing, and the jolt when the blade connects */
    private float tajoLado = 1, reboteT;
    static final float BAJADA = 0.4f;

    /** the left hand reaches out and grabs (for story pickups) */
    void agarrar() {
        accionIzq(ACC_AGARRAR, 0.45f);
    }

    private void accionIzq(int tipo, float dur) {
        accIzqTipo = tipo;
        accIzqT = dur;
        accIzqDur = dur;
    }

    /** one arm: the shared rest pose plus offsets (m), then rotations (degrees) */
    private void brazo(Mesh m, boolean der, float dx, float dy, float dz, float rx, float ry, float rz, float sway,
            float bajada) {
        t.set(tc);
        t.postTranslate((der ? 0.36f : -0.34f) + sway + dx, -0.42f + dy - bajada * 0.35f, (der ? -0.10f : -0.08f) + dz);
        t.postRotate(ry, 0, 1, 0);
        t.postRotate(rx - bajada * 30, 1, 0, 0);
        t.postRotate(rz, 0, 0, 1);
        if (der && m == manoArpon || m == manoArponVacio) {
            // the speargun: held level, aimed at the crosshair
            t.postRotate(5, 0, 1, 0);
            t.postRotate(14, 1, 0, 0);
            t.postScale(0.7f, 0.7f, 0.7f);
            t.postTranslate(-0.04f, 0.05f, -Modelos.CODO_Z);
        } else if (der) {
            // forearm forward and a little inwards; the blade is rolled so the edge sits low
            // (at -70 it lay flat towards the eye and read as a sideways grip)
            t.postRotate(12, 0, 1, 0);
            t.postRotate(26, 1, 0, 0);
            t.postRotate(-30, 0, 0, 1);
            t.postScale(0.7f, 0.7f, 0.7f);
            t.postTranslate(-0.02f, 0, -Modelos.CODO_Z);
        } else {
            t.postRotate(-10, 0, 1, 0);
            t.postRotate(24, 1, 0, 0);
            t.postScale(0.7f, 0.7f, 0.7f);
            t.postTranslate(0, 0, -Modelos.CODO_Z);
        }
        g3d.render(m, t);
    }

    /** a tool (modelled for the left hand) held in the right one */
    private void brazoHerr(Mesh m, float dx, float dy, float dz, float rx, float ry, float rz, float sway,
            float bajada) {
        t.set(tc);
        t.postTranslate(0.34f + sway + dx, -0.42f + dy - bajada * 0.35f, -0.08f + dz);
        t.postRotate(ry, 0, 1, 0);
        t.postRotate(rx - bajada * 30, 1, 0, 0);
        t.postRotate(rz, 0, 0, 1);
        t.postRotate(10, 0, 1, 0);
        t.postRotate(24, 1, 0, 0);
        t.postScale(0.7f, 0.7f, 0.7f);
        t.postTranslate(0, 0, -Modelos.CODO_Z);
        g3d.render(m, t);
    }

    private void dibujarManos(float dt) {
        // turning and looking: the hands trail the view a little
        float giro = Peces.angulo(yaw - yawAntes) / Math.max(dt, 0.001f);
        yawAntes = yaw;
        giroSuave += (giro - giroSuave) * Math.min(1, dt * 8);
        float sway = Math.max(-0.05f, Math.min(0.05f, giroSuave * 0.0006f));
        pitchSuave += (pitch - pitchSuave) * Math.min(1, dt * 7);
        float lagY = Math.max(-0.04f, Math.min(0.04f, (pitch - pitchSuave) * 0.003f));
        // swimming: a breaststroke whose pace follows the speed; idle: a slow float
        float vel = j2me.FMath.sqrt(vx * vx + vy * vy + vz * vz);
        // the thruster tows you: no strokes, the arms stay stretched out and still
        float objetivo = enRemora || impulsando ? 0 : Math.min(1, vel / 3.5f);
        nadoAmt += (objetivo - nadoAmt) * Math.min(1, dt * 3);
        brazFase += dt * (1.6f + vel * 0.55f);
        float c = j2me.FMath.sin(brazFase), c2 = j2me.FMath.cos(brazFase);
        float flota = j2me.FMath.sin(tiempo * 1.7f) * 0.008f * (1 - nadoAmt);
        // equipment changed: dip and come back
        boolean lint = equipo == EQ_LINTERNA;
        if ((eqVisto >= 0 && eqVisto != equipo) || (armaVista >= 0 && armaVista != arma + herr * 8)) {
            bajadaT = BAJADA;
        }
        eqVisto = equipo;
        armaVista = arma + herr * 8;
        lintVisto = lint;
        if (bajadaT > 0) {
            bajadaT -= dt;
        }
        float bajada = bajadaT > 0 ? j2me.FMath.sin(j2me.FMath.PI * (1 - bajadaT / BAJADA)) : 0;
        if (reboteT > 0) {
            reboteT -= dt;
        }
        if (accIzqT > 0) {
            accIzqT -= dt;
        }

        // ---- right hand: the weapon (or the bare glove)
        {
            float rx = 0, ry = 0, rz = 0, dz = 0, dy = 0, dx = 0;
            float nado = nadoAmt * (tajo > 0 ? 0.2f : 1);
            if (tajo > 0) {
                float p = (TAJO - tajo) / TAJO;
                if (arma == ARMA_VARA && armaEnMano()) {
                    // the rod: a straight thrust
                    if (p < 0.3f) {
                        float k = suaviza(p / 0.3f);
                        dz = 0.06f * k;
                        rx = 8 * k;
                    } else if (p < 0.55f) {
                        float k = (p - 0.3f) / 0.25f;
                        k = k * k;
                        dz = 0.06f - 0.26f * k;
                        rx = 8 - 16 * k;
                    } else {
                        float k = suaviza((p - 0.55f) / 0.45f);
                        dz = -0.2f * (1 - k);
                        rx = -8 * (1 - k);
                    }
                } else {
                    // the knife: cock the arm up and across, then a fast diagonal slash
                    // with a wrist snap, then follow through; alternating forehand/backhand
                    float l = tajoLado;
                    if (p < 0.32f) {
                        float k = suaviza(p / 0.32f);
                        rx = 30 * k;
                        ry = 22 * k * l;
                        rz = -20 * k * l;
                        dx = 0.05f * k * l;
                        dy = 0.02f * k;
                    } else if (p < 0.55f) {
                        float k = (p - 0.32f) / 0.23f;
                        k = k * k;
                        rx = 30 - 78 * k;
                        ry = (22 - 46 * k) * l;
                        rz = (-20 + 46 * k) * l;
                        dx = (0.05f - 0.1f * k) * l;
                        dz = -0.16f * k;
                    } else {
                        float k = suaviza((p - 0.55f) / 0.45f);
                        rx = -48 * (1 - k);
                        ry = -24 * (1 - k) * l;
                        rz = 26 * (1 - k) * l;
                        dx = -0.05f * (1 - k) * l;
                        dz = -0.16f * (1 - k);
                    }
                }
            }
            if (reboteT > 0) {
                // the blade struck something: it jolts back
                float k = reboteT / 0.15f;
                rx += 10 * k;
                dz += 0.04f * k;
            }
            dx += 0.09f * (1 - c2) * nado;
            dz += 0.1f * c * nado;
            dy += -0.035f * (1 - c2) * nado + flota + lagY;
            ry += 18 * c * nado;
            rx += 12 * c2 * nado;
            Mesh m = herr == EQ_SOLDADOR ? manoSoldador : herr == EQ_IMPULSOR ? manoImpulsorP[0]
                    : herr == EQ_ESCANER ? manoEscaner : !armaEnMano() ? manoDerVacia
                    : (arma == ARMA_VARA ? manoVara
                            : (arma == ARMA_ARPON ? (arpT > 0.25f ? manoArponVacio : manoArpon) : manoCuchillo));
            if (herr != EQ_NADA) {
            if (impulsando) {
                    // the thruster pulls the arm forward and it trembles
                    dz -= 0.1f;
                    dy += 0.015f;
                    rx += 10;
                    float tr = j2me.FMath.sin(tiempo * 70) * 0.006f;
                    dx += tr;
                    dy += tr;
                    nado = 0;
                }
                if (herr == EQ_ESCANER && escObjetivo >= 0 && escProgreso > 0) {
                    // aiming the scanner: raised and held still
                    dy += 0.05f;
                    dz -= 0.05f;
                    rx += 10;
                    nado *= 0.2f;
                }
                if (herr == EQ_SOLDADOR && chispaT > 0) {
                    float tr = j2me.FMath.sin(tiempo * 70) * 0.006f;
                    dx += tr;
                    dy += tr;
                    dz -= 0.04f;
                    nado *= 0.2f;
                }
            }
            if (herr == EQ_NADA && arma == ARMA_ARPON && armaEnMano() && arpT > ARPON_RECARGA - 0.25f) {
                // the recoil of the shot
                float k = (arpT - (ARPON_RECARGA - 0.25f)) / 0.25f;
                rx += 14 * k;
                dz += 0.06f * k;
            }
            if (herr != EQ_NADA) {
                brazoHerr(m, dx, dy, dz, rx, ry, rz, sway, bajada);
            if (herr == EQ_IMPULSOR) {
                    // the little turbine spins while the thruster runs
                    propSpin += dt * 1400;
                    t.postTranslate(0, 0.02f, -0.25f);
                    t.postRotate(propSpin, 0, 0, 1);
                    g3d.render(manoImpulsorP[1], t);
                }
                if (impulsando) {
                    // a light trail of bubbles from the thruster's duct
                    impBurbuja -= dt;
                    if (impBurbuja <= 0) {
                        impBurbuja = 0.035f;
                        float cyw = j2me.FMath.cos(yaw * j2me.FMath.RAD), syw = j2me.FMath.sin(yaw * j2me.FMath.RAD);
                        emitirBurbuja(px + fx * 0.9f + cyw * 0.35f, py + fy * 0.9f - 0.35f, pz + fz * 0.9f - syw * 0.35f,
                                0.8f + Terreno.azar(burSemilla++, 7, 19) * 0.6f);
                    }
                }
                if (escObjetivo >= 0 && escProgreso > 0 && escProgreso < 1.6f && herr == EQ_ESCANER) {
                    // the scanner's beam: a flickering glow at its lens
                    t.postTranslate(0, 0.03f, -0.25f);
                    float k = 0.1f + Terreno.azar((int) (tiempo * 20), 3, 79) * 0.06f;
                    t.postScale(k, k, k);
                    g3d.render(chispaAzul, t);
                } else if (chispaT > 0 && herr == EQ_SOLDADOR) {
                    // sparks at the welder's tip
                    t.postTranslate(0, 0, -0.32f);
                    float k = 0.12f + Terreno.azar((int) (tiempo * 30), 1, 77) * 0.1f;
                    t.postScale(k, k, k);
                    g3d.render(chispa, t);
                }
            } else {
                brazo(m, true, dx, dy, dz, rx, ry, rz, sway, bajada);
            }
            if (herr == EQ_NADA && arma == ARMA_VARA && armaEnMano() && varaT > 1.2f) {
                // the shock at the rod's tip
                t.postTranslate(0.02f, 0, -0.5f);
                t.postScale(0.25f, 0.25f, 0.25f);
                g3d.render(chispaAzul, t);
            }
        }

        // ---- left hand: the secondary item (or the bare glove)
        {
            float rx = 0, ry = 0, rz = 0, dz = 0, dy = 0, dx = 0;
            float nado = nadoAmt;
            // a lit lamp must not swim with the arm, or the beam would swing: hold it steady
            if (equipo == EQ_LINTERNA && linterna) {
                nado *= 0.12f;
            }
            Mesh m;
            switch (equipo) {
            case EQ_LINTERNA:
                m = manoLinterna;
                break;
            case EQ_BOYA:
                m = boya > 0 || inv.cant[Inventario.BOYA] <= 0 ? manoVacia : manoBoya;
                break;
            case EQ_BENGALA:
                m = manoBengala;
                break;
            case EQ_SOLDADOR:
                m = manoSoldador;
                break;
            case EQ_IMPULSOR:
                m = manoImpulsorP[0];
                break;
            case EQ_ESCANER:
                m = manoEscaner;
                break;
            default:
                m = manoVacia;
                break;
            }
            if (boya > 0 && equipo == EQ_BOYA) {
                // holding the buoy's line: the arm reaches up
                float alza = Math.min(1, (7 - boya) * 3);
                dy += alza * 0.12f;
                rx += alza * 70;
                nado = 0;
            }
            if (accIzqT > 0) {
                float p = 1 - accIzqT / accIzqDur;
                nado = 0;
                if (accIzqTipo == ACC_LANZAR) {
                    // wind back over the shoulder, then the throw
                    if (p < 0.35f) {
                        float k = suaviza(p / 0.35f);
                        rx += 35 * k;
                        dy += 0.08f * k;
                        dz += 0.1f * k;
                    } else if (p < 0.6f) {
                        float k = (p - 0.35f) / 0.25f;
                        rx += 35 - 70 * k;
                        dy += 0.08f - 0.04f * k;
                        dz += 0.1f - 0.3f * k;
                    } else {
                        float k = suaviza((p - 0.6f) / 0.4f);
                        rx += -35 * (1 - k);
                        dy += 0.04f * (1 - k);
                        dz += -0.2f * (1 - k);
                    }
                    if (p > 0.4f && equipo == EQ_BENGALA && inv.cant[Inventario.BENGALA] <= 0) {
                        m = manoVacia;
                    }
                } else if (accIzqTipo == ACC_CLIC) {
                    // a thumb on the switch: a small jerk of the wrist
                    float k = j2me.FMath.sin(j2me.FMath.PI * p);
                    rx -= 6 * k;
                    rz += 8 * k;
                } else if (accIzqTipo == ACC_AGARRAR) {
                    // reach out, close the hand (wrist curl), pull back: a two-stage grab
                    if (p < 0.45f) {
                        float k = suaviza(p / 0.45f);
                        dz -= 0.26f * k;
                        dx += 0.1f * k;
                        rx -= 22 * k;
                        ry -= 8 * k;
                    } else if (p < 0.7f) {
                        float k = suaviza((p - 0.45f) / 0.25f);
                        rx -= 22 - 8 * k;
                        rz += 14 * k;
                    } else {
                        float k = suaviza((p - 0.7f) / 0.3f);
                        dz -= 0.26f * (1 - k);
                        dx += 0.1f * (1 - k);
                        rx -= 14 * (1 - k);
                        rz += 14 * (1 - k);
                    }
                    // the bare hand only when it holds nothing: with a tool in it the grab is
                    // made tool in hand (it used to swap to the empty hand and leave the
                    // thruster's turbine floating on its own)
                    if (equipo == EQ_NADA) {
                        m = manoVacia;
                    }
                }
            }
            dx -= 0.09f * (1 - c2) * nado;
            dz += 0.1f * c * nado;
            dy += -0.035f * (1 - c2) * nado + flota + lagY;
            ry -= 18 * c * nado;
            rx += 12 * c2 * nado;
            brazo(m, false, dx, dy, dz, rx, ry, rz, sway, bajada);
            // pool of light where the lamp points, a few metres ahead (only in the dark:
            // in daylight shallows it would just wash the picture out)
            if (equipo == EQ_LINTERNA && linterna && !fuera && oscuridad() > 0.1f) {
                boolean mejor = inv.tiene[Inventario.H_LINTERNA2];
                t.set(tc);
                t.postTranslate(0, -0.3f, mejor ? -7 : -6);
                g3d.render(mejor ? haz2 : haz, t);
            }
        }
    }

    private static float suaviza(float k) {
        k = k < 0 ? 0 : (k > 1 ? 1 : k);
        return k * k * (3 - 2 * k);
    }

    /** stars above the horizon at night; they keep their place in the sky as you turn */
    private void dibujarEstrellas(Graphics g, int horizonte, float intensidad) {
        g.setColor(Terreno.mezcla(cieloArriba, 0xf4f8ff, intensidad));
        for (int i = 0; i < 60; i++) {
            float az = Terreno.azar(i, 7, 500) * 360;
            float el = 4 + Terreno.azar(i, 8, 500) * 70;
            float d = Peces.angulo(az - yaw);
            if (d < -45 || d > 45) {
                continue;
            }
            int sx = (int) (Juego.W / 2 + j2me.FMath.tan(d * j2me.FMath.RAD) * FOCAL);
            int sy = horizonte - (int) (j2me.FMath.tan(el * j2me.FMath.RAD) * FOCAL * 0.6f);
            if (sy < 0 || sy > horizonte) {
                continue;
            }
            int tam = Terreno.azar(i, 9, 500) > 0.8f ? 2 : 1;
            g.fillRect(sx, sy, tam, tam);
        }
    }

    /** floating particles that make the water feel thick (projected by hand, very cheap) */
    private void dibujarNieve(Graphics g) {
        float cyw = j2me.FMath.cos(yaw * j2me.FMath.RAD);
        float syw = j2me.FMath.sin(yaw * j2me.FMath.RAD);
        float cp = j2me.FMath.cos(pitch * j2me.FMath.RAD);
        float sp = j2me.FMath.sin(pitch * j2me.FMath.RAD);
        int c = Terreno.mezcla(colorAgua, 0xffffff, 0.55f);
        g.setColor(c);
        for (int i = 0; i < NP; i++) {
            // particles live in a box that wraps around the camera
            float ox = envolver(sx[i] - px % 24, 24);
            float oy = envolver(sy[i] - py % 14 + (tiempo * 0.15f) % 14, 14);
            float oz = envolver(sz[i] - pz % 24, 24);
            float x1 = ox * cyw - oz * syw;
            float z1 = ox * syw + oz * cyw;
            float y2 = oy * cp + z1 * sp;
            float z2 = -oy * sp + z1 * cp;
            if (z2 > -0.5f) {
                continue;
            }
            int sxp = (int) (Juego.W / 2 + x1 / -z2 * FOCAL);
            int syp = (int) (Juego.H / 2 - y2 / -z2 * FOCAL);
            int tam = z2 > -5 ? 2 : 1;
            g.fillRect(sxp, syp, tam, tam);
        }
    }

    private static float envolver(float v, float s) {
        v = v % s;
        if (v > s / 2) {
            v -= s;
        }
        if (v < -s / 2) {
            v += s;
        }
        return v;
    }

    /** a slim stat bar with a 3-letter tag, for the dive computer panel */
    private void barraMini(Graphics g, int x, int y, String et, float v, float max, int color) {
        g.setColor(0x0a2430);
        g.fillRect(x, y, 70, 9);
        g.setColor(color);
        g.fillRect(x + 1, y + 1, (int) (42 * Math.max(0, v) / max), 7);
        g.setColor(0xe8f4f8);
        Iconos.texto(g, et, x + 46, y - 1, Graphics.TOP | Graphics.LEFT);
    }

    /**
     * Inside the Remora: canopy struts and a dashboard along the bottom (the meters are
     * drawn on top of it afterwards). Cheap: a handful of filled shapes.
     */
    private void cabina(Graphics g) {
        int W = Juego.W, H = Juego.H;
        g.setColor(0x16222a);
        // canopy frame: top bar and two struts converging towards the top centre
        g.fillRect(0, 0, W, 8);
        g.fillTriangle(0, 0, 70, 0, 0, 150);
        g.fillTriangle(W, 0, W - 70, 0, W, 150);
        g.fillTriangle(150, 0, 175, 0, 30, 140);
        g.fillTriangle(W - 150, 0, W - 175, 0, W - 30, 140);
        // dashboard
        g.fillRect(0, H - 60, W, 60);
        g.fillTriangle(0, H - 60, W / 2, H - 76, W, H - 60);
        // side consoles with glowing readouts, so the cockpit feels crewed
        g.setColor(0x1a2a30);
        g.fillTriangle(0, H, 190, H, 0, H - 120);
        g.fillTriangle(W, H, W - 190, H, W, H - 120);
        g.setColor(0x6ff0ff);
        g.fillRect(18, H - 95, 42, 3);
        g.fillRect(W - 60, H - 95, 42, 3);
        g.fillRect(18, H - 87, 30, 2);
        g.fillRect(W - 48, H - 87, 30, 2);
        g.setColor(0xffb040);
        g.fillRect(18, H - 79, 18, 2);
        g.fillRect(W - 36, H - 79, 18, 2);
        g.setColor(0x2c4250);
        g.drawLine(0, H - 61, W / 2, H - 77);
        g.drawLine(W / 2, H - 77, W, H - 61);
        // sonar: a ring with the heading line
        int sx = W - 70, sy = H - 32;
        if (inv.tiene[Inventario.H_RADAR]) {
            Radar.dibujar(g, this, sx, sy, 24, inv.tiene[Inventario.H_SONAR] ? 250 : 120);
        } else {
            // no radar built yet: the sonar's ring is dark
            g.setColor(0x0b1d26);
            g.fillArc(sx - 24, sy - 24, 48, 48, 0, 360);
            g.setColor(0x2c4250);
            g.drawArc(sx - 24, sy - 24, 48, 48, 0, 360);
            g.setColor(0x6a8a96);
            Iconos.texto(g, T.EN ? "NO SONAR" : "SIN SONAR", sx, sy - 4, Graphics.TOP | Graphics.HCENTER);
        }
        // depth gauge
        boolean peligro = -py > remoraMax();
        g.setColor(peligro ? 0xff5040 : 0xf08a3a);
        Iconos.texto(g, inv.tiene[Inventario.H_BATEL] ? "BATEL" : T.s(1045), W / 2, H - 56,
                Graphics.TOP | Graphics.HCENTER);
        int pr = (int) -py * 10000 + (int) remoraMax();
        if (pr != profRemoraN || profRemoraCad == null) {
            profRemoraN = pr;
            profRemoraCad = T.s(998) + (int) -py + " / " + (int) remoraMax() + " m";
        }
        Iconos.texto(g, profRemoraCad, W / 2, H - 42,
                Graphics.TOP | Graphics.HCENTER);
        g.setColor(0x9fc4cc);
        if (bordoT > 0) {
            Iconos.texto(g, T.s(809), W / 2, H - 27, Graphics.TOP | Graphics.HCENTER);
        } else {
            Iconos.texto(g, farosActivos() ? T.s(917) : (faros ? T.s(915) : T.s(916)), W / 2, H - 27,
                    Graphics.TOP | Graphics.HCENTER);
        }
        // hull integrity (right of the dashboard, next to the sonar)
        int cx0 = W - 172, cy0 = H - 40;
        boolean critico = rCasco < 30 && ((int) (tiempo * 4) & 1) == 0;
        g.setColor(critico ? 0xff4030 : 0x9fc4cc);
        if ((int) rCasco != cascoN || cascoCad == null) {
            cascoN = (int) rCasco;
            cascoCad = T.s(848) + cascoN + "%";
        }
        Iconos.texto(g, cascoCad, cx0, cy0 - 13, Graphics.TOP | Graphics.LEFT);
        g.setColor(0x0a2430);
        g.fillRect(cx0, cy0, 70, 6);
        g.setColor(rCasco > 60 ? 0x6aff8a : (rCasco > 30 ? 0xffc040 : (critico ? 0xff2010 : 0x8a1a10)));
        g.fillRect(cx0, cy0, (int) (70 * rCasco / 100), 6);
        grietas(g);
        // defence pulse charge (R)
        int bw = 70, bx = W / 2 - bw / 2 + 14, by = H - 11;
        g.setColor(0x0a2430);
        g.fillRect(bx, by, bw, 6);
        float carga = pulsoCarga > 0 ? 1 - pulsoCarga / ondaCargaMax : 1;
        boolean bat = inv.tiene[Inventario.H_BATEL];
        g.setColor(carga >= 1 ? (bat ? 0xc080ff : 0x6ff0ff) : 0x2f7f90);
        g.fillRect(bx, by, (int) (bw * carga), 6);
        Iconos.texto(g, bat ? T.s(811) : T.s(810), bx - 4, by - 4, Graphics.TOP | Graphics.RIGHT);
    }

    /** cracks in the canopy glass: the more damaged the hull, the more of them */
    private void grietas(Graphics g) {
        int n = rCasco >= 60 ? 0 : (rCasco >= 40 ? 2 : (rCasco >= 20 ? 4 : 7));
        g.setColor(0xd8f0f4);
        for (int i = 0; i < n; i++) {
            // each crack starts at a fixed point near the frame and branches inwards
            int x = 40 + (int) (Terreno.azar(i, 1, 901) * (Juego.W - 80));
            int y = 14 + (int) (Terreno.azar(i, 2, 901) * 90);
            for (int k = 0; k < 5; k++) {
                int nx = x + (int) ((Terreno.azar(i, k, 902) - 0.5f) * 40);
                int ny = y + (int) (Terreno.azar(k, i, 903) * 22);
                g.drawLine(x, y, nx, ny);
                g.drawLine(x + 1, y, nx + 1, ny);
                if (k == 2) {
                    g.drawLine(nx, ny, nx + (int) ((Terreno.azar(i, k, 904) - 0.5f) * 30), ny - 10);
                }
                x = nx;
                y = ny;
            }
        }
    }

    /** the diver's mask: dark rounded corners and a thin rim, centre left clear */
    private void visor(Graphics g) {
        int W = Juego.W, H = Juego.H;
        g.setColor(0x0b151a);
        g.fillRect(0, 0, W, 3);
        g.fillRect(0, H - 3, W, 3);
        g.fillTriangle(0, 0, 64, 0, 0, 44);
        g.fillTriangle(0, 0, 28, 0, 0, 70);
        g.fillTriangle(W, 0, W - 64, 0, W, 44);
        g.fillTriangle(W, 0, W - 28, 0, W, 70);
        g.fillTriangle(0, H, 64, H, 0, H - 44);
        g.fillTriangle(0, H, 28, H, 0, H - 70);
        g.fillTriangle(W, H, W - 64, H, W, H - 44);
        g.fillTriangle(W, H, W - 28, H, W, H - 70);
        g.setColor(0x24363e);
        g.drawLine(64, 0, 0, 44);
        g.drawLine(W - 64, 0, W, 44);
        g.drawLine(64, H - 1, 0, H - 44);
        g.drawLine(W - 64, H - 1, W, H - 44);
    }

    private static final String[] RUMBOS = T.EN ? new String[] { "N", "NW", "W", "SW", "S", "SE", "E", "NE" }
            : new String[] { "N", "NO", "O", "SO", "S", "SE", "E", "NE" };
    // cached HUD strings
    private int o2Txt = -1, profTxt = -999, minTxt = -1, mochilaTxt = -1;
    private String o2Cad, barraSup, mochilaCad, rumboTxt;
    /** cached HUD strings: rebuilding them per frame was pure garbage for the collector */
    private int hintEq = -1, hintBoya = -1, hintBeng = -1, batVisto = -1, batIdx = -1;
    private boolean hintLint;
    private String hintCad, batCad;
    private int o2NumVisto = -1;
    private String o2NumCad;

    private void dibujarHud(Graphics g) {
        if (enRemora) {
            cabina(g);
        } else if (!fuera) {
            visor(g);
        }
        // survival meters, bottom left
        boolean parpadeo = o2 < 10 && ((int) (tiempo * 4) & 1) == 0;
        if ((int) o2 != o2Txt) {
            o2Txt = (int) o2;
            o2Cad = "O2 " + o2Txt + "s";
        }
        // a dive computer: the O2 as a ring gauge, the rest as slim bars beside it
        int px0 = 6, py0 = Juego.H - 54;
        g.setColor(0x06161c);
        g.fillRect(px0, py0, 126, 48);
        g.setColor(0x1f4a52);
        g.drawRect(px0, py0, 126, 48);
        int ox = px0 + 26, oy = py0 + 24, orad = 18;
        g.setColor(0x0a2430);
        g.fillArc(ox - orad, oy - orad, orad * 2, orad * 2, 0, 360);
        g.setColor(parpadeo ? 0xff5040 : 0x4fd8ff);
        g.fillArc(ox - orad, oy - orad, orad * 2, orad * 2, 90, -(int) (360 * Math.max(0, o2) / o2Max()));
        g.setColor(0x06161c);
        g.fillArc(ox - orad + 6, oy - orad + 6, orad * 2 - 12, orad * 2 - 12, 0, 360);
        g.setColor(0xe8f4f8);
        if ((int) o2 != o2NumVisto) {
            o2NumVisto = (int) o2;
            o2NumCad = "" + o2NumVisto;
        }
        Iconos.texto(g, o2NumCad, ox, oy - 7, Graphics.TOP | Graphics.HCENTER);
        g.setColor(0x7fc4cc);
        Iconos.texto(g, "s", ox, oy + 4, Graphics.TOP | Graphics.HCENTER);
        barraMini(g, px0 + 52, py0 + 7, T.s(1048), salud, 100, 0xff5a5a);
        barraMini(g, px0 + 52, py0 + 19, T.s(849), comida, 100, 0xffa040);
        barraMini(g, px0 + 52, py0 + 31, T.s(820), agua, 100, 0x5aa0ff);
        // right hand readout: hidden inside the submarine, where it covered the dashboard
        if (!enRemora && (armaEnMano() || herr != EQ_NADA)) {
            int wx = px0 + 132, wy = py0 + 8;
            g.setColor(0x06161c);
            g.fillRect(wx, wy, 92, 32);
            g.setColor(0x1f4a52);
            g.drawRect(wx, wy, 91, 31);
            int cH = cargaDeItem(herr);
            if (cH >= 0) {
                // the tool in the right hand: its name and battery, as the rod's
                g.setColor(carga[cH] > 25 ? 0x9fe8ff : 0xff8a40);
                Iconos.texto(g, herr == EQ_SOLDADOR ? (T.EN ? "WELDER" : "SOLDADOR")
                        : herr == EQ_IMPULSOR ? (T.EN ? "THRUSTER" : "IMPULSOR") : (T.EN ? "SCANNER" : "ESCÁNER"),
                        wx + 46, wy + 2, Graphics.TOP | Graphics.HCENTER);
                g.setColor(0x0a2430);
                g.fillRect(wx + 7, wy + 14, 78, 9);
                g.setColor(carga[cH] > 25 ? 0x6ff0ff : 0xff8a40);
                g.fillRect(wx + 8, wy + 15, (int) (76 * carga[cH] / 100), 7);
                g.setColor(0xe8f4f8);
                Iconos.texto(g, (int) carga[cH] + "%", wx + 46, wy + 21, Graphics.TOP | Graphics.HCENTER);
            } else if (arma == ARMA_ARPON) {
                g.setColor(0x9fe8ff);
                Iconos.texto(g, T.s(821), wx + 46, wy + 2, Graphics.TOP | Graphics.HCENTER);
                // rounds loaded, then the darts left in the backpack
                for (int i = 0; i < ARPON_CARGA; i++) {
                    g.setColor(i < arponEnCarga ? 0x8fe0ff : 0x1d3a44);
                    g.fillRect(wx + 8 + i * 11, wy + 13, 8, 6);
                }
                g.setColor(inv.cant[Inventario.VIROTE] > 0 ? 0xe8f4f8 : 0xff8a40);
                Iconos.texto(g, "x" + inv.cant[Inventario.VIROTE], wx + 46, wy + 20, Graphics.TOP | Graphics.HCENTER);
            } else if (arma == ARMA_VARA) {
                g.setColor(carga[5] > 25 ? 0x9fe8ff : 0xff8a40);
                Iconos.texto(g, T.s(1092), wx + 46, wy + 2, Graphics.TOP | Graphics.HCENTER);
                g.setColor(0x0a2430);
                g.fillRect(wx + 7, wy + 14, 78, 9);
                g.setColor(carga[5] > 25 ? 0x6ff0ff : 0xff8a40);
                g.fillRect(wx + 8, wy + 15, (int) (76 * carga[5] / 100), 7);
                g.setColor(0xe8f4f8);
                Iconos.texto(g, (int) carga[5] + "%", wx + 46, wy + 21, Graphics.TOP | Graphics.HCENTER);
            }
        }
        if (rad > 0.2f && ((int) (tiempo * 3) & 1) == 0) {
            // the hazard warning blinks so it reads before the health bar drops
            g.setColor(0xff3b30);
            Iconos.texto(g, T.s(1009) + (int) (rad * 100) + "%", Juego.W / 2, py0 - 26,
                    Graphics.TOP | Graphics.HCENTER);
        }
        if (equipo != EQ_NADA && !enRemora && boya <= 0) {
            g.setColor(0xf08a3a);
            // the hint used to be rebuilt (and allocated) every frame: cache it by state
            if (hintEq != equipo || hintLint != linterna || hintBoya != inv.cant[Inventario.BOYA]
                    || hintBeng != inv.cant[Inventario.BENGALA]) {
                hintEq = equipo;
                hintLint = linterna;
                hintBoya = inv.cant[Inventario.BOYA];
                hintBeng = inv.cant[Inventario.BENGALA];
                hintCad = equipo == EQ_LINTERNA ? (linterna ? T.s(803) : T.s(804))
                        : equipo == EQ_BOYA ? T.s(805) + hintBoya + ")"
                        : equipo == EQ_BENGALA ? T.s(806) + hintBeng + ")"
                        : herr == EQ_SOLDADOR ? T.s(802)
                        : herr == EQ_ESCANER ? T.s(800)
                        : T.s(801);
            }
            Iconos.texto(g, hintCad, 8, py0 - 14, Graphics.TOP | Graphics.LEFT);
            int ciB = cargaDeItem(equipo);
            if (ciB >= 0) {
                // each tool carries its own battery: show its charge as a number
                int cv = (int) carga[ciB];
                if (cv != batVisto || ciB != batIdx) {
                    batVisto = cv;
                    batIdx = ciB;
                    batCad = T.s(834) + cv + "%";
                }
                g.setColor(carga[ciB] > 25f ? 0x9fe8c0 : 0xff8a40);
                Iconos.texto(g, batCad, 8, py0 - 25, Graphics.TOP | Graphics.LEFT);
            }
        }
        if (herr != EQ_NADA && !enRemora) {
            g.setColor(0xf08a3a);
            Iconos.texto(g, herr == EQ_SOLDADOR ? T.s(802) : herr == EQ_ESCANER ? T.s(800) : T.s(801),
                    px0 + 132, py0 - 5, Graphics.TOP | Graphics.LEFT);
        }
        if (herr == EQ_ESCANER && escObjetivo >= 0 && !enRemora && escProgreso > 0 && escProgreso < 1.6f) {
            // scanning: a frame with corners over the target and a sweep line running up and
            // down it, flickering cyan, faster as it nears the end
            int cx = Juego.W / 2, cy = Juego.H / 2, hw = 46, hh = 34;
            g.setColor(0x6ff0ff);
            int lc = 10;
            g.drawLine(cx - hw, cy - hh, cx - hw + lc, cy - hh);
            g.drawLine(cx - hw, cy - hh, cx - hw, cy - hh + lc);
            g.drawLine(cx + hw, cy - hh, cx + hw - lc, cy - hh);
            g.drawLine(cx + hw, cy - hh, cx + hw, cy - hh + lc);
            g.drawLine(cx - hw, cy + hh, cx - hw + lc, cy + hh);
            g.drawLine(cx - hw, cy + hh, cx - hw, cy + hh - lc);
            g.drawLine(cx + hw, cy + hh, cx + hw - lc, cy + hh);
            g.drawLine(cx + hw, cy + hh, cx + hw, cy + hh - lc);
            float barrido = j2me.FMath.sin(tiempo * (4 + escProgreso * 4));
            int ly = cy + (int) (barrido * hh);
            g.setColor(0x9ff8ff);
            g.drawLine(cx - hw + 2, ly, cx + hw - 2, ly);
            g.setColor(0x2f8a98);
            g.drawLine(cx - hw + 2, ly - 2, cx + hw - 2, ly - 2);
            g.drawLine(cx - hw + 2, ly + 2, cx + hw - 2, ly + 2);
            // a few data specks blinking inside the frame
            g.setColor(0x6ff0ff);
            for (int k = 0; k < 6; k++) {
                if (Terreno.azar(k, (int) (tiempo * 10), 951) > 0.5f) {
                    g.fillRect(cx - hw + 6 + (int) (Terreno.azar(k, 1, 952) * (hw * 2 - 12)),
                            cy - hh + 6 + (int) (Terreno.azar(k, 2, 952) * (hh * 2 - 12)), 2, 2);
                }
            }
        }
        if (herr == EQ_ESCANER && escObjetivo >= 0 && !enRemora) {
            // what the scanner is pointed at, and its progress
            int sx = Juego.W / 2 - 60, sy = Juego.H / 2 + 38;
            g.setColor(0x0b1d26);
            g.fillRect(sx, sy, 120, 20);
            g.setColor(0x6ff0ff);
            boolean ya = bestiario.conocido[escObjetivo];
            Iconos.texto(g, ya ? Bestiario.NOMBRE[escObjetivo] : T.s(914), Juego.W / 2, sy + 1,
                    Graphics.TOP | Graphics.HCENTER);
            g.fillRect(sx + 4, sy + 14, (int) (112 * (ya ? 1 : escProgreso / 1.6f)), 3);
        }
        // compass strip (top centre), depth gauge (right) and clock (top right)
        brujula(g);
        // depth next to the compass, as before: always in view, red past the Remora's limit
        int prof = (int) -py;
        if (prof != profVisto) {
            profVisto = prof;
            profCad = prof + " m";
        }
        int bx = Juego.W / 2 - 100 - 50;
        g.setColor(0x0b1d26);
        g.fillRect(bx, 4, 46, 16);
        g.setColor(0x2fb3c0);
        g.drawRect(bx, 4, 45, 15);
        g.setColor(enRemora && prof > remoraMax() ? 0xff4030 : 0xe8f4f8);
        Iconos.texto(g, profCad, bx + 23, 6, Graphics.TOP | Graphics.HCENTER);
        int minuto = (int) (horaDia() * 1440);
        if (minuto != minTxt) {
            minTxt = minuto;
            barraSup = reloj();
        }
        float l = luzDia();
        int rx0 = Juego.W / 2 + 100 + 4;
        g.setColor(0x0b1d26);
        g.fillRect(rx0, 4, 58, 16);
        g.setColor(0x2fb3c0);
        g.drawRect(rx0, 4, 57, 15);
        g.setColor(l > 0.3f ? 0xffd040 : 0xd8e0ff);
        g.fillArc(rx0 + 4, 8, 8, 8, 0, 360);
        if (l <= 0.3f) {
            g.setColor(0x0b1d26);
            g.fillArc(rx0 + 7, 7, 8, 8, 0, 360); // a crescent at night
        }
        g.setColor(0xe8f4f8);
        Iconos.texto(g, barraSup, rx0 + 54, 6, Graphics.TOP | Graphics.RIGHT);
        // inventory count, bottom right
        int tot = inv.total();
        if (tot != mochilaTxt) {
            mochilaTxt = tot;
            mochilaCad = T.s(978) + tot + "/" + inv.capacidad();
        }
        Iconos.texto(g, mochilaCad, Juego.W - 8, Juego.H - 14,
                Graphics.TOP | Graphics.RIGHT);
        // the mission note: "new mission" and its line, sliding away after a few seconds
        if (notaT > 0 && notaLin != null && estado == JUEGO) {
            int w = 0;
            for (int k = 0; k < notaLin.length; k++) {
                w = Math.max(w, notaLin[k].length() * 6 + 20);
            }
            w = Math.max(w, 120);
            int y0 = 52 - (notaT < 0.5f ? (int) ((0.5f - notaT) * 120) : 0);
            int alto = 14 + notaLin.length * 11;
            g.setColor(0x0b2a33);
            g.fillRect(Juego.W / 2 - w / 2, y0, w, alto);
            g.setColor(0xffd040);
            g.drawRect(Juego.W / 2 - w / 2, y0, w - 1, alto - 1);
            Iconos.texto(g, T.EN ? "NEW MISSION" : "NUEVA MISIÓN", Juego.W / 2, y0 + 2, Graphics.TOP | Graphics.HCENTER);
            g.setColor(0xe8f4f8);
            for (int k = 0; k < notaLin.length; k++) {
                Iconos.texto(g, notaLin[k], Juego.W / 2, y0 + 13 + k * 11, Graphics.TOP | Graphics.HCENTER);
            }
        }
        // tutorial hint
        if (tutorial < TUTORIAL.length && estado == JUEGO && historia.etapa < 2) {
            // long hints (English mostly) wrap onto several lines instead of running off screen
            if (tutLin == null || tutLinI != tutorial) {
                tutLinI = tutorial;
                tutLin = Bestiario.envolver(TUTORIAL[tutorial], 64);
            }
            int w = 0;
            for (int k = 0; k < tutLin.length; k++) {
                w = Math.max(w, tutLin[k].length() * 6 + 16);
            }
            int y0 = Juego.H - 78 - (tutLin.length - 1) * 12;
            g.setColor(0x0b2a33);
            g.fillRect(Juego.W / 2 - w / 2, y0, w, 2 + tutLin.length * 12);
            g.setColor(0x9fffa0);
            for (int k = 0; k < tutLin.length; k++) {
                Iconos.texto(g, tutLin[k], Juego.W / 2, y0 + 2 + k * 12, Graphics.TOP | Graphics.HCENTER);
            }
        }
        // status effects
        if (ceguera > 0) {
            // blinded by a screech: the view closes in from the edges
            int bw = (int) (Math.min(1, ceguera / 1.5f) * 150);
            g.setColor(0x02060a);
            g.fillRect(0, 0, bw, Juego.H);
            g.fillRect(Juego.W - bw, 0, bw, Juego.H);
            g.fillRect(0, 0, Juego.W, bw / 2);
            g.fillRect(0, Juego.H - bw / 2, Juego.W, bw / 2);
        }
        // every active state, one line each, in its colour
        int ey = Juego.H - 64;
        for (int k = 0; k < 10; k++) {
            float v = k == 0 ? veneno : k == 1 ? quemado : k == 2 ? sangrado : k == 3 ? corrosion : k == 4 ? intox
                    : k == 5 ? aturdido : k == 6 ? (intox > 0 ? 0 : mareo) : k == 7 ? vision : k == 8 ? agil : pulmones;
            if (v <= 0) {
                continue;
            }
            g.setColor(ESTADO_COLOR[k]);
            Iconos.texto(g, ESTADO_NOMBRE[k], 8, ey, Graphics.TOP | Graphics.LEFT);
            ey -= 11;
        }
        if (hostiles.descarga > 0) {
            // the jelly's discharge: arcs across the view
            g.setColor(0xbff0ff);
            for (int i = 0; i < 5; i++) {
                int xa = Juego.W / 2, ya = Juego.H / 2;
                for (int sg = 0; sg < 4; sg++) {
                    int xb = xa + (int) ((Terreno.azar(i, sg, (int) (tiempo * 30)) - 0.5f) * 120);
                    int yb = ya + (int) ((Terreno.azar(sg, i, (int) (tiempo * 30) + 3) - 0.5f) * 90);
                    g.drawLine(xa, ya, xb, yb);
                    xa = xb;
                    ya = yb;
                }
            }
        }
        // the mission signal: a marker on screen (or an arrow at the edge) with its distance
        if (historia.objetivo() >= 0 && estado == JUEGO) {
            marcador(g);
        }
        if (!inv.tiene[Inventario.H_RADAR] && estado == JUEGO && historia.objetivo() != Historia.LUGARES
                && px * px + pz * pz > 25 * 25) {
            marcadorCapsula(g);
        }
        // the tutorial points at the starter quartz and titanium until you have both
        if (estado == JUEGO && tutorial == 1 && historia.etapa < 2) {
            marcadorTutorial(g);
        }
        if (historia.radioNueva() && estado == JUEGO && ((int) (tiempo * 2) & 1) == 0) {
            g.setColor(0xffd040);
            Iconos.texto(g, T.s(975), Juego.W / 2, 40, Graphics.TOP | Graphics.HCENTER);
        }
        // handheld radar (the Remora has its own on the dashboard)
        if (inv.tiene[Inventario.H_RADAR] && !enRemora && !fuera) {
            Radar.dibujar(g, this, Juego.W - 36, Juego.H - 52, 24, 60);
        }
        // interaction prompt
        if (--accionTic <= 0) {
            accionTic = 6;
            accionCache = accionDisponible();
        }
        String accion = accionCache;
        if (herr == EQ_SOLDADOR && chispaT > 0 && estado == JUEGO && inv.tiene[Inventario.H_REMORA]) {
            // welding: a small ring next to the crosshair fills up with the hull repair
            int pc = (int) rCasco;
            if (pc != reparaN || reparaCad == null) {
                reparaN = pc;
                reparaCad = String.valueOf(pc);
            }
            int cx = Juego.W / 2 + 30, cy = Juego.H / 2;
            g.setColor(0x0b1d26);
            g.fillArc(cx - 14, cy - 14, 28, 28, 0, 360);
            g.setColor(pc >= 100 ? 0x6aff8a : (pc > 60 ? 0x9fe8c0 : (pc > 30 ? 0xffc040 : 0xff6a3a)));
            g.fillArc(cx - 13, cy - 13, 26, 26, 90, -360 * Math.min(100, pc) / 100);
            g.setColor(0x0b1d26);
            g.fillArc(cx - 9, cy - 9, 18, 18, 0, 360);
            g.setColor(0xffffff);
            Iconos.texto(g, reparaCad, cx, cy - 4, Graphics.TOP | Graphics.HCENTER);
        }
        if (accion != null && estado == JUEGO) {
            g.setColor(0x0b1d26);
            int w = accion.length() * 6 + 16;
            g.fillRect(Juego.W / 2 - w / 2, Juego.H / 2 + 20, w, 14);
            g.setColor(0xffffff);
            Iconos.texto(g, accion, Juego.W / 2, Juego.H / 2 + 22, Graphics.TOP | Graphics.HCENTER);
        }
        if (golpeT > 0) {
            // hit: a red frame that closes in and fades (stepped, two shades)
            int w = (int) (golpeT * 70);
            borde(g, 0x7a0a08, w);
            borde(g, 0xd01810, w / 2);
        }
        if (tinta > 0) {
            // ink on the mask: dark blots that thin out as it washes off
            float k = Math.min(1, tinta / 2.5f);
            g.setColor(0x150c22);
            for (int b2 = 0; b2 < 9; b2++) {
                int bw = (int) ((60 + Terreno.azar(b2, 1, 931) * 120) * k);
                int bh = (int) ((40 + Terreno.azar(b2, 2, 931) * 80) * k);
                int tbx = (int) (Terreno.azar(b2, 3, 931) * Juego.W) - bw / 2;
                int tby = (int) (Terreno.azar(b2, 4, 931) * Juego.H) - bh / 2;
                g.fillRect(tbx, tby, bw, bh);
            }
        }
        // the states colour the edges of the view, pulsing
        float pulso = 0.5f + 0.5f * j2me.FMath.sin(tiempo * 5);
        if (veneno > 0) {
            borde(g, 0x7a20a0, (int) (6 + 6 * pulso)); // poison: purple
        } else if (quemado > 0) {
            borde(g, 0xc05010, (int) (5 + 6 * pulso));
        } else if (sangrado > 0) {
            borde(g, 0x900810, (int) (4 + 8 * pulso));
        } else if (corrosion > 0) {
            borde(g, 0x6a8a10, (int) (4 + 4 * pulso));
        } else if (intox > 0) {
            borde(g, 0x4a7a30, (int) (5 + 5 * pulso));
        }
        // crosshair
        g.setColor(0xe8f4f8);
        g.fillRect(Juego.W / 2 - 1, Juego.H / 2 - 1, 3, 3);
        if (avisoT > 0 && aviso != null) {
            g.setColor(0xffffff);
            Iconos.texto(g, aviso, Juego.W / 2, 26, Graphics.TOP | Graphics.HCENTER);
        }
        if (rotuloT > 0 && rotulo != null) {
            g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_LARGE));
            g.setColor(0xe8f4f8);
            Iconos.texto(g, rotulo, Juego.W / 2, 60, Graphics.TOP | Graphics.HCENTER);
            g.setFont(Font.getDefaultFont());
        }
    }

    private int marcaDist = -1;
    private String marcaCad;

    /** on-screen marker towards the mission signal */
    private void marcador(Graphics g) {
        int dist = marcadorEn(g, historia.objX(), historia.objY(), historia.objZ(), 0xffd040, marcaDist, true);
        if (dist != marcaDist) {
            marcaDist = dist;
            int ob = historia.objetivo();
            marcaCad = (ob == Historia.LUGARES ? T.s(875) : ob == Historia.CAJA ? (T.EN ? "Crate " : "Caja ")
                    : ob == Historia.LANZA ? (T.EN ? "Crest " : "Cresta ") : T.s(1050))
                    + dist + " m";
        }
    }

    private int capDist = -1;
    private int profRemoraN = -1, cascoN = -1, reparaN = -1;
    private String reparaCad;
    private String profRemoraCad, cascoCad;
    private String capCad;

    /** the escape pod is always marked while there is no radar, so you can find your way back */
    private void marcadorCapsula(Graphics g) {
        int dist = marcadorEn(g, 0, -1, 0, 0xffffff, capDist, false);
        if (dist != capDist) {
            capDist = dist;
            capCad = T.s(875) + dist + " m";
        }
    }

    /**
     * First tutorial step: a diamond over whichever starter resource is still missing, so the
     * player is walked straight to the quartz and the titanium instead of searching blind.
     */
    private void marcadorTutorial(Graphics g) {
        boolean faltaCuarzo = inv.cant[Inventario.CUARZO] == 0;
        if (!faltaCuarzo && inv.cant[Inventario.TITANIO] > 0) {
            return;
        }
        float tx = faltaCuarzo ? Mundo.INICIO_X[0] : Mundo.INICIO_X[1];
        float tz = faltaCuarzo ? Mundo.INICIO_Z[0] : Mundo.INICIO_Z[1];
        float ty = Terreno.altura(tx, tz);
        float ox = tx - px, oy = ty - py, oz = tz - pz;
        float dh = j2me.FMath.sqrt(ox * ox + oz * oz);
        int dist = (int) j2me.FMath.sqrt(dh * dh + oy * oy);
        float rumboObj = j2me.FMath.atan2(-ox, -oz) * 57.29578f;
        float d = Peces.angulo(rumboObj - yaw);
        float elev = j2me.FMath.atan2(oy, Math.max(dh, 0.1f)) * 57.29578f - pitch;
        int x = d > -40 && d < 40 ? Juego.W / 2 - (int) (j2me.FMath.tan(d * j2me.FMath.RAD) * FOCAL)
                : (d > 0 ? 14 : Juego.W - 14);
        int y = Juego.H / 2 - (int) (j2me.FMath.tan(Math.max(-40, Math.min(40, elev)) * j2me.FMath.RAD) * FOCAL);
        x = Math.max(14, Math.min(Juego.W - 14, x));
        y = Math.max(30, Math.min(Juego.H - 70, y));
        g.setColor(faltaCuarzo ? 0x9fe8ff : 0xffd9a0);
        g.drawLine(x, y - 6, x + 6, y);
        g.drawLine(x + 6, y, x, y + 6);
        g.drawLine(x, y + 6, x - 6, y);
        g.drawLine(x - 6, y, x, y - 6);
        Iconos.texto(g, (faltaCuarzo ? T.s(851) : T.s(1070)) + dist + " m", x, y + 9, Graphics.TOP | Graphics.HCENTER);
    }

    /**
     * Draws a diamond marker towards world (x, y, z) - on screen if in front, at the edge
     * otherwise - with its label; returns the distance in metres.
     */
    private int marcadorEn(Graphics g, float tx, float ty, float tz, int color, int distAntes, boolean mision) {
        float ox = tx - px, oy = ty - py, oz = tz - pz;
        float dh = j2me.FMath.sqrt(ox * ox + oz * oz);
        int dist = (int) j2me.FMath.sqrt(dh * dh + oy * oy);
        float rumboObj = j2me.FMath.atan2(-ox, -oz) * 57.29578f;
        float d = Peces.angulo(rumboObj - yaw);
        float elev = j2me.FMath.atan2(oy, Math.max(dh, 0.1f)) * 57.29578f - pitch;
        int x, y;
        if (d > -40 && d < 40) {
            x = Juego.W / 2 - (int) (j2me.FMath.tan(d * j2me.FMath.RAD) * FOCAL);
        } else {
            x = d > 0 ? 14 : Juego.W - 14;
        }
        y = Juego.H / 2 - (int) (j2me.FMath.tan(Math.max(-40, Math.min(40, elev)) * j2me.FMath.RAD) * FOCAL);
        x = Math.max(14, Math.min(Juego.W - 14, x));
        y = Math.max(30, Math.min(Juego.H - 70, y));
        g.setColor(color);
        g.drawLine(x, y - 5, x + 5, y);
        g.drawLine(x + 5, y, x, y + 5);
        g.drawLine(x, y + 5, x - 5, y);
        g.drawLine(x - 5, y, x, y - 5);
        String cad = mision ? marcaCad : capCad;
        if (cad != null) {
            int ancla = x < 80 ? Graphics.LEFT : (x > Juego.W - 80 ? Graphics.RIGHT : Graphics.HCENTER);
            Iconos.texto(g, cad, ancla == Graphics.LEFT ? x - 5 : (ancla == Graphics.RIGHT ? x + 5 : x), y + 8,
                    Graphics.TOP | ancla);
        }
        return dist;
    }


    private static final String[] CARDINALES = T.EN ? new String[] { "N", "NE", "E", "SE", "S", "SW", "W", "NW" }
            : new String[] { "N", "NE", "E", "SE", "S", "SO", "O", "NO" };

    /** heading on the compass, degrees clockwise from north */
    private float rumboGrados() {
        float h = (360 - yaw) % 360;
        return h < 0 ? h + 360 : h;
    }

    /** a strip 200 px wide showing 120 degrees around the heading, with marks for the signal */
    private void brujula(Graphics g) {
        int cx = Juego.W / 2, w = 200, y = 4;
        float h = rumboGrados();
        g.setColor(0x0b1d26);
        g.fillRect(cx - w / 2, y, w, 16);
        g.setColor(0x2fb3c0);
        g.drawRect(cx - w / 2, y, w - 1, 15);
        float ppg = w / 120f; // pixels per degree
        int base = ((int) (h - 60) / 15) * 15 - 15;
        for (int a = base; a <= h + 75; a += 15) {
            float rel = Peces.angulo(a - h);
            if (rel < -58 || rel > 58) {
                continue;
            }
            int x = cx + (int) (rel * ppg);
            int ang = ((a % 360) + 360) % 360;
            if (ang % 45 == 0) {
                g.setColor(ang == 0 ? 0xff6a4a : 0xe8f4f8);
                Iconos.texto(g, CARDINALES[ang / 45], x, y + 2, Graphics.TOP | Graphics.HCENTER);
            } else {
                g.setColor(0x6a9aa4);
                g.drawLine(x, y + 11, x, y + 14);
            }
        }
        // signal, pod and base on the strip
        if (historia.objetivo() >= 0) {
            marcaBrujula(g, historia.objX(), historia.objZ(), 0xffd040, h, cx, w, y);
        }
        marcaBrujula(g, 0, 0, 0xffffff, h, cx, w, y);
        if (hayBase) {
            marcaBrujula(g, baseX, baseZ, 0xffa0ff, h, cx, w, y);
        }
        for (int i = 0; i < NSENAL; i++) {
            if (sbPuesta[i]) {
                marcaBrujula(g, sbX[i], sbZ[i], COLOR_SENAL, h, cx, w, y);
            }
        }
        // the heading needle
        g.setColor(0xffd040);
        g.fillTriangle(cx - 4, y + 16, cx + 4, y + 16, cx, y + 11);
    }

    private void marcaBrujula(Graphics g, float tx, float tz, int color, float h, int cx, int w, int y) {
        float ox = tx - px, oz = tz - pz;
        if (ox * ox + oz * oz < 4) {
            return;
        }
        // bearing clockwise from north: north is -Z, east is +X
        float b = j2me.FMath.atan2(ox, -oz) * 57.29578f;
        float rel = Peces.angulo(b - h);
        int x = rel < -58 ? cx - w / 2 + 3 : (rel > 58 ? cx + w / 2 - 3 : cx + (int) (rel * w / 120f));
        g.setColor(color);
        g.fillTriangle(x - 3, y + 17, x + 3, y + 17, x, y + 21);
    }

    private int profVisto = -999;
    private String profCad;

    /** depth gauge on the right: the depth in big digits and a bar against the safe limit */
    private void profundimetro(Graphics g) {
        int prof = (int) -py;
        float limite = enRemora ? remoraMax() : 250;
        boolean peligro = enRemora && prof > remoraMax();
        int x = Juego.W - 26, y0 = 44, alto = 110;
        g.setColor(0x0b1d26);
        g.fillRect(x - 2, y0 - 2, 10, alto + 4);
        float f = Math.min(1, prof / limite);
        g.setColor(peligro ? 0xff4030 : (f > 0.8f ? 0xffa040 : 0x4fd8ff));
        g.fillRect(x, y0, 6, (int) (alto * f));
        g.setColor(0x2fb3c0);
        g.drawRect(x - 2, y0 - 2, 9, alto + 3);
        for (int i = 1; i < 4; i++) {
            g.drawLine(x - 4, y0 + alto * i / 4, x - 2, y0 + alto * i / 4);
        }
        if (prof != profVisto) {
            profVisto = prof;
            profCad = prof + " m";
        }
        g.setColor(peligro ? 0xff4030 : 0xe8f4f8);
        Iconos.texto(g, profCad, x + 8, y0 + alto + 6, Graphics.TOP | Graphics.RIGHT);
    }

    private String rumbo() {
        float a = yaw % 360;
        if (a < 0) {
            a += 360;
        }
        // yaw 0 looks towards -Z = north; yaw grows turning left (west)
        String[] n = RUMBOS;
        return n[(int) ((a + 22.5f) / 45) % 8];
    }

    private String textoAtaque() {
        if (arma == ARMA_VARA) {
            return T.s(1106);
        }
        if (arma == ARMA_ARPON) {
            return T.EN ? "(R) Fire the harpoon" : "(R) Disparar el arpón";
        }
        return T.s(1103);
    }

    private String accionDisponible() {
        if (cercaCapsula()) {
            return T.s(1107);
        }
        if (entrarBase() && !enRemora) {
            return textoBase();
        }
        if (enRemora) {
            // the hint only shows for a few seconds after boarding
            return bordoT > 0 ? T.s(1115) : null;
        }
        if (mundo.vejigaCerca(px, py, pz, sel)) {
            return mundo.vejigaFalta(sel[0], sel[1]) > 0 ? T.s(1095) : T.s(1113);
        }
        if (mundo.cajaCerca(px, py, pz, sel)) {
            return T.s(1102);
        }
        if (ecos.cerca(px, py, pz) >= 0) {
            return T.s(1109);
        }
        if (balizaCerca() >= 0) {
            return T.s(1111);
        }
        String resto = mundo.restoCercano(px, py, pz, 4.5f);
        if (resto != null && mundo.recogidos.get(resto) == null) {
            return T.s(1114);
        }
        String lugar = historia.accion(px, py, pz);
        if (lugar != null) {
            return lugar;
        }
        if (depredadores.sobreErrante(px, py, pz) && depredadores.eCoral > 0) {
            return T.s(1105);
        }
        if (!pecioLeido && dentroPuente()) {
            return T.s(1112);
        }
        if (inv.tiene[Inventario.H_REMORA] && cercaRemora() && rAveriada) {
            return inv.cant[Inventario.KIT] > 0 ? T.s(1110) : T.s(1046);
        }
        if (inv.tiene[Inventario.H_REMORA] && cercaRemora()) {
            return T.s(1116);
        }
        if (armaEnMano() && (depredadores.alAlcance(px, py, pz, fx, fy, fz)
                || hostiles.alAlcance(px, py, pz, fx, fy, fz))) {
            return textoAtaque();
        }
        int pez = peces.alcanzable(px, py, pz);
        if (pez >= 0 && inv.total() < inv.capacidad()) {
            return T.s(1104) + NOMBRE_PEZ[peces.especie[pez]];
        }
        if (armaLista() && peces.alAlcance(px, py, pz, fx, fy, fz) >= 0) {
            return textoAtaque();
        }
        if (mundo.alcanzable(px, py, pz, fx, fy, fz, sel)) {
            int tipo = mundo.chunks[sel[0]].tipo[sel[1]];
            int item = Mundo.DA[tipo];
            if (Mundo.CUCHILLO[tipo] && !cuchilloEnMano()) {
                return inv.tiene[Inventario.H_CUCHILLO] ? T.s(905) : T.s(982);
            }
            return "[] " + (Mundo.CUCHILLO[tipo] ? T.s(871) : T.s(1037)) + Inventario.NOMBRE[item];
        }
        return null;
    }

    void panelCaja(Graphics g, int x, int y, int w, int h) {
        panel(g, x, y, w, h);
    }

    /** a text panel (radio messages, the ending) */
    void panelTexto(Graphics g, String[] r) {
        int h = 30 + r.length * 16;
        int y0 = Math.max(10, (Juego.H - h) / 2);
        panel(g, 30, y0, 420, h);
        g.setColor(0x7fe8f4);
        Iconos.texto(g, r[0], 44, y0 + 10, Graphics.TOP | Graphics.LEFT);
        g.setColor(0xffffff);
        for (int i = 1; i < r.length; i++) {
            Iconos.texto(g, r[i], 44, y0 + 12 + i * 16, Graphics.TOP | Graphics.LEFT);
        }
    }

    /** a frame of width w around the screen */
    private static void borde(Graphics g, int color, int w) {
        if (w <= 0) {
            return;
        }
        g.setColor(color);
        g.fillRect(0, 0, Juego.W, w);
        g.fillRect(0, Juego.H - w, Juego.W, w);
        g.fillRect(0, 0, w, Juego.H);
        g.fillRect(Juego.W - w, 0, w, Juego.H);
    }

    /** the interaction label under the crosshair */
    void etiqueta(Graphics g, String s) {
        int w = Iconos.ancho(g, s) + 16;
        g.setColor(0x0b1d26);
        g.fillRect(Juego.W / 2 - w / 2, Juego.H / 2 + 20, w, 14);
        g.setColor(0xffffff);
        Iconos.texto(g, s, Juego.W / 2, Juego.H / 2 + 22, Graphics.TOP | Graphics.HCENTER);
    }

    private void panel(Graphics g, int x, int y, int w, int h) {
        g.setColor(0x06141c);
        g.fillRect(x, y, w, h);
        g.setColor(0x2fb3c0);
        g.drawRect(x, y, w - 1, h - 1);
    }

    static final int BOTON_X = Iconos.X, BOTON_CIRCULO = Iconos.CIRCULO, BOTON_CUADRADO = Iconos.CUADRADO,
            BOTON_TRIANGULO = Iconos.TRIANGULO, BOTON_L = Iconos.L, BOTON_R = Iconos.R, BOTON_CRUCETA = Iconos.CRUCETA,
            BOTON_START = Iconos.START;

    /** a PSP button icon (anti-aliased, see Iconos) with its top-left at (x, y); returns its width */
    static int boton(Graphics g, int x, int y, int b) {
        return Iconos.dibujar(g, x, y - 1, b);
    }

    /** one control hint: the button icon and its label; returns the x after it */
    static int ayuda(Graphics g, int x, int y, int b, String texto) {
        x += boton(g, x, y, b) + 4;
        g.setColor(0x9fc4cc);
        Iconos.texto(g, texto, x, y + 2, Graphics.TOP | Graphics.LEFT); // text baseline matches the icon
        return x + texto.length() * 6;
    }

    private void dibujarPda(Graphics g) {
        panel(g, 80, 40, 320, 190);
        // one page per kind of thing, like the fabricator: no single giant list
        for (int k = 0; k < 3; k++) {
            int tx = 90 + k * 72;
            g.setColor(k == pdaTab ? 0x1d6a78 : 0x0b2430);
            g.fillRect(tx, 42, 68, 14);
            g.setColor(k == pdaTab ? 0x2fb3c0 : 0x1d4652);
            g.drawRect(tx, 42, 67, 13);
            g.setColor(k == pdaTab ? 0xffffff : 0x7fa8b0);
            Iconos.texto(g, PDA_TABS[k], tx + 34, 44, Graphics.TOP | Graphics.HCENTER);
        }
        int vis = 8;
        int ini = Math.max(0, Math.min(nPda - vis, posPda - vis / 2));
        int ySel = 68;
        for (int k = 0; k < vis && ini + k < nPda; k++) {
            int i = ini + k;
            int c = listaPda[i];
            int y = 68 + k * 13;
            if (i == posPda) {
                g.setColor(0x1d4a58);
                g.fillRect(90, y - 2, 300, 12);
                ySel = y;
            }
            if (c < 1000) {
                g.setColor(0xffffff);
                Iconos.texto(g, Inventario.NOMBRE[c], 100, y, Graphics.TOP | Graphics.LEFT);
                Iconos.texto(g, (equipoDe(c) >= 0 && equipo == equipoDe(c) ? T.s(1119) : "") + "x" + inv.cant[c], 380, y,
                        Graphics.TOP | Graphics.RIGHT);
            } else {
                g.setColor(0x9fe0ff);
                String nomH = Inventario.HERRAMIENTA[c - 1000];
                int cg = cargaDe(c - 1000);
                if (cg >= 0) {
                    // each tool carries its own battery: show its charge as a number
                    nomH = nomH + "   " + (int) carga[cg] + "%";
                }
                Iconos.texto(g, nomH, 100, y, Graphics.TOP | Graphics.LEFT);
                boolean der = armaDe(c) >= 0 && arma == armaDe(c) && armaEnMano();
                boolean izq = equipoDe(c) >= 0 && equipo == equipoDe(c);
                Iconos.texto(g, der ? T.s(1117) : (izq ? T.s(1118) : T.s(1148)), 380, y, Graphics.TOP | Graphics.RIGHT);
            }
        }
        if (nPda == 0) {
            g.setColor(0x6a8a94);
            Iconos.texto(g, pdaTab == 0 ? T.s(1063)
                    : (pdaTab == 1 ? T.s(1064) : T.s(1062)), 100, 68, Graphics.TOP | Graphics.LEFT);
        }
        // the two hands
        g.setColor(0x0b2430);
        g.fillRect(90, 178, 300, 13);
        g.setColor(0xf0b060);
        Iconos.texto(g, T.s(970) + EQ_NOMBRE[equipo], 96, 179, Graphics.TOP | Graphics.LEFT);
        Iconos.texto(g, T.s(968) + (herr != EQ_NADA ? EQ_NOMBRE[herr] : armaEnMano() ? ARMA_NOMBRE[arma] : "-"), 384, 179,
                Graphics.TOP | Graphics.RIGHT);
        // the controls, with the PSP buttons drawn as icons, in two rows that fit the panel
        int hx = 96;
        hx = ayuda(g, hx, 198, BOTON_CRUCETA, T.s(1007));
        hx = ayuda(g, hx + 14, 198, BOTON_X, T.s(993));
        ayuda(g, hx + 14, 198, BOTON_CUADRADO, T.s(973));
        hx = ayuda(g, 96, 213, BOTON_R, T.s(1039));
        hx = ayuda(g, hx + 14, 213, BOTON_L, T.s(846));
        ayuda(g, hx + 14, 213, BOTON_CIRCULO, T.s(1097));
        Iconos.texto(g, T.s(978) + inv.total() + "/" + inv.capacidad(), 384, 50, Graphics.TOP | Graphics.RIGHT);
        // the action menu next to the selected entry
        if (menuPda >= 0) {
            int mx = 236, my = Math.min(ySel + 12, 200 - nMenu * 13), mw = 150;
            g.setColor(0x06141c);
            g.fillRect(mx, my, mw, nMenu * 13 + 6);
            g.setColor(0x2fb3c0);
            g.drawRect(mx, my, mw - 1, nMenu * 13 + 5);
            for (int k = 0; k < nMenu; k++) {
                int y = my + 4 + k * 13;
                if (k == menuPda) {
                    g.setColor(0x1d6a78);
                    g.fillRect(mx + 2, y - 2, mw - 4, 12);
                }
                g.setColor(k == menuPda ? 0xffffff : 0xb8d4dc);
                Iconos.texto(g, menuOp[k], mx + 8, y, Graphics.TOP | Graphics.LEFT);
            }
        }
        // only the mission in progress, with what it asks you to make
        g.setColor(0x06141c);
        g.fillRect(0, 232, Juego.W, 40);
        dibujarMision(g, 234);
    }

    private void dibujarFabricador(Graphics g) {
        panel(g, 30, 26, 420, 220);
        // tabs
        int nt = Inventario.CATEGORIAS.length;
        int tw = 404 / nt;
        for (int i = 0; i < nt; i++) {
            int x = 38 + i * tw;
            g.setColor(i == tabFab ? 0x1d6a78 : 0x0f2a33);
            g.fillRect(x, 32, tw - 4, 14);
            g.setColor(i == tabFab ? 0xffffff : 0x7a9aa4);
            Iconos.texto(g, Inventario.CATEGORIAS[i], x + (tw - 4) / 2, 34, Graphics.TOP | Graphics.HCENTER);
        }
        int n = recetasDeTab();
        int vis = 6;
        int ini = Math.max(0, Math.min(n - vis, selFab - vis / 2));
        for (int k = 0; k < vis && ini + k < n; k++) {
            int i = ini + k;
            Inventario.Receta r = Inventario.RECETAS[listaFab[i]];
            int y = 54 + k * 26;
            boolean hecho = r.herramienta >= 0 && inv.tiene[r.herramienta];
            boolean puede = inv.puede(r);
            if (i == selFab) {
                g.setColor(0x1d4a58);
                g.fillRect(40, y - 3, 400, 25);
            }
            String bloq = hecho ? null : inv.bloqueo(r);
            g.setColor(hecho || bloq != null ? 0x6a8a94 : (puede ? 0x9fffa0 : 0xffffff));
            Iconos.texto(g, r.nombre + (hecho ? T.s(781) : (bloq != null ? T.s(780) : (puede ? T.s(784) : ""))), 48, y,
                    Graphics.TOP | Graphics.LEFT);
            g.setColor(hecho ? 0x5a7a84 : (bloq != null ? 0x8a7aa0 : (puede ? 0x9fc4cc : 0xd09090)));
            Iconos.texto(g, bloq != null ? T.s(1056) + bloq : inv.ingredientesCon(r), 48, y + 10,
                    Graphics.TOP | Graphics.LEFT);
        }
        if (n > 0) {
            Inventario.Receta r = Inventario.RECETAS[listaFab[Math.min(selFab, n - 1)]];
            g.setColor(0x7fe8f4);
            Iconos.texto(g, r.efecto, 48, 214, Graphics.TOP | Graphics.LEFT);
        }
        g.setColor(0x9fc4cc);
        Iconos.texto(g, T.s(808), 440, 230, Graphics.TOP | Graphics.RIGHT);
        Iconos.texto(g, T.s(978) + inv.total() + "/" + inv.capacidad(), 48, 230, Graphics.TOP | Graphics.LEFT);
    }


    private String[] opPausa, opPausaSel, opPausaNo;
    private int opPausaClave;
    private String opPausaReloj;

    private void dibujarPausa(Graphics g) {
        panel(g, 100, 40, 280, 206);
        g.setColor(0x7fe8f4);
        Iconos.texto(g, T.s(997), Juego.W / 2, 50, Graphics.TOP | Graphics.HCENTER);
        // the option texts are rebuilt only when something in them changes: building them every
        // frame made ~4 KB of garbage per frame and a GC pause every few seconds in the menu
        String rel = reloj();
        int clave = (Opciones.cruceta ? 1 : 0) + (o2Infinito ? 2 : 0) + zonaViaje * 4 + historia.etapa * 1024;
        if (opPausa == null || clave != opPausaClave || !rel.equals(opPausaReloj)) {
            opPausaClave = clave;
            opPausaReloj = rel;
            opPausa = new String[] { T.s(759), T.s(977) + (Opciones.cruceta ? T.s(850) : "STICK"),
                    "Prueba - viajar a: < " + (zonaViaje == SENAL ? T.s(1179) : Mundo.nombreBioma(zonaViaje)) + " >",
                    "Prueba - oxígeno infinito: " + (o2Infinito ? "SI" : "NO"),
                    "Prueba - adelantar 3 h (" + rel + ")", "Prueba - dar materiales y herramientas",
                    "Prueba - saltar misión (" + historia.etapa + ")", T.s(1055) };
            opPausaSel = new String[opPausa.length];
            opPausaNo = new String[opPausa.length];
            for (int i = 0; i < opPausa.length; i++) {
                opPausaSel[i] = "> " + opPausa[i];
                opPausaNo[i] = "  " + opPausa[i];
            }
        }
        String[] op = opPausa;
        int row = 0;
        for (int i = 0; i < op.length; i++) {
            if (!opcionPausa(i)) {
                continue;
            }
            g.setColor(i == selPausa ? 0xffffff : 0x6a8a94);
            Iconos.texto(g, i == selPausa ? opPausaSel[i] : opPausaNo[i], Juego.W / 2, 62 + row * 16,
                    Graphics.TOP | Graphics.HCENTER);
            row++;
        }
        g.setColor(0x9fc4cc);
        Iconos.texto(g, selPausa == 2 ? T.s(817) : (Opciones.cruceta
                ? T.s(873) : T.s(1069)), Juego.W / 2, 196,
                Graphics.TOP | Graphics.HCENTER);
        Iconos.texto(g, T.s(807), Juego.W / 2, 212, Graphics.TOP | Graphics.HCENTER);
    }

    private void dibujarMuerte(Graphics g) {
        g.setColor(0x200606);
        g.fillRect(0, 100, Juego.W, 70);
        g.setColor(0xff8a7a);
        g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_LARGE));
        Iconos.texto(g, T.s(930), Juego.W / 2, 110, Graphics.TOP | Graphics.HCENTER);
        g.setFont(Font.getDefaultFont());
        g.setColor(0xffffff);
        Iconos.texto(g, T.s(1006), Juego.W / 2, 145, Graphics.TOP | Graphics.HCENTER);
        if (causaMuerte != null) {
            g.setColor(0xffb0a0);
            Iconos.texto(g, causaMuerte, Juego.W / 2, 130, Graphics.TOP | Graphics.HCENTER);
        }
    }

    /** the panel's lines, rebuilt twice a second: building eight strings every frame made
     *  ~70 KB of garbage a second, and the collector paused the game every minute for it */
    private final String[] devlogLineas = new String[8];
    private float devlogT;

    private void dibujarDevlog(Graphics g) {
        panel(g, Juego.W - 186, 22, 180, 112);
        g.setColor(0x9fffa0);
        int x = Juego.W - 180;
        int y = 28;
        devlogT -= dtDibujo;
        if (devlogT <= 0 || devlogLineas[0] == null) {
            devlogT = 0.5f;
            String[] l = devlogLineas;
            l[0] = "DEVLOG  " + fps + " fps  " + msFrame + " ms";
            l[1] = "trozos " + mundo.nChunks + " vis " + mundo.chunksDibujados;
            l[2] = "tris terreno " + mundo.trisDibujados;
            l[3] = "objetos " + mundo.propsDibujados + " peces " + peces.dibujados;
            l[4] = "pos " + (int) px + " " + (int) py + " " + (int) pz;
            l[5] = "vista " + (int) lejos + " m";
            Runtime r = Runtime.getRuntime();
            l[6] = "heap " + (r.totalMemory() - r.freeMemory()) / 1024 + "/" + r.totalMemory() / 1024 + " KB";
            l[7] = "sistema libre " + j2me.Pad.memLibre() + " KB";
        }
        for (int i = 0; i < 8; i++) {
            Iconos.texto(g, devlogLineas[i], x, y + i * 12, Graphics.TOP | Graphics.LEFT);
        }
    }
}
