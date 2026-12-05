package abisal;

import javax.microedition.m3g.Fog;
import javax.microedition.m3g.Graphics3D;
import javax.microedition.m3g.Mesh;
import javax.microedition.m3g.Transform;

/**
 * The story missions. The crew logs point the way; the capsule radio (once repaired)
 * marks each place on the radar and the HUD. After a mission the signal points back to
 * the capsule until the radio is heard.
 *
 * Act I (the beacon)
 *   0 build the knife and the flashlight
 *   1 repair the capsule radio (repair kit)
 *   2 Container 7 on the red plateau: the spare beacon module
 *   3 research module "Tetis" in the thermal rifts: the power core
 *   4 a resonant crystal in the abyss (the Remora needs the depth module)
 *   5 build the rescue beacon and launch it from the surface
 * Act II (the Heartbeat)
 *   6 the rescue ship cannot land while the Heartbeat shakes the planet: place the
 *     first seismic sensor
 *   7 place the second sensor
 *   8-10 the source is a sealed Sanctuary: find the three glyph fragments the first
 *     inhabitants left in the meadows, the plateau and the thermal rifts
 *  11 open the Sanctuary at the edge of the void: the resonance key
 *  12 take the key to the Mother of the Heartbeat, under the abyss
 *  13 the true ending (free play goes on)
 */
public final class Historia {
    static final int LUGARES = 14;
    static final int SENSOR_A = 3, SENSOR_B = 4, SANTUARIO = 5, MADRE = 6, FRAG = 7, ORGANO = 10, REACTOR = 11,
            PETREL = 12, PECIO = 13;
    static final String[] NOMBRE_LUGAR = { T.s(407), T.s(460), T.s(408), T.s(478),
            T.s(479), T.s(483), T.s(458), T.s(474),
            T.s(475), T.s(473), T.s(549),
            T.s(480), T.s(400), T.s(470) };
    /**
     * Four acts, each stage in a different zone of the crater:
     * I  Sobrevivir: shallows, kelp forest, sand meadows, glass reef, the surface;
     * II El Latido: red plateau, outer shelf, the Albatros, canyons, thermal rifts, glass reef;
     * III La cuna: the ossuary, the Batel, the Sanctuary and the Mother in the trench;
     * IV El corazón de Talassa: the Halcyon's reactor in the rifts and the choice at the Petrel.
     */
    static final String[] MISION = { T.s(434),
            T.s(482), T.s(401),
            T.s(481),
            T.s(429),
            T.s(435),
            T.s(405), T.s(403),
            T.s(426),
            T.s(438),
            T.s(437),
            T.s(439),
            T.s(402),
            T.s(433),
            T.s(396),
            T.s(453),
            T.s(398),
            T.s(495), T.s(489) };

    /** radio messages: index = the stage they announce */
    static final String[][] RADIO = {
            {},
            { T.s(467), T.s(451),
                    T.s(436) },
            { T.s(466), T.s(425),
                    T.s(422),
                    T.s(521),
                    T.EN ? "It is a long swim: build a hand thruster first." : "El trayecto es largo: fabrica antes un impulsor de mano." },
            { T.s(466), T.s(461),
                    T.s(420),
                    T.s(517), T.s(533) },
            { T.s(466), T.s(468),
                    T.s(541), T.s(413),
                    T.s(410) },
            { T.s(466), T.s(406),
                    T.s(524) },
            { T.s(465), T.s(490),
                    T.s(546),
                    T.s(532),
                    T.s(404), T.s(529) },
            { T.s(465), T.s(477),
                    T.s(523) },
            { T.s(465), T.s(491),
                    T.s(397), T.s(536) },
            { T.s(465), T.s(446),
                    T.s(514),
                    T.s(452), T.s(528) },
            { T.s(465), T.s(493) },
            { T.s(465), T.s(414) },
            { T.s(465), T.s(457),
                    T.s(527),
                    T.s(516),
                    T.s(445), T.s(411) },
            { T.s(465), T.s(428),
                    T.s(510),
                    T.s(531), T.s(544) },
            { T.s(465), T.s(418),
                    T.s(545), T.s(534) },
            { T.s(465), T.s(441),
                    T.s(540),
                    T.s(542), T.s(455) },
            { T.s(465), T.s(421),
                    T.s(522),
                    T.s(511),
                    T.s(469) },
            { T.s(465), T.s(454),
                    T.s(512),
                    T.s(424),
                    T.s(525) },
            {} };

    static final String[] FINAL = { T.s(442),
            T.s(494), T.s(543),
            T.s(535), T.s(515), "",
            T.s(431), T.s(388) };

    /**
     * this build ends the story with Act I (the beacon): after its last scene the crater is
     * free to explore, with no missions, until Act II is reworked
     */
    static final boolean DEMO = true;
    static final int FIN_DEMO = 6;

    /** past the end of this build's story: free exploration */
    boolean libre() {
        return DEMO && etapa >= FIN_DEMO;
    }

    static final String[] FINAL_DEMO = { T.s(442),
            T.s(494), T.s(543), "",
            T.EN ? "END OF ACT I" : "FIN DEL ACTO I",
            T.EN ? "This is where the first test version ends." : "Hasta aquí llega la primera versión de prueba.",
            T.EN ? "Thanks for playing. From now on the crater is" : "Gracias por jugar. Desde ahora el cráter es tuyo:",
            T.EN ? "yours: explore freely, with no missions." : "explora libremente, sin misiones.",
            T.s(388) };

    static final String[] ORGANO_TXT = { T.s(417),
            T.s(488),
            T.s(496),
            T.s(509),
            T.s(487), "", T.s(391),
            T.s(388) };

    static final String[] INSCRIPCION = { T.s(416),
            T.s(456),
            T.s(526),
            T.s(518),
            T.s(412), "", T.s(393),
            T.s(388) };

    static final String[] FINAL2 = { T.s(443),
            T.s(449),
            T.s(539),
            T.s(471),
            T.s(538), "",
            T.s(432), T.s(388) };

    static final String[] REACTOR_TXT = { T.s(415),
            T.s(399),
            T.s(530),
            T.s(519),
            T.s(548), "",
            T.s(427), T.s(388) };

    static final String[] ELECCION = { T.s(444),
            T.s(447),
            T.s(513),
            T.s(537),
            T.s(486), "",
            T.s(390), T.s(387) };

    static final String[] FINAL_IRSE = { T.s(409),
            T.s(448),
            T.s(520),
            T.s(492), "",
            T.s(430), "", T.s(389) };

    static final String[] FINAL_QUEDARSE = { T.s(440),
            T.s(497),
            T.s(395),
            T.s(547), "",
            T.s(430), "", T.s(389) };

    /** the choice at the Petrel is on screen (X leave, O stay) */
    boolean eligiendo;
    /** 0 not yet, 1 left with the Petrel, 2 stayed */
    int finalElegido;

    int etapa;
    boolean radioReparada;
    /**
     * Act I's first steps, inside the old stages so saved games keep their numbers:
     * stage 0 shows once the tutorial is done (back to the pod, build the knife); halfway
     * through stage 1 a supply crate from the Halcyon falls near the pod with what the kit
     * and the flashlight need; after the radio, the hand thruster before the long trip.
     */
    static final int CAJA = LUGARES + 1;
    /** the launch point of the surface beacon (Act I's last mission) as an objective */
    static final int LANZA = LUGARES + 2;
    /**
     * Where the beacon is launched: the shallowest crest of the shallows a short way from the
     * pod, the highest ground of the crater, where the signal clears its walls
     */
    float lanzaX, lanzaZ;
    /** the beacon floats where it was launched (saved) */
    boolean boyaLanzada;
    float boyaX, boyaZ;
    /** stage 5 in steps: 1 build the welder, 2 assemble the beacon, 3 take it to the crest */
    int pasoBaliza;
    /** the story crate: 0 not yet, 1 lying near the pod, 2 opened */
    int caja;
    float cajaX, cajaY, cajaZ;
    /** seconds spent in the current stage (the crate drops a while into stage 1) */
    float etapaT;
    /** set by the game: the first-minutes tutorial is over */
    boolean tutorialListo;
    /** stage 2 with no thruster yet: build it first */
    boolean pasoImpulsor;
    /**
     * Stage 4 (Act I missions 6 to 8) in steps: build the Remora (1), then its radar (2),
     * then the resonant crystal, best at night (0)
     */
    int pasoRemora;

