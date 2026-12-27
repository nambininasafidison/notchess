package app.notchess.core.notice

import app.notchess.core.Language
import app.notchess.core.LocalizedText
import app.notchess.core.coach.TaskKind
import app.notchess.core.course.Curriculum
import app.notchess.core.course.Stage
import app.notchess.core.course.StageKind

/**
 * The words of the notifications, made from what the player really did and has next. They
 * change from one day to the next, and stay short enough for a phone's narrow panel.
 */
internal object NoticeWords {
    /** How close a round rating must be to be a goal. */
    private const val SUMMIT_WITHIN = 40

    /** How few stages are left when the boss is in sight. */
    private const val BOSS_WITHIN = 3

    private val CONTINUE = LocalizedText("Continue", "Continuer")
    private val PLAY = LocalizedText("Play", "Jouer")
    private val SOLVE = LocalizedText("Solve", "Résoudre")
    private val REVIEW = LocalizedText("Review", "Réviser")

    /** [variants] take turns, one a day. */
    private fun <T> turn(today: Long, variants: List<T>): T = variants[today.mod(variants.size)]

    /** One of [notices], in turn, that does not show the [last] one's picture again. */
    private fun fresh(today: Long, notices: List<Notice>, last: NoticePicture?): Notice =
        turn(today, notices.filter { it.picture != last }.ifEmpty { notices })

    private fun number(value: Int, language: Language) = language.formatNumber(value)

    private fun words(make: (Language) -> String) = LocalizedText(make(Language.ENGLISH), make(Language.FRENCH))

    fun daily(facts: NoticeFacts, last: NoticePicture?): Notice {
        val left = facts.plan?.takeIf { it.doneCount > 0 }?.tasks?.filterNot { it.isDone }.orEmpty()
        if (left.isNotEmpty()) return finishing(facts, left.map { it.kind })
        val stage = facts.progress.currentStage
        return fresh(
            facts.today,
            listOfNotNull(
                stage?.let { nextStage(it) },
                Notice(
                    NoticeKind.DAILY,
                    LocalizedText("A few puzzles to warm up?", "Quelques puzzles pour t'échauffer ?"),
                    LocalizedText("Picked for your level. Five minutes is enough.", "Choisis pour ton niveau. Cinq minutes suffisent."),
                    SOLVE,
                    NoticeTarget.TACTICS,
                    NoticePicture.PUZZLES,
                ),
                Notice(
                    NoticeKind.DAILY,
                    LocalizedText("Stockfish is ready for a game", "Stockfish t'attend pour une partie"),
                    words { it.pick("A game around ${number(facts.opponentElo, it)} Elo, just above your level.", "Une partie autour de ${number(facts.opponentElo, it)} Elo, juste au-dessus de ton niveau.") },
                    PLAY,
                    NoticeTarget.PLAY,
                    NoticePicture.GAME,
                ),
            ),
            last,
        )
    }

    /** The day is begun: what is left to complete it. */
    private fun finishing(facts: NoticeFacts, left: List<TaskKind>): Notice {
        val first = left.first()
        val target = when (first) {
            TaskKind.STAGE -> NoticeTarget.JOURNEY
            TaskKind.REVIEWS -> NoticeTarget.REVIEWS
            TaskKind.PUZZLES -> NoticeTarget.TACTICS
            TaskKind.GAME -> NoticeTarget.PLAY
        }
        val tasks = words { language ->
            left.map { kind ->
                when (kind) {
                    TaskKind.STAGE -> language.pick("a stage", "une étape")
                    TaskKind.REVIEWS -> language.pick("your reviews", "tes révisions")
                    TaskKind.PUZZLES -> language.pick("your puzzles", "tes puzzles")
                    TaskKind.GAME -> language.pick("a rated game", "une partie classée")
                }
            }.let { if (it.size == 1) it.single() else it.dropLast(1).joinToString(", ") + language.pick(" and ", " et ") + it.last() }
        }
        return Notice(
            NoticeKind.DAILY,
            if (left.size == 1) {
                LocalizedText("One last step for today", "Plus qu'une chose pour aujourd'hui")
            } else {
                LocalizedText("Your day is well under way", "Ta journée est bien lancée")
            },
            LocalizedText("Left to complete it: ${tasks.english}.", "Pour la terminer : ${tasks.french}."),
            CONTINUE,
            target,
            when (first) {
                TaskKind.STAGE -> NoticePicture.JOURNEY
                TaskKind.REVIEWS -> NoticePicture.REVIEWS
                TaskKind.PUZZLES -> NoticePicture.PUZZLES
                TaskKind.GAME -> NoticePicture.GAME
            },
        )
    }

    private fun nextStage(stage: Stage): Notice {
        val world = Curriculum.worldOf(stage)
        if (stage.kind == StageKind.BOSS) return boss(NoticeKind.DAILY, stage)
        return Notice(
            NoticeKind.DAILY,
            LocalizedText("Your next step is ready", "Ta prochaine étape est prête"),
            words { it.pick("World ${world.number}: ${stage.title(it)}.", "Monde ${world.number} : ${stage.title(it)}.") },
            CONTINUE,
            NoticeTarget.JOURNEY,
            NoticePicture.JOURNEY,
        )
    }

