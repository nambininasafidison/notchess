package app.notchess.core.course

import app.notchess.core.Language
import app.notchess.core.LocalizedText
import app.notchess.core.coach.EngineLadder
import kotlin.math.roundToInt

/** Kind of a journey stage. */
enum class StageKind {
    /** Guided lesson on the board. */
    LESSON,

    /** Exercises to solve alone: only the positions solved at the first try count. */
    PRACTICE,

    /** The world's test: its themes mixed, a notch harder, solved at the first try. */
    MASTERY,

    /** Review: the player's own mistakes on the world's theme. */
    REVIEW,

    /** A game against Stockfish, a little below the boss: one win clears it. */
    GAME,

    /** The world's boss: a match against Stockfish, see [BossMatch]. */
    BOSS,
}

data class Stage(
    val id: String,
    val kind: StageKind,
    private val titleText: LocalizedText,
    /** Number of steps (positions) in the lesson or set; games to win for a game or a boss. */
    val steps: Int,
    /** Strength of the opponent of a game or a boss (measured, see [EngineLadder]). */
    val opponentElo: Int? = null,
) {
    /** Title shown to the player. */
    fun title(language: Language): String = titleText.get(language)
}

data class World(
    val number: Int,
    private val titleText: LocalizedText,
    private val taglineText: LocalizedText,
    /** Strength of the world's final boss (measured, see [EngineLadder]). */
    val bossElo: Int,
    val stages: List<Stage>,
) {
    /** Title shown to the player. */
    fun title(language: Language): String = titleText.get(language)

    /** One-line summary of the world. */
    fun tagline(language: Language): String = taglineText.get(language)
}

/**
 * The full journey, from the rules to the strongest engine. Each world teaches its themes,
 * drills them (only first-try answers count), tests them, sends the player against
 * Stockfish a little below the boss, reviews their mistakes, then ends with a boss match:
 * four of the last five games won against a measured engine level. The bosses climb from
 * beginner level to Stockfish at its strongest: clearing the last world means beating it.
 *
 * Stage ids never change (saved progress refers to them): stages added to a world after
 * its first release take the next free numbers, wherever they stand in the world.
 */
object Curriculum {
    const val WORLDS = 20

    /**
     * How far along the journey [world] stands: 0 in world 1, 1 in the last world. One
     * curve for the whole journey: each world climbs a step, and the steps shrink
     * steadily, the last one [LAST_STEP] times the first, because a player climbs fastest
     * at the start. The bosses and the puzzle bands follow it.
     */
    fun climb(world: Int): Double {
        val n = WORLDS - 1
        val k = (world - 1).coerceIn(0, n)
        val shrink = (1 - LAST_STEP) / (n - 1)
        fun distance(steps: Int) = steps - shrink * steps * (steps - 1) / 2
        return distance(k) / distance(n)
    }

    /** The last step of the journey, against the first. */
    private const val LAST_STEP = 0.45

    /** The first boss's strength, before it is matched to a measured level. */
    private const val FIRST_BOSS = 600

    /** The strength each world's boss is set at, before it is matched to a measured level. */
    private fun bossTarget(world: Int): Int =
        (FIRST_BOSS + (EngineLadder.strongest.elo - FIRST_BOSS) * climb(world)).roundToInt()

    /** A world's game stage: this much below its boss. */
    private const val GAME_BELOW_BOSS = 150

    /** Wins that beat a boss, among the last [BOSS_GAMES] games against it. */
    const val BOSS_WINS = 4
    const val BOSS_GAMES = 5