    /** the radio message of a stage, as it reads now (what is already built is not asked for) */
    String[] radio(int m, Inventario inv) {
        if (m == 5) {
            // Act I's last mission: welder, assembly and the launch point
            boolean sol = inv.tiene[Inventario.H_SOLDADOR];
            String[] r = new String[sol ? 6 : 8];
            int n = 0;
            r[n++] = T.s(466);
            r[n++] = T.EN ? "Components complete. The core must be welded" : "Componentes completos. El núcleo hay que soldarlo";
            r[n++] = T.EN ? "to the module: assemble the beacon with a welder." : "al módulo: ensambla la baliza con un soldador.";
            if (!sol) {
                r[n++] = T.EN ? "The welder needs leaded crystal: the reef's needles" : "El soldador pide cristal plomado: las agujas del";
                r[n++] = T.EN ? "only show the lead by day, in the sunlight." : "arrecife solo muestran el plomo de día, con el sol.";
            }
            r[n++] = T.EN ? "Launch it from the shallows crest, the highest ground" : "Lánzala desde la cresta del bajío, lo más alto del";
            r[n++] = T.EN ? "of the crater: from there the signal clears its walls." : "cráter: desde allí la señal libra sus paredes.";
            r[n++] = T.EN ? "It is close to the pod. I have marked it." : "Está cerca de la cápsula. Te la he marcado.";
            return r;
        }
        if (m != 4) {
            return RADIO[m];
        }
        boolean remora = inv.tiene[Inventario.H_REMORA], radar = inv.tiene[Inventario.H_RADAR];
        String[] r = new String[4 + (remora ? 0 : 1) + (radar ? 0 : 1)];
        int n = 0;
        r[n++] = T.s(466);
        r[n++] = T.s(468);
        r[n++] = T.s(541);
        if (!remora) {
            r[n++] = T.s(413);
        }
        if (!radar) {
            r[n++] = T.EN ? "Build its radar too: the Remora leaves the pod without sonar."
                    : "Fabrica también su radar: la Rémora sale sin sonar.";
        }
        r[n++] = T.s(410);
        return r;
    }
    /** the crate's model (the world's supply crate) */
    Mesh mCaja;
    static final float CAJA_ESPERA = 45;
    /** the crate only falls from 15:00 on (fraction of the day from 06:00; runs through the night until dawn) */
    static final float CAJA_HORA = 9f / 24;
    /**
     * The tejedores' fight on the way back from Contenedor 7: 0 not yet, 1 the module is in
     * the bag and the scene waits for the diver to leave, 2 seen. Until then no mid-sized
     * hunter comes out (the path to the container is safe).
     */
    int duelo;

    /** close enough to the crest to launch the beacon */
    boolean enCresta(float px, float pz) {
        float dx = px - lanzaX, dz = pz - lanzaZ;
        return dx * dx + dz * dz < 30 * 30;
    }

    boolean mediosLibres() {
        return duelo >= 2 || (duelo == 0 && etapa >= 3);
    }

    static final String[] DUELO_TXT = {
            T.EN ? "TEJEDORES - TERRITORY FIGHT" : "TEJEDORES - LUCHA TERRITORIAL",
            T.EN ? "Two tejedores, the kelp forest's big hunters," : "Dos tejedores, los grandes cazadores del bosque,",
            T.EN ? "are fighting over their ground. Busy with each" : "pelean por su territorio. Ocupados el uno con",
            T.EN ? "other they ignore you, but if you get close" : "el otro te ignoran, pero si te acercas",
            T.EN ? "they will tear you apart: go around them." : "te despedazarán: rodéalos de lejos.",
            "",
            T.EN ? "From now on each zone has its own mid-sized" : "Desde ahora cada zona tiene su depredador",
            T.EN ? "hunter. Hide behind rocks and they lose you;" : "mediano. Escóndete tras las rocas y te pierden;",
            T.EN ? "they cannot see behind them either." : "tampoco ven lo que tienen a su espalda.",
    };

    static final String[] CAJA_TXT = {
            T.EN ? "SUPPLY CRATE - HALCYON" : "CAJA DE SUMINISTROS - HALCYON",
            T.EN ? "It fell from the Halcyon, the main ship," : "Cayó de la Halcyon, la nave principal,",
            T.EN ? "sunk in the outer plains. Keep your eyes open:" : "hundida en la llanura exterior. Mantente atento:",
            T.EN ? "more crates like this one lie around the crater." : "hay más cajas como esta repartidas por el cráter.",
            T.EN ? "Inside: a circuit and a cable for a repair kit," : "Dentro: un circuito y un cable para el kit,",
            T.EN ? "a battery and glass for a flashlight." : "una batería y vidrio para una linterna.",
            T.EN ? "Night is coming: down here the dark is dangerous." : "Se acerca la noche: aquí abajo la oscuridad es peligrosa.",
            "",
            T.EN ? "Build both in the pod's fabricator." : "Fabrica las dos cosas en el fabricador de la cápsula.",
            T.s(388) };
    /** last radio message heard (so the HUD can say "new message") */
    int radioOida;
    /** the text panel to show in the FINAL state */
    String[] pantalla = FINAL;

    final float[] lx = new float[LUGARES], ly = new float[LUGARES], lz = new float[LUGARES];
    private Mesh glifo;
    /** each place gives its item (or takes its sensor) once */
    final boolean[] tomado = new boolean[LUGARES];
    private final Mesh[] mallas = new Mesh[LUGARES];
    private final Mesh[] madreP;
    private final ModeloM3G mContenedor, mTetis, mCristal, mSensor, mGlifo, mSantuario, mMadre, mOrgano, mReactor,
            mPetrel;
    private final Transform tq = new Transform();
    private final boolean[] vistoLog = new boolean[LUGARES];
    private final Transform t = new Transform(), tp = new Transform();
    /** radius and height of each place for collisions, and how close to use it */
    static final float[] RADIO_LUGAR = { 3.0f, 3.2f, 1.8f, 0.6f, 0.6f, 2.6f, 30f, 1.2f, 1.2f, 1.2f, 5.5f, 3.2f, 0f, 0f };
    static final float[] ALTO_LUGAR = { 3.4f, 3.4f, 4f, 2f, 2f, 2f, 26f, 3f, 3f, 3f, 6.5f, 7.5f, 0f, 0f };
    static final float[] ALCANCE = { 6.5f, 6.5f, 5f, 5f, 5f, 6f, 45f, 5f, 5f, 5f, 9f, 7f, 7f, 0f };

