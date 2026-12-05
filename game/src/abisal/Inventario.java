package abisal;

/** What the player carries (limited backpack) plus the tools already built. */
public final class Inventario {
    // materials and food
    public static final int COBRE = 0, CUARZO = 1, CORAL = 2, PEZ = 3, TITANIO = 4, FIBRA = 5, BULBO = 6,
            PEZ_COCIDO = 7, AGUA = 8, KIT = 9, BOTIQUIN = 10, CRISTAL_T = 11, MODULO_BALIZA = 12, NUCLEO = 13,
            CRISTAL_R = 14, BALIZA = 15, CORAL_E = 16, OPALO = 17, LAMINA = 18, CABLE = 19, VIDRIO = 20,
            CUERDA = 21, BATERIA = 22, CIRCUITO = 23, HABITAT = 24, SENSOR = 25, LLAVE = 26, FRAGMENTO = 27,
            LAZOFIN = 28, FAROLILLO = 29, CARACOL = 30, CAMARONES = 31, CAMARONES_ASADOS = 32, CANDIL = 33,
            FRUTO = 34, HONGO = 35, BOYA = 36, BENGALA = 37, SENAL = 38, SOPA = 39, CABALLITO_CRUDO = 40,
            LAZOFIN_COCIDO = 41, FAROLILLO_COCIDO = 42, CARACOL_COCIDO = 43, CANDIL_COCIDO = 44, CABALLITO_COCIDO = 45,
            ALEACION = 46, MECANISMO = 47, AZUFRE = 48, CERAMICA = 49, BIOPOLIMERO = 50, URANIO = 51, VIROTE = 52,
            CRISTAL_PLOMO = 53, MARFIL = 54, DIAPASON = 55, ANTIDOTO = 56, CELULA = 57, VENDA = 58;
    public static final int N = 59;
    public static final String[] NOMBRE = { T.s(628), T.s(638), T.s(679), T.s(689), T.s(705),
            T.s(652), T.s(609), T.s(688), T.s(589), T.s(663), T.s(605),
            T.s(47), T.s(681), T.s(686), T.s(408), T.s(597),
            T.s(632), T.s(245), T.s(672), T.s(616), T.s(712), T.s(641),
            T.s(601), T.s(627), T.s(682), T.s(698), T.s(670),
            T.s(654),
            T.s(666), T.s(650), T.s(24), T.s(20), T.s(619), T.s(116),
            T.s(656), T.s(84),
            T.s(607), T.s(602), T.s(598), T.s(702), T.s(614),
            T.s(665), T.s(649), T.s(625), T.s(622), T.s(613),
            T.s(591), T.s(676), T.s(595), T.s(626), T.s(603), T.s(709), T.s(714),
            T.s(637), T.s(675), T.s(645), T.s(593), T.s(643), T.EN ? "Bandage" : "Venda" };
    /** short names for the fabricator's ingredient lines */
    static final String[] CORTO = { T.s(628), T.s(638), "Coral", T.s(687), T.s(705), T.s(651), T.s(608), T.s(629),
            T.s(588), "Kit", T.s(605), T.s(636), T.s(680), T.s(685), T.s(635), T.s(596), T.s(633),
            T.s(757), T.s(671), T.s(615), T.s(712), T.s(640), T.s(601), T.s(627), T.s(661), "Sensor", T.s(669), T.s(653),
            T.s(89), T.s(63), T.s(624), T.s(618), T.s(617), T.s(621), T.s(655), T.s(660), T.s(606), T.s(602), T.s(599), T.s(701), T.s(612),
            T.s(664), T.s(648), T.s(623), T.s(620), T.s(611), T.s(590), T.s(676), T.s(595),
            T.s(626), T.s(603), T.s(709), T.s(713), T.s(634), T.s(674), T.s(644), T.s(593), T.s(642),
            T.EN ? "Bandage" : "Venda" };

    /** story items cannot be dropped from the PDA */
    static boolean deHistoria(int i) {
        return i == MODULO_BALIZA || i == NUCLEO || i == CRISTAL_R || i == BALIZA || i == LLAVE || i == SENSOR || i == FRAGMENTO
                || i == DIAPASON;
    }
    public static final int CAPACIDAD = 36;

    /** backpack space: 48 with the bigger backpack */
    int capacidad() {
        return tiene[H_MOCHILA] ? 48 : CAPACIDAD;
    }

