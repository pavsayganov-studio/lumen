package app.lumen.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryTest {
    private val red = CATEGORY_SWATCHES.first()

    @Test
    fun aNewCategoryTakesTheChosenColorOrTheNextFreeOne() {
        val none = emptyList<Category>()
        assertEquals(red, none.create("c1", " Pets ", red).color)
        assertEquals("Pets", none.create("c1", " Pets ", red).name)
        assertEquals(none.nextColor(), none.create("c1", "Pets").color)
    }

    @Test
    fun recoloringABuiltInKeepsItsTranslatedName() {
        val changed = emptyList<Category>().recolored("Health", red).single()
        assertEquals("", changed.name)
        assertEquals(red, changed.color)
        assertEquals(CATEGORIES, emptyList<Category>().recolored("Health", red).visibleIds())
    }

    @Test
    fun recoloringAndRenamingDoNotUndoEachOther() {
        val one = listOf(Category("c1", "Pets", 1L)).recolored("c1", red).renamed("c1", "Cats").single()
        assertEquals("Cats", one.name)
        assertEquals(red, one.color)
    }

    @Test
    fun everyColorHandedOutCanBePickedAgain() {
        var all = emptyList<Category>()
        repeat(8) { i ->
            assertTrue("color $i", all.nextColor() in CATEGORY_SWATCHES)
            all = all + all.create("c$i", "n$i")
        }
        assertEquals(CATEGORY_SWATCHES.size, CATEGORY_SWATCHES.toSet().size)
    }
}
