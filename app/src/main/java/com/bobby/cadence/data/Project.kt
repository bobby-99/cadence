package com.bobby.cadence.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * A project groups tasks. It is a name and a colour, nothing more.
 * A task belongs to at most one project, through [Task.projectUuid].
 * Archiving hides a project and its tasks from Home without deleting anything.
 */
@Entity(tableName = "projects")
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** same on every device; set in code when the project is created */
    val uuid: String = "",
    val name: String,
    /** ARGB */
    val color: Int,
    val archived: Boolean = false,
    /** minutes before a new dated task of this project to remind (0 = at the time); -1 = none */
    val defaultReminder: Int = -1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = 0L,
)

/** A step inside a task of a project. Plain tasks have none. */
@Entity(tableName = "subtasks")
data class Subtask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String = "",
    /** uuid of the task this belongs to */
    val parentUuid: String,
    val title: String,
    val done: Boolean = false,
    val position: Int = 0,
    val updatedAt: Long = 0L,
)

/** The colours offered for a project. */
val PROJECT_COLORS: List<Int> = listOf(
    0xFF3B82F6.toInt(), 0xFF22C55E.toInt(), 0xFFF2B04A.toInt(), 0xFFEF4444.toInt(),
    0xFFA855F7.toInt(), 0xFF06B6D4.toInt(), 0xFFEC4899.toInt(), 0xFF94A3B8.toInt(),
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Project>>

    @Query("SELECT * FROM projects")
    suspend fun getAll(): List<Project>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(p: Project): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(p: List<Project>)

    @Update
    suspend fun update(p: Project)

    @Query("DELETE FROM projects WHERE uuid = :uuid")
    suspend fun deleteByUuid(uuid: String)

    @Query("DELETE FROM projects")
    suspend fun deleteAll()
}

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks ORDER BY position, id")
    fun observeAll(): Flow<List<Subtask>>

    @Query("SELECT * FROM subtasks")
    suspend fun getAll(): List<Subtask>

    @Query("SELECT * FROM subtasks WHERE parentUuid = :parent ORDER BY position, id")
    suspend fun forParent(parent: String): List<Subtask>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(s: Subtask): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(s: List<Subtask>)

    @Update
    suspend fun update(s: Subtask)

    @Query("DELETE FROM subtasks WHERE uuid = :uuid")
    suspend fun deleteByUuid(uuid: String)

    @Query("DELETE FROM subtasks")
    suspend fun deleteAll()

    /** subtasks whose task no longer exists */
    @Query("SELECT * FROM subtasks WHERE parentUuid NOT IN (SELECT uuid FROM tasks)")
    suspend fun orphans(): List<Subtask>
}

/** A subtask as edited in the task editor. [uuid] is null for one that was just typed. */
data class SubDraft(val uuid: String?, val title: String, val done: Boolean = false)