    Historia(Fog fog) {
        // the beacon's launch point: the shallowest floor of the shallows 120-240 m out
        float mejor = -1e9f;
        for (int a = 0; a < 36; a++) {
            float an = a * 10 * j2me.FMath.RAD;
            for (int r = 120; r <= 240; r += 20) {
                float x = j2me.FMath.sin(an) * r, z = j2me.FMath.cos(an) * r;
                if (Terreno.bioma(x, z) != Terreno.BAJIOS) {
                    continue;
                }
                float h = Terreno.altura(x, z);
                if (h > mejor) {
                    mejor = h;
                    lanzaX = x;
                    lanzaZ = z;
                }
            }
        }
        if (mejor < -1e8f) {
            lanzaX = 0;
            lanzaZ = 150;
        }
        Log.d("historia: cresta de lanzamiento en " + (int) lanzaX + "," + (int) lanzaZ + " (fondo " + (int) mejor + " m)");
        // fixed, deterministic places: each in its own zone, at a heading and fraction of the
        // way from the zone's centre (rel 1 = 520 m)
        colocar(0, 40, 0.3f, Terreno.BOSQUE, -400);
        colocar(1, 200, 0.35f, Terreno.PRADERA, -400);
        colocar(2, 120, 0.3f, Terreno.CRISTAL, -400);
        colocar(SENSOR_A, 60, 0.35f, Terreno.MESETA, -400);
        colocar(SENSOR_B, 250, 0.3f, Terreno.LLANURA, -600);
        // the Sanctuary sits on the trench's outer rim, right at the edge of the void
        colocar(SANTUARIO, 125, 0.95f, Terreno.ABISMO, -2000);
        colocar(MADRE, 0, 0, Terreno.ABISMO, -2000);
        colocar(FRAG, 250, 0.45f, Terreno.CANONES, -600);
        colocar(FRAG + 1, 0, 0.5f, Terreno.TERMAL, -600);
        colocar(FRAG + 2, 300, 0.4f, Terreno.CRISTAL, -400);
        colocar(ORGANO, 270, 0.35f, Terreno.OSARIO, -440);
        colocar(REACTOR, 160, 0.3f, Terreno.TERMAL, -600);
        // the Petrel's buoy floats on the surface over the outer shelf
        colocar(PETREL, 100, 0.25f, Terreno.LLANURA, -1000);
        ly[PETREL] = 0;
        // the story models are made in Blender (assets/modelos); the old code-built ones
        // are only made if a file is missing
        mContenedor = ModeloM3G.cargar("/modelos/contenedor.m3g", fog, 3);
        mTetis = ModeloM3G.cargar("/modelos/tetis.m3g", fog, 5);
        mCristal = ModeloM3G.cargar("/modelos/cristal.m3g", fog, 3);
        mSensor = ModeloM3G.cargar("/modelos/sensor.m3g", fog, 3);
        mGlifo = ModeloM3G.cargar("/modelos/glifo.m3g", fog, 2);
        mSantuario = ModeloM3G.cargar("/modelos/santuario.m3g", fog, 4);
        mMadre = ModeloM3G.cargar("/modelos/madre.m3g", fog, 3);
        mOrgano = ModeloM3G.cargar("/modelos/organo.m3g", fog, 2);
        mReactor = ModeloM3G.cargar("/modelos/reactor.m3g", fog, 2);
        mPetrel = ModeloM3G.cargar("/modelos/boya_petrel.m3g", fog, 2);
        // pixel-art detail like the rest of the scenery: plating on the machines, stone on the
        // alien places
        ModeloM3G[] metal = { mContenedor, mTetis, mSensor, mReactor, mPetrel };
        for (int i = 0; i < metal.length; i++) {
            if (metal[i] != null) {
                metal[i].texturizar(fog, Texturas.panel(), 2f);
            }
        }
        ModeloM3G[] piedra = { mCristal, mGlifo, mSantuario, mOrgano, mMadre };
        for (int i = 0; i < piedra.length; i++) {
            if (piedra[i] != null) {
                piedra[i].texturizar(fog, Texturas.piedra(), 1.25f);
            }
        }
        if (mOrgano != null) {
            mOrgano.brilloSinNiebla();
        }
        if (mReactor != null) {
            mReactor.brilloSinNiebla();
        }
        // in the dark of the trench the sensor lights and the Mother's veins must be seen
        if (mSensor != null) {
            mSensor.brilloSinNiebla();
        }
        if (mMadre != null) {
            mMadre.brilloSinNiebla();
        }
        glifo = mGlifo == null ? Modelos.piedraGlifo(fog) : null;
        mallas[0] = mContenedor == null ? Modelos.contenedor(fog) : null;
        mallas[1] = mTetis == null ? Modelos.moduloTetis(fog) : null;
        mallas[2] = mCristal == null ? Modelos.cristalResonante(fog) : null;
        mallas[SENSOR_A] = mallas[SENSOR_B] = mSensor == null ? Modelos.sensor(fog) : null;
        mallas[SANTUARIO] = mSantuario == null ? Modelos.santuario(fog) : null;
        madreP = mMadre == null ? Modelos.madre(fog) : null;
    }

    private final float[] pto = new float[2];

    /**
     * Put place i in its zone: from the zone's centre towards the given heading, at rel x
     * 520 m, then the nearest spot that really is that zone and not deeper than minY.
     */
    private void colocar(int i, float grados, float rel, int bioma, float minY) {
        Terreno.buscarPunto(bioma, grados, rel, minY, pto);
        poner(i, pto[0], pto[1]);
    }

    private void poner(int i, float x, float z) {
        float h = Terreno.altura(x, z);
        lx[i] = x;
        lz[i] = z;
        ly[i] = h - 0.3f;
        Log.d("lugar " + NOMBRE_LUGAR[i] + " en " + (int) x + "," + (int) h + "," + (int) z + " ("
                + Mundo.nombreBioma(Terreno.bioma(x, z)) + ")");
    }

    /** stages whose place is only known after hearing the radio */
    private static boolean necesitaRadio(int e) {
        return e >= 2 && e <= 17 && e != 7 && e != 10 && e != 11 && e != 15;
    }

    /** the Albatros wreck (set by the game once it has placed it) */
    void lugarPecio(float x, float y, float z) {
        lx[PECIO] = x;
        ly[PECIO] = y;
        lz[PECIO] = z;
    }

    /** place the current stage points to (-1 none, LUGARES = the capsule) */
    int objetivo() {
        if (libre()) {
            return -1;
        }
        if (etapa == 0) {
            return tutorialListo ? LUGARES : -1;
        }
        if (etapa == 1 && caja == 1) {
            return CAJA;
        }
        if (etapa == 2 && pasoImpulsor && radioOida >= 2) {
            return LUGARES; // the fabricator is in the pod
        }
        if (pasoRemora > 0 && radioOida >= 4) {
            return LUGARES; // the Remora and its radar are made in the pod
        }
        if (etapa == 5 && radioOida >= 5) {
            return pasoBaliza == 3 ? LANZA : LUGARES;
        }
        if (necesitaRadio(etapa) && radioOida < etapa) {
            return LUGARES;
        }
        switch (etapa) {
        case 1:
            return LUGARES;
        case 2:
            return 0;
        case 3:
            return 1;
        case 4:
            return 2;
        case 6:
            return SENSOR_A;
        case 7:
            return SENSOR_B;
        case 8:
            return PECIO;
        case 9:
        case 10:
        case 11:
            return FRAG + etapa - 9;
        case 12:
            return ORGANO;
        case 14:
            return SANTUARIO;
        case 15:
            return MADRE;
        case 16:
            return REACTOR;
        case 17:
            return PETREL;
        default:
            return -1;
        }
    }

    float objX() {
        int o = objetivo();
        if (o == CAJA) {
            return cajaX;
        }
        if (o == LANZA) {
            return lanzaX;
        }
        if (o != LUGARES && conEscena(o)) {
            puntoUso(o, pu); // the marker shows the spot the place is used from
            return pu[0];
        }
        return o == LUGARES ? 0 : lx[o];
    }

    float objY() {
        int o = objetivo();
        if (o == CAJA) {
            return cajaY + 1;
        }
        if (o == LANZA) {
            return 0;
        }
        if (o != LUGARES && conEscena(o)) {
            puntoUso(o, pu); // the marker shows the spot the place is used from
            return pu[1];
        }
        return o == LUGARES ? 0 : ly[o] + (o == MADRE ? 25 : (o == PETREL ? 0 : 2));
    }

    float objZ() {
        int o = objetivo();
        if (o == CAJA) {
            return cajaZ;
        }
        if (o == LANZA) {
            return lanzaZ;
        }
        if (o != LUGARES && conEscena(o)) {
            puntoUso(o, pu); // the marker shows the spot the place is used from
            return pu[2];
        }
        return o == LUGARES ? 0 : lz[o];
    }

    /** a radio message the player has not heard yet */
    boolean radioNueva() {
        return !libre() && radioReparada && radioOida < etapa && etapa < RADIO.length && RADIO[etapa].length > 0;
    }

    void actualizar(Partida p) {
        Inventario.etapa = etapa;
        etapaT += 1f / Juego.FPS;
        if (etapa == 0 && p.inv.tiene[Inventario.H_CUCHILLO]) {
            avanzar(p, 1);
        }
        if (etapa == 1 && caja == 0 && etapaT > CAJA_ESPERA && p.horaDia() >= CAJA_HORA && !p.enCapsula) {
            soltarCaja(p);
        }
        pasoImpulsor = etapa == 2 && !p.inv.tiene[Inventario.H_IMPULSOR] && !tomado[0];
        pasoBaliza = etapa != 5 ? 0 : (!p.inv.tiene[Inventario.H_SOLDADOR] && p.inv.cant[Inventario.BALIZA] <= 0 ? 1
                : (p.inv.cant[Inventario.BALIZA] <= 0 ? 2 : 3));
        pasoRemora = etapa != 4 ? 0 : (!p.inv.tiene[Inventario.H_REMORA] ? 1 : (!p.inv.tiene[Inventario.H_RADAR] ? 2 : 0));
        if (etapa == 13 && p.inv.tiene[Inventario.H_BATEL]) {
            avanzar(p, 14);
        }
    }