    val worlds: List<World> = listOf(
        world(
            1, text("The basics", "Les bases"), text("Move, capture, checkmate", "Bouger, prendre, mater"),
            lesson("The board and the pieces", "Le plateau et les pièces", 9),
            lesson("The pawn", "Le pion", 10),
            lesson("The rook and the bishop", "La tour et le fou", 10),
            lesson("The queen, the king and the knight", "La dame, le roi et le cavalier", 11),
            practice("Take without being taken", "Prendre sans se faire prendre", 10),
            lesson("Check, checkmate and stalemate", "Échec, mat et pat", 11),
            lesson("Castling, en passant, promotion", "Roque, prise en passant, promotion", 11),
            practice("Mate in 1", "Mat en 1", 12),
            lesson("What the pieces are worth", "La valeur des pièces", 10),
            practice("Winning material", "Gagner du matériel", 10),
            added = listOf(practice("Protect your pieces", "Protéger ses pièces", 10)),
        ),
        world(
            2, text("Basic checkmates", "Mats élémentaires"), text("Finish the game", "Finir la partie"),
            lesson("The ladder mate", "Le mat de l'escalier", 6),
            practice("The ladder, solo", "L'escalier en solo", 6),
            lesson("King and queen mate", "Mat roi et dame", 8),
            practice("King and queen mate, solo", "Mat roi et dame en solo", 6),
            lesson("King and rook mate", "Mat roi et tour", 8),
            practice("King and rook mate, solo", "Mat roi et tour en solo", 6),
            lesson("The back-rank mate", "Le mat du couloir", 6),
            practice("Mate in 1 drills", "Mats en 1, série", 15),
            lesson("Mate in 2", "Les mats en 2", 8),
            practice("Mate in 2 drills", "Mats en 2, série", 12),
            added = listOf(practice("Mate in 3", "Les mats en 3", 10)),
        ),
        world(
            3, text("Basic tactics", "Tactiques de base"), text("Win material", "Gagner du matériel"),
            lesson("The double attack", "L'attaque double", 7),
            lesson("The fork", "La fourchette", 8),
            practice("Find the forks", "Fourchettes à trouver", 12),
            lesson("The pin", "Le clouage", 8),
            practice("Pins", "Clouages", 12),
            lesson("The skewer", "L'enfilade", 7),
            practice("Skewers", "Enfilades", 10),
            lesson("The discovered attack", "L'attaque à la découverte", 8),
            practice("Discovered attacks", "Découvertes", 10),
            lesson("Remove the defender", "Éliminer le défenseur", 7),
            lesson("Overloading", "La surcharge", 7),
            practice("Tactics mix", "Mélange tactique", 15),
            added = listOf(practice("Trapped pieces", "Pièces piégées", 10)),
        ),
        world(
            4, text("Openings", "Les ouvertures"), text("Start strong", "Bien commencer"),
            lesson("The center", "Le centre", 6),
            lesson("Develop your pieces", "Développer ses pièces", 6),
            lesson("Keep your king safe", "Mettre son roi à l'abri", 6),
            practice("The first ten moves", "Les dix premiers coups", 10),
            lesson("Traps to avoid", "Les pièges à éviter", 8),
            practice("Classic traps", "Pièges classiques", 10),
            lesson("Your repertoire as White", "Ton répertoire avec les Blancs", 10),
            lesson("Your repertoire against 1.e4", "Ton répertoire contre 1.e4", 10),
            lesson("Your repertoire against 1.d4", "Ton répertoire contre 1.d4", 10),
            practice("Repertoire in practice", "Répertoire en pratique", 12),
            added = listOf(practice("Punish the early mistakes", "Punir les erreurs d'ouverture", 10)),
        ),
        world(
            5, text("Essential endgames", "Finales essentielles"), text("Convert your advantage", "Convertir l'avantage"),
            lesson("King and pawn vs king", "Roi et pion contre roi", 8),
            lesson("The opposition", "L'opposition", 8),
            lesson("The rule of the square", "La règle du carré", 6),
            practice("Pawn endgames", "Finales de pions", 12),
            lesson("The Lucena position", "La position de Lucena", 8),
            lesson("The Philidor position", "La position de Philidor", 8),
            practice("Rook endgames", "Finales de tours", 12),
            lesson("Queen vs pawn", "Dame contre pion", 7),
            practice("Endgame mix", "Mélange de finales", 12),
            added = listOf(practice("Bishop and knight endgames", "Finales de fous et de cavaliers", 10)),
        ),
        world(
            6, text("Strategy", "Stratégie"), text("Find the right plan", "Trouver le bon plan"),
            lesson("Good and bad pieces", "Bonnes et mauvaises pièces", 7),
            lesson("Pawn structures", "Les structures de pions", 8),
            lesson("Weak squares and outposts", "Cases faibles et avant-postes", 8),
            practice("Find the plan", "Trouver le plan", 10),
            lesson("Open files and the seventh rank", "Colonnes ouvertes et septième rangée", 7),
            lesson("Bishop vs knight", "Le fou contre le cavalier", 7),
            practice("Strategic positions", "Positions stratégiques", 10),
            lesson("Trade at the right time", "Échanger au bon moment", 7),
            added = listOf(practice("Quiet moves", "Les coups tranquilles", 10)),
        ),
        world(
            7, text("Calculation", "Calcul"), text("See further ahead", "Voir plus loin"),
            lesson("Candidate moves", "Les coups candidats", 7),
            lesson("Checks, captures, threats", "Échecs, prises, menaces", 7),
            practice("Three moves deep", "Calcul à trois coups", 12),
            lesson("Deflection", "La déviation", 8),
            lesson("Attraction and interference", "Attraction et interception", 8),
            practice("Combinations", "Combinaisons", 15),
            lesson("See it without moving", "Visualiser sans bouger", 7),
            practice("Five moves deep", "Calcul à cinq coups", 12),
            added = listOf(practice("Mates in 3 and 4", "Mats en 3 et en 4", 10)),
        ),
        world(
            8, text("Attacking the king", "L'attaque sur le roi"), text("Finish the job", "Conclure"),
            lesson("Opposite-side castling", "Les roques opposés", 7),
            lesson("The h7 sacrifice", "Le sacrifice sur h7", 8),
            lesson("Opening lines", "Ouvrir les lignes", 7),
            practice("Attacks", "Attaques", 12),
            lesson("Defend well", "Bien défendre", 8),
            practice("Defenses", "Défenses", 12),
            lesson("Classic checkmates", "Les mats classiques", 10),
            practice("Mating patterns", "Motifs de mat", 15),
            added = listOf(practice("Sacrifices on the king", "Sacrifices sur le roi", 10)),
        ),
        world(
            9, text("Advanced endgames", "Finales avancées"), text("The endgames that decide", "Les finales qui décident"),
            lesson("Rook and pawns vs rook", "Tour et pions contre tour", 8),
            lesson("Opposite-colored bishops", "Fous de couleurs opposées", 7),
            lesson("The knight in the endgame", "Le cavalier en finale", 7),
            practice("Practical endgames", "Finales pratiques", 12),
            lesson("Zugzwang and triangulation", "Zugzwang et triangulation", 8),
            lesson("Fortresses", "Les forteresses", 7),
            practice("Endgame finesse", "Finesses de finale", 10),
            added = listOf(practice("Queen endgames", "Finales de dames", 10)),
        ),
        world(
            10, text("The complete player", "Le joueur complet"), text("Think like a tournament player", "Penser en joueur de tournoi"),
            lesson("Prophylaxis", "La prophylaxie", 8),
            lesson("Initiative and compensation", "Initiative et compensation", 8),
            practice("Titled players' games", "Parties de joueurs titrés", 12),
            lesson("Managing your clock", "Gérer son temps", 6),
            lesson("Preparing for an opponent", "Préparer un adversaire", 6),
            practice("Themed games", "Parties à thème", 10),
            added = listOf(practice("Tournament tactics", "Tactique de tournoi", 12)),
        ),
        world(
            11, text("Tactical vision", "Vision tactique"), text("See every resource", "Voir toutes les ressources"),
            lesson("The in-between move", "Le coup intermédiaire", 7),
            practice("In-between moves", "Coups intermédiaires", 12),
            lesson("X-rays and clearance", "Rayons X et dégagement", 7),
            practice("X-rays", "Rayons X", 10),
            practice("Clearance and interference", "Dégagement et interception", 12),
            practice("Hidden resources", "Ressources cachées", 12),
        ),
        world(
            12, text("Defense", "La défense"), text("Save the lost games", "Sauver les parties perdues"),
            lesson("Counterattack", "La contre-attaque", 7),
            practice("Only moves", "Coups uniques", 12),
            lesson("Perpetual check and stalemate", "Échec perpétuel et pat", 7),
            practice("Saving the game", "Sauver la partie", 12),
            practice("Defense under fire", "Défendre sous le feu", 12),
        ),
        world(
            13, text("Positional play", "Le jeu de position"), text("Win without tactics", "Gagner sans tactique"),
            lesson("The exchange sacrifice", "Le sacrifice de qualité", 7),
            practice("Positional moves", "Coups positionnels", 12),
            lesson("Improve your worst piece", "Améliorer sa pire pièce", 7),
            practice("Middlegame plans", "Plans de milieu de partie", 12),
            practice("Positional mix", "Mélange positionnel", 12),
        ),
        world(
            14, text("Master endgames", "Finales de maître"), text("Every endgame, every detail", "Chaque finale, chaque détail"),
            lesson("The active rook", "La tour active", 7),
            practice("Rook endgames, master level", "Finales de tours, niveau maître", 12),
            lesson("The principle of two weaknesses", "Le principe des deux faiblesses", 7),
            practice("Minor-piece endgames", "Finales de pièces mineures", 12),
            practice("Queen and rook endgames", "Finales de dames et de tours", 12),
        ),
        world(
            15, text("Opening mastery", "Ouvertures de maître"), text("Out of the book, ahead", "Hors du livre, en avance"),
            lesson("Gambits", "Les gambits", 7),
            practice("Opening blows", "Coups de massue d'ouverture", 12),
            lesson("Punish the opening", "Punir l'ouverture", 7),
            practice("Early attacks", "Attaques précoces", 12),
            practice("Opening mix", "Mélange d'ouvertures", 12),
        ),
        world(
            16, text("Deep calculation", "Calcul profond"), text("Ten moves ahead", "Dix coups d'avance"),
            lesson("Forcing lines", "Les lignes forcées", 7),
            practice("Long combinations", "Combinaisons longues", 12),
            lesson("Your opponent's resources", "Les ressources de l'adversaire", 7),
            practice("Long mates", "Mats longs", 12),
            practice("Very long lines", "Lignes très longues", 12),
        ),
        world(
            17, text("Sacrifices", "Les sacrifices"), text("Give to take more", "Donner pour prendre plus"),
            lesson("The attacking sacrifice", "Le sacrifice d'attaque", 7),
            practice("Sacrifices", "Sacrifices", 12),
            lesson("The positional sacrifice", "Le sacrifice positionnel", 7),
            practice("Attraction and deflection", "Attraction et déviation", 12),
            practice("Sacrifice mix", "Mélange de sacrifices", 12),
        ),
        world(
            18, text("Against the machine", "Contre la machine"), text("Precision, move after move", "La précision, coup après coup"),
            lesson("Convert against the engine", "Convertir face au moteur", 6),
            practice("Crushing blows", "Coups décisifs", 12),
            lesson("Hold against the engine", "Tenir face au moteur", 6),
            practice("Hold the balance", "Garder l'équilibre", 12),
            practice("Precision", "Précision", 12),
        ),
        world(
            19, text("Grandmaster", "Grand maître"), text("The level of the best", "Le niveau des meilleurs"),
            lesson("Grandmaster decisions", "Les décisions de grand maître", 7),
            practice("Master games", "Parties de maîtres", 12),
            lesson("Endgame studies", "Les études de finale", 7),
            practice("Grandmaster tactics", "Tactique de grand maître", 12),
            practice("Grandmaster mix", "Mélange de grand maître", 12),
        ),
        world(
            20, text("The engine", "Le moteur"), text("The strongest player there is", "Le plus fort joueur qui soit"),
            lesson("Think like an engine", "Penser comme un moteur", 7),
            practice("Engine tactics", "Tactique de moteur", 15),
            practice("Engine endgames", "Finales de moteur", 12),
            practice("Everything at once", "Tout à la fois", 15),
        ),
    )

