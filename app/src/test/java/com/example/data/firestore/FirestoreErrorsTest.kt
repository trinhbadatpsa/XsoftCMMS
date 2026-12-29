package com.example.data.firestore

import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirestoreErrorsTest {

    @Test
    fun `maps PERMISSION_DENIED and UNAVAILABLE codes to Vietnamese UI messages`() {
        val denied = FirebaseFirestoreException("denied", FirebaseFirestoreException.Code.PERMISSION_DENIED)
        val unavailable = FirebaseFirestoreException("offline", FirebaseFirestoreException.Code.UNAVAILABLE)
        val timeout = FirebaseFirestoreException("timeout", FirebaseFirestoreException.Code.DEADLINE_EXCEEDED)
        val unauth = FirebaseFirestoreException("unauth", FirebaseFirestoreException.Code.UNAUTHENTICATED)

        assertTrue(firestoreExceptionToUiMessage(denied).contains("không có quyền"))
        assertTrue(firestoreExceptionToUiMessage(unavailable).contains("Mất kết nối"))
        assertTrue(firestoreExceptionToUiMessage(timeout).contains("Quá thời gian"))
        assertTrue(firestoreExceptionToUiMessage(unauth).contains("đăng nhập lại"))
    }

    @Test
    fun `unwraps nested FirestoreException causes and handles non-Firestore errors`() {
        val wrapped = RuntimeException(
            "outer",
            FirebaseFirestoreException("missing", FirebaseFirestoreException.Code.NOT_FOUND),
        )
        assertEquals("Không tìm thấy dữ liệu yêu cầu.", firestoreExceptionToUiMessage(wrapped))

        val generic = IllegalStateException("Custom failure")
        assertEquals("Custom failure", firestoreExceptionToUiMessage(generic))
    }
}