    /** the Halcyon's supply crate splashes down a short swim from the pod */
    private void soltarCaja(Partida p) {
        // towards where the diver is, so it falls in sight, but never far from the pod
        float a = j2me.FMath.atan2(p.pz, p.px);
        if (p.px * p.px + p.pz * p.pz < 4) {
            a = Terreno.azar(7, 3, 551) * 6.283f;
        }
        cajaX = j2me.FMath.cos(a) * 26;
        cajaZ = j2me.FMath.sin(a) * 26;
        cajaY = Terreno.alturaMalla(cajaX, cajaZ) + 0.35f;
        caja = 1;
        p.avisar(T.EN ? "Something fell into the water near the pod: a supply crate!"
                : "Algo ha caído al agua cerca de la cápsula: ¡una caja de suministros!");
        Sonido.tocar(Sonido.SONAR);
        Log.d("historia: caja de suministros en " + (int) cajaX + "," + (int) cajaY + "," + (int) cajaZ);
    }

    /** the story crate is within reach of the diver */
    boolean cajaCerca(float px, float py, float pz) {
        float dx = px - cajaX, dy = py - cajaY, dz = pz - cajaZ;
        return caja == 1 && dx * dx + dz * dz < 3.2f * 3.2f && dy > -1.5f && dy < 4;
    }

    /** the diver reached the Albatros bridge */
    void puentePecio(Partida p) {
        if (etapa == 8) {
            tomado[PECIO] = true;
            avanzar(p, 9);
        }
    }

    /** the mission line for the HUD and the PDA */
    String mision() {
        if (libre()) {
            return T.EN ? "Free exploration (end of the test version)" : "Exploración libre (fin de la versión de prueba)";
        }
        if (etapa == 0) {
            return T.EN ? "Go back to the pod and build the knife" : "Vuelve a la cápsula y fabrica el cuchillo";
        }
        if (etapa == 1) {
            if (caja == 1) {
                return T.EN ? "Open the supply crate that fell near the pod" : "Abre la caja de suministros que cayó cerca de la cápsula";
            }
            return caja == 2 ? (T.EN ? "Build a repair kit and the flashlight; fix the radio" : "Fabrica el kit y la linterna, y repara la radio")
                    : (T.EN ? "Repair the pod's radio with a repair kit" : "Repara la radio de la cápsula con un kit de reparación");
        }
        if (etapa == 2 && pasoImpulsor && radioOida >= 2) {
            return T.EN ? "Build the hand thruster: the container is far away" : "Fabrica el impulsor de mano: el contenedor está lejos";
        }
        if (necesitaRadio(etapa) && radioOida < etapa) {
            return T.s(498);
        }
        if (pasoBaliza == 1) {
            return T.EN ? "Build the welder: leaded crystal from the reef's needles (by day)"
                    : "Fabrica el soldador: cristal plomado de las agujas del arrecife (de día)";
        }
        if (pasoBaliza == 2) {
            return T.EN ? "Assemble the surface beacon at the fabricator" : "Ensambla la baliza superficial en el fabricador";
        }
        if (pasoBaliza == 3) {
            return T.EN ? "Take the beacon to the shallows crest and launch it from the surface"
                    : "Lleva la baliza a la cresta del bajío y lánzala desde la superficie";
        }
        if (pasoRemora == 1) {
            return T.EN ? "Build the Remora: the crystal reef is 130 m deep" : "Fabrica la Rémora: el arrecife de cristal está a 130 m";
        }
        if (pasoRemora == 2) {
            return T.EN ? "Build the radar: the Remora has no sonar without it" : "Fabrica el radar: sin él la Rémora no tiene sonar";
        }
        return MISION[Math.min(etapa, MISION.length - 1)];
    }

    void avanzar(Partida p, int nueva) {
        etapa = nueva;
        Inventario.etapa = nueva;
        etapaT = 0;
        if (libre()) {
            radioOida = Math.max(radioOida, etapa);
            p.avisar(T.EN ? "End of the test version: explore freely" : "Fin de la versión de prueba: explora libremente");
            Sonido.tocar(Sonido.SONAR);
            Log.d("historia: etapa " + etapa + " - fin de la version de prueba, exploracion libre");
            return;
        }
        if (!necesitaRadio(etapa)) {
            radioOida = Math.max(radioOida, etapa);
        }
        p.avisar(necesitaRadio(etapa) && radioOida < etapa ? T.s(459)
                : T.s(260) + MISION[Math.min(etapa, MISION.length - 1)]);
        Sonido.tocar(Sonido.SONAR);
        Log.d("historia: etapa " + etapa + " - " + MISION[Math.min(etapa, MISION.length - 1)]);
    }

    /**
     * Contenedor 7's open end: a point m metres out from its doors along the container's
     * long axis (Blender +X, turned by the place's 20 degrees)
     */
    float puertaX(float m) {
        return lx[0] + 0.9397f * (3.1f + m);
    }

    float puertaZ(float m) {
        return lz[0] - 0.3420f * (3.1f + m);
    }

    /** the place within reach of the diver, or -1 */
    int cercano(float px, float py, float pz) {
        if (libre()) {
            return -1; // no story places to use in free exploration
        }
        for (int i = 0; i < LUGARES; i++) {
            if (i == PECIO) {
                continue; // the wreck's rooms are handled by the game
            }
            float dx = px - lx[i], dy = py - ly[i], dz = pz - lz[i];
            float r = ALCANCE[i];
            if (i == 0) {
                // the container only opens from its open end, not through its walls
                float qx = px - puertaX(1.6f), qz = pz - puertaZ(1.6f);
                if (qx * qx + qz * qz < 3.2f * 3.2f && dy > -2 && dy < 5) {
                    return i;
                }
                continue;
            }
            if (i == PETREL) {
                // the buoy floats on the surface: board it from the surface or just below
                if (dx * dx + dz * dz < r * r && py > -6) {
                    return i;
                }
                continue;
            }
            if (conEscena(i)) {
                if (enPunto(i, px, py, pz)) {
                    return i;
                }
                continue;
            }
            if (dx * dx + dz * dz < r * r && dy > -2 && dy < ALTO_LUGAR[i] + 6) {
                return i;
            }
        }
        return -1;
    }

    /** prompt for the place in reach, or null */
    String accion(float px, float py, float pz) {
        if (cajaCerca(px, py, pz)) {
            return T.EN ? "Open the supply crate ([])" : "Abrir la caja de suministros ([])";
        }
        int i = cercano(px, py, pz);
        if (i < 0) {
            return null;
        }
        switch (i) {
        case SENSOR_A:
        case SENSOR_B:
            if (tomado[i]) {
                return T.s(485);
            }
            return etapa == (i == SENSOR_A ? 6 : 7) ? T.s(502) : null;
        case SANTUARIO:
            return etapa == 14 && !tomado[i] ? T.s(503) : T.s(484);
        case MADRE:
            return etapa == 15 ? T.s(508) : T.s(458);
        case FRAG:
        case FRAG + 1:
        case FRAG + 2:
            if (tomado[i]) {
                return T.s(476);
            }
            return etapa == 9 + i - FRAG ? T.s(504) : T.s(472);
        case ORGANO:
            return etapa == 12 && !tomado[i] ? T.s(506) : T.s(549);
        case REACTOR:
            return etapa == 16 && !tomado[i] ? T.s(500) : T.s(480);
        case PETREL:
            return etapa == 17 ? T.s(507) : T.s(400);
        default:
            if (tomado[i]) {
                return NOMBRE_LUGAR[i] + T.s(386);
            }
            return i == 0 ? T.s(499) : (i == 1 ? T.s(501) : T.s(505));
        }
    }

    /** show a text panel and switch the game to it */
    void panel(Partida p, String[] txt) {
        pantalla = txt;
        p.estado = Partida.FINAL;
    }

