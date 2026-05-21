package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class Screen {
    object Dashboard : Screen()
    object Bookmarks : Screen()
    object AdminPanel : Screen()
    data class ClassSelection(val category: String, val medium: String) : Screen()
    data class SubjectSelection(val category: String, val medium: String, val classNum: Int) : Screen()
    data class ResourceList(val category: String, val medium: String, val classNum: Int, val subjectId: String) : Screen()
    data class PdfReader(val item: SyllabusItem, val category: String, val medium: String, val classNum: Int, val subjectId: String) : Screen()
    data class VideoPlayer(val item: SyllabusItem, val category: String, val medium: String, val classNum: Int, val subjectId: String) : Screen()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        // PLAY STORE SUBMISSION SAFETY / APK SEPARATION:
        // Set to `false` for Student Play Store Release (Hides/Disables any secret entry to the Admin Panel).
        // Set to `true` to build your administrative companion GSEB Content Coordinator app.
        const val IS_ADMIN_BUILD = false
    }

    private val studyDao = AppDatabase.getDatabase(application).studyDao()
    private val repository = StudyRepository(studyDao)

    // Navigation Backstack
    private val _backstack = MutableStateFlow<List<Screen>>(listOf(Screen.Dashboard))
    val currentScreen: StateFlow<Screen> = _backstack
        .map { it.lastOrNull() ?: Screen.Dashboard }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Screen.Dashboard)

    val backstackSize: StateFlow<Int> = _backstack
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1)

    // Dark Mode setting (persisted)
    private val _isDarkTheme = MutableStateFlow(false)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    // Bookmarks and Feedbacks from Room
    val bookmarks: StateFlow<List<Bookmark>> = repository.allBookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val feedbacks: StateFlow<List<Feedback>> = repository.allFeedback
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Custom Syllabus items from local database
    val customItems: StateFlow<List<CustomSyllabusItem>> = repository.allCustomItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Dynamic Firebase configurations
    val firebaseProjectId = MutableStateFlow("")
    val firebaseDatabaseId = MutableStateFlow("")
    val firebaseApiKey = MutableStateFlow("")
    val firebaseCollection = MutableStateFlow("study_materials")

    // Simulating Download states in a map (itemId -> Progress Int)
    private val _downloadProgresses = MutableStateFlow<Map<String, Int>>(emptyMap())
    val downloadProgresses: StateFlow<Map<String, Int>> = _downloadProgresses.asStateFlow()

    // Downloaded items set
    private val _downloadedItems = MutableStateFlow<Set<String>>(emptySet())
    val downloadedItems: StateFlow<Set<String>> = _downloadedItems.asStateFlow()

    // Active drawer state
    private val _isDrawerOpen = MutableStateFlow(false)
    val isDrawerOpen: StateFlow<Boolean> = _isDrawerOpen.asStateFlow()

    // Secure Administrative Access Control
    val isAdminUnlocked = MutableStateFlow(false)
    val adminPasscode = MutableStateFlow("9988")

    init {
        viewModelScope.launch {
            // Load theme settings from Room
            _isDarkTheme.value = repository.getDarkThemeEnabled()
            // Load dynamic Firebase configurations from DB, defaulting to the custom GSEB Firebase configurations
            firebaseProjectId.value = repository.getSetting("firebase_project_id", "gseb-b72b4")
            firebaseDatabaseId.value = repository.getSetting("firebase_database_id", "https://gseb-b72b4-default-rtdb.firebaseio.com")
            firebaseApiKey.value = repository.getSetting("firebase_api_key", "AIzaSyBNLUNSV_BBbo4VluVcrQZFYI1Iqhy2eUU")
            firebaseCollection.value = repository.getSetting("firebase_collection_name", "study_materials")
            
            // Load custom admin passcode (Default to 9988)
            adminPasscode.value = repository.getSetting("admin_passcode", "9988")
        }
    }

    fun saveAdminPasscode(newPasscode: String) {
        viewModelScope.launch {
            repository.saveSetting("admin_passcode", newPasscode)
            adminPasscode.value = newPasscode
        }
    }

    fun lockAdminMode() {
        isAdminUnlocked.value = false
        resetToDashboard()
    }

    // Navigation Methods
    fun navigateTo(screen: Screen) {
        val current = _backstack.value.toMutableList()
        current.add(screen)
        _backstack.value = current
    }

    fun navigateBack(): Boolean {
        val current = _backstack.value.toMutableList()
        if (current.size > 1) {
            current.removeAt(current.size - 1)
            _backstack.value = current
            return true // Had backstack to handle
        }
        return false // Exiting/nothing to pop
    }

    fun resetToDashboard() {
        _backstack.value = listOf(Screen.Dashboard)
    }

    // Settings & Theme
    fun toggleDarkTheme() {
        val nextVal = !_isDarkTheme.value
        _isDarkTheme.value = nextVal
        viewModelScope.launch {
            repository.setDarkThemeEnabled(nextVal)
        }
    }

    // Bookmarks
    fun toggleBookmark(
        category: String,
        medium: String,
        className: String,
        subjectName: String,
        item: SyllabusItem
    ) {
        viewModelScope.launch {
            val keyId = "${medium}_${className.replace(" ", "")}_${subjectName}_${category}_${item.id}"
            val exists = bookmarks.value.any { it.id == keyId }
            if (exists) {
                repository.removeBookmark(keyId)
            } else {
                repository.addBookmark(
                    Bookmark(
                        id = keyId,
                        category = category,
                        medium = medium,
                        className = className,
                        subjectName = subjectName,
                        itemName = item.title,
                        extraInfo = if (category == "Papers") item.extraDescription else item.size
                    )
                )
            }
        }
    }

    fun isBookmarked(
        category: String,
        medium: String,
        className: String,
        subjectName: String,
        item: SyllabusItem
    ): Flow<Boolean> {
        val keyId = "${medium}_${className.replace(" ", "")}_${subjectName}_${category}_${item.id}"
        return bookmarks.map { list -> list.any { it.id == keyId } }
    }

    // Feedbacks
    fun submitFeedback(reviewer: String, comment: String, rating: Int) {
        viewModelScope.launch {
            repository.addFeedback(
                Feedback(
                    reviewerName = reviewer.ifBlank { "GSEB Learner" },
                    comment = comment.ifBlank { "Excellent study companion app!" },
                    rating = rating
                )
            )
        }
    }

    // Simulated download action
    fun performSimulatedDownload(itemId: String) {
        if (_downloadProgresses.value.containsKey(itemId) || _downloadedItems.value.contains(itemId)) return

        viewModelScope.launch {
            var progress = 0
            while (progress <= 100) {
                _downloadProgresses.update { it + (itemId to progress) }
                delay(40) // Faster delay for polished responsiveness
                progress += (8..15).random()
            }
            _downloadProgresses.update { it + (itemId to 100) }
            delay(100)
            _downloadedItems.update { it + itemId }
            _downloadProgresses.update { it - itemId } // Clear progress representation
        }
    }

    fun openDrawer() {
        _isDrawerOpen.value = true
    }

    fun closeDrawer() {
        _isDrawerOpen.value = false
    }

    // Custom Syllabus Item Operations
    fun addCustomItem(item: CustomSyllabusItem) {
        viewModelScope.launch {
            repository.addCustomItem(item)
        }
    }

    fun deleteCustomItem(id: String) {
        viewModelScope.launch {
            repository.removeCustomItem(id)
        }
    }

    // Config Firebase parameters
    fun saveFirebaseConfig(projectId: String, databaseId: String, apiKey: String, collectionName: String) {
        viewModelScope.launch {
            repository.saveSetting("firebase_project_id", projectId)
            repository.saveSetting("firebase_database_id", databaseId)
            repository.saveSetting("firebase_api_key", apiKey)
            repository.saveSetting("firebase_collection_name", collectionName)
            
            firebaseProjectId.value = projectId
            firebaseDatabaseId.value = databaseId
            firebaseApiKey.value = apiKey
            firebaseCollection.value = collectionName
            
            // Invalidate current dynamic instances to rebuild on next request
            dynamicFirestore = null
        }
    }

    // Dynamic Firebase initialization without google-services.json
    private var dynamicFirestore: com.google.firebase.firestore.FirebaseFirestore? = null

    private fun getDynamicFirestore(): com.google.firebase.firestore.FirebaseFirestore? {
        if (dynamicFirestore != null) return dynamicFirestore
        val projectId = firebaseProjectId.value.trim()
        if (projectId.isEmpty()) return null

        try {
            val appName = "DynamicGsebApp_${projectId.hashCode()}"
            val existingApps = com.google.firebase.FirebaseApp.getApps(getApplication())
            val app = existingApps.find { it.name == appName } ?: run {
                val resolvedAppId = if (projectId == "gseb-b72b4") {
                    "1:117319462828:web:a6881d0e095efe287dd409"
                } else {
                    "1:1234567890:android:gsebdynamic"
                }
                val builder = com.google.firebase.FirebaseOptions.Builder()
                    .setProjectId(projectId)
                    .setApplicationId(resolvedAppId)
                    .setApiKey(firebaseApiKey.value.ifBlank { "AIzaSyBNLUNSV_BBbo4VluVcrQZFYI1Iqhy2eUU" })
                
                val dbUrl = firebaseDatabaseId.value.trim()
                if (dbUrl.isNotEmpty()) {
                    builder.setDatabaseUrl(dbUrl)
                }

                com.google.firebase.FirebaseApp.initializeApp(getApplication(), builder.build(), appName)
            }
            dynamicFirestore = com.google.firebase.firestore.FirebaseFirestore.getInstance(app)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return dynamicFirestore
    }

    // Import/Sync content FROM cloud Firestore into Local Room DB
    fun syncFromFirestore(onSuccess: (count: Int) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val db = getDynamicFirestore()
            if (db == null) {
                onError("Please configure and save a valid Firebase Project ID first.")
                return@launch
            }
            val collectionName = firebaseCollection.value.ifBlank { "study_materials" }
            db.collection(collectionName).get()
                .addOnSuccessListener { result ->
                    viewModelScope.launch {
                        var importedCount = 0
                        for (doc in result.documents) {
                            val id = doc.id
                            val title = doc.getString("title") ?: doc.getString("name") ?: continue
                            val size = doc.getString("size") ?: "1.5 MB"
                            val pages = doc.getLong("pages")?.toInt() ?: doc.getString("pages")?.toIntOrNull() ?: 10
                            val category = doc.getString("category") ?: "Books"
                            val extraDescription = doc.getString("extraDescription") ?: doc.getString("description") ?: ""
                            val downloadPath = doc.getString("downloadPath") ?: doc.getString("downloadUrl") ?: doc.getString("url") ?: ""
                            val medium = doc.getString("medium") ?: "English"
                            val classNum = doc.getLong("classNum")?.toInt() ?: doc.getString("classNum")?.toIntOrNull() ?: 12
                            val subjectId = doc.getString("subjectId") ?: doc.getString("subject") ?: "math"

                            val item = CustomSyllabusItem(
                                id = id,
                                title = title,
                                size = size,
                                pages = pages,
                                category = category,
                                extraDescription = extraDescription,
                                downloadPath = downloadPath,
                                medium = medium,
                                classNum = classNum,
                                subjectId = subjectId
                            )
                            repository.addCustomItem(item)
                            importedCount++
                        }
                        onSuccess(importedCount)
                    }
                }
                .addOnFailureListener { exception ->
                    onError(exception.localizedMessage ?: "Failed to connect to Firestore. Check your Project ID and security rules.")
                }
        }
    }

    // Export/Push local custom contents TO cloud Firestore
    fun syncToFirestore(onSuccess: (count: Int) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            val db = getDynamicFirestore()
            if (db == null) {
                onError("Please configure and save a valid Firebase Project ID first.")
                return@launch
            }
            val collectionName = firebaseCollection.value.ifBlank { "study_materials" }
            val itemsToUpload = customItems.value
            if (itemsToUpload.isEmpty()) {
                onError("There are no custom items created locally to export.")
                return@launch
            }

            var uploadSuccessCount = 0
            var hasErrorOccurred = false

            for (item in itemsToUpload) {
                val docData = hashMapOf(
                    "title" to item.title,
                    "size" to item.size,
                    "pages" to item.pages,
                    "category" to item.category,
                    "extraDescription" to item.extraDescription,
                    "downloadPath" to item.downloadPath,
                    "medium" to item.medium,
                    "classNum" to item.classNum,
                    "subjectId" to item.subjectId
                )

                db.collection(collectionName).document(item.id).set(docData)
                    .addOnSuccessListener {
                        uploadSuccessCount++
                        if (uploadSuccessCount == itemsToUpload.size && !hasErrorOccurred) {
                            onSuccess(uploadSuccessCount)
                        }
                    }
                    .addOnFailureListener { exception ->
                        if (!hasErrorOccurred) {
                            hasErrorOccurred = true
                            onError(exception.localizedMessage ?: "Failed to export some items. Check security rules.")
                        }
                    }
            }
        }
    }
}
