package com.hongyang.githubdaily.data.backup

import com.hongyang.githubdaily.data.local.entity.FavoriteEntity
import com.hongyang.githubdaily.data.local.entity.NoteEntity
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Singleton
class BackupManager @Inject constructor(
    private val dataSource: BackupDataSource,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    suspend fun export(password: String? = null): ByteArray {
        require(password == null) { "当前版本暂不支持密码加密备份" }
        val payload = dataSource.load()
        val entries = linkedMapOf(
            MANIFEST_FILE to json.encodeToString(
                ManifestDto(
                    schemaVersion = SCHEMA_VERSION,
                    createdAt = Instant.now().toString(),
                    encryption = null,
                ),
            ),
            FAVORITES_FILE to json.encodeToString(
                payload.favorites.map { FavoriteDto(it.fullName, it.favoriteAt) },
            ),
            NOTES_FILE to json.encodeToString(
                payload.notes.map { NoteDto(it.fullName, it.text, it.tags, it.updatedAt) },
            ),
            SETTINGS_FILE to json.encodeToString(
                SettingsDto(
                    themeMode = payload.settings.themeMode,
                    focusKeywords = payload.settings.focusKeywords,
                    lastSuccessfulSync = payload.settings.lastSuccessfulSync,
                ),
            ),
        )

        return ByteArrayOutputStream().use { output ->
            ZipOutputStream(output).use { zip ->
                entries.forEach { (name, content) ->
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(content.encodeToByteArray())
                    zip.closeEntry()
                }
            }
            output.toByteArray()
        }
    }

    suspend fun import(bytes: ByteArray, password: String? = null) {
        require(password == null) { "当前版本暂不支持密码加密备份" }
        val entries = readZipEntries(bytes)
        val manifest = entries[MANIFEST_FILE]
            ?.let { json.decodeFromString<ManifestDto>(it) }
            ?: throw IllegalArgumentException("备份缺少 manifest.json")
        require(manifest.schemaVersion == SCHEMA_VERSION) { "不支持的备份版本" }
        require(manifest.encryption == null) { "当前版本暂不支持加密备份" }

        val favorites = entries[FAVORITES_FILE]
            ?.let { json.decodeFromString<List<FavoriteDto>>(it) }
            ?.map { FavoriteEntity(it.fullName, it.favoriteAt) }
            ?: throw IllegalArgumentException("备份缺少 favorites.json")
        val notes = entries[NOTES_FILE]
            ?.let { json.decodeFromString<List<NoteDto>>(it) }
            ?.map { NoteEntity(it.fullName, it.text, it.tags, it.updatedAt) }
            ?: throw IllegalArgumentException("备份缺少 notes.json")
        val settings = entries[SETTINGS_FILE]
            ?.let { json.decodeFromString<SettingsDto>(it) }
            ?: throw IllegalArgumentException("备份缺少 settings.json")

        dataSource.restore(
            BackupPayload(
                favorites = favorites,
                notes = notes,
                settings = BackupSettings(
                    themeMode = settings.themeMode,
                    focusKeywords = settings.focusKeywords,
                    lastSuccessfulSync = settings.lastSuccessfulSync,
                ),
            ),
        )
    }

    private fun readZipEntries(bytes: ByteArray): Map<String, String> {
        val result = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val content = readLimited(zip, MAX_ENTRY_BYTES)
                    result[entry.name] = content.decodeToString()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return result
    }

    private fun readLimited(input: ZipInputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            require(total <= maxBytes) { "备份文件过大或已损坏" }
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    @Serializable
    private data class ManifestDto(
        @SerialName("schema_version") val schemaVersion: Int,
        @SerialName("created_at") val createdAt: String,
        val encryption: String? = null,
    )

    @Serializable
    private data class FavoriteDto(
        @SerialName("full_name") val fullName: String,
        @SerialName("favorite_at") val favoriteAt: Long,
    )

    @Serializable
    private data class NoteDto(
        @SerialName("full_name") val fullName: String,
        val text: String,
        val tags: String,
        @SerialName("updated_at") val updatedAt: Long,
    )

    @Serializable
    private data class SettingsDto(
        @SerialName("theme_mode") val themeMode: String,
        @SerialName("focus_keywords") val focusKeywords: String,
        @SerialName("last_successful_sync") val lastSuccessfulSync: Long?,
    )

    private companion object {
        const val SCHEMA_VERSION = 1
        const val MAX_ENTRY_BYTES = 10 * 1024 * 1024
        const val MANIFEST_FILE = "manifest.json"
        const val FAVORITES_FILE = "favorites.json"
        const val NOTES_FILE = "notes.json"
        const val SETTINGS_FILE = "settings.json"
    }
}
