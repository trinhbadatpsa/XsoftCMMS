package com.example.ui.forms

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.ui.theme.XsoftCmmsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h1400dp-xxhdpi")
class DynamicFieldComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersAllDynamicFieldTypesAndTriggersCallbacks() {
        var textChanged = ""
        var checkboxChanged = false
        var ratingChanged = 0
        var photoKeyRequested = ""
        var multiChanged: Set<String> = emptySet()

        composeRule.setContent {
            XsoftCmmsTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    DynamicFieldRenderer(
                        spec = DynamicFieldSpec("txt", "Tên", DynamicFieldType.TEXT, required = true),
                        value = "",
                        onValueChange = { textChanged = it as String },
                    )
                    DynamicFieldRenderer(
                        spec = DynamicFieldSpec("num", "Áp suất", DynamicFieldType.NUMBER),
                        value = "7.2",
                        onValueChange = {},
                    )
                    DynamicFieldRenderer(
                        spec = DynamicFieldSpec("area", "Ghi chú", DynamicFieldType.TEXTAREA),
                        value = "OK",
                        onValueChange = {},
                    )
                    DynamicFieldRenderer(
                        spec = DynamicFieldSpec("sel", "Chế độ", DynamicFieldType.SELECT, options = listOf("AUTO", "MAN")),
                        value = "AUTO",
                        onValueChange = {},
                    )
                    DynamicFieldRenderer(
                        spec = DynamicFieldSpec("rad", "Kết quả", DynamicFieldType.RADIO, options = listOf("Đạt", "Lỗi")),
                        value = "Đạt",
                        onValueChange = {},
                    )
                    DynamicFieldRenderer(
                        spec = DynamicFieldSpec("chk", "Xác nhận an toàn", DynamicFieldType.CHECKBOX),
                        value = false,
                        onValueChange = { checkboxChanged = it as Boolean },
                    )
                    DynamicFieldRenderer(
                        spec = DynamicFieldSpec("mul", "Phụ tùng", DynamicFieldType.MULTI_SELECT, options = listOf("Lọc", "Phớt")),
                        value = emptySet<String>(),
                        onValueChange = {
                            @Suppress("UNCHECKED_CAST")
                            multiChanged = it as Set<String>
                        },
                    )
                    DynamicFieldRenderer(
                        spec = DynamicFieldSpec("dt", "Ngày kiểm", DynamicFieldType.DATE),
                        value = "2026-12-29",
                        onValueChange = {},
                    )
                    DynamicFieldRenderer(
                        spec = DynamicFieldSpec("img", "Ảnh hiện trường", DynamicFieldType.IMAGE),
                        value = null,
                        onValueChange = {},
                        onRequestPhotoCapture = { photoKeyRequested = it },
                    )
                    DynamicFieldRenderer(
                        spec = DynamicFieldSpec("sig", "Chữ ký", DynamicFieldType.SIGNATURE),
                        value = null,
                        onValueChange = {},
                    )
                    DynamicFieldRenderer(
                        spec = DynamicFieldSpec("rat", "Đánh giá", DynamicFieldType.RATING),
                        value = 3,
                        onValueChange = { ratingChanged = it as Int },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("field_txt").performTextInput("Chiller 1")
        assertEquals("Chiller 1", textChanged)

        composeRule.onNodeWithTag("field_num").assertIsDisplayed()
        composeRule.onNodeWithTag("field_area").assertIsDisplayed()
        composeRule.onNodeWithTag("field_sel").assertIsDisplayed()
        composeRule.onNodeWithTag("field_dt").assertIsDisplayed()

        composeRule.onNodeWithText("Xác nhận an toàn").performClick()
        assertTrue(checkboxChanged)

        composeRule.onNodeWithText("Lọc").performClick()
        assertEquals(setOf("Lọc"), multiChanged)

        composeRule.onNodeWithText(" Chụp ảnh").performClick()
        assertEquals("img", photoKeyRequested)

        composeRule.onNodeWithText("Đánh giá: 3/5").assertIsDisplayed()
        composeRule.onNodeWithText("Chữ ký").assertIsDisplayed()
        composeRule.onNodeWithTag("field_txt").assertIsDisplayed()
        assertEquals(0, ratingChanged)
    }
}
