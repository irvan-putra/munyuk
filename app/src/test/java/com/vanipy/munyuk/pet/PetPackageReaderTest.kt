package com.vanipy.munyuk.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PetPackageReaderTest {
    private val manifest = """
        {
          "id": "munyuk",
          "displayName": "Munyuk",
          "description": "A small monkey that sits on your screen.",
          "spritesheetPath": "spritesheet.png"
        }
    """.trimIndent()

    private fun reasonOf(result: PetPackageResult): String {
        assertTrue("expected the package to be rejected, got $result", result is PetPackageResult.Invalid)
        return (result as PetPackageResult.Invalid).reason
    }

    @Test
    fun readsAPackageAndTakesItsRowsFromTheAtlas() {
        val result = PetPackageReader.read(manifest, 1536, 1872)

        assertTrue(result is PetPackageResult.Ok)
        val pet = (result as PetPackageResult.Ok).pet
        assertEquals("munyuk", pet.id)
        assertEquals("Munyuk", pet.displayName)
        assertEquals("A small monkey that sits on your screen.", pet.description)
        assertEquals("spritesheet.png", pet.spritesheetPath)
        assertEquals(9, pet.rows)
        assertEquals(8, pet.columns)
        assertEquals(72, pet.frameCount)
    }

    @Test
    fun readsAPackageWithNoDescription() {
        val result = PetPackageReader.read("""{"id":"a","displayName":"A","spritesheetPath":"s.png"}""", 1536, 208)

        assertTrue(result is PetPackageResult.Ok)
        val pet = (result as PetPackageResult.Ok).pet
        assertEquals("", pet.description)
        assertEquals(1, pet.rows)
    }

    @Test
    fun rejectsAnAtlasWhoseWidthIsNotWholeFrames() {
        // The height here is a whole number of frames, so this is the one case
        // where the width alone has to reject the atlas.
        assertEquals(
            "atlas is 1500x1872, not whole 192x208 frames",
            reasonOf(PetPackageReader.read("""{"id":"a","displayName":"A","spritesheetPath":"s.png"}""", 1500, 1872)),
        )
    }

    @Test
    fun rejectsInvalidJson() {
        assertEquals("pet.json is not valid JSON", reasonOf(PetPackageReader.read("{", 1536, 1872)))
    }

    @Test
    fun rejectsAPackageWithoutAnId() {
        assertEquals(
            "pet.json has no id",
            reasonOf(PetPackageReader.read("""{"displayName":"A","spritesheetPath":"s.png"}""", 1536, 1872)),
        )
    }

    @Test
    fun rejectsAnEmptyId() {
        assertEquals(
            "pet.json has no id",
            reasonOf(PetPackageReader.read("""{"id":"  ","displayName":"A","spritesheetPath":"s.png"}""", 1536, 1872)),
        )
    }

    @Test
    fun rejectsANullId() {
        assertEquals(
            "pet.json has no id",
            reasonOf(PetPackageReader.read("""{"id":null,"displayName":"A","spritesheetPath":"s.png"}""", 1536, 1872)),
        )
    }

    @Test
    fun rejectsAPackageWithoutADisplayName() {
        assertEquals(
            "pet.json has no displayName",
            reasonOf(PetPackageReader.read("""{"id":"a","spritesheetPath":"s.png"}""", 1536, 1872)),
        )
    }

    @Test
    fun rejectsAPackageWithoutASpritesheetPath() {
        assertEquals(
            "pet.json has no spritesheetPath",
            reasonOf(PetPackageReader.read("""{"id":"a","displayName":"A"}""", 1536, 1872)),
        )
    }

    @Test
    fun rejectsAnAtlasThatIsNotWholeFrames() {
        assertEquals(
            "atlas is 1536x1800, not whole 192x208 frames",
            reasonOf(PetPackageReader.read(manifest, 1536, 1800)),
        )
    }

    @Test
    fun rejectsAnAtlasWithTheWrongColumnCount() {
        assertEquals(
            "atlas has 2 columns, expected 8",
            reasonOf(PetPackageReader.read(manifest, 384, 1872)),
        )
    }

    @Test
    fun rejectsAnAtlasWithNoRows() {
        assertEquals(
            "atlas has no rows",
            reasonOf(PetPackageReader.read(manifest, 1536, 0)),
        )
    }

    @Test
    fun addressesCellsByRowAndColumn() {
        val pet = (PetPackageReader.read(manifest, 1536, 1872) as PetPackageResult.Ok).pet

        assertEquals(0, pet.cell(0, 0))
        assertEquals(6, pet.cell(0, 6))
        assertEquals(9, pet.cell(1, 1))
        assertEquals(71, pet.cell(8, 7))
    }

    @Test
    fun refusesRowsAndColumnsOutsideTheAtlas() {
        val pet = (PetPackageReader.read(manifest, 1536, 1872) as PetPackageResult.Ok).pet

        val row = assertThrows(IllegalArgumentException::class.java) { pet.cell(9, 0) }
        assertEquals("row 9 is outside the atlas", row.message)
        val column = assertThrows(IllegalArgumentException::class.java) { pet.cell(0, 8) }
        assertEquals("column 8 is outside the atlas", column.message)
        val negativeRow = assertThrows(IllegalArgumentException::class.java) { pet.cell(-1, 0) }
        assertEquals("row -1 is outside the atlas", negativeRow.message)
        val negativeColumn = assertThrows(IllegalArgumentException::class.java) { pet.cell(0, -1) }
        assertEquals("column -1 is outside the atlas", negativeColumn.message)
    }

    @Test
    fun packagesWithTheSameManifestAreEqual() {
        val first = (PetPackageReader.read(manifest, 1536, 1872) as PetPackageResult.Ok).pet
        val second = (PetPackageReader.read(manifest, 1536, 1872) as PetPackageResult.Ok).pet

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertTrue(first.toString().contains("munyuk"))
    }

    @Test
    fun rejectedPackagesCarryTheirReasonInTheValue() {
        val first = PetPackageReader.read("{", 1536, 1872)
        val second = PetPackageReader.read("{", 1536, 1872)

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertTrue(first.toString().contains("not valid JSON"))
    }

}
