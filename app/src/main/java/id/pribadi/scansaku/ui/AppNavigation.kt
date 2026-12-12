package id.pribadi.scansaku.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import id.pribadi.scansaku.R
import id.pribadi.scansaku.ui.camera.CameraScreen
import id.pribadi.scansaku.ui.common.ConfirmDialog
import id.pribadi.scansaku.ui.common.ImportSheet
import id.pribadi.scansaku.ui.common.ImportingDialog
import id.pribadi.scansaku.ui.common.MessageDialog
import id.pribadi.scansaku.ui.common.MainTab
import id.pribadi.scansaku.ui.common.mergeAction
import id.pribadi.scansaku.ui.common.movesFor
import id.pribadi.scansaku.ui.files.AllDocumentsScreen
import id.pribadi.scansaku.ui.files.AllFoldersScreen
import id.pribadi.scansaku.ui.files.FilesScreen
import id.pribadi.scansaku.ui.files.FolderScreen
import id.pribadi.scansaku.ui.files.MergeScreen
import id.pribadi.scansaku.ui.corners.CornersScreen
import id.pribadi.scansaku.ui.detail.DetailScreen
import id.pribadi.scansaku.ui.edit.EditScreen
import id.pribadi.scansaku.ui.home.HomeScreen
import id.pribadi.scansaku.ui.home.HomeViewModel
import id.pribadi.scansaku.ui.settings.SettingsScreen
import id.pribadi.scansaku.convert.Converters
import id.pribadi.scansaku.ui.tools.ConvertScreen
import id.pribadi.scansaku.ui.tools.VerifyScreen
import id.pribadi.scansaku.ui.tools.ConvertViewModel
import id.pribadi.scansaku.ui.tools.Tool
import id.pribadi.scansaku.ui.tools.ToolsScreen

private fun AnimatedContentTransitionScope<NavBackStackEntry>.betweenTabs() =
    initialState.destination.route in Routes.TABS && targetState.destination.route in Routes.TABS

/** Every screen of the app. Screens not built yet show a placeholder. */
object Routes {
    const val HOME = "home"
    const val FILES = "files"
    const val TOOLS = "tools"
    const val CONVERT = "convert/{tool}"
    const val SETTINGS = "settings"
    const val CAMERA = "camera"
    const val CORNERS = "corners"

    /** Editing a new scan, before it is saved. */
    const val EDIT = "edit"

    const val ALL_FOLDERS = "folders"
    const val ALL_DOCUMENTS = "documents"
    const val FOLDER_ID = "folderId"
    const val FOLDER = "folder/{$FOLDER_ID}"
    fun folder(folderId: String) = "folder/$folderId"

    /** The screens of the bottom menu. */
    val TABS = setOf(HOME, FILES, TOOLS, SETTINGS)

    const val DOCUMENT_ID = "documentId"
    const val DETAIL = "detail/{$DOCUMENT_ID}"
    const val EDIT_DOCUMENT = "edit/{$DOCUMENT_ID}"

    const val MERGE = "merge/{$DOCUMENT_ID}"

    fun merge(documentId: String) = "merge/$documentId"
    fun detail(documentId: String) = "detail/$documentId"
    fun editDocument(documentId: String) = "edit/$documentId"
}

