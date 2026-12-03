package app.rork.p3jos1t1mmpzflck4eyopu.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.serialization.Serializable

@Database(
    entities = [
        Profile::class, BodyWeight::class,
        Exercise::class, ExercisePhoto::class, ExerciseAlternative::class,
        Routine::class, RoutineDay::class, RoutineExercise::class,
        WorkoutSession::class, SessionExercise::class, WorkoutSet::class,
        Injury::class, InjuryNote::class, ExerciseRestriction::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun library(): LibraryDao
    abstract fun routines(): RoutineDao
    abstract fun workouts(): WorkoutDao
    abstract fun personal(): PersonalDao
    abstract fun backup(): BackupDao

    companion object {
        const val NAME = "mi_entrenamiento.db"

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME).build()
    }
}

/** Contenido completo de una copia de seguridad (se guarda como data.json dentro del ZIP). */
@Serializable
data class BackupData(
    val formatVersion: Int = 1,
    val appVersion: String = "",
    val createdAt: Long = 0,
    val seedVersion: Int = 0,
    val profiles: List<Profile> = emptyList(),
    val bodyWeights: List<BodyWeight> = emptyList(),
    val exercises: List<Exercise> = emptyList(),
    val exercisePhotos: List<ExercisePhoto> = emptyList(),
    val alternatives: List<ExerciseAlternative> = emptyList(),
    val routines: List<Routine> = emptyList(),
    val routineDays: List<RoutineDay> = emptyList(),
    val routineExercises: List<RoutineExercise> = emptyList(),
    val sessions: List<WorkoutSession> = emptyList(),
    val sessionExercises: List<SessionExercise> = emptyList(),
    val sets: List<WorkoutSet> = emptyList(),
    val injuries: List<Injury> = emptyList(),
    val injuryNotes: List<InjuryNote> = emptyList(),
    val restrictions: List<ExerciseRestriction> = emptyList(),
)
