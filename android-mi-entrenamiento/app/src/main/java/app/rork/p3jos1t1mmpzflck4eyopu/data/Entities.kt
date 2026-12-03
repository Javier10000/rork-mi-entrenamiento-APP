package app.rork.p3jos1t1mmpzflck4eyopu.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** Perfil personal: una única fila con id = 1. */
@Serializable
@Entity(tableName = "profile")
data class Profile(
    @PrimaryKey val id: Long = 1,
    val name: String = "",
    val sex: String = "",
    val birthYear: Int? = null,
    val heightCm: Double? = null,
    val goal: String = "",
    val targetWeightKg: Double? = null,
    val activityLevel: String = "",
    val notes: String = "",
)

@Serializable
@Entity(tableName = "body_weight", indices = [Index("date")])
data class BodyWeight(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val weightKg: Double,
    val note: String = "",
)

/** Ficha de la biblioteca. Independiente de rutinas e histórico. */
@Serializable
@Entity(tableName = "exercise", indices = [Index(value = ["builtInKey"], unique = true), Index("primaryMuscle")])
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val primaryMuscle: String,
    /** Claves de músculos separadas por coma. */
    val secondaryMuscles: String = "",
    val equipment: String = "",
    val startPosition: String = "",
    /** Un paso por línea. */
    val steps: String = "",
    /** Un error por línea. */
    val commonMistakes: String = "",
    val observations: String = "",
    val isFavorite: Boolean = false,
    /** Clave estable de los ejercicios de fábrica; null en los creados por el usuario. */
    val builtInKey: String? = null,
    /** Patrón de diagrama (posición inicial/final) o null si solo se muestra el mapa muscular. */
    val diagram: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
    tableName = "exercise_photo",
    foreignKeys = [ForeignKey(entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("exerciseId")]
)
data class ExercisePhoto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    /** Nombre del archivo dentro de la carpeta privada de fotos. */
    val fileName: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
    tableName = "exercise_alternative",
    primaryKeys = ["exerciseId", "alternativeId"],
    foreignKeys = [
        ForeignKey(entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Exercise::class, parentColumns = ["id"], childColumns = ["alternativeId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("alternativeId")]
)
data class ExerciseAlternative(
    val exerciseId: Long,
    val alternativeId: Long,
)

@Serializable
@Entity(tableName = "routine")
data class Routine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val notes: String = "",
    val isActive: Boolean = false,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
@Entity(
    tableName = "routine_day",
    foreignKeys = [ForeignKey(entity = Routine::class, parentColumns = ["id"], childColumns = ["routineId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("routineId")]
)
data class RoutineDay(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val name: String,
    /** 1 = lunes … 7 = domingo; null si no tiene día fijo. */
    val weekday: Int? = null,
    val position: Int = 0,
)

@Serializable
@Entity(
    tableName = "routine_exercise",
    foreignKeys = [
        ForeignKey(entity = RoutineDay::class, parentColumns = ["id"], childColumns = ["dayId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("dayId"), Index("exerciseId")]
)
data class RoutineExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayId: Long,
    val exerciseId: Long,
    val sets: Int = 3,
    /** Texto libre: "10" o "8-12". */
    val reps: String = "10",
    val startWeightKg: Double? = null,
    val restSeconds: Int = 90,
    val machine: String = "",
    val notes: String = "",
    val position: Int = 0,
)

/**
 * Sesión de entrenamiento. No tiene claves foráneas hacia rutinas: si una rutina
 * se modifica o se borra, el histórico se conserva intacto.
 */
@Serializable
@Entity(tableName = "workout_session", indices = [Index("date")])
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val startedAt: Long,
    val endedAt: Long? = null,
    val routineName: String = "",
    val dayName: String = "",
    val notes: String = "",
)

/** Ejercicios planificados dentro de una sesión (copia tomada al empezar). */
@Serializable
@Entity(
    tableName = "session_exercise",
    foreignKeys = [ForeignKey(entity = WorkoutSession::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId")]
)
data class SessionExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val targetSets: Int,
    val targetReps: String,
    val startWeightKg: Double? = null,
    val restSeconds: Int,
    val notes: String = "",
    val position: Int,
)

/**
 * Serie registrada. Guarda copia del nombre y del grupo muscular del ejercicio
 * para que el histórico no dependa de la biblioteca ni de las rutinas.
 * El índice único impide guardar dos veces la misma serie.
 */
@Serializable
@Entity(
    tableName = "workout_set",
    foreignKeys = [ForeignKey(entity = WorkoutSession::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["sessionId", "exerciseId", "setNumber"], unique = true), Index("exerciseId"), Index("completedAt")]
)
data class WorkoutSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val muscle: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val completedAt: Long,
)

@Serializable
@Entity(tableName = "injury")
data class Injury(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val bodyArea: String = "",
    val type: String = "Molestia",
    val startDate: Long,
    val endDate: Long? = null,
    /** "activa", "mejorando" o "recuperada". */
    val status: String = "activa",
    /** 0-10 */
    val severity: Int = 3,
    val description: String = "",
    val limitations: String = "",
)

@Serializable
@Entity(
    tableName = "injury_note",
    foreignKeys = [ForeignKey(entity = Injury::class, parentColumns = ["id"], childColumns = ["injuryId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("injuryId")]
)
data class InjuryNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val injuryId: Long,
    val date: Long,
    val pain: Int,
    val text: String = "",
)

/**
 * Relación ejercicio ↔ observación / restricción, opcionalmente vinculada a una lesión.
 * type: "evitar" (no recomendable), "adaptar" o "nota".
 */
@Serializable
@Entity(
    tableName = "exercise_restriction",
    foreignKeys = [
        ForeignKey(entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Injury::class, parentColumns = ["id"], childColumns = ["injuryId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("exerciseId"), Index("injuryId")]
)
data class ExerciseRestriction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    val injuryId: Long? = null,
    val type: String = "evitar",
    val text: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

object RestrictionType {
    const val AVOID = "evitar"
    const val ADAPT = "adaptar"
    const val NOTE = "nota"
    fun label(t: String) = when (t) {
        AVOID -> "No recomendable"
        ADAPT -> "Adaptación"
        else -> "Observación"
    }
}