    // tools: built once, they do not take backpack space
    public static final int H_CUCHILLO = 0, H_LINTERNA = 1, H_TANQUE = 2, H_ALETAS = 3, H_REMORA = 4,
            H_RADAR = 5, H_PROFUNDIDAD = 6, H_TANQUE2 = 7, H_LINTERNA2 = 8, H_MOCHILA = 9,
            H_GRANJA = 10, H_RECARGA = 11, H_SOLDADOR = 12, H_IMPULSOR = 13,
            H_VARA = 14, H_ESCANER = 15, H_ARPON = 16, H_TURBO = 17, H_SONAR = 18,
            H_TRAJE_RAD = 19, H_TRAJE_RAD2 = 20, H_ESCUDO_REMORA = 21, H_BATEL = 22,
            H_PILAS = 23, H_ARPON2 = 24, H_CARGADOR = 25;
    public static final int NH = 26;
    public static final String[] HERRAMIENTA = { T.s(639), T.s(667), T.s(703), T.s(592),
            T.s(694), T.s(647), T.s(684), T.s(704),
            T.s(668), T.s(678),
            T.s(658), T.s(697), T.s(699), T.s(662),
            T.s(711), T.s(646), T.s(594),
            T.s(708), T.s(700), T.s(706),
            T.s(707), T.s(604), T.s(600),
            T.s(691), T.s(693), T.s(631) };

    final int[] cant = new int[N];
    final boolean[] tiene = new boolean[NH];

    int total() {
        int t = 0;
        for (int i = 0; i < N; i++) {
            t += cant[i];
        }
        return t;
    }

    boolean meter(int item) {
        if (total() >= capacidad()) {
            return false;
        }
        cant[item]++;
        return true;
    }

    // ------------------------------------------------------------------ recipes

    /** A fabricator recipe: ingredients (item, amount) and what it makes. */
    static final class Receta {
        final String nombre;
        final String efecto;
        final int[] ing;       // item, amount, item, amount...
        final int item;        // item made, or -1
        final int herramienta; // tool made, or -1
        final int cat;         // fabricator tab (CATEGORIAS)
        final int cantidad;    // how many units one craft yields (ammo comes in batches)

        Receta(int cat, String nombre, String efecto, int[] ing, int item, int herramienta) {
            this(cat, nombre, efecto, ing, item, herramienta, 1);
        }

        Receta(int cat, String nombre, String efecto, int[] ing, int item, int herramienta, int cantidad) {
            this.cat = cat;
            this.nombre = nombre;
            this.efecto = efecto;
            this.ing = ing;
            this.item = item;
            this.herramienta = herramienta;
            this.cantidad = cantidad;
        }
    }

    /**
     * Recipes. Raw materials become components first (plates, wire, glass, rope, batteries,
     * circuits) and every tool needs its own mix of components, so each one has its own
     * path through the crater.
     */
    static final String[] CATEGORIAS = { T.s(610), T.s(695), T.s(659), T.s(710), T.s(673) };