    /** square near a place. true if something happened */
    boolean interactuar(Partida p) {
        if (cajaCerca(p.px, p.py, p.pz)) {
            // story items: they go in even with a full backpack
            caja = 2;
            p.inv.cant[Inventario.CIRCUITO]++;
            p.inv.cant[Inventario.CABLE]++;
            p.inv.cant[Inventario.BATERIA]++;
            p.inv.cant[Inventario.VIDRIO]++;
            Sonido.tocar(Sonido.ESCOTILLA);
            p.agarrar();
            Log.d("historia: caja de suministros abierta");
            panel(p, CAJA_TXT);
            return true;
        }
        int i = cercano(p.px, p.py, p.pz);
        if (i < 0) {
            return false;
        }
        if (i == SENSOR_A || i == SENSOR_B) {
            int quiere = i == SENSOR_A ? 6 : 7;
            if (tomado[i] || etapa != quiere) {
                return false;
            }
            if (p.inv.cant[Inventario.SENSOR] <= 0) {
                p.avisar(T.s(464));
                return true;
            }
            p.inv.cant[Inventario.SENSOR]--;
            tomado[i] = true;
            Sonido.tocar(Sonido.FABRICAR);
            Log.d("historia: sensor colocado en " + NOMBRE_LUGAR[i]);
            avanzar(p, quiere + 1);
            return true;
        }
        if (i >= FRAG && i < FRAG + 3) {
            if (tomado[i] || etapa != 9 + i - FRAG) {
                return false;
            }
            tomado[i] = true;
            p.inv.cant[Inventario.FRAGMENTO]++;
            Sonido.tocar(Sonido.LATIDO);
            p.avisar(T.s(392) + p.inv.cant[Inventario.FRAGMENTO] + "/3)");
            avanzar(p, etapa + 1);
            return true;
        }
        if (i == ORGANO) {
            if (etapa != 12 || tomado[i]) {
                return false;
            }
            if (p.inv.cant[Inventario.FRAGMENTO] < 3) {
                p.avisar(T.s(423));
                return true;
            }
            p.empezarCineLugar(i);
            return true;
        }
        if (i == SANTUARIO) {
            if (etapa != 14 || tomado[i]) {
                return false;
            }
            if (p.inv.cant[Inventario.FRAGMENTO] < 3 || p.inv.cant[Inventario.DIAPASON] <= 0) {
                p.avisar(T.s(419));
                return true;
            }
            p.empezarCineLugar(i);
            return true;
        }
        if (i == MADRE) {
            if (etapa != 15) {
                return false;
            }
            if (p.inv.cant[Inventario.LLAVE] <= 0) {
                p.avisar(T.s(463));
                return true;
            }
            p.empezarCineLugar(i);
            return true;
        }
        if (i == REACTOR) {
            if (etapa != 16 || tomado[i]) {
                return false;
            }
            if (!p.inv.tiene[Inventario.H_TRAJE_RAD2]) {
                p.avisar(T.s(450));
                return true;
            }
            p.empezarCineLugar(i);
            return true;
        }
        if (i == PETREL) {
            if (etapa != 17) {
                return false;
            }
            eligiendo = true;
            panel(p, ELECCION);
            Sonido.tocar(Sonido.ESCOTILLA);
            return true;
        }
        if (tomado[i]) {
            p.avisar(NOMBRE_LUGAR[i] + T.s(394));
            return true;
        }
        if (i == 2 && !p.inv.tiene[Inventario.H_CUCHILLO]) {
            p.avisar(T.s(462));
            return true;
        }
        if (i == 0 && duelo == 0 && etapa == 2) {
            // the diver reaches inside: a short scene, then the module is in the bag
            p.empezarCine(Partida.CINE_CONTENEDOR);
            return true;
        }
        if (i == 1 || i == 2) {
            // the Tetis core and the resonant crystal: a short scene, then into the bag
            p.empezarCineLugar(i);
            return true;
        }
        tomar(p, i);
        return true;
    }

    /** a story place whose scene was played (its checks passed when it started) */
    boolean lugarSePuede(Partida p, int i) {
        switch (i) {
        case 1:
        case 2:
            return !tomado[i];
        case ORGANO:
            return etapa == 12 && !tomado[i] && p.inv.cant[Inventario.FRAGMENTO] >= 3;
        case SANTUARIO:
            return etapa == 14 && !tomado[i] && p.inv.cant[Inventario.FRAGMENTO] >= 3
                    && p.inv.cant[Inventario.DIAPASON] > 0;
        case MADRE:
            return etapa == 15 && p.inv.cant[Inventario.LLAVE] > 0;
        case REACTOR:
            return etapa == 16 && !tomado[i];
        default:
            return false;
        }
    }

    /** the end of a story place's scene: what touching it does */
    void completarLugar(Partida p, int i) {
        if (!lugarSePuede(p, i)) {
            return;
        }
        if (i == 1 || i == 2) {
            tomar(p, i);
        } else if (i == ORGANO) {
            tomado[i] = true;
            p.inv.cant[Inventario.DIAPASON]++;
            Sonido.tocar(Sonido.CANTO);
            avanzar(p, 13);
            panel(p, ORGANO_TXT);
            Log.d("historia: organo de los colosos, diapason");
        } else if (i == SANTUARIO) {
            p.inv.cant[Inventario.FRAGMENTO] -= 3;
            p.inv.cant[Inventario.DIAPASON]--;
            tomado[i] = true;
            p.inv.cant[Inventario.LLAVE]++;
            Sonido.tocar(Sonido.CANTO);
            avanzar(p, 15);
            panel(p, INSCRIPCION);
        } else if (i == MADRE) {
            p.inv.cant[Inventario.LLAVE]--;
            Sonido.tocar(Sonido.CANTO);
            avanzar(p, 16);
            panel(p, FINAL2);
            Log.d("historia: la Madre calmada (fin del acto III)");
        } else if (i == REACTOR) {
            tomado[i] = true;
            Sonido.tocar(Sonido.ESCOTILLA);
            avanzar(p, 17);
            panel(p, REACTOR_TXT);
            Log.d("historia: reactor apagado");
        }
    }

    /** the caption under a story place's scene */
    static String rotuloLugar(int i) {
        switch (i) {
        case 1:
            return T.EN ? "In the sunken Tetis module a power core still hums" : "En el Módulo Tetis hundido aún late un núcleo de energía";
        case 2:
            return T.EN ? "The resonant crystal answers the touch of the knife" : "El cristal resonante responde al tocarlo con el cuchillo";
        case ORGANO:
            return T.EN ? "The three fragments wake the colossi's organ" : "Los tres fragmentos despiertan el órgano de los colosos";
        case SANTUARIO:
            return T.EN ? "The sanctuary's glyphs light up one by one" : "Los glifos del santuario se encienden uno a uno";
        case MADRE:
            return T.EN ? "The key rings out and the Mother listens" : "La llave resuena y la Madre del Latido escucha";
        default:
            return T.EN ? "The Halcyon's reactor goes dark at last" : "El reactor de la Halcyon por fin se apaga";
        }
    }

    /** a story item taken from place i (straight away, or at the end of its scene) */
    void tomar(Partida p, int i) {
        if (tomado[i]) {
            return;
        }
        if (i == 0 && duelo == 0) {
            duelo = 1;
        }
        int item = i == 0 ? Inventario.MODULO_BALIZA : (i == 1 ? Inventario.NUCLEO : Inventario.CRISTAL_R);
        p.inv.cant[item]++; // story items always fit
        tomado[i] = true;
        p.avisar("+1 " + Inventario.NOMBRE[item]);
        Sonido.tocar(Sonido.FABRICAR);
        Log.d("historia: " + Inventario.NOMBRE[item] + " recogido");
        if (etapa == i + 2) {
            avanzar(p, etapa + 1);
        }
    }

    /** the choice at the Petrel: leave (true) or stay */
    void elegir(Partida p, boolean irse) {
        eligiendo = false;
        finalElegido = irse ? 1 : 2;
        avanzar(p, 18);
        pantalla = irse ? FINAL_IRSE : FINAL_QUEDARSE;
        Sonido.tocar(irse ? Sonido.ESCOTILLA : Sonido.CANTO);
        Log.d("historia: final elegido - " + (irse ? "irse con la Petrel" : "quedarse en Talassa"));
    }

    /** true when the Heartbeat can be felt (near the Mother, before the true ending) */
    boolean latidoCerca(float px, float pz) {
        float dx = px - lx[MADRE], dz = pz - lz[MADRE];
        return etapa < 16 && dx * dx + dz * dz < 380 * 380;
    }

    /** 0 when far from the Heartbeat, 1 right above the Mother: scales its sound and shake */
    float cercaniaLatido(float px, float pz) {
        float dx = px - lx[MADRE], dz = pz - lz[MADRE];
        float d = j2me.FMath.sqrt(dx * dx + dz * dz);
        return Math.max(0, Math.min(1, 1 - d / 600));
    }

    /** the mission places are solid */
    /** the organ skull's solid parts: x0, x1, y0, y1, z0, z1 (local, from organo.py) */
    private static final float[] CAJAS_ORGANO = {
            3.7f, 5.5f, -1, 6.8f, -6.8f, 5.6f,          // right wall
            -5.5f, -3.7f, -1, 6.8f, -6.8f, 5.6f,        // left wall
            2.8f, 4.4f, 6.4f, 7.8f, -5.9f, 5.1f,        // shoulders
            -4.4f, -2.8f, 6.4f, 7.8f, -5.9f, 5.1f,
            -3.2f, 3.2f, 7.3f, 8.7f, -6.4f, 5.2f,       // roof
            -4.3f, 4.3f, -1, 7.7f, -7.8f, -6.2f,        // nape
            -3.8f, 3.8f, 3.8f, 7.4f, 5.2f, 6.6f,        // brow over the mouth
            -3.7f, 3.7f, 8.4f, 18.4f, -1.95f, -1.05f }; // the bone pipes

