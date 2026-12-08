package com.example.pilahkita.security

import android.content.ComponentName
import android.content.pm.ApplicationInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pilahkita.ui.main.MainActivity
import com.example.pilahkita.ui.splash.SplashScreenActivity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ApplicationSecurityInstrumentedTest {
    @Test
    fun applicationDisablesBackupAndCleartextTraffic() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val flags = context.applicationInfo.flags

        assertFalse(flags and ApplicationInfo.FLAG_ALLOW_BACKUP != 0)
        assertFalse(flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC != 0)
    }

    @Test
    fun onlyTheLauncherSplashActivityIsExported() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val packageManager = context.packageManager

        val splash = packageManager.getActivityInfo(
            ComponentName(context, SplashScreenActivity::class.java), 0
        )
        val main = packageManager.getActivityInfo(
            ComponentName(context, MainActivity::class.java), 0
        )

        assertTrue(splash.exported)
        assertFalse(main.exported)
    }
}
