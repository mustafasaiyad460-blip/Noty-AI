package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ArtStyle
import com.example.data.model.AspectRatioOption
import com.example.data.model.ComicPanel
import com.example.data.model.ContentMode
import com.example.data.model.DEFAULT_NEGATIVE_PROMPT
import com.example.data.model.DialogueLanguage
import com.example.data.model.PanelStatus
import com.example.data.model.SavedProjectSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "comic_projects")
data class ComicProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val storyIdea: String,
    val characterDna: String,
    val artStyleName: String,
    val languageName: String,
    val contentModeName: String,
    val aspectRatioName: String,
    val panelCount: Int,
    val readyCount: Int,
    val panelsJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface ComicProjectDao {
    @Query("SELECT * FROM comic_projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ComicProjectEntity>>

    @Query("SELECT * FROM comic_projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ComicProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ComicProjectEntity): Long

    @Query("DELETE FROM comic_projects WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(entities = [ComicProjectEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun comicProjectDao(): ComicProjectDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "comic_studio.db"
                ).build().also { instance = it }
            }
        }
    }
}

data class LoadedProject(
    val id: Long,
    val title: String,
    val storyIdea: String,
    val characterDna: String,
    val artStyle: ArtStyle,
    val language: DialogueLanguage,
    val contentMode: ContentMode,
    val aspectRatio: AspectRatioOption,
    val panelCount: Int,
    val panels: List<ComicPanel>
)

class ComicRepository(private val dao: ComicProjectDao) {

    val savedProjects: Flow<List<SavedProjectSummary>> = dao.observeAll().map { list ->
        list.map { entity ->
            SavedProjectSummary(
                id = entity.id,
                title = entity.title,
                panelCount = entity.panelCount,
                readyCount = entity.readyCount,
                artStyle = runCatching { ArtStyle.valueOf(entity.artStyleName) }.getOrDefault(ArtStyle.ANIME),
                contentMode = runCatching { ContentMode.valueOf(entity.contentModeName) }.getOrDefault(ContentMode.SFW),
                updatedAt = entity.updatedAt
            )
        }
    }

    suspend fun saveProject(
        id: Long?,
        title: String,
        storyIdea: String,
        characterDna: String,
        artStyle: ArtStyle,
        language: DialogueLanguage,
        contentMode: ContentMode,
        aspectRatio: AspectRatioOption,
        panelCount: Int,
        panels: List<ComicPanel>
    ): Long {
        val ready = panels.count { !it.localImagePath.isNullOrBlank() && it.status == PanelStatus.DONE }
        val entity = ComicProjectEntity(
            id = id ?: 0L,
            title = title.trim().ifBlank { "Untitled Comic" },
            storyIdea = storyIdea,
            characterDna = characterDna,
            artStyleName = artStyle.name,
            languageName = language.name,
            contentModeName = contentMode.name,
            aspectRatioName = aspectRatio.name,
            panelCount = panelCount,
            readyCount = ready,
            panelsJson = encodePanels(panels),
            updatedAt = System.currentTimeMillis()
        )
        return dao.upsert(entity)
    }

    suspend fun loadProject(id: Long): LoadedProject? {
        val entity = dao.getById(id) ?: return null
        return LoadedProject(
            id = entity.id,
            title = entity.title,
            storyIdea = entity.storyIdea,
            characterDna = entity.characterDna,
            artStyle = runCatching { ArtStyle.valueOf(entity.artStyleName) }.getOrDefault(ArtStyle.ANIME),
            language = runCatching { DialogueLanguage.valueOf(entity.languageName) }.getOrDefault(DialogueLanguage.ENGLISH),
            contentMode = runCatching { ContentMode.valueOf(entity.contentModeName) }.getOrDefault(ContentMode.SFW),
            aspectRatio = runCatching { AspectRatioOption.valueOf(entity.aspectRatioName) }.getOrDefault(AspectRatioOption.PORTRAIT),
            panelCount = entity.panelCount,
            panels = decodePanels(entity.panelsJson)
        )
    }

    suspend fun deleteProject(id: Long) {
        dao.deleteById(id)
    }

    private fun encodePanels(panels: List<ComicPanel>): String {
        val array = JSONArray()
        panels.forEach { panel ->
            array.put(
                JSONObject().apply {
                    put("id", panel.id)
                    put("number", panel.number)
                    put("sceneSummary", panel.sceneSummary)
                    put("imagePrompt", panel.imagePrompt)
                    put("negativePrompt", panel.negativePrompt)
                    put("dialogue", panel.dialogue)
                    put("narration", panel.narration)
                    put("localImagePath", panel.localImagePath ?: "")
                    put("remoteImageUrl", panel.remoteImageUrl ?: "")
                    put("modelUsed", panel.modelUsed ?: "")
                    put(
                        "status",
                        if (!panel.localImagePath.isNullOrBlank()) PanelStatus.DONE.name else PanelStatus.IDLE.name
                    )
                }
            )
        }
        return array.toString()
    }

    private fun decodePanels(json: String): List<ComicPanel> {
        return runCatching {
            val array = JSONArray(json)
            val result = mutableListOf<ComicPanel>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val localPath = obj.optString("localImagePath", "").ifBlank { null }
                val hasLocalFile = localPath != null && java.io.File(localPath).exists()
                result.add(
                    ComicPanel(
                        id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                        number = obj.optInt("number", i + 1),
                        sceneSummary = obj.optString("sceneSummary", ""),
                        imagePrompt = obj.optString("imagePrompt", ""),
                        negativePrompt = obj.optString("negativePrompt", DEFAULT_NEGATIVE_PROMPT),
                        dialogue = obj.optString("dialogue", ""),
                        narration = obj.optString("narration", ""),
                        localImagePath = if (hasLocalFile) localPath else null,
                        remoteImageUrl = obj.optString("remoteImageUrl", "").ifBlank { null },
                        modelUsed = obj.optString("modelUsed", "").ifBlank { null },
                        status = if (hasLocalFile) PanelStatus.DONE else PanelStatus.IDLE
                    )
                )
            }
            result.sortedBy { it.number }
        }.getOrDefault(emptyList())
    }
}
