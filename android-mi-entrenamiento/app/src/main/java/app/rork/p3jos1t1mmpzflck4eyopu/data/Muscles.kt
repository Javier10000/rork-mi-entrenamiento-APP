package app.rork.p3jos1t1mmpzflck4eyopu.data

/** Grupos musculares. Los diez primeros son las categorías de la biblioteca. */
enum class Muscle(val key: String, val label: String, val isCategory: Boolean = true) {
    CHEST("pecho", "Pecho"),
    BACK("espalda", "Espalda"),
    SHOULDERS("hombros", "Hombros"),
    BICEPS("biceps", "Bíceps"),
    TRICEPS("triceps", "Tríceps"),
    QUADS("cuadriceps", "Cuádriceps"),
    HAMSTRINGS("isquios", "Isquiotibiales"),
    GLUTES("gluteos", "Glúteos"),
    CALVES("gemelos", "Gemelos"),
    ABS("abdominales", "Abdominales"),
    FOREARMS("antebrazos", "Antebrazos", false),
    LOWER_BACK("lumbares", "Lumbares", false),
    TRAPS("trapecio", "Trapecio", false),
    OBLIQUES("oblicuos", "Oblicuos", false),
    ADDUCTORS("aductores", "Aductores", false);

    companion object {
        val categories = entries.filter { it.isCategory }
        fun of(key: String): Muscle? = entries.firstOrNull { it.key == key }
        fun label(key: String): String = of(key)?.label ?: key
        fun parseList(csv: String): List<Muscle> =
            csv.split(',').map { it.trim() }.filter { it.isNotEmpty() }.mapNotNull { of(it) }
        fun toCsv(list: Collection<Muscle>): String = list.joinToString(",") { it.key }
    }
}