    val allStages: List<Stage> get() = worlds.flatMap { it.stages }

    fun stage(id: String): Stage? = allStages.firstOrNull { it.id == id }

    fun worldOf(stage: Stage): World = worlds.first { stage in it.stages }

    /** A stage before its id is known: kind, title and number of steps. */
    private class StageSpec(val kind: StageKind, val title: LocalizedText, val steps: Int)

    private fun text(english: String, french: String) = LocalizedText(english, french)

    private fun lesson(english: String, french: String, steps: Int) = StageSpec(StageKind.LESSON, text(english, french), steps)

    private fun practice(english: String, french: String, steps: Int) = StageSpec(StageKind.PRACTICE, text(english, french), steps)

    /**
     * A world: its [specs], then what every world has: the [added] stages, the world's
     * test, a game against Stockfish, the review of the player's mistakes, the boss.
     *
     * Ids: the worlds of the first release (1 to 10) numbered their stages, then the
     * review and the boss; what came later takes the numbers after the boss.
     */
    private fun world(
        number: Int,
        title: LocalizedText,
        tagline: LocalizedText,
        vararg specs: StageSpec,
        added: List<StageSpec> = emptyList(),
    ): World {
        val bossElo = EngineLadder.playable(bossTarget(number))
        val gameElo = EngineLadder.playable(bossElo - GAME_BELOW_BOSS)
        val firstRelease = number <= 10
        val main = specs.mapIndexed { i, spec -> Stage(stageId(number, i + 1), spec.kind, spec.title, spec.steps) }
        val reviewIndex = specs.size + 1
        val bossIndex = specs.size + 2
        var next = if (firstRelease) bossIndex + 1 else specs.size + 1
        val more = added.map { spec -> Stage(stageId(number, next++), spec.kind, spec.title, spec.steps) }
        val mastery = Stage(
            stageId(number, next++),
            StageKind.MASTERY,
            text("World $number test", "Contrôle du monde $number"),
            MASTERY_POSITIONS,
        )
        val game = Stage(
            stageId(number, next++),
            StageKind.GAME,
            // Its strength rises with a stronger player (see [opponentFor]): the title names none.
            text("Game against Stockfish", "Partie contre Stockfish"),
            1,
            opponentElo = gameElo,
        )
        val review = Stage(
            stageId(number, if (firstRelease) reviewIndex else next++),
            StageKind.REVIEW,
            text("Your mistakes in World $number", "Tes erreurs du monde $number"),
            10,
        )
        val boss = Stage(
            stageId(number, if (firstRelease) bossIndex else next),
            StageKind.BOSS,
            text("Boss: Stockfish ${Language.ENGLISH.formatNumber(bossElo)}", "Boss : Stockfish ${Language.FRENCH.formatNumber(bossElo)}"),
            BOSS_WINS,
            opponentElo = bossElo,
        )
        return World(number, title, tagline, bossElo, main + more + mastery + game + review + boss)
    }

