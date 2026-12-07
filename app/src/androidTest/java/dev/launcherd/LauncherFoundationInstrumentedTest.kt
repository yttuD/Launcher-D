package dev.launcherd

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LauncherFoundationInstrumentedTest {
    private val device: UiDevice
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    @Test
    fun launchesHomeNavigatesPagesOpensDrawerAndBackReturnsHome() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertNotNull(device.wait(Until.findObject(By.desc("Rol HOME")), 5000))
            // Navigate to Control via accessible button, then Back returns to Home
            device.findObject(By.desc("Control")).click()
            assertNotNull(device.wait(Until.findObject(By.textContains("D·Control")), 3000))
            device.pressBack()
            assertNotNull(device.wait(Until.findObject(By.desc("Rol HOME")), 3000))

            // Open Drawer and close via Back
            device.findObject(By.desc("Cajón")).click()
            assertNotNull(device.wait(Until.findObject(By.textContains("Cajón de apps")), 3000))
            device.pressBack()
            assertNotNull(device.wait(Until.findObject(By.desc("Rol HOME")), 3000))

            // Verify recreation (rotation / config change) preserves activity cleanly
            scenario.recreate()
            assertTrue(device.wait(Until.hasObject(By.desc("Rol HOME")), 5000))
        }
    }
}
