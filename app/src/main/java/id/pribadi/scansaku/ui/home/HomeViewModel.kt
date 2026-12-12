package id.pribadi.scansaku.ui.home

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.pribadi.scansaku.R
import id.pribadi.scansaku.data.Document
import id.pribadi.scansaku.data.DocumentRepository
import id.pribadi.scansaku.data.FileItem
import id.pribadi.scansaku.data.FileItemRepository
import id.pribadi.scansaku.data.Folder
import id.pribadi.scansaku.data.LibraryEntry
import id.pribadi.scansaku.data.libraryEntries
import id.pribadi.scansaku.data.FolderRepository
import id.pribadi.scansaku.data.Page
import id.pribadi.scansaku.data.matchesSearch
import id.pribadi.scansaku.ocr.MlKitOrientationProbe
import id.pribadi.scansaku.ocr.MlKitPageReader
import id.pribadi.scansaku.ocr.OrientationFixer
import id.pribadi.scansaku.ocr.PageTextStore
import id.pribadi.scansaku.ocr.TextReader
import id.pribadi.scansaku.ocr.TitleGuess
import id.pribadi.scansaku.render.ThumbnailCache
import id.pribadi.scansaku.storage.StorageAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** The saved documents and the changes made to them. */
class HomeViewModel(application: Application) : AndroidViewModel(application) {
    val thumbnails = ThumbnailCache(application.cacheDir)
    private val pageTexts = PageTextStore(application.filesDir)
    private val storage = StorageAccess(application).root
    private val repository =
        DocumentRepository(storage, thumbnails = thumbnails.directory, texts = pageTexts)
    private val textReader = TextReader(pageTexts, MlKitPageReader())
    private val orientation = OrientationFixer(MlKitOrientationProbe())

    /** Null until the first read has finished. */
    var documents by mutableStateOf<List<Document>?>(null)
        private set

    var error by mutableStateOf<Int?>(null)
        private set

    /** Newest first. */
    var folders by mutableStateOf<List<Folder>>(emptyList())
        private set

    private val folderRepository = FolderRepository(storage, repository)
    private val itemRepository = FileItemRepository(storage)

    /** Files made or copied by the tools, most recently changed first. */
    var items by mutableStateOf<List<FileItem>>(emptyList())
        private set

    /** Documents and files together; empty until the documents have been read. */
    val entries: List<LibraryEntry> get() = libraryEntries(documents.orEmpty(), items)

    /** Reads the files again, for example after a tool saved a result. */
    fun refreshItems() {
        viewModelScope.launch { items = withContext(Dispatchers.IO) { itemRepository.list() } }
    }

    /** The document whose menu asked for merging, until the merge screen has opened. */
    var mergeRequest by mutableStateOf<String?>(null)

    var merging by mutableStateOf(false)
        private set

    fun merge(ids: List<String>, name: String, onDone: (Document) -> Unit) {
        if (merging) return
        merging = true
        viewModelScope.launch {
            try {
                val merged = withContext(Dispatchers.IO) { repository.merge(ids, name) }
                add(merged)
                error = null
                onDone(merged)
            } catch (_: IOException) {
                error = R.string.error_save
            } finally {
                merging = false
            }
        }
    }

    fun clearError() {
        error = null
    }