    /** Positions of a world's test, one try each. */
    const val MASTERY_POSITIONS = 10

    /** First-try answers that pass a world's test. */
    const val MASTERY_PASS = 7

    /**
     * The opponent of a game or boss stage for a player whose next opponent is
     * [nextOpponent] ([app.notchess.core.coach.Rating.nextOpponent]): a boss keeps its
     * world's strength; a game stage rises to the player's level when they are stronger,
     * up to the boss.
     */
    fun opponentFor(stage: Stage, nextOpponent: Int): Int {
        val elo = stage.opponentElo ?: worldOf(stage).bossElo
        if (stage.kind != StageKind.GAME) return elo
        return EngineLadder.playable(nextOpponent).coerceIn(elo, worldOf(stage).bossElo)
    }

    /**
     * How far above a world's boss the placement must put a player to start past it:
     * the placement is a first estimate, so the player starts where they still learn.
     */
    const val PLACEMENT_MARGIN = 100

    /**
     * The world a player rated [elo] starts in: past every boss they should beat clearly
     * ([PLACEMENT_MARGIN] above it), at the first one that still matches their level.
     */
    fun placementWorld(elo: Int): Int =
        1 + worlds.dropLast(1).takeWhile { elo >= it.bossElo + PLACEMENT_MARGIN }.size

