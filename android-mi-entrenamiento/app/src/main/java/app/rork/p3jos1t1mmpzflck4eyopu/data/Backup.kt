package app.rork.p3jos1t1mmpzflck4eyopu.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Copia de seguridad: un ZIP con data.json (todas las tablas) y la carpeta photos/. */
object Backup {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    class Pending(val data: BackupData, val photosDir: File) {
        val summary: String
            get() = buildString {
                append("${data.exercises.size} ejercicios, ${data.routines.size} rutinas, ")
                append("${data.sessions.size} sesiones con ${data.sets.size} series, ")
                append("${data.injuries.size} lesiones, ${data.bodyWeights.size} registros de peso y ")
                append("${data.exercisePhotos.size} fotos")
            }
    }

    suspend fun export(context: Context, repo: Repository, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val data = repo.snapshot()
            val out = context.contentResolver.openOutputStream(uri, "w") ?: error("No se pudo abrir el archivo")
            ZipOutputStream(out.buffered()).use { zip ->
                zip.putNextEntry(ZipEntry("data.json"))
                zip.write(json.encodeToString(BackupData.serializer(), data).toByteArray())
                zip.closeEntry()
                for (p in data.exercisePhotos) {
                    val f = repo.photoFile(p.fileName)
                    if (!f.exists()) continue
                    zip.putNextEntry(ZipEntry("photos/${p.fileName}"))
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
            data.sets.size
        }
    }

    /** Lee el archivo sin tocar nada todavía; devuelve lo que contiene para confirmarlo. */
    suspend fun read(context: Context, uri: Uri): Result<Pending> = withContext(Dispatchers.IO) {
        runCatching {
            val tmp = File(context.cacheDir, "import_photos").apply { deleteRecursively(); mkdirs() }
            var data: BackupData? = null
            val input = context.contentResolver.openInputStream(uri) ?: error("No se pudo abrir el archivo")
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    when {
                        e.name == "data.json" -> data = json.decodeFromString(BackupData.serializer(), zip.readBytes().decodeToString())
                        e.name.startsWith("photos/") && !e.isDirectory -> {
                            val name = File(e.name).name
                            if (name.isNotBlank() && !name.contains("..")) File(tmp, name).outputStream().use { zip.copyTo(it) }
                        }
                    }
                    zip.closeEntry()
                }
            }
            Pending(data ?: error("El archivo no es una copia de Mi Entrenamiento"), tmp)
        }
    }

    /** Sustituye todos los datos actuales por los de la copia. */
    suspend fun apply(repo: Repository, pending: Pending): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            repo.restore(pending.data)
            val dir = repo.photosDir
            dir.listFiles()?.forEach { it.delete() }
            pending.photosDir.listFiles()?.forEach { it.copyTo(File(dir, it.name), overwrite = true) }
            pending.photosDir.deleteRecursively()
            Unit
        }
    }
}
