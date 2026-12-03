package app.rork.p3jos1t1mmpzflck4eyopu.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** Operaciones de varias tablas. Todo es local: nada sale del teléfono. */
class Repository(private val context: Context, val db: AppDatabase) {
    val library = db.library()
    val routines = db.routines()
    val workouts = db.workouts()
    val personal = db.personal()

    private val prefs = context.getSharedPreferences("app_state", Context.MODE_PRIVATE)

    val photosDir: File get() = File(context.filesDir, "photos").apply { mkdirs() }
    fun photoFile(name: String) = File(photosDir, name)

    // ───────────── Catálogo de fábrica ─────────────

    var seedVersion: Int
        get() = prefs.getInt("seed_version", 0)
        set(v) = prefs.edit().putInt("seed_version", v).apply()

    private var deletedBuiltIns: Set<String>
        get() = prefs.getStringSet("deleted_builtins", emptySet()) ?: emptySet()
        set(v) = prefs.edit().putStringSet("deleted_builtins", v).apply()

    /**
     * Inserta solo los ejercicios de fábrica que aún no existen y que el usuario no ha borrado.
     * Nunca modifica fichas existentes, así las ediciones del usuario se conservan.
     */
    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        if (seedVersion >= Catalog.VERSION) return@withContext
        db.withTransaction {
            val deleted = deletedBuiltIns
            val inserted = mutableListOf<CatalogExercise>()
            for (c in Catalog.exercises) {
                if (c.key in deleted || library.getByBuiltInKey(c.key) != null) continue
                library.insertExercise(
                    Exercise(
                        name = c.name, primaryMuscle = c.primary.key,
                        secondaryMuscles = Muscle.toCsv(c.secondary), equipment = c.equipment,
                        startPosition = c.start, steps = c.steps.joinToString("\n"),
                        commonMistakes = c.mistakes.joinToString("\n"), observations = c.observations,
                        builtInKey = c.key, diagram = c.diagram,
                    )
                )
                inserted += c
            }
            for (c in inserted) {
                val id = library.getByBuiltInKey(c.key)?.id ?: continue
                for (altKey in c.alternatives) {
                    val altId = library.getByBuiltInKey(altKey)?.id ?: continue
                    library.insertAlternative(ExerciseAlternative(id, altId))
                    library.insertAlternative(ExerciseAlternative(altId, id))
                }
            }
        }
        seedVersion = Catalog.VERSION
    }

    // ───────────── Biblioteca ─────────────

    /** Guarda la ficha y sus alternativas (enlace en ambos sentidos). Devuelve el id. */
    suspend fun saveExercise(e: Exercise, alternativeIds: Set<Long>): Long = db.withTransaction {
        val id = if (e.id == 0L) library.insertExercise(e) else { library.updateExercise(e); e.id }
        val old = library.getAlternatives(id).map { it.id }.toSet()
        for (removed in old - alternativeIds) library.removeAlternativePair(id, removed)
        for (added in alternativeIds - old) {
            if (added == id) continue
            library.insertAlternative(ExerciseAlternative(id, added))
            library.insertAlternative(ExerciseAlternative(added, id))
        }
        id
    }

    suspend fun deleteExercise(e: Exercise) {
        val photos = library.getPhotos(e.id)
        library.deleteExercise(e)
        photos.forEach { photoFile(it.fileName).delete() }
        e.builtInKey?.let { deletedBuiltIns = deletedBuiltIns + it }
    }

    suspend fun addPhoto(exerciseId: Long, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = decodeScaled(uri, 1600) ?: return@runCatching false
            val name = "${UUID.randomUUID()}.jpg"
            photoFile(name).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            library.insertPhoto(ExercisePhoto(exerciseId = exerciseId, fileName = name))
            true
        }.getOrDefault(false)
    }

    suspend fun deletePhoto(p: ExercisePhoto) {
        library.deletePhoto(p)
        photoFile(p.fileName).delete()
    }

    private fun decodeScaled(uri: Uri, maxSide: Int): Bitmap? {
        val cr = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
        val bmp = cr.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val rotation = runCatching {
            cr.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
        val scale = minOf(1f, maxSide.toFloat() / maxOf(bmp.width, bmp.height))
        if (rotation == 0f && scale >= 1f) return bmp
        val m = Matrix().apply { postScale(scale, scale); postRotate(rotation) }
        return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    // ───────────── Rutinas ─────────────

    suspend fun createRoutine(name: String): Long {
        val first = routines.getRoutines().isEmpty()
        val id = routines.insertRoutine(Routine(name = name, position = routines.nextRoutinePosition(), isActive = first))
        return id
    }

    suspend fun duplicateRoutine(id: Long): Long = db.withTransaction {
        val r = routines.getRoutine(id) ?: return@withTransaction 0L
        val newId = routines.insertRoutine(r.copy(id = 0, name = "${r.name} (copia)", isActive = false, position = routines.nextRoutinePosition(), createdAt = System.currentTimeMillis()))
        for (d in routines.getDays(id)) {
            val newDay = routines.insertDay(d.copy(id = 0, routineId = newId))
            for (re in routines.getRawDayExercises(d.id)) routines.insertRoutineExercise(re.copy(id = 0, dayId = newDay))
        }
        newId
    }

    suspend fun moveRoutine(list: List<Routine>, index: Int, delta: Int) {
        val target = index + delta
        if (target !in list.indices) return
        val m = list.toMutableList()
        val item = m.removeAt(index); m.add(target, item)
        routines.updateRoutines(m.mapIndexed { i, r -> r.copy(position = i) })
    }

    suspend fun duplicateDay(day: RoutineDay): Long = db.withTransaction {
        val newDay = routines.insertDay(day.copy(id = 0, name = "${day.name} (copia)", position = routines.nextDayPosition(day.routineId)))
        for (re in routines.getRawDayExercises(day.id)) routines.insertRoutineExercise(re.copy(id = 0, dayId = newDay))
        newDay
    }

    suspend fun moveDay(list: List<RoutineDay>, index: Int, delta: Int) {
        val target = index + delta
        if (target !in list.indices) return
        val m = list.toMutableList()
        val item = m.removeAt(index); m.add(target, item)
        routines.updateDays(m.mapIndexed { i, d -> d.copy(position = i) })
    }

    suspend fun moveRoutineExercise(list: List<RoutineExercise>, index: Int, delta: Int) {
        val target = index + delta
        if (target !in list.indices) return
        val m = list.toMutableList()
        val item = m.removeAt(index); m.add(target, item)
        routines.updateRoutineExercises(m.mapIndexed { i, r -> r.copy(position = i) })
    }

    suspend fun addToDay(dayId: Long, config: RoutineExercise): Long =
        routines.insertRoutineExercise(config.copy(id = 0, dayId = dayId, position = routines.nextExercisePosition(dayId)))

    // ───────────── Sesiones ─────────────

    /** Empieza una sesión copiando los ejercicios del día; si hay una abierta, la devuelve. */
    suspend fun startSession(dayId: Long?): Long = db.withTransaction {
        workouts.getOpenSession()?.let { return@withTransaction it.id }
        val now = System.currentTimeMillis()
        val day = dayId?.let { routines.getDay(it) }
        val routine = day?.let { routines.getRoutine(it.routineId) }
        val sid = workouts.insertSession(
            WorkoutSession(date = now, startedAt = now, routineName = routine?.name ?: "", dayName = day?.name ?: "Entrenamiento libre")
        )
        if (day != null) {
            routines.getDayExercises(day.id).forEachIndexed { i, it ->
                workouts.insertSessionExercise(
                    SessionExercise(
                        sessionId = sid, exerciseId = it.item.exerciseId, exerciseName = it.exerciseName,
                        targetSets = it.item.sets, targetReps = it.item.reps, startWeightKg = it.item.startWeightKg,
                        restSeconds = it.item.restSeconds,
                        notes = listOf(it.item.machine, it.item.notes).filter { s -> s.isNotBlank() }.joinToString(" · "),
                        position = i,
                    )
                )
            }
        }
        sid
    }

    suspend fun addExerciseToSession(sessionId: Long, exerciseId: Long): Long {
        val e = library.getExercise(exerciseId) ?: return 0
        return workouts.insertSessionExercise(
            SessionExercise(
                sessionId = sessionId, exerciseId = e.id, exerciseName = e.name, targetSets = 3, targetReps = "10",
                restSeconds = 90, position = workouts.nextSessionExercisePosition(sessionId),
            )
        )
    }

    /** Guarda una serie. Devuelve null si ya estaba guardada (índice único). */
    suspend fun completeSet(sessionId: Long, se: SessionExercise, weightKg: Double, reps: Int): WorkoutSet? = db.withTransaction {
        val muscle = library.getExercise(se.exerciseId)?.primaryMuscle ?: ""
        val number = workouts.nextSetNumber(sessionId, se.exerciseId)
        val set = WorkoutSet(
            sessionId = sessionId, exerciseId = se.exerciseId, exerciseName = se.exerciseName, muscle = muscle,
            setNumber = number, weightKg = weightKg, reps = reps, completedAt = System.currentTimeMillis(),
        )
        val id = workouts.insertSet(set)
        if (id == -1L) null else set.copy(id = id)
    }

    suspend fun finishSession(id: Long) {
        val s = workouts.getSession(id) ?: return
        workouts.updateSession(s.copy(endedAt = System.currentTimeMillis()))
    }

    // ───────────── Copia de seguridad ─────────────

    suspend fun snapshot(): BackupData = withContext(Dispatchers.IO) {
        val b = db.backup()
        db.withTransaction {
            BackupData(
                formatVersion = 1, appVersion = "1.0", createdAt = System.currentTimeMillis(), seedVersion = seedVersion,
                profiles = b.profiles(), bodyWeights = b.weights(), exercises = b.exercises(), exercisePhotos = b.photos(),
                alternatives = b.alternatives(), routines = b.routines(), routineDays = b.days(), routineExercises = b.routineExercises(),
                sessions = b.sessions(), sessionExercises = b.sessionExercises(), sets = b.sets(), injuries = b.injuries(),
                injuryNotes = b.injuryNotes(), restrictions = b.restrictions(),
            )
        }
    }

    suspend fun restore(data: BackupData) = withContext(Dispatchers.IO) {
        db.backup().replaceAll(data)
        val present = data.exercises.mapNotNull { it.builtInKey }.toSet()
        deletedBuiltIns = Catalog.exercises.map { it.key }.filter { it !in present }.toSet()
        seedVersion = maxOf(data.seedVersion, Catalog.VERSION)
    }
}