    static final Receta[] RECETAS = {
            // components
            new Receta(0, T.s(672), T.s(718), new int[] { TITANIO, 2 }, LAMINA, -1),
            new Receta(0, T.s(616), T.s(718), new int[] { COBRE, 2 }, CABLE, -1),
            new Receta(0, T.s(712), T.s(718), new int[] { CUARZO, 2 }, VIDRIO, -1),
            new Receta(0, T.s(641), T.s(718), new int[] { FIBRA, 3 }, CUERDA, -1),
            new Receta(0, T.s(601), T.s(746), new int[] { COBRE, 1, TITANIO, 1 },
                    BATERIA, -1),
            new Receta(0, T.s(627), T.s(747), new int[] { CABLE, 1, VIDRIO, 1 }, CIRCUITO,
                    -1),
            new Receta(0, T.s(591), T.s(753),
                    new int[] { LAMINA, 1, CABLE, 1 }, ALEACION, -1),
            new Receta(0, T.s(676), T.s(733),
                    new int[] { ALEACION, 1, CIRCUITO, 1 }, MECANISMO, -1),
            // the uranium the radiation suits let you mine: sealed in ceramic it is a long-lived
            // power cell for the late tools
            new Receta(0, T.s(643), T.s(755),
                    new int[] { URANIO, 1, CERAMICA, 1, CABLE, 1 }, CELULA, -1),
            new Receta(0, T.s(626), T.s(751), new int[] { CUARZO, 2, AZUFRE, 1 }, CERAMICA, -1),
            new Receta(0, T.s(603), T.s(719),
                    new int[] { FIBRA, 2, BULBO, 1, FRUTO, 1 }, BIOPOLIMERO,
                    -1),
            // food and medicine
            new Receta(1, T.s(688), T.s(577), new int[] { PEZ, 1 }, PEZ_COCIDO, -1),
            new Receta(1, T.s(619), T.s(574), new int[] { CAMARONES, 1 }, CAMARONES_ASADOS, -1),
            new Receta(1, T.s(665), T.s(570), new int[] { LAZOFIN, 1 }, LAZOFIN_COCIDO, -1),
            new Receta(1, T.s(649), T.s(571), new int[] { FAROLILLO, 1 }, FAROLILLO_COCIDO, -1),
            new Receta(1, T.s(625), T.s(575), new int[] { CARACOL, 1 }, CARACOL_COCIDO, -1),
            new Receta(1, T.s(622), T.s(572), new int[] { CANDIL, 1 }, CANDIL_COCIDO, -1),
            new Receta(1, T.s(613), T.s(569), new int[] { CABALLITO_CRUDO, 1 }, CABALLITO_COCIDO, -1),
            new Receta(1, T.s(702), T.s(573), new int[] { BULBO, 2, FIBRA, 1, AGUA, 1 }, SOPA, -1),
            new Receta(1, T.s(589), T.s(576), new int[] { BULBO, 2 }, AGUA, -1),
            new Receta(1, T.s(607), T.s(752),
                    new int[] { BULBO, 2, CUERDA, 1 }, BOYA, -1),
            new Receta(1, T.s(678), T.s(585),
                    new int[] { CUERDA, 3, FIBRA, 2, LAMINA, 1 }, -1, H_MOCHILA),
            new Receta(1, T.s(602), T.s(738), new int[] { BULBO, 1, COBRE, 1 }, BENGALA, -1),
            new Receta(1, T.s(605), T.s(578), new int[] { BULBO, 2, CORAL, 1, FIBRA, 1 }, BOTIQUIN, -1),
            // the antidote: the bladder algae's gel binds toxins, the anemone's coral calms burns
            new Receta(1, T.s(593), T.s(729),
                    new int[] { BULBO, 1, CORAL, 1, AGUA, 1 }, ANTIDOTO, -1),
            // the bandage: kelp fibre with the bladder algae's sticky gel. It does not stop a
            // bleeding wound, it slows it right down
            new Receta(1, T.EN ? "Bandage" : "Venda",
                    T.EN ? "Slows bleeding (does not stop it)" : "Frena el sangrado (no lo cura)",
                    new int[] { FIBRA, 2, BULBO, 1 }, VENDA, -1),
            // tools
            new Receta(2, T.s(639), T.s(726), new int[] { TITANIO, 1, CUARZO, 1 }, -1, H_CUCHILLO),
            new Receta(2, T.s(667), T.s(568), new int[] { BATERIA, 1, VIDRIO, 1 }, -1,
                    H_LINTERNA),
            new Receta(1, T.s(703), T.s(586), new int[] { CERAMICA, 1, LAMINA, 1 }, -1, H_TANQUE),
            new Receta(1, T.s(592), T.s(745), new int[] { BIOPOLIMERO, 1, CUERDA, 1 }, -1, H_ALETAS),
            new Receta(2, T.s(663), T.s(750), new int[] { CIRCUITO, 1, CABLE, 1 }, KIT,
                    -1),
            new Receta(2, T.s(646), T.s(749),
                    new int[] { CIRCUITO, 1, VIDRIO, 1, BATERIA, 1 }, -1, H_ESCANER),
            new Receta(2, T.s(594), T.s(716),
                    new int[] { MECANISMO, 1, ALEACION, 1, CUERDA, 2 }, -1, H_ARPON),
            new Receta(1, T.s(714), T.s(581),
                    new int[] { TITANIO, 1, CUERDA, 1 }, VIROTE, -1, 10),
            new Receta(2, T.s(711), T.s(717),
                    new int[] { MECANISMO, 1, ALEACION, 1, CRISTAL_T, 1, BATERIA, 1, MARFIL, 1 }, -1, H_VARA),
            new Receta(2, T.s(699), T.s(715),
                    new int[] { MECANISMO, 1, CABLE, 1, BATERIA, 2, CRISTAL_PLOMO, 1 }, -1, H_SOLDADOR),
            new Receta(2, T.s(662), T.s(744),
                    new int[] { MECANISMO, 2, ALEACION, 1, BATERIA, 2 }, -1, H_IMPULSOR),
            new Receta(2, T.s(647), T.s(748),
                    new int[] { CIRCUITO, 2, CABLE, 2, BATERIA, 1 }, -1, H_RADAR),
            new Receta(2, T.s(706), T.s(579),
                    new int[] { CRISTAL_PLOMO, 3, BIOPOLIMERO, 2, CERAMICA, 1, CABLE, 1 }, -1, H_TRAJE_RAD),
            new Receta(2, T.s(707), T.s(580),
                    new int[] { MARFIL, 3, CRISTAL_PLOMO, 2, CERAMICA, 2, ALEACION, 2 }, -1, H_TRAJE_RAD2),
            new Receta(3, T.s(604), T.s(732),
                    new int[] { ALEACION, 4, CERAMICA, 3, CRISTAL_PLOMO, 3 }, -1, H_ESCUDO_REMORA),
            new Receta(3, T.s(600),
                    T.s(587),
                    new int[] { ALEACION, 5, CERAMICA, 4, MECANISMO, 3, URANIO, 2, MARFIL, 4 }, -1, H_BATEL),
            new Receta(3, T.s(694), T.s(756),
                    new int[] { MECANISMO, 3, ALEACION, 3, VIDRIO, 2, BATERIA, 2, BIOPOLIMERO, 1 }, -1, H_REMORA),
            new Receta(3, T.s(708), T.s(734),
                    new int[] { BATERIA, 3, MECANISMO, 1, ALEACION, 1 }, -1, H_TURBO),
            new Receta(3, T.s(700), T.s(583),
                    new int[] { CIRCUITO, 2, CABLE, 2, CRISTAL_PLOMO, 1 }, -1, H_SONAR),
            new Receta(3, T.s(683), T.s(584),
                    new int[] { ALEACION, 3, CERAMICA, 2, CRISTAL_PLOMO, 1 }, -1, H_PROFUNDIDAD),
            new Receta(1, T.s(704), T.s(582),
                    new int[] { CORAL_E, 3, LAMINA, 1, VIDRIO, 1 }, -1, H_TANQUE2),
            new Receta(2, T.s(677), T.s(737),
                    new int[] { OPALO, 2, BATERIA, 1, VIDRIO, 1 }, -1, H_LINTERNA2),
            new Receta(2, T.s(690), T.s(736),
                    new int[] { CELULA, 2, CIRCUITO, 1, CABLE, 1 }, -1, H_PILAS),
            new Receta(2, T.s(692), T.s(731),
                    new int[] { MARFIL, 2, ALEACION, 1, MECANISMO, 1 }, -1, H_ARPON2),
            new Receta(3, T.s(630), T.s(735),
                    new int[] { CELULA, 2, CERAMICA, 2, CIRCUITO, 2, CRISTAL_T, 1 }, -1, H_CARGADOR),
            new Receta(3, T.s(682), T.s(754),
                    new int[] { LAMINA, 4, VIDRIO, 2, CIRCUITO, 1, BATERIA, 1 }, HABITAT, -1),
            new Receta(3, T.s(598), T.s(740),
                    new int[] { COBRE, 1, BATERIA, 1, VIDRIO, 1 }, SENAL, -1),
            new Receta(3, T.s(657), T.s(743),
                    new int[] { FIBRA, 3, BULBO, 2, FRUTO, 2, VIDRIO, 2, LAMINA, 1 }, -1, H_GRANJA),
            new Receta(3, T.s(696), T.s(742),
                    new int[] { BATERIA, 2, CIRCUITO, 1, CABLE, 2, LAMINA, 2, CRISTAL_T, 1 }, -1, H_RECARGA),
            new Receta(4, T.s(698), T.s(741),
                    new int[] { CERAMICA, 1, CIRCUITO, 1, BATERIA, 1 }, SENSOR, -1),
            new Receta(4, T.s(597), T.s(739),
                    new int[] { MODULO_BALIZA, 1, NUCLEO, 1, CRISTAL_R, 1, LAMINA, 1, CIRCUITO, 1 }, BALIZA, -1), };

