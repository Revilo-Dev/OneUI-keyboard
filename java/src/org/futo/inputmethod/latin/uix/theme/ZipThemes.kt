package org.futo.inputmethod.latin.uix.theme

import android.content.Context
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.runBlocking
import okio.ByteString.Companion.encodeUtf8
import org.futo.inputmethod.dictionarypack.MD5Calculator
import org.futo.inputmethod.latin.uix.KeyboardColorScheme
import org.futo.inputmethod.latin.uix.THEME_KEY
import org.futo.inputmethod.latin.uix.actions.throwIfDebug
import org.futo.inputmethod.latin.uix.getSetting
import org.futo.inputmethod.latin.uix.setSetting
import org.futo.inputmethod.latin.uix.settings.pages.DevAutoAcceptThemeImport
import org.futo.inputmethod.latin.uix.theme.serialization.JsonZipTheme
import org.futo.inputmethod.latin.uix.theme.serialization.SerializableJsonTheme
import org.futo.inputmethod.latin.uix.theme.serialization.SerializableTheme
import org.futo.inputmethod.latin.uix.theme.serialization.TomlZipTheme
import org.futo.inputmethod.latin.uix.theme.serialization.themeJson
import org.futo.inputmethod.latin.utils.ZipFileHelper
import org.futo.inputmethod.latin.utils.readAllBytesCompat
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.InputStream
import java.io.IOException
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Date
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

object ZipThemes {
    val bitmapCache: MutableMap<String, ImageBitmap> = mutableMapOf()
    val updateCount: MutableIntState = mutableIntStateOf(0)

    enum class ThemeLocation(val settingQualifier: String) {
        Assets("asset"),
        Custom("custom")
    }

    data class ThemeFileName(val name: String, val location: ThemeLocation) {
        fun toSetting(): String = "${location.settingQualifier}$name"

        companion object {
            fun fromSetting(s: String): ThemeFileName? =
                ThemeLocation.entries.firstOrNull { s.startsWith(it.settingQualifier) }?.let {
                    ThemeFileName(s.substring(it.settingQualifier.length).trimEnd('_'), it)
                }
        }
    }

    fun custom(name: String) = ThemeFileName(name, ThemeLocation.Custom)

    val themeCache: MutableMap<ThemeFileName, KeyboardColorScheme> = mutableMapOf()
    val thumbThemeCache: MutableMap<ThemeFileName, KeyboardColorScheme> = mutableMapOf()

    private fun invalidateCache(name: ThemeFileName) {
        themeCache.remove(name)
        thumbThemeCache.remove(name)
    }

    private val json = themeJson

    fun customThemesDir(context: Context) = File(context.filesDir, "themes").also { it.mkdirs() }

    fun listCustom(context: Context): List<ThemeFileName> = customThemesDir(context).listFiles()
        ?.filter { it.isFile && it.extension == "zip" }
        ?.map { custom(it.nameWithoutExtension) }
        ?: emptyList()
    fun listAssets(context: Context): List<ThemeFileName> =
        context.assets.list("themes/")?.filter {
            it != null && it.endsWith(".zip")
        }?.map {
            ThemeFileName(it.substring(0, it.length - 4), ThemeLocation.Assets)
        } ?: emptyList()

