package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.DocVaultApp
import com.example.data.local.RecentDocumentEntity
import com.example.data.model.ArchiveEntryItem
import com.example.data.model.DocumentCategory
import com.example.data.model.DocumentMeta
import com.example.data.model.DocumentOpenResult
import com.example.data.model.OpenedDocument
import com.example.data.repository.ReaderPreferences
import com.example.engine.DocumentLoader
import com.example.engine.TextAndBookParsers
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class LibraryFilter(val label: String) {
    ALL("All"),
    PDF("PDF"),
    WORD("Word"),
    SLIDES("Slides"),
    SHEETS("Sheets"),
    TEXT("Text"),
    ARCHIVE("ZIP"),
    LOCKED("Locked"),
    STARRED("Starred"),
}

sealed interface PasswordPromptState {
    data class ForUri(
        val uri: Uri,
        val meta: DocumentMeta,
        val errorMessage: String? = null,
        val isUnlocking: Boolean = false,
    ) : PasswordPromptState

    data class ForZipEntry(
        val archiveDoc: OpenedDocument.ArchiveDoc,
        val entry: ArchiveEntryItem,
        val errorMessage: String? = null,
        val isUnlocking: Boolean = false,
    ) : PasswordPromptState
}

data class ReaderScreenState(
    val isLoading: Boolean = false,
    val loadingLabel: String = "Opening document…",
    val document: OpenedDocument? = null,
    val initialPage: Int = 0,
    val errorMessage: String? = null,
    val errorFileName: String? = null,
    val isArchiveChild: Boolean = false,
)

class DocVaultViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as DocVaultApp
    private val container = app.container
    private val recentRepo = container.recentDocsRepository
    private val prefsRepo = container.preferencesRepository
    private val loader = DocumentLoader(application, container.tempCacheDir)

    val preferences: StateFlow<ReaderPreferences> = prefsRepo.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReaderPreferences(),
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(LibraryFilter.ALL)
    val selectedFilter: StateFlow<LibraryFilter> = _selectedFilter.asStateFlow()

    private val _readerState = MutableStateFlow(ReaderScreenState())
    val readerState: StateFlow<ReaderScreenState> = _readerState.asStateFlow()

    private val _passwordPrompt = MutableStateFlow<PasswordPromptState?>(null)
    val passwordPrompt: StateFlow<PasswordPromptState?> = _passwordPrompt.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Keep parent archive doc so user can press back from an opened archive child document
    private var parentArchiveStack: ArrayDeque<OpenedDocument.ArchiveDoc> = ArrayDeque()

    val filteredRecents: StateFlow<List<RecentDocumentEntity>> = combine(
        recentRepo.recentDocuments,
        _searchQuery,
        _selectedFilter,
    ) { docs, query, filter ->
        val q = query.trim().lowercase()
        docs.filter { doc ->
            val matchesQuery = q.isEmpty() ||
                doc.displayName.lowercase().contains(q) ||
                doc.extension.lowercase().contains(q)
            val cat = runCatching { DocumentCategory.valueOf(doc.categoryName) }
                .getOrDefault(DocumentCategory.OTHER)
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.PDF -> cat == DocumentCategory.PDF
                LibraryFilter.WORD -> cat == DocumentCategory.WORD
                LibraryFilter.SLIDES -> cat == DocumentCategory.PRESENTATION
                LibraryFilter.SHEETS -> cat == DocumentCategory.SPREADSHEET
                LibraryFilter.TEXT -> cat in setOf(
                    DocumentCategory.TEXT, DocumentCategory.MARKDOWN,
                    DocumentCategory.CODE, DocumentCategory.HTML, DocumentCategory.EPUB,
                )
                LibraryFilter.ARCHIVE -> cat == DocumentCategory.ARCHIVE
                LibraryFilter.LOCKED -> doc.isEncrypted
                LibraryFilter.STARRED -> doc.isStarred
            }
            matchesQuery && matchesFilter
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val totalRecentCount: StateFlow<Int> = combine(recentRepo.recentDocuments) { arr ->
        arr[0].size
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val lockedCount: StateFlow<Int> = combine(recentRepo.recentDocuments) { arr ->
        arr[0].count { it.isEncrypted }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: LibraryFilter) {
        _selectedFilter.value = filter
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun openPickedUri(uri: Uri, takePersistable: Boolean = true) {
        if (takePersistable) {
            runCatching {
                app.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
        parentArchiveStack.clear()
        launchOpenUri(uri, password = null, fromPrompt = false)
    }

    fun openRecent(entity: RecentDocumentEntity) {
        parentArchiveStack.clear()
        val uri = Uri.parse(entity.uriString)
        launchOpenUri(uri, password = null, fromPrompt = false, resumePage = entity.lastPage)
    }

    private fun launchOpenUri(
        uri: Uri,
        password: String?,
        fromPrompt: Boolean,
        resumePage: Int = 0,
    ) {
        viewModelScope.launch {
            if (fromPrompt) {
                _passwordPrompt.update { current ->
                    if (current is PasswordPromptState.ForUri) current.copy(isUnlocking = true, errorMessage = null)
                    else current
                }
            } else {
                cleanupCurrentDocumentFile(keepArchiveStack = false)
                _readerState.value = ReaderScreenState(
                    isLoading = true,
                    loadingLabel = if (password != null) "Decrypting document…" else "Opening document…",
                )
            }

            when (val result = loader.openUri(uri, password)) {
                is DocumentOpenResult.Success -> {
                    _passwordPrompt.value = null
                    val doc = result.document
                    val totalPages = when (doc) {
                        is OpenedDocument.PdfDoc -> doc.pageCount
                        is OpenedDocument.PresentationDoc -> doc.slides.size
                        is OpenedDocument.SpreadsheetDoc -> doc.sheets.size
                        is OpenedDocument.EpubDoc -> doc.chapters.size
                        else -> 0
                    }
                    recentRepo.recordOpen(doc.meta, totalPages)
                    _readerState.value = ReaderScreenState(
                        isLoading = false,
                        document = doc,
                        initialPage = resumePage.coerceAtLeast(0),
                        isArchiveChild = parentArchiveStack.isNotEmpty(),
                    )
                }
                is DocumentOpenResult.PasswordRequired -> {
                    recentRepo.markEncrypted(result.meta.uriString, true)
                    _readerState.value = ReaderScreenState()
                    _passwordPrompt.value = PasswordPromptState.ForUri(
                        uri = uri,
                        meta = result.meta,
                        errorMessage = null,
                    )
                }
                is DocumentOpenResult.WrongPassword -> {
                    _passwordPrompt.value = PasswordPromptState.ForUri(
                        uri = uri,
                        meta = result.meta,
                        errorMessage = "Incorrect password. Please try again.",
                        isUnlocking = false,
                    )
                }
                is DocumentOpenResult.Error -> {
                    _passwordPrompt.value = null
                    _readerState.value = ReaderScreenState(
                        isLoading = false,
                        errorMessage = result.message,
                        errorFileName = result.meta?.displayName,
                    )
                }
            }
        }
    }

    fun openZipEntry(archiveDoc: OpenedDocument.ArchiveDoc, entry: ArchiveEntryItem, passwordOverride: String? = null) {
        if (entry.isDirectory) return
        val pwd = passwordOverride ?: archiveDoc.password
        viewModelScope.launch {
            if (passwordOverride != null) {
                _passwordPrompt.update { current ->
                    if (current is PasswordPromptState.ForZipEntry) current.copy(isUnlocking = true, errorMessage = null)
                    else current
                }
            }

            val extractRes = withContext(Dispatchers.IO) {
                TextAndBookParsers.extractZipEntry(
                    archiveFile = archiveDoc.archiveFile,
                    entryPath = entry.fullPath,
                    outputDir = container.tempCacheDir,
                    password = pwd,
                )
            }
            when (extractRes) {
                is TextAndBookParsers.ZipExtractResult.Extracted -> {
                    _passwordPrompt.value = null
                    parentArchiveStack.addLast(archiveDoc)
                    _readerState.value = ReaderScreenState(
                        isLoading = true,
                        loadingLabel = "Opening ${entry.name}…",
                        isArchiveChild = true,
                    )
                    when (val openRes = loader.openLocalFile(extractRes.file, entry.name, password = null)) {
                        is DocumentOpenResult.Success -> {
                            _readerState.value = ReaderScreenState(
                                isLoading = false,
                                document = openRes.document,
                                isArchiveChild = true,
                            )
                        }
                        is DocumentOpenResult.PasswordRequired -> {
                            _readerState.value = ReaderScreenState(document = archiveDoc)
                            parentArchiveStack.removeLastOrNull()
                            _passwordPrompt.value = PasswordPromptState.ForUri(
                                uri = Uri.fromFile(extractRes.file),
                                meta = openRes.meta,
                            )
                        }
                        is DocumentOpenResult.WrongPassword -> {
                            _readerState.value = ReaderScreenState(document = archiveDoc)
                            parentArchiveStack.removeLastOrNull()
                            _toastMessage.value = "Document inside ZIP requires a separate password."
                        }
                        is DocumentOpenResult.Error -> {
                            _readerState.value = ReaderScreenState(document = archiveDoc)
                            parentArchiveStack.removeLastOrNull()
                            _toastMessage.value = openRes.message
                        }
                    }
                }
                is TextAndBookParsers.ZipExtractResult.PasswordRequired -> {
                    _passwordPrompt.value = PasswordPromptState.ForZipEntry(
                        archiveDoc = archiveDoc,
                        entry = entry,
                        errorMessage = null,
                    )
                }
                is TextAndBookParsers.ZipExtractResult.WrongPassword -> {
                    _passwordPrompt.value = PasswordPromptState.ForZipEntry(
                        archiveDoc = archiveDoc,
                        entry = entry,
                        errorMessage = "Incorrect ZIP password. Please try again.",
                        isUnlocking = false,
                    )
                }
                is TextAndBookParsers.ZipExtractResult.Error -> {
                    _passwordPrompt.value = null
                    _toastMessage.value = extractRes.message
                }
            }
        }
    }

    fun submitPassword(password: String) {
        when (val prompt = _passwordPrompt.value) {
            is PasswordPromptState.ForUri -> {
                if (prompt.uri.scheme == "file") {
                    val file = File(prompt.uri.path ?: return)
                    viewModelScope.launch {
                        _passwordPrompt.value = prompt.copy(isUnlocking = true, errorMessage = null)
                        when (val res = loader.openLocalFile(file, prompt.meta.displayName, password)) {
                            is DocumentOpenResult.Success -> {
                                _passwordPrompt.value = null
                                _readerState.value = ReaderScreenState(document = res.document)
                            }
                            is DocumentOpenResult.WrongPassword -> {
                                _passwordPrompt.value = prompt.copy(
                                    isUnlocking = false,
                                    errorMessage = "Incorrect password. Please try again.",
                                )
                            }
                            is DocumentOpenResult.PasswordRequired -> {
                                _passwordPrompt.value = prompt.copy(isUnlocking = false)
                            }
                            is DocumentOpenResult.Error -> {
                                _passwordPrompt.value = null
                                _toastMessage.value = res.message
                            }
                        }
                    }
                } else {
                    launchOpenUri(prompt.uri, password = password, fromPrompt = true)
                }
            }
            is PasswordPromptState.ForZipEntry -> {
                openZipEntry(prompt.archiveDoc, prompt.entry, passwordOverride = password)
            }
            null -> Unit
        }
    }

    fun dismissPasswordPrompt() {
        _passwordPrompt.value = null
    }

    fun closeReader(): Boolean {
        val current = _readerState.value.document
        if (parentArchiveStack.isNotEmpty()) {
            // Return to parent ZIP archive browser
            if (current is OpenedDocument.PdfDoc) {
                runCatching { current.tempPdfFile.delete() }
            }
            val parent = parentArchiveStack.removeLast()
            _readerState.value = ReaderScreenState(
                document = parent,
                isArchiveChild = parentArchiveStack.isNotEmpty(),
            )
            return true // stayed inside reader (archive view)
        }
        cleanupCurrentDocumentFile(keepArchiveStack = false)
        _readerState.value = ReaderScreenState()
        return false // exited reader completely
    }

    fun updatePageProgress(uriString: String, page: Int, totalPages: Int) {
        if (uriString.startsWith("file://")) return
        viewModelScope.launch {
            recentRepo.updateProgress(uriString, page, totalPages)
        }
    }

    fun toggleStar(entity: RecentDocumentEntity) {
        viewModelScope.launch {
            recentRepo.toggleStar(entity.uriString, entity.isStarred)
        }
    }

    fun removeRecent(entity: RecentDocumentEntity) {
        viewModelScope.launch {
            recentRepo.remove(entity.uriString)
            _toastMessage.value = "Removed from recent list"
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setReaderFontSize(sp: Float) {
        viewModelScope.launch { prefsRepo.setReaderFontSize(sp) }
    }

    fun setPdfNightInvert(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setPdfNightInvert(enabled) }
    }

    fun setShowLineNumbers(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowLineNumbers(enabled) }
    }

    fun setWrapLines(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setWrapLines(enabled) }
    }

    fun clearTempCache() {
        viewModelScope.launch(Dispatchers.IO) {
            val freed = container.clearTempCache()
            val label = if (freed > 0) "Cleared ${formatBytes(freed)} of temp files" else "Temp cache is already clean"
            _toastMessage.value = label
        }
    }

    fun clearRecentHistory() {
        viewModelScope.launch {
            recentRepo.clearAll()
            _toastMessage.value = "Recent history cleared"
        }
    }

    private fun cleanupCurrentDocumentFile(keepArchiveStack: Boolean) {
        val current = _readerState.value.document
        if (current is OpenedDocument.PdfDoc) {
            runCatching { current.tempPdfFile.delete() }
        }
        if (current is OpenedDocument.ArchiveDoc && !keepArchiveStack) {
            runCatching { current.archiveFile.delete() }
        }
        if (!keepArchiveStack) {
            parentArchiveStack.forEach { runCatching { it.archiveFile.delete() } }
            parentArchiveStack.clear()
        }
    }

    override fun onCleared() {
        super.onCleared()
        cleanupCurrentDocumentFile(keepArchiveStack = false)
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var value = bytes.toDouble()
    var unitIdx = 0
    while (value >= 1024 && unitIdx < units.lastIndex) {
        value /= 1024.0
        unitIdx++
    }
    return if (unitIdx == 0) "${value.toLong()} B" else "%.1f %s".format(value, units[unitIdx])
}