    /** How a stage's positions count (practice, review, test). */
    fun drillScore(stage: Stage): DrillScore = when (stage.kind) {
        StageKind.MASTERY -> DrillScore(stage.steps, DrillRule.TEST, passMark = MASTERY_PASS)
        StageKind.PRACTICE -> DrillScore(stage.steps, DrillRule.FIRST_TRY)
        else -> DrillScore(stage.steps)
    }

    private fun stageId(world: Int, index: Int): String =
        "w${world.toString().padStart(2, '0')}-${index.toString().padStart(2, '0')}"
}

/** State of a stage for the player. */
enum class StageState {
    DONE,

    /** Open: it can be played now (the coach's pick is [CourseProgress.currentStage]). */
    CURRENT,
    LOCKED,
}

/**
 * Progress through the journey: the ids of the stages done. Within a world, stages
 * unlock in order; no time or count limit: the player goes at their own pace.
 *
 * A world opens when the previous one is finished, or early when its boss is beaten:
 * from the last open world, the player may challenge the next world's boss ("skip
 * ahead"). The boss then counts as done, the world's stages open in order, and the
 * world after it opens once all of them are done. Only stage ids are stored, so a
 * progress saved before skipping existed (always a prefix of the journey) reads the same.
 *
 * The placement opens the worlds up to [placedWorld] ([Curriculum.placementWorld] of
 * the player's first rating). While the rating settles ([placementSettling]), each
 * rated game can lower it to the world of the new rating, never raise it: what lies
 * above is opened by the player. Worlds the player opened on their own stay open.
 */
