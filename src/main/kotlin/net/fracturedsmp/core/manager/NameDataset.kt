package net.fracturedsmp.core.manager

import kotlin.random.Random

object NameDataset {

    private val firstNames = listOf(
        "mukito", "haru", "kaito", "ren", "sora", "yuki", "akira", "kuro", "shiro", "taku",
        "riku", "mina", "hina", "yuna", "mei", "leo", "nico", "zack", "cole", "theo",
        "finn", "axel", "noah", "ezra", "milo", "jude", "nova", "aria", "luna", "sage",
        "kieran", "tessa", "rowan", "ash", "kai", "jin", "ryu", "sena", "tobi", "elio"
    )

    private val lastNames = listOf(
        "yamato", "sato", "takahashi", "tanaka", "watanabe", "ito", "nakamura", "kato",
        "hayashi", "shimizu", "mori", "fujita", "okada", "hasegawa", "stone", "brook",
        "ridge", "frost", "vale", "croft", "hart", "kane", "reed", "cross", "voss",
        "marsh", "ward", "bell", "holt", "foster", "hayes", "lane", "pierce", "nash"
    )

    private val pascalFirst = listOf(
        "Flying", "Silent", "Iron", "Crimson", "Frozen", "Rapid", "Hidden", "Broken",
        "Hollow", "Cobalt", "Shadow", "Silver", "Amber", "Solar", "Lunar", "Static",
        "Drift", "Ghost", "Swift", "Bright", "Dark", "Golden", "Wild", "Frost",
        "Echo", "Cinder", "Storm", "Velvet", "Mossy", "Obsidian", "Copper", "Rusty"
    )

    private val pascalSecond = listOf(
        "Machine", "Warden", "Fox", "Wolf", "Blade", "Vortex", "Knight", "Miner",
        "Pilot", "Runner", "Beacon", "Arrow", "Anvil", "Falcon", "Spark", "Pulse",
        "Drift", "Tide", "Ridge", "Comet", "Raven", "Hawk", "Lantern", "Piston",
        "Compass", "Quartz", "Ember", "Frost", "Tower", "Signal", "Rover", "Gear"
    )

    private val lowerWords = listOf(
        "shadow", "moss", "iron", "pulse", "drift", "nova", "cinder", "frost", "cobalt",
        "ash", "fern", "pine", "slate", "clay", "mint", "ember", "flint", "reed", "dusk",
        "dawn", "mist", "gale", "peak", "vale", "coil", "bolt", "grid", "byte", "flux", "orb"
    )

    private val prefixes = listOf("Its", "Im", "Not", "Real", "Just", "The", "Oh")

    private val shortTags = listOf(
        "kuro", "drift", "nova", "vex", "zylo", "kaze", "nyx", "riven", "lumen",
        "sora", "toro", "miso", "piko", "taki", "zero", "axel", "jinx", "pyro", "aero"
    )

    private val suffixLetters = listOf("c", "x", "z", "k", "v", "q", "r", "m", "n")

    fun generate(existing: Set<String> = emptySet()): String {
        repeat(25) {
            val candidate = when (Random.nextInt(5)) {

                0 -> {
                    val f = firstNames.random()
                    val l = lastNames.random()
                    val num = Random.nextInt(10, 99)
                    val s = suffixLetters.random()
                    "${f}_${l}$num$s".take(16)
                }

                1 -> {
                    val p = "${pascalFirst.random()}${pascalSecond.random()}"
                    if (Random.nextInt(4) == 0 && p.length <= 14) "$p${Random.nextInt(10, 99)}" else p.take(16)
                }

                2 -> {
                    val a = lowerWords.random()
                    val b = lowerWords.random()
                    val num = if (Random.nextBoolean()) Random.nextInt(1, 99).toString() else ""
                    "${a}_${b}$num".take(16)
                }

                3 -> {
                    val tag = shortTags.random()
                    if (Random.nextBoolean()) {
                        "${tag}${Random.nextInt(10, 999)}".take(16)
                    } else {
                        "${tag}_${suffixLetters.random()}${Random.nextInt(1, 9)}".take(16)
                    }
                }

                else -> {
                    val pre = prefixes.random()
                    val word = shortTags.random().replaceFirstChar { it.uppercase() }
                    val num = if (Random.nextInt(3) == 0) Random.nextInt(10, 99).toString() else ""
                    "$pre$word$num".take(16)
                }
            }
            if (candidate.length >= 3 && candidate.lowercase() !in existing) {
                return candidate
            }
        }
        return "Player_${Random.nextInt(1000, 9999)}"
    }
}