    private fun boss(kind: NoticeKind, stage: Stage): Notice {
        val world = Curriculum.worldOf(stage)
        val elo = stage.opponentElo ?: world.bossElo
        return Notice(
            kind,
            LocalizedText("The boss of world ${world.number} is waiting", "Le boss du monde ${world.number} t'attend"),
            words {
                val strength = number(elo, it)
                val wins = Curriculum.BOSS_WINS
                val games = Curriculum.BOSS_GAMES
                if (world.number < Curriculum.WORLDS) {
                    it.pick("Stockfish $strength: win $wins games out of $games to open world ${world.number + 1}.", "Stockfish $strength : $wins victoires sur $games ouvrent le monde ${world.number + 1}.")
                } else {
                    it.pick("Stockfish $strength: $wins wins out of $games complete the journey.", "Stockfish $strength : $wins victoires sur $games terminent le Parcours.")
                }
            },
            PLAY,
            NoticeTarget.JOURNEY,
            NoticePicture.BOSS,
        )
    }

    fun streak(facts: NoticeFacts): Notice {
        val days = facts.streak
        val (title, text) = turn(
            facts.today,
            listOf(
                words { it.pick("Your ${number(days, it)}-day streak ends tonight", "Ta série de ${number(days, it)} jours se joue ce soir") } to
                    LocalizedText("One puzzle is enough to keep it.", "Un seul puzzle suffit pour la garder."),
                words { it.pick("${number(days, it)} days in a row", "${number(days, it)} jours d'affilée") } to
                    words { it.pick("Five minutes tonight, and it is ${number(days + 1, it)}.", "Cinq minutes ce soir, et ça fait ${number(days + 1, it)}.") },
            ),
        )
        return Notice(NoticeKind.STREAK, title, text, SOLVE, NoticeTarget.TACTICS, NoticePicture.STREAK)
    }

    fun reviews(facts: NoticeFacts): Notice {
        val due = facts.reviewsDue
        val title = if (due == 1) {
            LocalizedText("1 position to review", "1 position à revoir")
        } else {
            words { it.pick("${number(due, it)} positions to review", "${number(due, it)} positions à revoir") }
        }
        val text = turn(
            facts.today,
            listOf(
                LocalizedText("From your own mistakes: find the right move this time.", "Issues de tes erreurs : trouve le bon coup cette fois."),
                LocalizedText("Today is the best day to remember them.", "C'est le bon jour pour bien les retenir."),
                LocalizedText("Would you play the same moves today?", "Jouerais-tu les mêmes coups aujourd'hui ?"),
            ),
        )
        return Notice(NoticeKind.REVIEWS, title, text, REVIEW, NoticeTarget.REVIEWS, NoticePicture.REVIEWS)
    }

    /** A goal within the player's reach, if the day's turn finds one; there is always the clock to beat. */
    fun goal(facts: NoticeFacts, last: NoticePicture?): Notice {
        val stage = facts.progress.currentStage
        val world = stage?.let(Curriculum::worldOf)
        val summit = (facts.elo / 100 + 1) * 100
        val goals = buildList {
            if (facts.settled && summit - facts.elo <= SUMMIT_WITHIN) {
                val points = summit - facts.elo
                add(
                    Notice(
                        NoticeKind.GOALS,
                        words {
                            if (points == 1) {
                                it.pick("1 point from ${number(summit, it)} Elo", "Plus qu'un point avant ${number(summit, it)} Elo")
                            } else {
                                it.pick("$points points from ${number(summit, it)} Elo", "Plus que $points points avant ${number(summit, it)} Elo")
                            }
                        },
                        LocalizedText("A good game against Stockfish can do it.", "Une bonne partie contre Stockfish peut suffire."),
                        PLAY,
                        NoticeTarget.PLAY,
                        NoticePicture.SUMMIT,
                    ),
                )
            }
            if (stage != null && world != null) {
                if (stage.kind == StageKind.BOSS) add(boss(NoticeKind.GOALS, stage))
                val left = world.stages.count { it.id !in facts.progress.completed && it.kind != StageKind.BOSS }
                if (stage.kind != StageKind.BOSS && left in 1..BOSS_WITHIN) {
                    add(
                        Notice(
                            NoticeKind.GOALS,
                            LocalizedText("The boss of world ${world.number} is in sight", "Le boss du monde ${world.number} est en vue"),
                            words {
                                if (left == 1) {
                                    it.pick("One stage left: ${stage.title(it)}.", "Encore une étape : ${stage.title(it)}.")
                                } else {
                                    it.pick("$left stages left. Next: ${stage.title(it)}.", "Encore $left étapes. La prochaine : ${stage.title(it)}.")
                                }
                            },
                            CONTINUE,
                            NoticeTarget.JOURNEY,
                            NoticePicture.BOSS,
                        ),
                    )
                }
            }
            when (facts.lastScore) {
                0.0 -> add(
                    Notice(
                        NoticeKind.GOALS,
                        LocalizedText("Ready for a rematch?", "Une revanche contre Stockfish ?"),
                        LocalizedText("The last game got away. This one starts level.", "La dernière partie t'a échappé. Celle-ci repart de zéro."),
                        PLAY,
                        NoticeTarget.PLAY,
                        NoticePicture.GAME,
                    ),
                )
                1.0 -> add(
                    Notice(
                        NoticeKind.GOALS,
                        LocalizedText("Two wins in a row?", "Et une deuxième victoire ?"),
                        LocalizedText("You beat Stockfish last time. It comes back stronger.", "Tu as battu Stockfish. Il revient un peu plus fort."),
                        PLAY,
                        NoticeTarget.PLAY,
                        NoticePicture.GAME,
                    ),
                )
                else -> Unit
            }
            facts.champion?.let { champion ->
                add(
                    Notice(
                        NoticeKind.GOALS,
                        LocalizedText("Play like a world champion", "Joue comme un champion du monde"),
                        LocalizedText("${champion.name.english}: relive a famous win on the board.", "${champion.name.french} : rejoue une victoire célèbre."),
                        LocalizedText("Discover", "Découvrir"),
                        NoticeTarget.HISTORY,
                        NoticePicture.HISTORY,
                    ),
                )
            }
            add(
                Notice(
                    NoticeKind.GOALS,
                    LocalizedText("How many puzzles in 3 minutes?", "Combien de puzzles en 3 minutes ?"),
                    LocalizedText("Take on the clock and beat your record.", "Lance-toi contre la montre et bats ton record."),
                    SOLVE,
                    NoticeTarget.TACTICS,
                    NoticePicture.PUZZLES,
                ),
            )
        }
        return fresh(facts.today / NoticePolicy.GOAL_EVERY, goals, last)
    }

