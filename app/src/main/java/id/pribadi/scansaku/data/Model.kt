package id.pribadi.scansaku.data

import kotlinx.serialization.Serializable

// Mirrors specs/001-doc-scanner/data-model.md.

/** A position as a fraction (0..1) of the width and height. */
@Serializable
data class Point(val x: Float, val y: Float)

/** One eraser stroke, in coordinates of the original photo. */
@Serializable
data class Stroke(val points: List<Point>, val width: Float)

/** One original photo and how to crop it. The photo file is never overwritten. */
@Serializable
data class Side(
    val id: String,
    /** Corners in the order top-left, top-right, bottom-right, bottom-left. */
    val corners: List<Point>,
    val strokes: List<Stroke> = emptyList(),
) {
    val fileName: String get() = "$id.jpg"

    init {
        require(corners.size == 4) { "A side needs exactly 4 corners" }
    }
}

@Serializable
data class Signature(
    val fileName: String,
    val x: Float,
    val y: Float,
    val width: Float,
)

@Serializable
enum class PageType(val sideCount: Int) { NORMAL(1), KTP(2) }

@Serializable
enum class PageFilter { ORIGINAL, BRIGHT, GRAY, BLACK_WHITE }

@Serializable
data class Page(
    val id: String,
    val sides: List<Side>,
    val type: PageType = PageType.NORMAL,
    val filter: PageFilter = PageFilter.ORIGINAL,
    /** Clockwise degrees, applied after [mirrored]. */
    val rotation: Int = 0,
    val mirrored: Boolean = false,
    /** The first signature. It has its own field so documents saved earlier still open. */
    val signature: Signature? = null,
    val moreSignatures: List<Signature> = emptyList(),
    /**
     * False for a page made in 1.5 that still waits for its automatic upright check (FR-067). Pages
     * saved earlier have no such field and count as checked, so they are never turned on their own.
     */
    val orientationChecked: Boolean = true,
) {
    init {
        require(rotation in setOf(0, 90, 180, 270)) { "Rotation must be 0, 90, 180, or 270" }
    }

    /** A card page in a draft may still be waiting for its back side. */
    val isComplete: Boolean get() = sides.size == type.sideCount

    /** In the order they are drawn: later ones lie on top. */
    val signatures: List<Signature> get() = listOfNotNull(signature) + moreSignatures

    fun withSignatures(all: List<Signature>): Page =
        copy(signature = all.firstOrNull(), moreSignatures = all.drop(1))

    /** Every file this page owns inside its document folder. */
    val fileNames: List<String> get() = sides.map { it.fileName } + signatures.map { it.fileName }
}

@Serializable
data class Document(
    val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val pages: List<Page>,
    val folderId: String? = null,
    /** True while the name is the automatic date name, so a title read from page 1 may replace it. */
    val nameIsDefault: Boolean = false,
) {
    init {
        require(name.isNotBlank()) { "Document name must not be empty" }
        require(pages.isNotEmpty()) { "A document needs at least one page" }
        require(pages.all { it.isComplete }) { "Every page needs all of its sides" }
    }
}

@Serializable
data class Folder(val id: String, val name: String) {
    init {
        require(name.isNotBlank()) { "Folder name must not be empty" }
    }
}

@Serializable
enum class CameraMode { SINGLE, MULTI, KTP }

/** Photos taken but not yet saved with "Selesai". */
@Serializable
data class Draft(
    val mode: CameraMode,
    val pages: List<Page> = emptyList(),
    /** Null means a new document, otherwise the pages are added to this one. */
    val targetDocumentId: String? = null,
)
