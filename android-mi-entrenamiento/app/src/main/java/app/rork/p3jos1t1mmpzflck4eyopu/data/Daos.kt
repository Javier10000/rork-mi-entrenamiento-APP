package app.rork.p3jos1t1mmpzflck4eyopu.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class RoutineExerciseItem(
    @Embedded val item: RoutineExercise,
    val exerciseName: String,
    val primaryMuscle: String,
    val equipment: String,
    val diagram: String?,
)

data class RestrictionItem(
    @Embedded val restriction: ExerciseRestriction,
    val exerciseName: String,
    val injuryName: String?,
)

data class DayCount(val routineId: Long, val count: Int)

data class SessionSummary(
    @Embedded val session: WorkoutSession,
    val setCount: Int,
    val volume: Double,
    val exerciseCount: Int,
)

@Dao
interface LibraryDao {
    @Query("SELECT * FROM exercise ORDER BY name COLLATE NOCASE")
    fun observeExercises(): Flow<List<Exercise>>

    @Query("SELECT * FROM exercise WHERE id = :id")
    fun observeExercise(id: Long): Flow<Exercise?>

    @Query("SELECT * FROM exercise WHERE id = :id")
    suspend fun getExercise(id: Long): Exercise?

    @Query("SELECT * FROM exercise WHERE builtInKey = :key")
    suspend fun getByBuiltInKey(key: String): Exercise?

    @Query("SELECT COUNT(*) FROM exercise WHERE name = :name COLLATE NOCASE AND id != :excludeId")
    suspend fun countByName(name: String, excludeId: Long): Int

    @Insert
    suspend fun insertExercise(e: Exercise): Long

    @Update
    suspend fun updateExercise(e: Exercise)

    @Delete
    suspend fun deleteExercise(e: Exercise)