    /** "Lámina 1/3, Vidrio 2/2": have/need for each ingredient */
    String ingredientesCon(Receta r) {
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < r.ing.length; i += 2) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(CORTO[r.ing[i]]).append(' ').append(cant[r.ing[i]]).append('/').append(r.ing[i + 1]);
        }
        return sb.toString();
    }

    /** the story stage (Historia.etapa), kept here so recipes unlock as the story moves on */
    static int etapa;

    /** the game in course, to unlock whatever its mission asks you to make */
    static Partida partida;

    /**
     * Why a recipe is still locked (null = available). Tools come with the story: the welder
     * is no use before you have the Remora, the heavy suit only once the light one fell short,
     * the Batel only when the trench calls for it. The knife and the flashlight are always there.
     */
    String bloqueo(Receta r) {
        if (r.item == BALIZA && !tiene[H_SOLDADOR]) {
            return T.EN ? "the core is welded: build the welder" : "el núcleo se suelda: fabrica el soldador";
        }
        if (partida != null && partida.pideMision(r)) {
            return null; // the mission asks for it: it is already unlocked
        }
        switch (r.herramienta) {
        case H_REMORA:
            return etapa < 3 ? T.s(722) : null;
        case H_SOLDADOR:
        case H_TURBO:
        case H_SONAR:
            return tiene[H_REMORA] ? null : T.s(728);
        case H_ESCUDO_REMORA:
            return !tiene[H_REMORA] ? T.s(728) : (etapa < 9 ? T.s(723) : null);
        case H_PROFUNDIDAD:
            return !tiene[H_REMORA] ? T.s(728) : (etapa < 12 ? T.s(724) : null);
        case H_BATEL:
            return etapa < 13 ? T.s(724) : null;
        case H_TRAJE_RAD:
            return etapa < 6 ? T.s(723) : null;
        case H_TRAJE_RAD2:
            return !tiene[H_TRAJE_RAD] ? T.s(730) : (etapa < 12 ? T.s(724) : null);
        case H_ARPON:
            return etapa < 3 ? T.s(722) : null;
        case H_VARA:
            return etapa < 8 ? T.s(723) : null;
        case H_IMPULSOR:
            return etapa < 2 ? T.s(722) : null; // mission 3 asks for it (the container is far)
        case H_GRANJA:
        case H_RECARGA:
            return etapa < 5 ? T.s(722) : null;
        case H_RADAR:
            // the Remora's sonar: it is built for the Remora (Act I, mission 7)
            return !tiene[H_REMORA] ? T.s(728) : null;
        case H_PILAS:
            return !tiene[H_TRAJE_RAD] ? T.s(721) : null;
        case H_ARPON2:
            return !tiene[H_ARPON] ? T.s(727) : (etapa < 12 ? T.s(725) : null);
        case H_CARGADOR:
            return !tiene[H_REMORA] ? T.s(728) : (!tiene[H_TRAJE_RAD] ? T.s(720) : null);
        default:
            break;
        }
        if (r.item == CELULA) {
            return !tiene[H_TRAJE_RAD] ? T.s(721) : null;
        }
        if (r.item == HABITAT) {
            return etapa < 5 ? T.s(722) : null;
        }
        if (r.item == SENSOR) {
            return etapa < 6 ? T.s(723) : null;
        }
        return null;
    }

    boolean puede(Receta r) {
        if (r.herramienta >= 0 && tiene[r.herramienta]) {
            return false;
        }
        if (bloqueo(r) != null) {
            return false;
        }
        if (r.herramienta == H_LINTERNA2 && !tiene[H_LINTERNA]) {
            return false; // an upgrade of the lamp: the lamp comes first
        }
        for (int i = 0; i < r.ing.length; i += 2) {
            if (cant[r.ing[i]] < r.ing[i + 1]) {
                return false;
            }
        }
        return true;
    }

    /** craft: ingredients are consumed first, so the result always fits in the backpack */
    boolean fabricar(Receta r) {
        if (!puede(r)) {
            return false;
        }
        for (int i = 0; i < r.ing.length; i += 2) {
            cant[r.ing[i]] -= r.ing[i + 1];
        }
        if (r.item >= 0) {
            cant[r.item] += r.cantidad;
        } else {
            tiene[r.herramienta] = true;
        }
        return true;
    }

    static String ingredientes(Receta r) {
        StringBuffer sb = new StringBuffer();
        for (int i = 0; i < r.ing.length; i += 2) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(r.ing[i + 1]);
            sb.append(' ');
            sb.append(CORTO[r.ing[i]]);
        }
        return sb.toString();
    }
}
