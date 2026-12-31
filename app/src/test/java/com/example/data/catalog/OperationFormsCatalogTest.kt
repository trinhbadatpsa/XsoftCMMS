package com.example.data.catalog

import com.example.data.model.OpFieldKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OperationFormsCatalogTest {

    @Test
    fun catalog_contains36UniqueFormsWithValidCodesAndFields() {
        val forms = OperationFormsCatalog.allForms
        assertEquals(36, forms.size)
        assertEquals(36, forms.map { it.id }.toSet().size)
        assertEquals(36, forms.map { it.code }.toSet().size)

        forms.forEach { form ->
            assertTrue("Form ${form.id} code prefix", form.code.startsWith("BM.QT.KT.04.03."))
            assertTrue("Form ${form.id} title not blank", form.title.isNotBlank())
            assertTrue("Form ${form.id} systemName not blank", form.systemName.isNotBlank())
            assertTrue("Form ${form.id} has fields", form.fields.isNotEmpty())
            form.fields.forEach { field ->
                assertTrue("Field ${field.key} label not blank", field.label.isNotBlank())
                if (field.kind == OpFieldKind.CHOICE || field.kind == OpFieldKind.CHECK) {
                    assertTrue("Choice/check field ${field.key} has options", field.options.isNotEmpty())
                }
                if (field.kind == OpFieldKind.NUMBER && field.minNormal != null && field.maxNormal != null) {
                    assertTrue(
                        "Field ${field.key} min <= max",
                        field.minNormal!! <= field.maxNormal!!,
                    )
                }
            }
        }
    }

    @Test
    fun catalog_includesBothChillersAndSpecialIssuedDateForm() {
        val chiller1 = OperationFormsCatalog.allForms.firstOrNull { it.chillerNumber == 1 }
        val chiller2 = OperationFormsCatalog.allForms.firstOrNull { it.chillerNumber == 2 }
        assertNotNull(chiller1)
        assertNotNull(chiller2)

        val bm35 = OperationFormsCatalog.allForms.firstOrNull { it.id == "bm_35" }
        assertNotNull(bm35)
        assertEquals("28/10/2024", bm35?.issuedDate)
    }
}
