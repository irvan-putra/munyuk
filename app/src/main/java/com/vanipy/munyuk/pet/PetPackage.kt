package com.vanipy.munyuk.pet

import org.json.JSONObject

/** Geometry of the classic pet atlas: 192x208 cells laid out in eight columns. */
object Atlas {
    const val FRAME_WIDTH = 192
    const val FRAME_HEIGHT = 208
    const val COLUMNS = 8
}

/** A pet package: the manifest plus the number of atlas rows its sheet holds. */
data class PetPackage(
    val id: String,
    val displayName: String,
    val description: String,
    val spritesheetPath: String,
    val rows: Int,
) {
    val columns: Int get() = Atlas.COLUMNS

    val frameCount: Int get() = rows * Atlas.COLUMNS

    fun cell(row: Int, column: Int): Int {
        require(row in 0 until rows) { "row $row is outside the atlas" }
        require(column in 0 until Atlas.COLUMNS) { "column $column is outside the atlas" }
        return row * Atlas.COLUMNS + column
    }
}

/** What reading a package produced: a pet, or the reason it was rejected. */
sealed interface PetPackageResult {
    data class Ok(val pet: PetPackage) : PetPackageResult

    data class Invalid(val reason: String) : PetPackageResult
}

/**
 * Reads `pet.json` and checks it against the atlas it points at.
 *
 * The classic format has no geometry fields: the grid is fixed, so the atlas
 * itself says how many rows a package has.
 */
object PetPackageReader {
    fun read(json: String, atlasWidth: Int, atlasHeight: Int): PetPackageResult {
        val root = try {
            JSONObject(json)
        } catch (error: Exception) {
            return PetPackageResult.Invalid("pet.json is not valid JSON")
        }

        val id = root.text("id") ?: return PetPackageResult.Invalid("pet.json has no id")
        val displayName = root.text("displayName") ?: return PetPackageResult.Invalid("pet.json has no displayName")
        val spritesheetPath = root.text("spritesheetPath") ?: return PetPackageResult.Invalid("pet.json has no spritesheetPath")

        val columns = atlasWidth / Atlas.FRAME_WIDTH
        val rows = atlasHeight / Atlas.FRAME_HEIGHT
        if (atlasWidth % Atlas.FRAME_WIDTH != 0 || atlasHeight % Atlas.FRAME_HEIGHT != 0) {
            return PetPackageResult.Invalid("atlas is ${atlasWidth}x$atlasHeight, not whole ${Atlas.FRAME_WIDTH}x${Atlas.FRAME_HEIGHT} frames")
        }
        if (columns != Atlas.COLUMNS) {
            return PetPackageResult.Invalid("atlas has $columns columns, expected ${Atlas.COLUMNS}")
        }
        if (rows < 1) {
            return PetPackageResult.Invalid("atlas has no rows")
        }

        return PetPackageResult.Ok(
            PetPackage(
                id = id,
                displayName = displayName,
                description = root.text("description") ?: "",
                spritesheetPath = spritesheetPath,
                rows = rows,
            ),
        )
    }

    private fun JSONObject.text(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).trim().ifEmpty { null }
    }
}