    fun comeback(facts: NoticeFacts, away: Int): Notice {
        val stage = facts.progress.currentStage
        val (title, text) = when {
            away < 7 -> LocalizedText("The board is set", "L'échiquier est prêt") to
                if (stage != null) {
                    words { it.pick("Pick up where you left off: ${stage.title(it)}.", "Reprends là où tu en étais : ${stage.title(it)}.") }
                } else {
                    LocalizedText("A game, a puzzle: whatever you like.", "Une partie, un puzzle : ce qui te plaît.")
                }
            away < 14 -> LocalizedText("An easy puzzle to get going again?", "Un puzzle facile pour reprendre ?") to
                LocalizedText("Five minutes is enough to find your touch.", "Cinq minutes suffisent pour retrouver tes réflexes.")
            away < 30 -> LocalizedText("Your place is saved", "Ta place est gardée") to
                words {
                    val world = facts.progress.currentWorld.number
                    it.pick("World $world is still open, right where you stopped.", "Le monde $world est ouvert, là où tu en étais.")
                }
            else -> LocalizedText("A game, just for fun?", "Une partie, pour le plaisir ?") to
                LocalizedText("Stockfish adapts to you, even after a break.", "Stockfish s'adapte à toi, même après une pause.")
        }
        val target = when {
            away < 7 -> NoticeTarget.JOURNEY
            away < 14 -> NoticeTarget.TACTICS
            away < 30 -> NoticeTarget.JOURNEY
            else -> NoticeTarget.PLAY
        }
        return Notice(
            NoticeKind.GOALS,
            title,
            text,
            when (target) {
                NoticeTarget.TACTICS -> SOLVE
                NoticeTarget.PLAY -> PLAY
                else -> CONTINUE
            },
            target,
            NoticePicture.WELCOME_BACK,
        )
    }

    fun week(facts: NoticeFacts): Notice {
        val monday = facts.today - facts.weekday + 1
        val week = facts.days.filter { it.isActive && it.day in monday..facts.today }
        val before = facts.days.count { it.isActive && it.day in (monday - 7) until monday }
        val counts = words { language ->
            fun count(value: Int, one: String, many: String) = if (value == 0) null else "${number(value, language)} ${if (value == 1) one else many}"
            listOfNotNull(
                count(week.sumOf { it.games }, language.pick("game", "partie"), language.pick("games", "parties")),
                count(week.sumOf { it.puzzles }, "puzzle", "puzzles"),
                count(week.sumOf { it.stages }, language.pick("stage", "étape"), language.pick("stages", "étapes")),
                count(week.sumOf { it.reviews }, language.pick("review", "révision"), language.pick("reviews", "révisions")),
            ).take(3).joinToString(", ")
        }
        return Notice(
            NoticeKind.WEEK,
            when {
                week.size == 7 -> LocalizedText("A full week of chess, well done!", "Une semaine complète, bravo !")
                week.size > before && before > 0 -> LocalizedText("A better week than the last one", "Une meilleure semaine que la dernière")
                week.size == 1 -> LocalizedText("Your week in chess", "Ta semaine d'échecs")
                else -> LocalizedText("${week.size} days of chess this week", "${week.size} jours d'échecs cette semaine")
            },
            LocalizedText("${counts.english}.", "${counts.french}."),
            LocalizedText("See my progress", "Voir ma progression"),
            NoticeTarget.COACH,
            NoticePicture.WEEK,
        )
    }
}
