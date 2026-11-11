package me.mudkip.moememos

// Rootiest Notes values that upstream's code reads, added for the rootiest build flavor on 2026-11-11.
// The upstream flavor has a file of the same name with Moe Memos' own values.

object Brand {
    /** The server the sign-in page starts with. */
    const val DEFAULT_HOST = "https://notes.rootiest.com"

    /** Local exports are named <EXPORT_NAME>-Export-<time>.zip. Their format stays Moe Memos', so either app restores them. */
    const val EXPORT_NAME = "RootiestNotes"
}