    /** pushes q out of a box given in place i's own frame (it is drawn turned i*70+20 deg) */
    private void cajaLocal(float[] q, int i, float x0, float x1, float y0, float y1, float z0, float z1, float rj) {
        float a = (i * 70 + 20) * j2me.FMath.RAD;
        float ca = j2me.FMath.cos(a), sa = j2me.FMath.sin(a);
        float wx = q[0] - lx[i], wy = q[1] - ly[i], wz = q[2] - lz[i];
        // world -> local (inverse of the drawing rotation about y)
        float x = wx * ca - wz * sa, z = wx * sa + wz * ca, y = wy;
        float p0 = x - (x0 - rj), p1 = x1 + rj - x, p2 = y - (y0 - rj), p3 = y1 + rj - y, p4 = z - (z0 - rj),
                p5 = z1 + rj - z;
        if (p0 <= 0 || p1 <= 0 || p2 <= 0 || p3 <= 0 || p4 <= 0 || p5 <= 0) {
            return;
        }
        float m = Math.min(Math.min(Math.min(p0, p1), Math.min(p2, p3)), Math.min(p4, p5));
        if (m == p3) {
            y += p3;
        } else if (m == p2) {
            y -= p2;
        } else if (m == p0) {
            x -= p0;
        } else if (m == p1) {
            x += p1;
        } else if (m == p4) {
            z -= p4;
        } else {
            z += p5;
        }
        q[0] = lx[i] + x * ca + z * sa;
        q[1] = ly[i] + y;
        q[2] = lz[i] - x * sa + z * ca;
    }

    void empujar(float[] q, float rj) {
        if (caja == 1) {
            // the story crate is solid: a box turned like its drawing (35 degrees, scale 1.3)
            float ca = 0.8192f, sa = 0.5736f;
            float wx = q[0] - cajaX, wy = q[1] - cajaY, wz = q[2] - cajaZ;
            float x = wx * ca - wz * sa, z = wx * sa + wz * ca, y = wy;
            float hx = 0.7f + rj, hz = 0.52f + rj, y0 = -0.3f - rj, y1 = 1.0f + rj * 0.5f;
            if (x > -hx && x < hx && z > -hz && z < hz && y > y0 && y < y1) {
                float px0 = hx - Math.abs(x), pz0 = hz - Math.abs(z), py1 = y1 - y;
                if (py1 <= px0 && py1 <= pz0) {
                    y = y1;
                } else if (px0 < pz0) {
                    x = x < 0 ? -hx : hx;
                } else {
                    z = z < 0 ? -hz : hz;
                }
                q[0] = cajaX + x * ca + z * sa;
                q[1] = cajaY + y;
                q[2] = cajaZ - x * sa + z * ca;
            }
        }
        for (int i = 0; i < LUGARES; i++) {
            if (((i == SENSOR_A || i == SENSOR_B) && !tomado[i]) || i == PETREL || i == PECIO) {
                continue;
            }
            if (i == MADRE) {
                // her dome: an ellipsoid 35 m wide and 33 m tall from just below the floor
                float ex = (q[0] - lx[i]) / (35 + rj), ey = (q[1] - (ly[i] - 4)) / (33 + rj),
                        ez = (q[2] - lz[i]) / (35 + rj);
                float d2 = ex * ex + ey * ey + ez * ez;
                if (d2 < 1 && d2 > 1e-6f) {
                    float k = 1 / j2me.FMath.sqrt(d2);
                    q[0] = lx[i] + ex * k * (35 + rj);
                    q[1] = ly[i] - 4 + ey * k * (33 + rj);
                    q[2] = lz[i] + ez * k * (35 + rj);
                }
                continue;
            }
            if (i == ORGANO) {
                // the colossus skull is hollow and open at the mouth: its walls, roof, nape,
                // brow and pipes as boxes in its own frame (one circle let you in anywhere)
                float[] c = CAJAS_ORGANO;
                for (int k = 0; k < c.length; k += 6) {
                    cajaLocal(q, i, c[k], c[k + 1], c[k + 2], c[k + 3], c[k + 4], c[k + 5], rj);
                }
                continue;
            }
            float r = RADIO_LUGAR[i] + rj;
            float dx = q[0] - lx[i], dz = q[2] - lz[i];
            float top = ly[i] + ALTO_LUGAR[i] + rj * 0.5f;
            if (q[1] > top) {
                continue;
            }
            float d2 = dx * dx + dz * dz;
            if (d2 < r * r && d2 > 1e-4f) {
                float d = j2me.FMath.sqrt(d2);
                if (top - q[1] < r - d) {
                    q[1] = top;
                } else {
                    q[0] = lx[i] + dx / d * r;
                    q[2] = lz[i] + dz / d * r;
                }
            }
        }
    }

    void dibujar(Graphics3D g3d, float px, float pz, float lejos, float tiempo) {
        if (caja == 1 && mCaja != null) {
            float dx = cajaX - px, dz = cajaZ - pz;
            if (dx * dx + dz * dz < (lejos + 4) * (lejos + 4)) {
                t.setIdentity();
                t.postTranslate(cajaX, cajaY, cajaZ);
                t.postRotate(35, 0, 1, 0);
                t.postRotate(8, 1, 0, 1); // landed a little askew on the sand
                t.postScale(1.3f, 1.3f, 1.3f);
                g3d.render(mCaja, t);
            }
        }
        for (int i = 0; i < LUGARES; i++) {
            float dx = lx[i] - px, dz = lz[i] - pz;
            float margen = i == MADRE ? 80 : (i == SANTUARIO ? 20 : 8);
            if (dx * dx + dz * dz > (lejos + margen) * (lejos + margen)) {
                continue;
            }
            if (((i == SENSOR_A || i == SENSOR_B) && !tomado[i]) || i == PECIO || (i == PETREL && etapa < 17)) {
                continue;
            }
            t.setIdentity();
            t.postTranslate(lx[i], ly[i], lz[i]);
            t.postRotate(i * 70 + 20, 0, 1, 0);
            if (!vistoLog[i]) {
                vistoLog[i] = true;
                Log.d("historia: dibujando " + NOMBRE_LUGAR[i] + " a " + (int) j2me.FMath.sqrt(dx * dx + dz * dz) + " m");
            }
            if (dibujarM3G(g3d, i, tiempo)) {
                continue;
            }
            if (i == MADRE) {
                dibujarMadre(g3d, tiempo);
                continue;
            }
            if (i >= ORGANO) {
                continue; // no code-built stand-in for the newer places
            }
            if (i >= FRAG) {
                // the glyph stone: the fragment floats above it until taken
                g3d.render(glifo, t);
                continue;
            }
            if (i == 2) {
                // the resonant crystal pulses with the Heartbeat
                float k = 1 + 0.05f * j2me.FMath.sin(tiempo * 3);
                t.postScale(k, k, k);
            }
            g3d.render(mallas[i], t);
        }
        dibujarEscena(g3d, tiempo);
    }

    // ---- the story places' scenes: the real object goes from its place to the hand ----

    /** the place whose scene is playing (-1 none) and its clock (set by the game) */
    int escena = -1;
    float escenaT;
    /** where the diver's left hand holds things, in the world (set by the game each frame) */
    final float[] mano = new float[3];
    private final float[] vp = new float[4], foco = new float[3];
    private final Transform tl = new Transform();

    static final int IT_NADA = 0, IT_NUCLEO = 1, IT_ASTILLAS = 2, IT_DIAPASON = 3, IT_LLAVE = 4, IT_FRAGMENTO = 5;

    static float durEscena(int i) {
        switch (i) {
        case ORGANO:
            return 7f;
        case SANTUARIO:
            return 8.2f;
        case MADRE:
            return 7.5f;
        case REACTOR:
            return 6.2f;
        default:
            return 5.4f;
        }
    }

    /** when the object leaves its place for the hand (it arrives 0.7 s later) */
    static float tVuela(int i) {
        switch (i) {
        case ORGANO:
            return 3.4f;
        case SANTUARIO:
            return 4.6f;
        case MADRE:
        case REACTOR:
            return 99;
        default:
            return 1.7f;
        }
    }

