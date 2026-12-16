package app.chesscoach.core.course

/** Nature d'une étape du parcours. */
enum class StageKind {
    /** Leçon guidée sur l'échiquier. */
    LESSON,

    /** Exercices à résoudre seul. */
    PRACTICE,

    /** Révision : tes propres erreurs sur le thème du monde. */
    REVIEW,

    /** Partie contre Stockfish pour valider le monde. */
    BOSS,
}

data class Stage(
    val id: String,
    val kind: StageKind,
    val title: String,
    /** Nombre d'étapes (positions) dans la leçon ou la série. */
    val steps: Int,
)

data class World(
    val number: Int,
    val title: String,
    val tagline: String,
    /** Force du boss de fin de monde. */
    val bossElo: Int,
    val stages: List<Stage>,
)

/**
 * Le parcours complet, des règles jusqu'à la maîtrise. Chaque monde finit
 * par une révision de tes erreurs puis un boss joué contre Stockfish.
 */
object Curriculum {
    val worlds: List<World> = listOf(
        world(
            1, "Les bases", "Bouger, prendre, mater", 400,
            "L|Le plateau et les pièces|6",
            "L|Le pion|6",
            "L|La tour et le fou|6",
            "L|La dame, le roi et le cavalier|8",
            "P|Prendre sans se faire prendre|10",
            "L|L'échec et comment en sortir|7",
            "L|Roque, prise en passant, promotion|8",
            "P|Mat en 1|12",
            "L|La valeur des pièces|6",
            "P|Gagner du matériel|10",
        ),
        world(
            2, "Mats élémentaires", "Finir la partie", 600,
            "L|Le mat de l'escalier|6",
            "P|L'escalier en solo|6",
            "L|Mat roi et dame|8",
            "P|Mat roi et dame en solo|6",
            "L|Mat roi et tour|8",
            "P|Mat roi et tour en solo|6",
            "L|Le mat du couloir|6",
            "P|Mats en 1, série|15",
            "L|Les mats en 2|8",
            "P|Mats en 2, série|12",
        ),
        world(
            3, "Tactiques de base", "Gagner du matériel", 900,
            "L|L'attaque double|7",
            "L|La fourchette|8",
            "P|Fourchettes à trouver|12",
            "L|Le clouage|8",
            "P|Clouages|12",
            "L|L'enfilade|7",
            "P|Enfilades|10",
            "L|L'attaque à la découverte|8",
            "P|Découvertes|10",
            "L|Éliminer le défenseur|7",
            "L|La surcharge|7",
            "P|Mélange tactique|15",
        ),
        world(
            4, "Les ouvertures", "Bien commencer", 1100,
            "L|Le centre|6",
            "L|Développer ses pièces|6",
            "L|Mettre son roi à l'abri|6",
            "P|Les dix premiers coups|10",
            "L|Les pièges à éviter|8",
            "P|Pièges classiques|10",
            "L|Ton répertoire avec les Blancs|10",
            "L|Ton répertoire contre 1.e4|10",
            "L|Ton répertoire contre 1.d4|10",
            "P|Répertoire en pratique|12",
        ),
        world(
            5, "Finales essentielles", "Convertir l'avantage", 1300,
            "L|Roi et pion contre roi|8",
            "L|L'opposition|8",
            "L|La règle du carré|6",
            "P|Finales de pions|12",
            "L|La position de Lucena|8",
            "L|La position de Philidor|8",
            "P|Finales de tours|12",
            "L|Dame contre pion|7",
            "P|Mélange de finales|12",
        ),
        world(
            6, "Stratégie", "Trouver le bon plan", 1500,
            "L|Bonnes et mauvaises pièces|7",
            "L|Les structures de pions|8",
            "L|Cases faibles et avant-postes|8",
            "P|Trouver le plan|10",
            "L|Colonnes ouvertes et septième rangée|7",
            "L|Le fou contre le cavalier|7",
            "P|Positions stratégiques|10",
            "L|Échanger au bon moment|7",
        ),
        world(
            7, "Calcul", "Voir plus loin", 1700,
            "L|Les coups candidats|7",
            "L|Échecs, prises, menaces|7",
            "P|Calcul à trois coups|12",
            "L|La déviation|8",
            "L|Attraction et interception|8",
            "P|Combinaisons|15",
            "L|Visualiser sans bouger|7",
            "P|Calcul à cinq coups|12",
        ),
        world(
            8, "L'attaque sur le roi", "Conclure", 1900,
            "L|Les roques opposés|7",
            "L|Le sacrifice sur h7|8",
            "L|Ouvrir les lignes|7",
            "P|Attaques|12",
            "L|Bien défendre|8",
            "P|Défenses|12",
            "L|Les mats classiques|10",
            "P|Motifs de mat|15",
        ),
        world(
            9, "Finales avancées", "La technique des maîtres", 2100,
            "L|Tour et pions contre tour|8",
            "L|Fous de couleurs opposées|7",
            "L|Le cavalier en finale|7",
            "P|Finales pratiques|12",
            "L|Zugzwang et triangulation|8",
            "L|Les forteresses|7",
            "P|Finales d'étude|10",
        ),
        world(
            10, "Maîtrise", "Jouer comme un maître", 2400,
            "L|La prophylaxie|8",
            "L|Initiative et compensation|8",
            "P|Positions de grands maîtres|12",
            "L|Gérer son temps|6",
            "L|Préparer un adversaire|6",
            "P|Parties à thème|10",
        ),
    )

    val allStages: List<Stage> get() = worlds.flatMap { it.stages }

    fun stage(id: String): Stage? = allStages.firstOrNull { it.id == id }

    fun worldOf(stage: Stage): World = worlds.first { stage in it.stages }

    private fun world(number: Int, title: String, tagline: String, bossElo: Int, vararg specs: String): World {
        val stages = specs.mapIndexed { i, spec ->
            val (kind, name, steps) = spec.split('|')
            Stage(
                id = stageId(number, i + 1),
                kind = when (kind) {
                    "L" -> StageKind.LESSON
                    "P" -> StageKind.PRACTICE
                    else -> error("Type d'étape inconnu : $kind")
                },
                title = name,
                steps = steps.toInt(),
            )
        }.toMutableList()
        stages += Stage(stageId(number, stages.size + 1), StageKind.REVIEW, "Tes erreurs du monde $number", 10)
        stages += Stage(stageId(number, stages.size + 1), StageKind.BOSS, "Boss : Stockfish $bossElo", 1)
        return World(number, title, tagline, bossElo, stages)
    }

    private fun stageId(world: Int, index: Int): String =
        "w${world.toString().padStart(2, '0')}-${index.toString().padStart(2, '0')}"
}

/** État d'une étape pour le joueur. */
enum class StageState { DONE, CURRENT, LOCKED }

/**
 * Progression dans le parcours. Les étapes se débloquent dans l'ordre ;
 * aucune limite de temps ni de nombre : on avance à son rythme.
 */
data class CourseProgress(val completed: Set<String> = emptySet()) {
    /** Première étape non terminée, ou null si tout le parcours est fini. */
    val currentStage: Stage? get() = Curriculum.allStages.firstOrNull { it.id !in completed }

    val currentWorld: World
        get() = currentStage?.let { Curriculum.worldOf(it) } ?: Curriculum.worlds.last()

    fun stateOf(stage: Stage): StageState = when {
        stage.id in completed -> StageState.DONE
        stage == currentStage -> StageState.CURRENT
        else -> StageState.LOCKED
    }

    fun completedIn(world: World): Int = world.stages.count { it.id in completed }

    fun complete(stage: Stage): CourseProgress = copy(completed = completed + stage.id)
}
