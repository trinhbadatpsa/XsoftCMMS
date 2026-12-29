package com.example.core.rbac

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminRbacPolicyTest {

    private fun loadSharedMatrixJson(): JSONObject {
        val candidates = listOf(
            File("../shared/rbac-matrix.json"),
            File("shared/rbac-matrix.json"),
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Cannot locate shared/rbac-matrix.json from ${File(".").absolutePath}")
        return JSONObject(file.readText(Charsets.UTF_8))
    }

    @Test
    fun androidPolicyMatchesSharedMatrixJson1to1() {
        val json = loadSharedMatrixJson()
        val jsonRoles = json.getJSONArray("roles")
        assertEquals(jsonRoles.length(), AdminRole.entries.size)
        for (i in 0 until jsonRoles.length()) {
            assertEquals(jsonRoles.getString(i), AdminRole.entries[i].name)
        }

        val jsonModules = json.getJSONArray("modules")
        assertEquals(jsonModules.length(), AdminModule.entries.size)
        for (i in 0 until jsonModules.length()) {
            assertEquals(jsonModules.getString(i), AdminModule.entries[i].name)
        }

        val matrixObj = json.getJSONObject("matrix")
        for (role in AdminRole.entries) {
            val expectedArr = matrixObj.getJSONArray(role.name)
            val expected = buildSet {
                for (i in 0 until expectedArr.length()) {
                    add(AdminModule.valueOf(expectedArr.getString(i)))
                }
            }
            assertEquals("Mismatch for role ${role.name}", expected, AdminRbacPolicy.allowedModulesFor(role))
        }

        val actionsObj = json.getJSONObject("rbacActionRequirements")
        val actionKeys = actionsObj.keys().asSequence().toSet()
        assertEquals(actionKeys, AdminRbacPolicy.rbacActionRequirements.keys)
        for (key in actionKeys) {
            val reqJson = actionsObj.getJSONObject(key)
            val reqKt = AdminRbacPolicy.rbacActionRequirements.getValue(key)
            assertEquals(AdminModule.valueOf(reqJson.getString("module")), reqKt.module)
            val expectedRoles = buildSet {
                val arr = reqJson.getJSONArray("roles")
                for (i in 0 until arr.length()) add(AdminRole.valueOf(arr.getString(i)))
            }
            assertEquals("Mismatch roles for action $key", expectedRoles, reqKt.roles)
        }
    }

    @Test
    fun canPerformNeverEscalatesBeyondSignedAdminRole() {
        assertTrue(AdminRbacPolicy.canPerform("AUTO", AdminRole.FINANCE, AdminModule.LEDGER))
        assertFalse(AdminRbacPolicy.canPerform("ADMIN", AdminRole.FINANCE, AdminModule.PARTNER_API))
        assertFalse(AdminRbacPolicy.canPerform("AUTO", null, AdminModule.DASHBOARD))
        assertFalse(AdminRbacPolicy.canPerform("PARTNER", AdminRole.ADMIN, AdminModule.LEDGER))
        assertTrue(AdminRbacPolicy.canPerform("PARTNER", AdminRole.ADMIN, AdminModule.PARTNER_API))
    }

    @Test
    fun roleScopeSummaryCoversAllRolesAndNull() {
        for (role in AdminRole.entries) {
            assertTrue(AdminRbacPolicy.roleScopeSummary(role).isNotBlank())
        }
        assertTrue(AdminRbacPolicy.roleScopeSummary(null).contains("Custom Claim"))
    }
}
