package com.example.data

import kotlinx.coroutines.flow.Flow

class StudyRepository(private val studyDao: StudyDao) {

    val allBookmarks: Flow<List<Bookmark>> = studyDao.getAllBookmarks()
    val allFeedback: Flow<List<Feedback>> = studyDao.getAllFeedback()
    val allCustomItems: Flow<List<CustomSyllabusItem>> = studyDao.getAllCustomItems()

    suspend fun addBookmark(bookmark: Bookmark) {
        studyDao.insertBookmark(bookmark)
    }

    suspend fun removeBookmark(id: String) {
        studyDao.deleteBookmarkById(id)
    }

    fun isBookmarked(id: String): Flow<Boolean> {
        return studyDao.idExists(id)
    }

    suspend fun addFeedback(feedback: Feedback) {
        studyDao.insertFeedback(feedback)
    }

    suspend fun getDarkThemeEnabled(): Boolean {
        val value = studyDao.getSetting("dark_theme")
        return value == "true"
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        studyDao.saveSetting(Setting("dark_theme", enabled.toString()))
    }

    suspend fun addCustomItem(item: CustomSyllabusItem) {
        studyDao.insertCustomItem(item)
    }

    suspend fun removeCustomItem(id: String) {
        studyDao.deleteCustomItem(id)
    }

    suspend fun getSetting(key: String, defaultValue: String): String {
        return studyDao.getSetting(key) ?: defaultValue
    }

    suspend fun saveSetting(key: String, value: String) {
        studyDao.saveSetting(Setting(key, value))
    }
}