    static float tLlega(int i) {
        return tVuela(i) + 0.7f;
    }

    /** the object coming to the hand in place i's scene */
    static int itemRecibe(int i) {
        switch (i) {
        case 1:
            return IT_NUCLEO;
        case 2:
            return IT_ASTILLAS;
        case ORGANO:
            return IT_DIAPASON;
        case SANTUARIO:
            return IT_LLAVE;
        default:
            return IT_NADA;
        }
    }

    /**
     * what is shown in the left hand at time t of place i's scene, and since when (in
     * desde[0]); IT_NADA when the hand is empty
     */
    static int itemMano(int i, float t, float[] desde) {
        int r = itemRecibe(i);
        if (r != IT_NADA && t >= tLlega(i)) {
            desde[0] = tLlega(i);
            return r;
        }
        if (i == ORGANO && t >= 1.3f && t < 3.2f) {
            desde[0] = 1.3f; // the three fragments held up to the altar
            return IT_FRAGMENTO;
        }
        if (i == SANTUARIO && t >= 1.3f && t < 2.6f) {
            desde[0] = 1.3f; // the tuning fork, before it goes into the light
            return IT_DIAPASON;
        }
        if (i == MADRE && t >= 1.3f) {
            desde[0] = 1.3f; // the key raised to the Mother
            return IT_LLAVE;
        }
        return IT_NADA;
    }

    Mesh mallaItem(int it) {
        ModeloM3G m = it == IT_NUCLEO ? mTetis : (it == IT_ASTILLAS ? mCristal : (it == IT_DIAPASON ? mOrgano
                : (it == IT_LLAVE ? mSantuario : (it == IT_FRAGMENTO ? mGlifo : null))));
        int k = it == IT_NUCLEO ? 4 : (it == IT_ASTILLAS ? 2 : (it == IT_LLAVE ? 3 : 1));
        return m != null && k < m.pieza.length ? m.pieza[k] : null;
    }

    /** the object's centre in its own (Blender, z up) frame, and its size in the hand */
    static float centroItem(int it) {
        return it == IT_ASTILLAS ? 2.95f : (it == IT_DIAPASON ? 0.1f : 0);
    }

    static float escalaMano(int it) {
        return it == IT_ASTILLAS ? 0.4f : (it == IT_DIAPASON ? 0.4f : (it == IT_FRAGMENTO ? 0.35f : (it == IT_LLAVE ? 0.8f : 1f)));
    }

    /** place i's transform as drawn */
    private void transformLugar(int i, Transform tt) {
        tt.setIdentity();
        tt.postTranslate(lx[i], ly[i], lz[i]);
        tt.postRotate(i * 70 + 20, 0, 1, 0);
        if (i == 0) {
            tt.postRotate(6, 1, 0, 0);
        } else if (i == 1) {
            tt.postRotate(8, 1, 0, 0);
        } else if (i == ORGANO) {
            tt.postRotate(180, 0, 1, 0);
        }
    }

    /** world position of a point given in place i's own frame (game axes, y up) */
    private void puntoLocal(int i, float x, float y, float z, float[] out) {
        transformLugar(i, tl);
        vp[0] = x;
        vp[1] = y;
        vp[2] = z;
        vp[3] = 1;
        tl.transform(vp);
        out[0] = vp[0];
        out[1] = vp[1];
        out[2] = vp[2];
    }

    /** places whose action is a scene: they are used from one spot only, like the container */
    static boolean conEscena(int i) {
        return i == 1 || i == 2 || i == ORGANO || i == SANTUARIO || i == MADRE || i == REACTOR;
    }

    /**
     * the single spot each scene place is used from (in its own frame): in open water in
     * front of the object, where the camera starts the scene
     */
    private static final float[][] PUNTO = new float[LUGARES][];
    /** what the scene looks at: the object itself (in the place's own frame) */
    private static final float[][] FOCO = new float[LUGARES][];
    static {
        PUNTO[1] = new float[] { 6.2f, 2.5f, 0 };          // before the Tetis' torn end
        FOCO[1] = new float[] { 4.02f, 1.0f, 0 };          // the power core wedged in it
        PUNTO[2] = new float[] { 0, 2.6f, 4.3f };           // beside the crystal outcrop
        FOCO[2] = new float[] { 0, 3.0f, 0 };               // the circling shards
        PUNTO[ORGANO] = new float[] { 0, 2.0f, 6.6f };      // in the skull's mouth
        FOCO[ORGANO] = new float[] { 0, 2.3f, 3.6f };       // the fork over the altar
        PUNTO[SANTUARIO] = new float[] { 0, 2.6f, 4.7f };   // on the platform, before the altar
        FOCO[SANTUARIO] = new float[] { 0, 3.4f, 0 };       // the core of light
        PUNTO[REACTOR] = new float[] { 3.1f, 2.1f, 5.3f };  // before the core window
        FOCO[REACTOR] = new float[] { 1.96f, 2.64f, 3.39f };
        PUNTO[MADRE] = new float[] { 0, 36, 27 };            // over the dome, facing her eye
        FOCO[MADRE] = new float[] { 0, 29, 0 };
    }

    /** the spot place i is used from, in the world */
    void puntoUso(int i, float[] out) {
        float[] q = PUNTO[i];
        puntoLocal(i, q[0], q[1], q[2], out);
    }

    /** what the camera looks at in place i's scene (the object itself) */
    void focoEscena(int i, float[] out) {
        float[] q = FOCO[i];
        puntoLocal(i, q[0], q[1], q[2], out);
    }

    private final float[] pu = new float[3];

    /** the diver is at place i's spot (scene places only) */
    private boolean enPunto(int i, float px, float py, float pz) {
        puntoUso(i, pu);
        float r = i == MADRE ? 7 : 2.8f, alto = i == MADRE ? 7 : 2.5f;
        float dx = px - pu[0], dy = py - pu[1], dz = pz - pu[2];
        return dx * dx + dz * dz < r * r && dy > -alto && dy < alto;
    }

    /** an object at world point (x, y, z), turned spin degrees, at scale e */
    private void dibujarItem(Graphics3D g3d, int it, float x, float y, float z, float spin, float e) {
        Mesh m = mallaItem(it);
        if (m == null || e <= 0.001f) {
            return;
        }
        tq.setIdentity();
        tq.postTranslate(x, y, z);
        tq.postRotate(spin, 0, 1, 0);
        tq.postRotate(-90, 1, 0, 0); // Blender z up -> y up
        tq.postScale(e, e, e);
        tq.postTranslate(0, 0, -centroItem(it));
        g3d.render(m, tq);
    }

    /** the objects travelling between the place and the hand during a scene */
    private void dibujarEscena(Graphics3D g3d, float tiempo) {
        if (escena < 0) {
            return;
        }
        int i = escena;
        float t = escenaT;
        focoEscena(i, foco);
        int r = itemRecibe(i);
        if (r != IT_NADA && t >= tVuela(i) && t < tLlega(i)) {
            // an arc: up off its place first, then down into the hand
            float u = (t - tVuela(i)) / (tLlega(i) - tVuela(i));
            float e = u * u * (3 - 2 * u);
            float a = (1 - e) * (1 - e), b = 2 * e * (1 - e), c = e * e;
            float x = a * foco[0] + b * foco[0] + c * mano[0];
            float y = a * foco[1] + b * (foco[1] + 0.9f) + c * mano[1];
            float z = a * foco[2] + b * foco[2] + c * mano[2];
            float s = 1 + (escalaMano(r) - 1) * e;
            dibujarItem(g3d, r, x, y, z, tiempo * 40 * (1 - e), s);
        }
        if (i == SANTUARIO && t >= 2.6f && t < 3.3f) {
            // the tuning fork leaves the hand and sinks into the core of light
            float u = (t - 2.6f) / 0.7f;
            float e = u * u * (3 - 2 * u);
            dibujarItem(g3d, IT_DIAPASON, mano[0] + (foco[0] - mano[0]) * e, mano[1] + (foco[1] - mano[1]) * e,
                    mano[2] + (foco[2] - mano[2]) * e, 0, escalaMano(IT_DIAPASON) * (1 - 0.6f * e));
        }
    }

    /** one piece of a Blender model at the place transform t (no extra motion) */
    private void pieza(Graphics3D g3d, ModeloM3G m, int k) {
        tq.set(t);
        tq.postMultiply(m.base[k]);
        g3d.render(m.pieza[k], tq);
    }