@Composable
fun AppNavigation(navController: NavHostController = rememberNavController()) {
    // Created outside NavHost so all screens share them.
    val scan: ScanViewModel = viewModel()
    val library: HomeViewModel = viewModel()
    val convertModel: ConvertViewModel = viewModel()
    val imports: ImportViewModel = viewModel()

    fun openCamera() = navController.navigate(Routes.CAMERA) { popUpTo(Routes.HOME) }
    fun openCorners() = navController.navigate(Routes.CORNERS)
    fun goHome() {
        navController.popBackStack(Routes.HOME, inclusive = false)
    }

    fun openTab(tab: MainTab) {
        val route = when (tab) {
            MainTab.HOME -> Routes.HOME
            MainTab.FILES -> Routes.FILES
            MainTab.TOOLS -> Routes.TOOLS
            MainTab.SETTINGS -> Routes.SETTINGS
        }
        navController.navigate(route) {
            popUpTo(Routes.HOME)
            launchSingleTop = true
        }
    }

    // The pickers live here so their answer arrives whichever screen opened them.
    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) {
        scan.importPhotos(it, ::openCorners)
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { files ->
        imports.import(files) { document ->
            if (document == null) {
                // Only files kept as they are: they wait in the File tab.
                library.refreshItems()
                openTab(MainTab.FILES)
            } else {
                library.add(document)
                library.refreshItems()
                scan.startFor(null)
                navController.navigate(Routes.detail(document.id)) { popUpTo(Routes.HOME) }
            }
        }
    }
    fun pickFromGallery() = galleryPicker.launch(
        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
    )
    fun pickFiles(targetDocumentId: String?) {
        imports.target = targetDocumentId
        filePicker.launch(
            arrayOf(
                "image/jpeg", "image/png", "application/pdf",
                "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.ms-powerpoint", "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                "text/csv", "text/markdown", "text/plain", "application/octet-stream",
            ),
        )
    }

    // Set while the "Impor file" sheet is open; true if it offers the camera too.
    var importSheet by rememberSaveable { mutableStateOf(false) }
    if (importSheet) {
        ImportSheet(
            onCamera = {
                scan.startFor(null)
                openCamera()
            },
            onGallery = {
                scan.startFor(null)
                pickFromGallery()
            },
            onStorage = { pickFiles(null) },
            onDismiss = { importSheet = false },
        )
    }
    (imports.page ?: scan.importing)?.let {
        ImportingDialog(stringResource(R.string.importing, it))
    }
    (imports.error ?: scan.importError)?.let {
        MessageDialog(stringResource(it)) {
            imports.clearError()
            scan.clearImportError()
        }
    }

    // Any document menu can ask for merging.
    LaunchedEffect(library.mergeRequest) {
        library.mergeRequest?.let {
            library.mergeRequest = null
            navController.navigate(Routes.merge(it))
        }
    }

    // Screens slide over each other without fading: two half-visible screens look like ghosts.
    val slide = tween<IntOffset>(280, easing = FastOutSlowInEasing)
    val follow = tween<IntOffset>(280, easing = LinearEasing)
    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        // Switching tabs is not going deeper, so it does not slide.
        enterTransition = { if (betweenTabs()) EnterTransition.None else slideInHorizontally(slide) { it } },
        exitTransition = { if (betweenTabs()) ExitTransition.None else slideOutHorizontally(slide) { -it / 4 } },
        popEnterTransition = {
            if (betweenTabs()) EnterTransition.None else slideInHorizontally(slide) { -it / 4 }
        },
        popExitTransition = { if (betweenTabs()) ExitTransition.None else slideOutHorizontally(slide) { it } },
        // Going back by swiping has its own settings, which by default shrink the screen away.
        // Here it slides out to the right, following the finger.
        predictivePopEnterTransition = {
            if (betweenTabs()) EnterTransition.None else slideInHorizontally(follow) { -it / 4 }
        },
        predictivePopExitTransition = {
            if (betweenTabs()) ExitTransition.None else slideOutHorizontally(follow) { it }
        },
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                scan = scan,
                library = library,
                onScan = {
                    scan.startFor(null)
                    openCamera()
                },
                onResume = ::openCorners,
                onOpen = { navController.navigate(Routes.detail(it.id)) },
                onTab = ::openTab,
                onImport = { importSheet = true },
            )
        }
        composable(Routes.FILES) {
            // Unsaved photos must not get mixed into what is imported now.
            var askDiscard by rememberSaveable { mutableStateOf(false) }
            FilesScreen(
                library = library,
                onTab = ::openTab,
                onImport = { if (scan.pageCount > 0) askDiscard = true else importSheet = true },
                onOpenDocument = { navController.navigate(Routes.detail(it.id)) },
                onOpenFolder = { navController.navigate(Routes.folder(it.id)) },
                onAllFolders = { navController.navigate(Routes.ALL_FOLDERS) },
                onAllDocuments = { navController.navigate(Routes.ALL_DOCUMENTS) },
            )
            if (askDiscard) {
                ConfirmDialog(
                    title = stringResource(R.string.discard_photos_title, scan.photoCount),
                    text = stringResource(R.string.discard_photos_text),
                    confirmLabel = stringResource(R.string.discard),
                    dismissLabel = stringResource(R.string.cancel),
                    onConfirm = {
                        askDiscard = false
                        scan.discard()
                        importSheet = true
                    },
                    onDismiss = { askDiscard = false },
                )
            }
        }
        composable(Routes.ALL_FOLDERS) {
            AllFoldersScreen(
                library = library,
                onBack = { navController.popBackStack() },
                onOpen = { navController.navigate(Routes.folder(it.id)) },
            )
        }
        composable(Routes.ALL_DOCUMENTS) {
            AllDocumentsScreen(
                library = library,
                onBack = { navController.popBackStack() },
                onOpen = { navController.navigate(Routes.detail(it.id)) },
            )
        }
        composable(Routes.FOLDER) { entry ->
            val id = entry.arguments?.getString(Routes.FOLDER_ID).orEmpty()
            val folder = library.folders.find { it.id == id }
            if (folder != null) {
                FolderScreen(
                    folder = folder,
                    library = library,
                    onBack = { navController.popBackStack() },
                    onOpen = { navController.navigate(Routes.detail(it.id)) },
                )
            } else {
                // Just deleted.
                LaunchedEffect(Unit) {
                    if (navController.currentBackStackEntry == entry) navController.popBackStack()
                }
            }
        }
        composable(Routes.TOOLS) {
            ToolsScreen(
                ::openTab,
                available = Converters.byTool.keys + Tool.VERIFY_SIGNATURE,
                onOpen = { navController.navigate("convert/${it.name}") },
            )
        }
        composable(Routes.CONVERT) { entry ->
            val tool = Tool.entries.find { it.name == entry.arguments?.getString("tool") }
            if (tool == Tool.VERIFY_SIGNATURE) {
                VerifyScreen(androidx.lifecycle.viewmodel.compose.viewModel(), androidx.lifecycle.viewmodel.compose.viewModel(), onBack = { navController.popBackStack() })
            } else if (tool != null) ConvertScreen(tool, convertModel, onBack = { navController.popBackStack() }, onShowFiles = { openTab(MainTab.FILES) })
        }
        composable(Routes.SETTINGS) { SettingsScreen(::openTab) }
        composable(Routes.MERGE) { entry ->
            MergeScreen(
                library = library,
                firstId = entry.arguments?.getString(Routes.DOCUMENT_ID).orEmpty(),
                onBack = { navController.popBackStack() },
                onMerged = { navController.navigate(Routes.detail(it.id)) { popUpTo(Routes.HOME) } },
            )
        }
        composable(Routes.CAMERA) {
            CameraScreen(
                scan = scan,
                onReviewCorners = ::openCorners,
                onClose = ::goHome,
                onGallery = ::pickFromGallery,
                onImportFile = { pickFiles(scan.currentTarget) },
            )
        }
        composable(Routes.CORNERS) {
            CornersScreen(
                scan = scan,
                onRetake = ::openCamera,
                onContinue = { navController.navigate(Routes.EDIT) },
                onBack = { navController.popBackStack() },
                onAddPhoto = {
                    scan.addMore()
                    openCamera()
                },
            )
        }
        composable(Routes.EDIT) {
            EditScreen(
                pages = scan.draft?.pages.orEmpty(),
                fileOf = scan::file,
                document = null,
                saving = scan.busy,
                error = scan.error,
                onChange = scan::updatePages,
                onDeletePage = {},
                onDone = {
                    scan.save { saved ->
                        library.add(saved)
                        navController.navigate(Routes.detail(saved.id)) { popUpTo(Routes.HOME) }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.DETAIL) { entry ->
            val id = entry.arguments?.getString(Routes.DOCUMENT_ID).orEmpty()
            val document = library.document(id)
            // Set when adding a page would throw away photos meant for something else.
            var askDiscard by rememberSaveable { mutableStateOf(false) }

            fun addPage() {
                scan.startFor(id)
                openCamera()
            }

            if (document != null) {
                DetailScreen(
                    document = document,
                    fileOf = library.fileOf(id),
                    textOf = library.textOf(id),
                    error = library.error,
                    folderName = library.folderOf(document)?.name,
                    moves = library.movesFor(id),
                    onMerge = library.mergeAction(id),
                    // Back to wherever the document was opened from.
                    onBack = { navController.popBackStack() },
                    onRename = { library.rename(id, it) },
                    onDelete = { library.delete(id) },
                    onDeletePages = { library.deletePages(id, it) },
                    onReorder = { library.reorder(id, it) },
                    onAddPage = {
                        if (scan.pageCount > 0 && scan.draftTarget != id) askDiscard = true else addPage()
                    },
                    onEdit = {
                        library.editSelection = it
                        navController.navigate(Routes.editDocument(id))
                    },
                )
            } else {
                // The list is still being read, or the document was just deleted.
                LaunchedEffect(library.documents) {
                    if (library.documents != null && navController.currentBackStackEntry == entry) {
                        navController.popBackStack()
                    }
                }
            }

            if (askDiscard) {
                ConfirmDialog(
                    title = stringResource(R.string.discard_photos_title, scan.photoCount),
                    text = stringResource(R.string.discard_photos_text),
                    confirmLabel = stringResource(R.string.discard),
                    dismissLabel = stringResource(R.string.cancel),
                    onConfirm = {
                        askDiscard = false
                        scan.discard()
                        addPage()
                    },
                    onDismiss = { askDiscard = false },
                )
            }
        }
        composable(Routes.EDIT_DOCUMENT) { entry ->
            val id = entry.arguments?.getString(Routes.DOCUMENT_ID).orEmpty()
            val selection = library.editSelection
            val document = library.document(id)
            val pages = document?.pages.orEmpty()
                .filter { selection == null || it.id in selection }
            EditScreen(
                pages = pages,
                fileOf = library.fileOf(id),
                document = document,
                saving = false,
                error = library.error,
                textOf = library.textOf(id),
                onChange = { library.updatePages(id, it) },
                onDeletePage = { page ->
                    if (document?.pages?.size == 1) {
                        library.delete(id)
                        navController.popBackStack(Routes.DETAIL, inclusive = true)
                    } else {
                        library.deletePages(id, setOf(page.id))
                        if (pages.size == 1) navController.popBackStack()
                    }
                },
                // Changes to a saved document are already written.
                onDone = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
            )
        }
    }
}
