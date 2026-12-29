package com.example.data.catalog

import com.example.data.model.OpFieldKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TechnicalCatalogTest {

    @Test
    fun technicalSystems_haveUniqueIndicesAndNonBlankNames() {
        val systems = TechnicalCatalog.systems
        assertEquals(12, systems.size)
        assertEquals(systems.size, systems.map { it.index }.distinct().size)
        assertEquals(systems.size, systems.map { it.name }.distinct().size)
        assertTrue(systems.all { it.name.isNotBlank() && it.shortName.isNotBlank() && it.expectedRegisterCount > 0 })
    }

    @Test
    fun starterAssetsForUser_haveUniqueCodesAndValidSystemReferences() {
        val assets = TechnicalCatalog.starterAssetsForUser("uid-test")
        assertTrue(assets.isNotEmpty())
        assertEquals(assets.size, assets.map { it.assetCode }.distinct().size)
        val systemsByIndex = TechnicalCatalog.systems.associateBy { it.index }
        assets.forEach { asset ->
            assertEquals("uid-test", asset.userId)
            val sys = systemsByIndex[asset.systemIndex.toInt()]
            assertTrue("Missing system index ${asset.systemIndex}", sys != null)
            assertEquals(sys!!.name, asset.systemName)
            assertTrue(asset.name.isNotBlank() && asset.cycleDays > 0)
        }
    }

    @Test
    fun operationFormsCatalog_hasUniqueIdsCodesAndValidChoiceOptions() {
        val forms = OperationFormsCatalog.allForms
        assertTrue(forms.isNotEmpty())
        assertEquals(forms.size, forms.map { it.id }.distinct().size)
        assertEquals(forms.size, forms.map { it.code }.distinct().size)
        forms.forEach { form ->
            assertTrue(form.title.isNotBlank() && form.fields.isNotEmpty())
            assertEquals(form.fields.size, form.fields.map { it.key }.distinct().size)
            form.fields.forEach { field ->
                assertTrue(field.label.isNotBlank())
                if (field.kind == OpFieldKind.CHOICE || field.kind == OpFieldKind.CHECK) {
                    assertTrue("Missing options for ${form.id}.${field.key}", field.options.isNotEmpty())
                }
            }
        }
    }
}