    /** Pages chosen for editing, or null for all of them. */
    var editSelection by mutableStateOf<Set<String>?>(null)

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            folders = withContext(Dispatchers.IO) { folderRepository.list() }
            items = withContext(Dispatchers.IO) { itemRepository.list() }
            documents = withContext(Dispatchers.IO) { repository.list() }
            readText(documents.orEmpty())
        }
    }

    /** Reads the text of pages that need it, quietly in the background (also documents from before 1.5). */
    private fun readText(fresh: List<Document>) {
        viewModelScope.launch(Dispatchers.Default) {
            // New pages are first made upright if their text lies on its side or upside down (FR-067).
            val list = fresh.map { turnPages(it) }
            if (list != fresh) {
                val byId = list.associateBy { it.id }
                withContext(Dispatchers.Main) { documents = documents?.map { byId[it.id] ?: it } }
            }
            textReader.readAll(list, ::fileOf)
            // A document still carrying its date name gets the title of its first page (FR-066).
            val renamed = list.filter { it.nameIsDefault }.mapNotNull { document ->
                val title = TitleGuess.of(pageTexts.read(document.id, document.pages.first()))
                title?.let { runCatching { repository.nameFromTitle(document.id, it) }.getOrNull() }
            }
            val words = list.associate { document ->
                document.id to document.pages.joinToString(" ") { pageTexts.read(document.id, it)?.fullText.orEmpty() }
                    .replace('\n', ' ')
            }
            withContext(Dispatchers.Main) {
                searchable = searchable + words
                if (renamed.isNotEmpty()) {
                    val byId = renamed.associateBy { it.id }
                    documents = documents?.map { byId[it.id] ?: it }
                }
            }
        }
    }

    /** [document] with its unchecked pages turned upright where the text says so; saved when something changed. */
    private suspend fun turnPages(document: Document): Document {
        if (document.pages.all { it.orientationChecked }) return document
        val fixed = document.pages.map { orientation.fix(it, fileOf(document.id)) }
        val changed = fixed.filterIndexed { index, page -> page != document.pages[index] }
        if (changed.isEmpty()) return document
        return try {
            withContext(Dispatchers.IO) { repository.updatePages(document.id, changed) }
        } catch (_: IOException) {
            document
        }
    }

    /** Puts a new or changed document at the top without re-reading everything. */
    fun add(document: Document) {
        documents = listOf(document) + documents.orEmpty().filter { it.id != document.id }
        readText(listOf(document))
    }

    /** Page text of each document in one line, for searching by content. Filled in the background. */
    private var searchable by mutableStateOf<Map<String, String>>(emptyMap())

    /** Whether the search [query] finds [document] by its name or by the text of its pages. */
    fun matches(document: Document, query: String): Boolean =
        matchesSearch(document.name, searchable[document.id], query)

    fun document(id: String): Document? = documents?.find { it.id == id }

    fun textOf(documentId: String): (Page) -> id.pribadi.scansaku.ocr.PageText? = { pageTexts.read(documentId, it) }

    fun fileOf(documentId: String): (String) -> File = { repository.file(documentId, it) }

    fun updatePages(documentId: String, pages: List<Page>) = attempt {
        add(repository.updatePages(documentId, pages))
    }

    fun rename(documentId: String, name: String) = attempt {
        add(repository.rename(documentId, name))
    }

    fun reorder(documentId: String, pageIds: List<String>) = attempt {
        add(repository.reorder(documentId, pageIds))
    }

    fun deletePages(documentId: String, pageIds: Set<String>) = attempt {
        add(repository.deletePages(documentId, pageIds))
    }

    fun delete(documentId: String) = attempt {
        repository.delete(documentId)
        documents = documents.orEmpty().filter { it.id != documentId }
    }

    /** Null for a document outside any folder, also when its folder no longer exists. */
    fun folderOf(document: Document): Folder? = folders.find { it.id == document.folderId }

    fun documentsIn(folderId: String): List<Document> = documents.orEmpty().filter { it.folderId == folderId }

    /** Documents and files inside one folder. */
    fun entriesIn(folderId: String): List<LibraryEntry> = entries.filter { it.folderId == folderId }

    /** Whether the search [query] finds [entry]: a document by name or text, a file by name. */
    fun matches(entry: LibraryEntry, query: String): Boolean = when (entry) {
        is LibraryEntry.OfDocument -> matches(entry.document, query)
        is LibraryEntry.OfFile -> matchesSearch(entry.item.fileName, null, query)
    }

    fun contentOf(itemId: String): File = itemRepository.content(itemId)

    fun renameItem(itemId: String, name: String) = attempt {
        val renamed = itemRepository.rename(itemId, name)
        items = items.map { if (it.id == itemId) renamed else it }.sortedByDescending { it.updatedAt }
    }

    fun deleteItem(itemId: String) = attempt {
        itemRepository.delete(itemId)
        items = items.filter { it.id != itemId }
    }

    fun moveItem(itemId: String, folderId: String?) = attempt {
        itemRepository.setFolder(setOf(itemId), folderId)
        items = items.map { if (it.id == itemId) it.copy(folderId = folderId) else it }
    }

    /** Creates a folder and moves a file into it. */
    fun createFolderFor(itemId: String, name: String) = attempt {
        val folder = folderRepository.create(name)
        folders = folderRepository.list()
        moveItem(itemId, folder.id)
    }

    /** Creates a folder and, if given, moves a document into it. */
    fun createFolder(name: String, moveDocument: String? = null) = attempt {
        val folder = folderRepository.create(name)
        folders = folderRepository.list()
        if (moveDocument != null) move(setOf(moveDocument), folder.id)
    }

    fun renameFolder(folderId: String, name: String) = attempt {
        folderRepository.rename(folderId, name)
        folders = folderRepository.list()
    }

    fun deleteFolder(folderId: String) = attempt {
        folderRepository.delete(folderId)
        folders = folderRepository.list()
        itemRepository.removeFromFolder(folderId)
        items = items.map { if (it.folderId == folderId) it.copy(folderId = null) else it }
        documents = documents?.map { if (it.folderId == folderId) it.copy(folderId = null) else it }
    }

    fun moveToFolder(documentIds: Set<String>, folderId: String) = attempt {
        move(documentIds, folderId)
    }

    fun removeFromFolder(documentIds: Set<String>) = attempt {
        move(documentIds, null)
    }

    private fun move(documentIds: Set<String>, folderId: String?) {
        repository.setFolder(documentIds, folderId)
        documents = documents?.map { if (it.id in documentIds) it.copy(folderId = folderId) else it }
    }

    private inline fun attempt(change: () -> Unit) {
        error = try {
            change()
            null
        } catch (_: IOException) {
            R.string.error_save
        }
    }
}