data class CourseProgress(
    val completed: Set<String> = emptySet(),
    /** The furthest world the placement opened; 1 without a placement. */
    val placedWorld: Int = 1,
    /** The placement still follows the rating down, until the rating is settled. */
    val placementSettling: Boolean = false,
) {
    /**
     * The coach's next stage: the first stage not done in the furthest open world
     * (after a skip, the journey goes on from there), or, at the very end, one left
     * behind in an earlier world; null when the whole journey is done.
     */
    val currentStage: Stage?
        get() {
            for (world in Curriculum.worlds.asReversed()) {
                if (!isOpen(world)) continue
                world.stages.firstOrNull { it.id !in completed }?.let { return it }
            }
            return null
        }

    val currentWorld: World
        get() = currentStage?.let { Curriculum.worldOf(it) } ?: Curriculum.worlds.last()

    /**
     * A world can be played: one the placement opened, one after a finished world, or one
     * whose boss was beaten.
     */
    fun isOpen(world: World): Boolean {
        if (world.number <= placedWorld) return true
        if (world.boss.id in completed) return true
        val previous = Curriculum.worlds.firstOrNull { it.number == world.number - 1 } ?: return true
        if (previous.stages.all { it.id in completed }) return true
        // Begun after the previous boss was beaten: stages added later to the previous
        // world do not close it again.
        return previous.boss.id in completed && world.stages.any { it.id in completed }
    }

    /** Placed in [world] by the placement: it and the worlds before it open. */
    fun placedIn(world: Int): CourseProgress =
        copy(placedWorld = world.coerceIn(1, Curriculum.WORLDS), placementSettling = true)

    /**
     * After a rated game that leaves the rating at [elo]: while the placement settles, it
     * goes down to the world of [elo], never up; it stays as it is once [settled].
     */
    fun afterRatedGame(elo: Int, settled: Boolean): CourseProgress {
        if (!placementSettling) return this
        return copy(placedWorld = minOf(placedWorld, Curriculum.placementWorld(elo)), placementSettling = !settled)
    }

    /** The player may challenge this world's boss before the world opens: it comes right after an open world. */
    fun canChallengeEarly(world: World): Boolean {
        if (isOpen(world)) return false
        val previous = Curriculum.worlds.firstOrNull { it.number == world.number - 1 } ?: return false
        return isOpen(previous)
    }

    fun stateOf(stage: Stage): StageState {
        if (stage.id in completed) return StageState.DONE
        val world = Curriculum.worldOf(stage)
        if (!isOpen(world)) return StageState.LOCKED
        val before = world.stages.takeWhile { it != stage }
        return if (before.all { it.id in completed }) StageState.CURRENT else StageState.LOCKED
    }

    /** The stage can be started now: open, done (to replay it), or a boss to challenge early. */
    fun canStart(stage: Stage): Boolean = stateOf(stage) != StageState.LOCKED ||
        (stage.kind == StageKind.BOSS && canChallengeEarly(Curriculum.worldOf(stage)))

    fun completedIn(world: World): Int = world.stages.count { it.id in completed }

    fun complete(stage: Stage): CourseProgress = copy(completed = completed + stage.id)

    /**
     * Progress saved by the first release (worlds 1 to 10, no test nor game stage): a world
     * whose boss was beaten then stays finished, the stages added since included. They can
     * still be replayed.
     */
    fun fromFirstRelease(): CourseProgress {
        val finished = Curriculum.worlds.filter { it.number <= FIRST_RELEASE_WORLDS && it.boss.id in completed }
        return copy(completed = completed + finished.flatMap { world -> world.stages.map { it.id } })
    }

    private companion object {
        const val FIRST_RELEASE_WORLDS = 10
    }
}

/** The world's final game. */
val World.boss: Stage get() = stages.last()
