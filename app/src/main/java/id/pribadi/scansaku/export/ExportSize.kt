package id.pribadi.scansaku.export

/** The "Ukuran file" choices (research.md number 7). Pages are never enlarged. */
enum class ExportSize(val longSide: Int, val quality: Int) {
    SMALL(1169, 60),
    MEDIUM(1754, 75),
    ORIGINAL(2339, 90),
}
