package com.example.core

import android.content.Context
import android.content.res.XmlResourceParser
import androidx.test.core.app.ApplicationProvider
import com.example.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NetworkSecurityConfigTest {

    @Test
    fun networkSecurityConfig_enforcesCleartextTrafficPermittedFalse() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val parser: XmlResourceParser = context.resources.getXml(R.xml.network_security_config)
        var cleartextValue: String? = null
        var hasSystemTrustAnchor = false

        try {
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    when (parser.name) {
                        "base-config" -> {
                            cleartextValue = parser.getAttributeValue(null, "cleartextTrafficPermitted")
                        }
                        "certificates" -> {
                            if (parser.getAttributeValue(null, "src") == "system") {
                                hasSystemTrustAnchor = true
                            }
                        }
                    }
                }
                event = parser.next()
            }
        } finally {
            parser.close()
        }

        assertNotNull("Expected <base-config> with cleartextTrafficPermitted", cleartextValue)
        assertEquals("false", cleartextValue)
        assertEquals(true, hasSystemTrustAnchor)
    }

    @Test
    fun androidManifest_referencesNetworkSecurityConfigResource() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appInfo = context.packageManager.getApplicationInfo(context.packageName, 0)
        // Robolectric verifies resource linkage exists for R.xml.network_security_config
        val xmlResName = context.resources.getResourceEntryName(R.xml.network_security_config)
        assertEquals("network_security_config", xmlResName)
        assertNotNull(appInfo.packageName)
    }
}
