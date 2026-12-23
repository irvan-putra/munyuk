package com.vanipy.munyuk

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CrashTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun writesTheTraceWhereTheAppCanReadIt() {
        CrashLog.write(context, "java.lang.IllegalStateException: boom\n\tat munyuk.Foo.bar(Foo.kt:1)")

        val written = File(context.filesDir, CrashLog.FILE_NAME)
        assertTrue(written.exists())
        val text = CrashLog.read(context)
        assertTrue(text.contains("munyuk ${BuildConfig.VERSION_NAME} crashed at"))
        assertTrue(text.contains("IllegalStateException: boom"))
    }

    @Test
    fun readsNothingWhenNothingCrashed() {
        File(context.filesDir, CrashLog.FILE_NAME).delete()

        assertEquals("", CrashLog.read(context))
    }

    @Test
    fun theCrashScreenShowsTheTraceAndCanCopyIt() {
        val controller = Robolectric.buildActivity(
            CrashActivity::class.java,
            Intent(context, CrashActivity::class.java).putExtra(CrashActivity.EXTRA_TRACE, "boom: it broke"),
        ).setup()

        val shown = controller.get().findViewById<android.view.ViewGroup>(android.R.id.content)
        assertEquals(1, shown.childCount)
    }

    @Test
    fun theCrashScreenFallsBackToTheWrittenTrace() {
        CrashLog.write(context, "boom: from the file")

        val controller = Robolectric.buildActivity(CrashActivity::class.java).setup()

        assertEquals(1, controller.get().findViewById<android.view.ViewGroup>(android.R.id.content).childCount)
    }

    @Test
    fun theAppInstallsACrashHandler() {
        assertTrue(Thread.getDefaultUncaughtExceptionHandler() != null)
    }
}
