package app.notchess.core.course

import app.notchess.core.Language
import app.notchess.core.LocalizedText

/** Kind of a journey stage. */
enum class StageKind {
    /** Guided lesson on the board. */
    LESSON,

    /** Exercises to solve alone. */
    PRACTICE,

    /** Review: the player's own mistakes on the world's theme. */
    REVIEW,

    /** Game against Stockfish to clear the world. */
    BOSS,
}

data class Stage(
    val id: String,
    val kind: StageKind,
    private val titleText: LocalizedText,
    /** Number of steps (positions) in the lesson or set. */
    val steps: Int,
) {
    /** Title shown to the player. */
    fun title(language: Language): String = titleText.get(language)
}

data class World(
    val number: Int,
    private val titleText: LocalizedText,
    private val taglineText: LocalizedText,
    /** Strength of the world's final boss. */
    val bossElo: Int,
    val stages: List<Stage>,
) {
    /** Title shown to the player. */
    fun title(language: Language): String = titleText.get(language)

    /** One-line summary of the world. */
    fun tagline(language: Language): String = taglineText.get(language)
}

/**
 * The full journey, from the rules to mastery. Each world ends with a review
 * of the player's mistakes, then a boss game against Stockfish.
 */
object Curriculum {
    val worlds: List<World> = listOf(
        world(
            1, text("The basics", "Les bases"), text("Move, capture, checkmate", "Bouger, prendre, mater"), 400,
            lesson("The board and the pieces", "Le plateau et les pièces", 6),
            lesson("The pawn", "Le pion", 6),
            lesson("The rook and the bishop", "La tour et le fou", 6),
            lesson("The queen, the king and the knight", "La dame, le roi et le cavalier", 8),
            practice("Take without being taken", "Prendre sans se faire prendre", 10),
            lesson("Check, and how to escape it", "L'échec et comment en sortir", 7),
            lesson("Castling, en passant, promotion", "Roque, prise en passant, promotion", 8),
            practice("Mate in 1", "Mat en 1", 12),
            lesson("What the pieces are worth", "La valeur des pièces", 6),
            practice("Winning material", "Gagner du matériel", 10),
        ),
        world(
            2, text("Basic checkmates", "Mats élémentaires"), text("Finish the game", "Finir la partie"), 600,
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
        ),
        world(
            3, text("Basic tactics", "Tactiques de base"), text("Win material", "Gagner du matériel"), 900,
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
        ),
        world(
            4, text("Openings", "Les ouvertures"), text("Start strong", "Bien commencer"), 1100,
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
        ),
        world(
            5, text("Essential endgames", "Finales essentielles"), text("Convert your advantage", "Convertir l'avantage"), 1300,
            lesson("King and pawn vs king", "Roi et pion contre roi", 8),
            lesson("The opposition", "L'opposition", 8),
            lesson("The rule of the square", "La règle du carré", 6),
            practice("Pawn endgames", "Finales de pions", 12),
            lesson("The Lucena position", "La position de Lucena", 8),
            lesson("The Philidor position", "La position de Philidor", 8),
            practice("Rook endgames", "Finales de tours", 12),
            lesson("Queen vs pawn", "Dame contre pion", 7),
            practice("Endgame mix", "Mélange de finales", 12),
        ),
        world(
            6, text("Strategy", "Stratégie"), text("Find the right plan", "Trouver le bon plan"), 1500,
            lesson("Good and bad pieces", "Bonnes et mauvaises pièces", 7),
            lesson("Pawn structures", "Les structures de pions", 8),
            lesson("Weak squares and outposts", "Cases faibles et avant-postes", 8),
            practice("Find the plan", "Trouver le plan", 10),
            lesson("Open files and the seventh rank", "Colonnes ouvertes et septième rangée", 7),
            lesson("Bishop vs knight", "Le fou contre le cavalier", 7),
            practice("Strategic positions", "Positions stratégiques", 10),
            lesson("Trade at the right time", "Échanger au bon moment", 7),
        ),
        world(
            7, text("Calculation", "Calcul"), text("See further ahead", "Voir plus loin"), 1700,
            lesson("Candidate moves", "Les coups candidats", 7),
            lesson("Checks, captures, threats", "Échecs, prises, menaces", 7),
            practice("Three moves deep", "Calcul à trois coups", 12),
            lesson("Deflection", "La déviation", 8),
            lesson("Attraction and interference", "Attraction et interception", 8),
            practice("Combinations", "Combinaisons", 15),
            lesson("See it without moving", "Visualiser sans bouger", 7),
            practice("Five moves deep", "Calcul à cinq coups", 12),
        ),
        world(
            8, text("Attacking the king", "L'attaque sur le roi"), text("Finish the job", "Conclure"), 1900,
            lesson("Opposite-side castling", "Les roques opposés", 7),
            lesson("The h7 sacrifice", "Le sacrifice sur h7", 8),
            lesson("Opening lines", "Ouvrir les lignes", 7),
            practice("Attacks", "Attaques", 12),
            lesson("Defend well", "Bien défendre", 8),
            practice("Defenses", "Défenses", 12),
            lesson("Classic checkmates", "Les mats classiques", 10),
            practice("Mating patterns", "Motifs de mat", 15),
        ),
        world(
            9, text("Advanced endgames", "Finales avancées"), text("Master-level technique", "La technique des maîtres"), 2100,
            lesson("Rook and pawns vs rook", "Tour et pions contre tour", 8),
            lesson("Opposite-colored bishops", "Fous de couleurs opposées", 7),
            lesson("The knight in the endgame", "Le cavalier en finale", 7),
            practice("Practical endgames", "Finales pratiques", 12),
            lesson("Zugzwang and triangulation", "Zugzwang et triangulation", 8),
            lesson("Fortresses", "Les forteresses", 7),
            practice("Endgame studies", "Finales d'étude", 10),
        ),
        world(
            10, text("Mastery", "Maîtrise"), text("Play like a master", "Jouer comme un maître"), 2400,
            lesson("Prophylaxis", "La prophylaxie", 8),
            lesson("Initiative and compensation", "Initiative et compensation", 8),
            practice("Grandmaster positions", "Positions de grands maîtres", 12),
            lesson("Managing your clock", "Gérer son temps", 6),
            lesson("Preparing for an opponent", "Préparer un adversaire", 6),
            practice("Themed games", "Parties à thème", 10),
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

    private fun world(number: Int, title: LocalizedText, tagline: LocalizedText, bossElo: Int, vararg specs: StageSpec): World {
        val stages = specs.mapIndexed { i, spec ->
            Stage(id = stageId(number, i + 1), kind = spec.kind, titleText = spec.title, steps = spec.steps)
        }.toMutableList()
        stages += Stage(
            stageId(number, stages.size + 1),
            StageKind.REVIEW,
            text("Your mistakes in World $number", "Tes erreurs du monde $number"),
            10,
        )
        stages += Stage(stageId(number, stages.size + 1), StageKind.BOSS, text("Boss: Stockfish $bossElo", "Boss : Stockfish $bossElo"), 1)
        return World(number, title, tagline, bossElo, stages)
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
 */
data class CourseProgress(val completed: Set<String> = emptySet()) {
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

    /** A world can be played: the first one, one after a finished world, or one whose boss was beaten. */
    fun isOpen(world: World): Boolean {
        if (world.number == 1) return true
        if (world.stages.any { it.id in completed }) return true
        val previous = Curriculum.worlds.firstOrNull { it.number == world.number - 1 } ?: return true
        return previous.stages.all { it.id in completed }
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
}

/** The world's final game. */
val World.boss: Stage get() = stages.last()