    private const val versionFileName = "FUTOKeyboardTheme_Version"
    private const val jsonConfigFileName = "config.json"
    private const val tomlConfigFileName = "theme.txt"
    private const val currentVersion: Byte = 1
    private val validThemeId = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,127}")

    private fun customThemeFile(context: Context, name: String): File {
        require(validThemeId.matches(name))
        return File(customThemesDir(context), "$name.zip")
    }

    private fun writeThemeFile(target: File, write: (File) -> Unit) {
        val temporary = File.createTempFile("theme-", ".tmp", target.parentFile)
        try {
            write(temporary)
            if (!temporary.renameTo(target)) throw IOException("Could not save ${target.name}")
        } finally {
            temporary.delete()
        }
    }

    fun exportCustomTheme(context: Context, name: String, output: OutputStream) {
        customThemeFile(context, name).inputStream().use { it.copyTo(output) }
    }

    fun duplicateCustomTheme(context: Context, name: String): ThemeFileName {
        val original = customThemeFile(context, name)
        val copy = custom(UUID.randomUUID().toString())
        writeThemeFile(customThemeFile(context, copy.name)) { temporary ->
            ZipFile(original).use { archive ->
                if (archive.getEntry(tomlConfigFileName) != null) {
                    original.copyTo(temporary, overwrite = true)
                } else {
                    ZipOutputStream(temporary.outputStream().buffered()).use { output ->
                        val entries = archive.entries()
                        while (entries.hasMoreElements()) {
                            val entry = entries.nextElement()
                            output.putNextEntry(ZipEntry(entry.name))
                            archive.getInputStream(entry).use { input ->
                                if (entry.name == jsonConfigFileName) {
                                    val config = json.decodeFromString<SerializableJsonTheme>(input.bufferedReader().readText())
                                    output.write(json.encodeToString(config.copy(id = copy.name)).encodeUtf8().toByteArray())
                                } else {
                                    input.copyTo(output)
                                }
                            }
                            output.closeEntry()
                        }
                    }
                }
            }
        }
        updateCount.intValue += 1
        return copy
    }
    fun save(ctx: ThemeDecodingContext, theme: SerializableJsonTheme, name: ThemeFileName) {
        if(name.location != ThemeLocation.Custom) throw IllegalArgumentException("Can only save custom themes.")

        val file = customThemeFile(ctx.context, name.name)
        writeThemeFile(file) { temporary -> writeArchive(ctx, theme, temporary) }
        invalidateCache(name)
        updateCount.intValue += 1
    }

    private fun writeArchive(ctx: ThemeDecodingContext, theme: SerializableJsonTheme, file: File) {
        ZipOutputStream(BufferedOutputStream(FileOutputStream(file))).use { zip ->
            zip.setLevel(0)
            fun putEntry(filename: String, bytes: ByteArray) {
                zip.putNextEntry(ZipEntry(filename))
                zip.write(bytes)
                zip.closeEntry()
            }
            val metadata = ByteBuffer.allocate(9).order(ByteOrder.LITTLE_ENDIAN)
                .put(currentVersion).putLong(Date().time).array()
            putEntry(versionFileName, metadata)
            val id = theme.id ?: UUID.randomUUID().toString()
            putEntry(jsonConfigFileName, json.encodeToString(theme.copy(id = id)).encodeUtf8().toByteArray())

            val resources = listOfNotNull(theme.thumbnailImage, theme.backgroundImage, theme.keysFont) +
                theme.keyBackgrounds.values + theme.keyIcons.values
            resources.distinct().forEach { filename ->
                putEntry(filename, ctx.getFileBytes(filename) ?: throw IOException("Missing theme file $filename"))
            }
        }
    }

    data class ThemeMetadata(
        val dateExported: Date,
        val isNewer: Boolean,
    )

    data class ThemeMetadataResult(
        val meta: ThemeMetadata,
        val config: SerializableTheme?,
        val error: String?
    )

    fun getMetadata(inputStream: InputStream): ThemeMetadataResult? {
        var metadata: ThemeMetadata? = null
        var config: SerializableTheme? = null
        var error: String? = null

        try {
            ZipFileHelper.parse(inputStream,
                versionFileName to { bytes ->
                    val buff = ByteBuffer.wrap(bytes).apply { order(ByteOrder.LITTLE_ENDIAN) }
                    val version = buff.get()
                    val date = buff.getLong()

                    metadata = ThemeMetadata(
                        dateExported = Date(date),
                        isNewer = version > currentVersion
                    )
                },
                jsonConfigFileName to { bytes -> config = JsonZipTheme(bytes.decodeToString()) },
                tomlConfigFileName to { bytes ->
                    val string = bytes.decodeToString()

                    var cfg: TomlZipTheme? = null

                    try {
                        cfg = TomlZipTheme(string)
                    } finally {
                        metadata = ThemeMetadata(
                            dateExported = Date(0),
                            isNewer = (cfg?.formatVersion ?: 0) > currentVersion
                        )
                    }

                    if(!cfg.validate()) throw Exception("Validation failed")

                    config = cfg
                }
            )

            if(config == null) throw Exception("Config not found")
            if(config?.id == null || (config?.id?.length ?: 0) < 3) throw Exception("ID must be at least 3 characters for a custom theme")
            if(config?.id?.endsWith('_') == true) throw Exception("ID must not end with underscores")
            if(config?.id?.let(validThemeId::matches) != true) throw Exception("Invalid theme ID")
        } catch(e: Exception) {
            config = null
            error += "Cause: ${e.message}\n\nStack trace: ${e.stackTrace.map { it.toString() }}"
            e.printStackTrace()
        }
        return metadata?.let {
            ThemeMetadataResult(metadata, config, error)
        }
    }

    fun importTheme(context: Context, inputStream: InputStream, metadata: ThemeMetadataResult) {
        if(metadata.config == null) {
            throwIfDebug(IllegalArgumentException("Theme must parse successfully before being imported: ${metadata.error}"))
            return
        }

        val id = metadata.config.id!!
        require(validThemeId.matches(id) && !id.endsWith('_'))
        writeThemeFile(customThemeFile(context, id)) { temporary ->
            temporary.outputStream().use { outputStream -> inputStream.copyTo(outputStream) }
        }

        invalidateCache(custom(id))

        val setting = custom(id).toSetting()
        val currTheme = context.getSetting(THEME_KEY)
        if(currTheme.trimEnd('_') == setting || DevAutoAcceptThemeImport) {
            runBlocking {
                context.setSetting(
                    THEME_KEY,
                    setting + if(currTheme.endsWith('_')) "" else "_"
                )
            }
        }

        updateCount.intValue += 1
    }

    private fun loadFile(androidContext: Context, file: File): Pair<ThemeDecodingContext, SerializableTheme> {
        val hash = file.inputStream().use {
            MD5Calculator.checksum(it)
        }

        val zipFile = ZipFile(file)

        val ctx = object : ThemeDecodingContext {
            override val context: Context
                get() = androidContext

            override val palette = lazy { dynamicTonalPalette(androidContext) }

            override fun getFileBytes(path: String): ByteArray? {
                val entry = zipFile.getEntry(path)
                if(entry == null) return null

                val inputStream = zipFile.getInputStream(entry)
                val data = inputStream.readAllBytesCompat()
                inputStream.close()

                return data
            }

            override fun getFileHash(path: String): String? {
                return "$hash--$path"
            }

            override fun close() {
                zipFile.close()
            }
        }

        val tomlBytes = ctx.getFileBytes(tomlConfigFileName)
        val jsonBytes = ctx.getFileBytes(jsonConfigFileName)

        val theme = when {
            tomlBytes != null -> TomlZipTheme(tomlBytes.decodeToString())
            jsonBytes != null -> JsonZipTheme(jsonBytes.decodeToString())
            else -> throw IllegalArgumentException("File has no config")
        }

        return Pair(ctx, theme)
    }

    private fun load(context: Context, name: ThemeFileName): Pair<ThemeDecodingContext, SerializableTheme> {
        val file = when(name.location) {
            ThemeLocation.Custom -> {
                val fileName = "${name.name}.zip"

                val file = File(customThemesDir(context), fileName)
                if(!file.isFile) throw FileNotFoundException()
                file
            }

            ThemeLocation.Assets -> {
                val cacheFile = File(context.codeCacheDir, "${name.name}.zip")

                if(cacheFile.isFile) {
                    cacheFile
                } else {
                    val fileName = "themes/${name.name}.zip"
                    val assets = context.assets

                    assets.open(fileName).use { inputStream ->
                        cacheFile.outputStream().use { outputStream ->
                            inputStream.copyTo(outputStream)
                        }
                    }

                    cacheFile
                }
            }
        }

        return loadFile(context, file)
    }

    fun loadSchemeThumb(context: Context, name: ThemeFileName): KeyboardColorScheme {
        return themeCache[name] ?: thumbThemeCache.getOrPut(name) {
            val i = load(context, name)

            val wrapper = object : ThemeDecodingContext {
                override val context: Context
                    get() = i.first.context

                override val palette = lazy { dynamicTonalPalette(context) }

                override fun getFileBytes(path: String): ByteArray? =
                    if(path == i.second.thumbnailImage) i.first.getFileBytes(path) else null

                override fun getFileHash(path: String): String? =
                    if(path == i.second.thumbnailImage) i.first.getFileHash(path) else null

                override fun close() = i.first.close()
            }

            val r = i.second.toKeyboardScheme(wrapper)
            i.first.close()
            r
        }
    }

    fun loadScheme(context: Context, name: ThemeFileName): KeyboardColorScheme =
        themeCache.getOrPut(name) {
            val i = load(context, name)
            val r = i.second.toKeyboardScheme(i.first)
            i.first.close()
            r
        }

    fun delete(context: Context, name: ThemeFileName) {
        if(name.location != ThemeLocation.Custom) throw IllegalArgumentException("Cannot delete non-custom themes")
        val file = File(customThemesDir(context), "${name.name}.zip")
        if(!file.isFile) return

        // Don't stay on a theme being deleted!
        val currTheme = context.getSetting(THEME_KEY)
        if(currTheme.trimEnd('_') == "custom${name.name}") {
            runBlocking { context.setSetting(THEME_KEY, defaultThemeOption(context).key) }
        }

        file.delete()
        invalidateCache(name)
        updateCount.intValue += 1
    }
}