    @Query("UPDATE exercise SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean)

    @Query("SELECT * FROM exercise_photo WHERE exerciseId = :exerciseId ORDER BY createdAt")
    fun observePhotos(exerciseId: Long): Flow<List<ExercisePhoto>>

    @Query("SELECT * FROM exercise_photo ORDER BY createdAt")
    fun observeAllPhotos(): Flow<List<ExercisePhoto>>

    @Query("SELECT * FROM exercise_photo WHERE exerciseId = :exerciseId")
    suspend fun getPhotos(exerciseId: Long): List<ExercisePhoto>

    @Insert
    suspend fun insertPhoto(p: ExercisePhoto): Long

    @Delete
    suspend fun deletePhoto(p: ExercisePhoto)

    @Query("SELECT e.* FROM exercise e INNER JOIN exercise_alternative a ON a.alternativeId = e.id WHERE a.exerciseId = :exerciseId ORDER BY e.name COLLATE NOCASE")
    fun observeAlternatives(exerciseId: Long): Flow<List<Exercise>>

    @Query("SELECT e.* FROM exercise e INNER JOIN exercise_alternative a ON a.alternativeId = e.id WHERE a.exerciseId = :exerciseId ORDER BY e.name COLLATE NOCASE")
    suspend fun getAlternatives(exerciseId: Long): List<Exercise>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAlternative(a: ExerciseAlternative)

    @Query("DELETE FROM exercise_alternative WHERE exerciseId = :exerciseId")
    suspend fun clearAlternatives(exerciseId: Long)

    @Query("DELETE FROM exercise_alternative WHERE (exerciseId = :a AND alternativeId = :b) OR (exerciseId = :b AND alternativeId = :a)")
    suspend fun removeAlternativePair(a: Long, b: Long)

    @Query("SELECT COUNT(*) FROM routine_exercise WHERE exerciseId = :exerciseId")
    suspend fun countRoutineUses(exerciseId: Long): Int
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine ORDER BY position, id")
    fun observeRoutines(): Flow<List<Routine>>

    @Query("SELECT * FROM routine WHERE id = :id")
    fun observeRoutine(id: Long): Flow<Routine?>

    @Query("SELECT * FROM routine WHERE id = :id")
    suspend fun getRoutine(id: Long): Routine?

    @Query("SELECT * FROM routine ORDER BY position, id")
    suspend fun getRoutines(): List<Routine>

    @Query("SELECT * FROM routine WHERE isActive = 1 LIMIT 1")
    fun observeActiveRoutine(): Flow<Routine?>

    @Insert
    suspend fun insertRoutine(r: Routine): Long

    @Update
    suspend fun updateRoutine(r: Routine)

    @Update
    suspend fun updateRoutines(r: List<Routine>)

    @Delete
    suspend fun deleteRoutine(r: Routine)

    @Query("UPDATE routine SET isActive = (id = :id)")
    suspend fun setActive(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM routine")
    suspend fun nextRoutinePosition(): Int

    @Query("SELECT routineId, COUNT(*) AS count FROM routine_day GROUP BY routineId")
    fun observeDayCounts(): Flow<List<DayCount>>

    @Query("SELECT * FROM routine_day WHERE routineId = :routineId ORDER BY position, id")
    fun observeDays(routineId: Long): Flow<List<RoutineDay>>

    @Query("SELECT * FROM routine_day WHERE routineId = :routineId ORDER BY position, id")
    suspend fun getDays(routineId: Long): List<RoutineDay>

    @Query("SELECT * FROM routine_day WHERE id = :id")
    suspend fun getDay(id: Long): RoutineDay?

    @Query("SELECT * FROM routine_day WHERE id = :id")
    fun observeDay(id: Long): Flow<RoutineDay?>

    @Insert
    suspend fun insertDay(d: RoutineDay): Long

    @Update
    suspend fun updateDay(d: RoutineDay)

    @Update
    suspend fun updateDays(d: List<RoutineDay>)

    @Delete
    suspend fun deleteDay(d: RoutineDay)

    @Query(
        "SELECT re.*, e.name AS exerciseName, e.primaryMuscle AS primaryMuscle, e.equipment AS equipment, e.diagram AS diagram " +
            "FROM routine_exercise re INNER JOIN exercise e ON e.id = re.exerciseId WHERE re.dayId = :dayId ORDER BY re.position, re.id"
    )
    fun observeDayExercises(dayId: Long): Flow<List<RoutineExerciseItem>>

    @Query(
        "SELECT re.*, e.name AS exerciseName, e.primaryMuscle AS primaryMuscle, e.equipment AS equipment, e.diagram AS diagram " +
            "FROM routine_exercise re INNER JOIN exercise e ON e.id = re.exerciseId WHERE re.dayId = :dayId ORDER BY re.position, re.id"
    )
    suspend fun getDayExercises(dayId: Long): List<RoutineExerciseItem>

    @Query(
        "SELECT re.*, e.name AS exerciseName, e.primaryMuscle AS primaryMuscle, e.equipment AS equipment, e.diagram AS diagram " +
            "FROM routine_exercise re INNER JOIN exercise e ON e.id = re.exerciseId " +
            "INNER JOIN routine_day d ON d.id = re.dayId WHERE d.routineId = :routineId ORDER BY d.position, re.position"
    )
    fun observeRoutineExercises(routineId: Long): Flow<List<RoutineExerciseItem>>

    @Query("SELECT * FROM routine_exercise WHERE dayId = :dayId ORDER BY position, id")
    suspend fun getRawDayExercises(dayId: Long): List<RoutineExercise>

    @Query("SELECT * FROM routine_exercise WHERE id = :id")
    suspend fun getRoutineExercise(id: Long): RoutineExercise?

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM routine_exercise WHERE dayId = :dayId")
    suspend fun nextExercisePosition(dayId: Long): Int

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM routine_day WHERE routineId = :routineId")
    suspend fun nextDayPosition(routineId: Long): Int

    @Insert
    suspend fun insertRoutineExercise(re: RoutineExercise): Long

    @Update
    suspend fun updateRoutineExercise(re: RoutineExercise)

    @Update
    suspend fun updateRoutineExercises(re: List<RoutineExercise>)

    @Delete
    suspend fun deleteRoutineExercise(re: RoutineExercise)
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workout_session WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeOpenSession(): Flow<WorkoutSession?>

    @Query("SELECT * FROM workout_session WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun getOpenSession(): WorkoutSession?

    @Query("SELECT * FROM workout_session WHERE id = :id")
    fun observeSession(id: Long): Flow<WorkoutSession?>

    @Query("SELECT * FROM workout_session WHERE id = :id")
    suspend fun getSession(id: Long): WorkoutSession?

    @Query(
        "SELECT s.*, COUNT(w.id) AS setCount, COALESCE(SUM(w.weightKg * w.reps), 0) AS volume, COUNT(DISTINCT w.exerciseId) AS exerciseCount " +
            "FROM workout_session s LEFT JOIN workout_set w ON w.sessionId = s.id GROUP BY s.id ORDER BY s.date DESC, s.startedAt DESC"
    )
    fun observeSessionSummaries(): Flow<List<SessionSummary>>

    @Insert
    suspend fun insertSession(s: WorkoutSession): Long

    @Update
    suspend fun updateSession(s: WorkoutSession)

    @Delete
    suspend fun deleteSession(s: WorkoutSession)

    @Query("SELECT * FROM session_exercise WHERE sessionId = :sessionId ORDER BY position, id")
    fun observeSessionExercises(sessionId: Long): Flow<List<SessionExercise>>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM session_exercise WHERE sessionId = :sessionId")
    suspend fun nextSessionExercisePosition(sessionId: Long): Int

    @Insert
    suspend fun insertSessionExercise(se: SessionExercise): Long

    @Update
    suspend fun updateSessionExercise(se: SessionExercise)

    @Delete
    suspend fun deleteSessionExercise(se: SessionExercise)

    @Query("SELECT * FROM workout_set WHERE sessionId = :sessionId ORDER BY completedAt")
    fun observeSessionSets(sessionId: Long): Flow<List<WorkoutSet>>

    @Query("SELECT COALESCE(MAX(setNumber), 0) + 1 FROM workout_set WHERE sessionId = :sessionId AND exerciseId = :exerciseId")
    suspend fun nextSetNumber(sessionId: Long, exerciseId: Long): Int

    /** Devuelve -1 si la serie ya existía (índice único). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSet(s: WorkoutSet): Long

    @Update
    suspend fun updateSet(s: WorkoutSet)

    @Delete
    suspend fun deleteSet(s: WorkoutSet)

    @Query("SELECT * FROM workout_set ORDER BY completedAt")
    fun observeAllSets(): Flow<List<WorkoutSet>>

    @Query("SELECT * FROM workout_set WHERE exerciseId = :exerciseId ORDER BY completedAt DESC LIMIT :limit")
    fun observeRecentSetsForExercise(exerciseId: Long, limit: Int): Flow<List<WorkoutSet>>

    @Query(
        "SELECT * FROM workout_set WHERE exerciseId = :exerciseId AND sessionId = (" +
            "SELECT sessionId FROM workout_set WHERE exerciseId = :exerciseId AND sessionId != :currentSessionId ORDER BY completedAt DESC LIMIT 1" +
            ") ORDER BY setNumber"
    )
    suspend fun getPreviousSessionSets(exerciseId: Long, currentSessionId: Long): List<WorkoutSet>

    @Query("SELECT * FROM workout_session ORDER BY date DESC")
    fun observeSessions(): Flow<List<WorkoutSession>>
}

@Dao
interface PersonalDao {
    @Query("SELECT * FROM profile WHERE id = 1")
    fun observeProfile(): Flow<Profile?>

    @Upsert
    suspend fun upsertProfile(p: Profile)

    @Query("SELECT * FROM body_weight ORDER BY date DESC")
    fun observeWeights(): Flow<List<BodyWeight>>

    @Insert
    suspend fun insertWeight(w: BodyWeight): Long

    @Delete
    suspend fun deleteWeight(w: BodyWeight)

    @Query("SELECT * FROM injury ORDER BY CASE status WHEN 'recuperada' THEN 1 ELSE 0 END, startDate DESC")
    fun observeInjuries(): Flow<List<Injury>>

    @Query("SELECT * FROM injury WHERE id = :id")
    fun observeInjury(id: Long): Flow<Injury?>

    @Query("SELECT * FROM injury WHERE id = :id")
    suspend fun getInjury(id: Long): Injury?

    @Insert
    suspend fun insertInjury(i: Injury): Long

    @Update
    suspend fun updateInjury(i: Injury)

    @Delete
    suspend fun deleteInjury(i: Injury)

    @Query("SELECT * FROM injury_note WHERE injuryId = :injuryId ORDER BY date DESC")
    fun observeInjuryNotes(injuryId: Long): Flow<List<InjuryNote>>

    @Insert
    suspend fun insertInjuryNote(n: InjuryNote): Long

    @Delete
    suspend fun deleteInjuryNote(n: InjuryNote)

    @Query(
        "SELECT r.*, e.name AS exerciseName, i.name AS injuryName FROM exercise_restriction r " +
            "INNER JOIN exercise e ON e.id = r.exerciseId LEFT JOIN injury i ON i.id = r.injuryId ORDER BY r.createdAt DESC"
    )
    fun observeRestrictions(): Flow<List<RestrictionItem>>

    @Query(
        "SELECT r.*, e.name AS exerciseName, i.name AS injuryName FROM exercise_restriction r " +
            "INNER JOIN exercise e ON e.id = r.exerciseId LEFT JOIN injury i ON i.id = r.injuryId WHERE r.exerciseId = :exerciseId ORDER BY r.createdAt DESC"
    )
    fun observeRestrictionsForExercise(exerciseId: Long): Flow<List<RestrictionItem>>

    @Query(
        "SELECT r.*, e.name AS exerciseName, i.name AS injuryName FROM exercise_restriction r " +
            "INNER JOIN exercise e ON e.id = r.exerciseId LEFT JOIN injury i ON i.id = r.injuryId WHERE r.exerciseId = :exerciseId ORDER BY r.createdAt DESC"
    )
    suspend fun getRestrictionsForExercise(exerciseId: Long): List<RestrictionItem>

    @Query(
        "SELECT r.*, e.name AS exerciseName, i.name AS injuryName FROM exercise_restriction r " +
            "INNER JOIN exercise e ON e.id = r.exerciseId LEFT JOIN injury i ON i.id = r.injuryId WHERE r.injuryId = :injuryId ORDER BY r.createdAt DESC"
    )
    fun observeRestrictionsForInjury(injuryId: Long): Flow<List<RestrictionItem>>

    @Insert
    suspend fun insertRestriction(r: ExerciseRestriction): Long

    @Update
    suspend fun updateRestriction(r: ExerciseRestriction)

    @Delete
    suspend fun deleteRestriction(r: ExerciseRestriction)
}

/** Acceso completo para copias de seguridad. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM profile") suspend fun profiles(): List<Profile>
    @Query("SELECT * FROM body_weight") suspend fun weights(): List<BodyWeight>
    @Query("SELECT * FROM exercise") suspend fun exercises(): List<Exercise>
    @Query("SELECT * FROM exercise_photo") suspend fun photos(): List<ExercisePhoto>
    @Query("SELECT * FROM exercise_alternative") suspend fun alternatives(): List<ExerciseAlternative>
    @Query("SELECT * FROM routine") suspend fun routines(): List<Routine>
    @Query("SELECT * FROM routine_day") suspend fun days(): List<RoutineDay>
    @Query("SELECT * FROM routine_exercise") suspend fun routineExercises(): List<RoutineExercise>
    @Query("SELECT * FROM workout_session") suspend fun sessions(): List<WorkoutSession>
    @Query("SELECT * FROM session_exercise") suspend fun sessionExercises(): List<SessionExercise>
    @Query("SELECT * FROM workout_set") suspend fun sets(): List<WorkoutSet>
    @Query("SELECT * FROM injury") suspend fun injuries(): List<Injury>
    @Query("SELECT * FROM injury_note") suspend fun injuryNotes(): List<InjuryNote>
    @Query("SELECT * FROM exercise_restriction") suspend fun restrictions(): List<ExerciseRestriction>

    @Insert suspend fun insertProfiles(l: List<Profile>)
    @Insert suspend fun insertWeights(l: List<BodyWeight>)
    @Insert suspend fun insertExercises(l: List<Exercise>)
    @Insert suspend fun insertPhotos(l: List<ExercisePhoto>)
    @Insert suspend fun insertAlternatives(l: List<ExerciseAlternative>)
    @Insert suspend fun insertRoutines(l: List<Routine>)
    @Insert suspend fun insertDays(l: List<RoutineDay>)
    @Insert suspend fun insertRoutineExercises(l: List<RoutineExercise>)
    @Insert suspend fun insertSessions(l: List<WorkoutSession>)
    @Insert suspend fun insertSessionExercises(l: List<SessionExercise>)
    @Insert suspend fun insertSets(l: List<WorkoutSet>)
    @Insert suspend fun insertInjuries(l: List<Injury>)
    @Insert suspend fun insertInjuryNotes(l: List<InjuryNote>)
    @Insert suspend fun insertRestrictions(l: List<ExerciseRestriction>)

    @Query("DELETE FROM exercise_restriction") suspend fun clearRestrictions()
    @Query("DELETE FROM injury_note") suspend fun clearInjuryNotes()
    @Query("DELETE FROM injury") suspend fun clearInjuries()
    @Query("DELETE FROM workout_set") suspend fun clearSets()
    @Query("DELETE FROM session_exercise") suspend fun clearSessionExercises()
    @Query("DELETE FROM workout_session") suspend fun clearSessions()
    @Query("DELETE FROM routine_exercise") suspend fun clearRoutineExercises()
    @Query("DELETE FROM routine_day") suspend fun clearDays()
    @Query("DELETE FROM routine") suspend fun clearRoutines()
    @Query("DELETE FROM exercise_alternative") suspend fun clearAlternatives()
    @Query("DELETE FROM exercise_photo") suspend fun clearPhotos()
    @Query("DELETE FROM exercise") suspend fun clearExercises()
    @Query("DELETE FROM body_weight") suspend fun clearWeights()
    @Query("DELETE FROM profile") suspend fun clearProfiles()

    @Transaction
    suspend fun replaceAll(b: BackupData) {
        clearRestrictions(); clearInjuryNotes(); clearInjuries()
        clearSets(); clearSessionExercises(); clearSessions()
        clearRoutineExercises(); clearDays(); clearRoutines()
        clearAlternatives(); clearPhotos(); clearExercises()
        clearWeights(); clearProfiles()

        insertProfiles(b.profiles); insertWeights(b.bodyWeights)
        insertExercises(b.exercises); insertPhotos(b.exercisePhotos); insertAlternatives(b.alternatives)
        insertRoutines(b.routines); insertDays(b.routineDays); insertRoutineExercises(b.routineExercises)
        insertSessions(b.sessions); insertSessionExercises(b.sessionExercises); insertSets(b.sets)
        insertInjuries(b.injuries); insertInjuryNotes(b.injuryNotes); insertRestrictions(b.restrictions)
    }
}