    /** a piece turned by a degrees about its own vertical axis (Blender Z), raised by sube */
    private void piezaGiro(Graphics3D g3d, ModeloM3G m, int k, float a, float sube) {
        tq.set(t);
        tq.postMultiply(m.base[k]);
        if (sube != 0) {
            tq.postTranslate(0, 0, sube);
        }
        tq.postRotate(a, 0, 0, 1);
        g3d.render(m.pieza[k], tq);
    }

    private void piezaEscala(Graphics3D g3d, ModeloM3G m, int k, float e) {
        tq.set(t);
        tq.postMultiply(m.base[k]);
        tq.postScale(e, e, e);
        g3d.render(m.pieza[k], tq);
    }

    /** the Blender versions of the story places, with their animations; false if missing */
    private boolean dibujarM3G(Graphics3D g3d, int i, float tiempo) {
        float latido = etapa < 16 ? pulso(tiempo) : 0;
        if (i == 0 && mContenedor != null) {
            t.postRotate(6, 1, 0, 0); // lying a little on its side
            pieza(g3d, mContenedor, 0);
            // the open door swings slowly in the current, the transponder blinks until found
            piezaGiro(g3d, mContenedor, 1, j2me.FMath.sin(tiempo * 0.6f) * 7 + j2me.FMath.sin(tiempo * 1.7f) * 2, 0);
            if (!tomado[0] && (tiempo % 1.6f) < 0.5f) {
                pieza(g3d, mContenedor, 2);
            }
            return true;
        }
        if (i == 1 && mTetis != null) {
            t.postRotate(8, 1, 0, 0);
            pieza(g3d, mTetis, 0);
            // the broken radar dish turns in fits and starts
            float giro = tiempo * 18 + j2me.FMath.sin(tiempo * 1.3f) * 30;
            piezaGiro(g3d, mTetis, 1, giro, 0);
            // the panels flicker now and then (failing power); once the core is out, all dark
            int f = (int) (tiempo * 12);
            boolean fuera = tomado[1] || (escena == 1 && escenaT >= tVuela(1));
            if (!fuera && f % 23 != 0 && f % 37 != 1) {
                pieza(g3d, mTetis, 2);
            }
            if (!fuera && (tiempo % 1.4f) < 0.2f) {
                pieza(g3d, mTetis, 3);
            }
            if (!fuera) {
                pieza(g3d, mTetis, 4);
            }
            return true;
        }
        if (i == 2 && mCristal != null) {
            pieza(g3d, mCristal, 0);
            // the crystals swell with every heartbeat; the shards circle and bob
            piezaEscala(g3d, mCristal, 1, 1 + 0.06f * latido + 0.015f * j2me.FMath.sin(tiempo * 2));
            if (!tomado[2] && !(escena == 2 && escenaT >= tVuela(2))) {
                piezaGiro(g3d, mCristal, 2, tiempo * 22, j2me.FMath.sin(tiempo * 1.2f) * 0.25f);
            }
            return true;
        }
        if ((i == SENSOR_A || i == SENSOR_B) && mSensor != null) {
            pieza(g3d, mSensor, 0);
            piezaGiro(g3d, mSensor, 1, tiempo * 45, 0);
            if (((tiempo + i) % 2f) < 0.3f) {
                pieza(g3d, mSensor, 2);
            }
            return true;
        }
        if (i == ORGANO && mOrgano != null) {
            t.postRotate(180, 0, 1, 0);
            pieza(g3d, mOrgano, 0);
            if (!tomado[ORGANO] && !(escena == ORGANO && escenaT >= tVuela(ORGANO))) {
                // the bone tuning fork floats and turns over the altar, humming
                piezaGiro(g3d, mOrgano, 1, tiempo * 40, j2me.FMath.sin(tiempo * 1.3f) * 0.2f);
            }
            return true;
        }
        if (i == REACTOR && mReactor != null) {
            pieza(g3d, mReactor, 0);
            // the core flickers out of tune until it is shut down
            int f = (int) (tiempo * 9);
            if (!tomado[REACTOR] && f % 7 != 0 && !(escena == REACTOR && escenaT >= 2.3f)) {
                piezaEscala(g3d, mReactor, 1, 1 + 0.03f * j2me.FMath.sin(tiempo * 23));
            }
            return true;
        }
        if (i == PETREL && mPetrel != null) {
            // bobbing on the swell
            t.postTranslate(0, j2me.FMath.sin(tiempo * 1.1f) * 0.25f, 0);
            t.postRotate(j2me.FMath.sin(tiempo * 0.8f) * 4, 0, 0, 1);
            pieza(g3d, mPetrel, 0);
            if ((tiempo % 1.2f) < 0.3f) {
                pieza(g3d, mPetrel, 1);
            }
            return true;
        }
        if (i >= FRAG && i < FRAG + 3 && mGlifo != null) {
            pieza(g3d, mGlifo, 0);
            if (!tomado[i]) {
                piezaGiro(g3d, mGlifo, 1, tiempo * 50, j2me.FMath.sin(tiempo * 1.5f) * 0.18f);
            }
            return true;
        }
        if (i == SANTUARIO && mSantuario != null) {
            pieza(g3d, mSantuario, 0);
            // the core beats with the Heartbeat; its glyph rings turn around it
            // in its scene the core flares when the tuning fork goes in
            float fl = escena == SANTUARIO ? Math.max(0, 1 - Math.abs(escenaT - 3.6f) / 0.7f) : 0;
            piezaEscala(g3d, mSantuario, 1, 1 + 0.12f * latido + 0.04f * j2me.FMath.sin(tiempo * 1.1f) + 0.5f * fl);
            piezaGiro(g3d, mSantuario, 2, tiempo * 14, j2me.FMath.sin(tiempo * 0.7f) * 0.3f);
            return true;
        }
        if (i == MADRE && mMadre != null) {
            float k = 1 + latido * 0.03f;
            tq.set(t);
            tq.postScale(k, 1 + latido * 0.05f, k);
            tq.postMultiply(mMadre.base[0]);
            g3d.render(mMadre.pieza[0], tq);
            // six tendrils rise from the dome and sway; calmer once she sleeps
            float calma = etapa < 16 ? 1 : 0.3f;
            for (int c = 0; c < 6; c++) {
                float a = c * 1.047f + 0.3f;
                tq.set(t);
                tq.postTranslate(j2me.FMath.cos(a) * 21, 15, j2me.FMath.sin(a) * 21);
                tq.postRotate(-a * 57.29578f, 0, 1, 0);
                tq.postRotate((j2me.FMath.sin(tiempo * 0.4f + c) * 9 - 4) * calma, 0, 0, 1);
                tq.postRotate(j2me.FMath.sin(tiempo * 0.3f + c * 2) * 5 * calma, 1, 0, 0);
                tq.postMultiply(mMadre.base[1]);
                g3d.render(mMadre.pieza[1], tq);
            }
            piezaEscala(g3d, mMadre, 2, 1 + latido * 0.12f);
            return true;
        }
        return false;
    }

    /** (old model) the Mother: her body swells with each heartbeat, her tendrils sway slowly */
    private void dibujarMadre(Graphics3D g3d, float tiempo) {
        float latido = etapa < 16 ? pulso(tiempo) : 0;
        float k = 1 + latido * 0.03f;
        tp.set(t);
        tp.postScale(k, 1 + latido * 0.05f, k);
        g3d.render(madreP[6], tp);
        float calma = etapa < 16 ? 1 : 0.3f;
        for (int i = 0; i < 6; i++) {
            float a = i * 1.047f + 0.3f;
            float bx = j2me.FMath.cos(a) * 20, bz = j2me.FMath.sin(a) * 20;
            tp.set(t);
            tp.postTranslate(bx, 16, bz);
            tp.postRotate(j2me.FMath.sin(tiempo * 0.4f + i) * 9 * calma, j2me.FMath.sin(a), 0, -j2me.FMath.cos(a));
            tp.postTranslate(-bx, -16, -bz);
            g3d.render(madreP[i], tp);
        }
    }

    /** heartbeat curve: a double thump every 3.2 s (0..1) */
    static float pulso(float tiempo) {
        float f = (tiempo % 3.2f);
        float a = f < 0.25f ? f / 0.25f : (f < 0.5f ? (0.5f - f) / 0.25f : 0);
        float g = f > 0.55f && f < 0.95f ? (f < 0.75f ? (f - 0.55f) / 0.2f : (0.95f - f) / 0.2f) * 0.6f : 0;
        return Math.max(a, g);
    }
}
