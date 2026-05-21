package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// Entities

@Entity(tableName = "bookmarks")
data class Bookmark(
    @PrimaryKey val id: String, // Unique identifier e.g., "English_Class12_Math_Chapter1"
    val category: String,       // "Books", "Solutions", "Notes", "Videos", "Papers"
    val medium: String,         // "Gujarati" or "English"
    val className: String,      // "Class 12", "Class 10", etc.
    val subjectName: String,    // "Mathematics", "Physics", etc.
    val itemName: String,       // Title, e.g., "Chapter 1: Relations"
    val extraInfo: String = "", // E.g., paper year or file path
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "feedback")
data class Feedback(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val rating: Int,
    val reviewerName: String,
    val comment: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "settings")
data class Setting(
    @PrimaryKey val key: String,
    val value: String
)

// DAO

@Dao
interface StudyDao {
    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY savedAt DESC")
    fun getAllBookmarks(): Flow<List<Bookmark>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: Bookmark)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE id = :id LIMIT 1)")
    fun idExists(id: String): Flow<Boolean>

    // Feedback
    @Query("SELECT * FROM feedback ORDER BY timestamp DESC")
    fun getAllFeedback(): Flow<List<Feedback>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeedback(feedback: Feedback)

    // Settings
    @Query("SELECT value FROM settings WHERE `key` = :key LIMIT 1")
    suspend fun getSetting(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSetting(setting: Setting)

    // Custom Syllabus Items
    @Query("SELECT * FROM custom_items")
    fun getAllCustomItems(): Flow<List<CustomSyllabusItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomItem(item: CustomSyllabusItem)

    @Query("DELETE FROM custom_items WHERE id = :id")
    suspend fun deleteCustomItem(id: String)
}

@Entity(tableName = "custom_items")
data class CustomSyllabusItem(
    @PrimaryKey val id: String,
    val title: String,
    val size: String,
    val pages: Int,
    val category: String, // "Books", "Solutions", "Notes", "Videos", "Papers"
    val extraDescription: String = "",
    val downloadPath: String = "",
    val medium: String, // "English" or "Gujarati"
    val classNum: Int,
    val subjectId: String
)
