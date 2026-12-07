package dev.launcherd

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import org.junit.Assert.assertEquals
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
            assertNotNull(device.wait(Until.findObject(By.desc("Editar")), 5000))
            // Navigate to Control via accessible button, then Back returns to Home
            device.findObject(By.desc("Control")).click()
            assertNotNull(device.wait(Until.findObject(By.textContains("D·Control")), 3000))
            device.pressBack()
            assertNotNull(device.wait(Until.findObject(By.desc("Editar")), 3000))

            // Open D·Organizer (Drawer) and close via Back
            device.findObject(By.desc("Cajón")).click()
            assertNotNull(device.wait(Until.findObject(By.textContains("D·Organizer")), 3000))
            device.pressBack()
            assertNotNull(device.wait(Until.findObject(By.desc("Editar")), 3000))

            // Open D·Search and close via Back
            device.findObject(By.desc("Buscar")).click()
            assertNotNull(device.wait(Until.findObject(By.textContains("D·Search")), 3000))
            device.pressBack()
            assertNotNull(device.wait(Until.findObject(By.desc("Editar")), 3000))

            // Verify recreation (rotation / config change) preserves activity cleanly
            scenario.recreate()
            assertTrue(device.wait(Until.hasObject(By.desc("Editar")), 5000))
        }
    }

    @Test
    fun startupReconciliationLeavesZeroLeakedWidgetIdsAndStoreReady() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertNotNull(device.wait(Until.findObject(By.desc("Editar")), 5000))
            val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as LauncherApp
            val snap = app.widgetCoordinator.currentSnapshot()
            assertTrue("Expected process-owned coordinator storeReady=true", snap.storeReady)
            val allocatedIds = app.widgetHost.appWidgetIds
            // Fresh startup with no hosted widget must have 0 allocated/leaked widget IDs
            assertEquals(
                "Expected 0 leaked appWidgetIds on clean startup, found ${allocatedIds.contentToString()}",
                0,
                allocatedIds.size
            )
            // Real horizontal fling gesture from Home (page 1) to Control (page 2, right-to-left) and Back to Home
            val w = device.displayWidth
            val h = device.displayHeight
            device.swipe((w * 0.85).toInt(), (h * 0.50).toInt(), (w * 0.15).toInt(), (h * 0.50).toInt(), 10)
            assertNotNull(device.wait(Until.findObject(By.textContains("D·Control")), 3000))
            device.pressBack()
            assertNotNull(device.wait(Until.findObject(By.desc("Editar")), 3000))
        }
    }

    @Test
    fun editModeSaveEmptyDockAndAddPageSurviveActivityRecreation() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val editBtn = device.wait(Until.findObject(By.desc("Editar")), 5000)
            assertNotNull(editBtn)
            editBtn.click()
            assertNotNull(device.wait(Until.findObject(By.textContains("Modo edición")), 3000))

            // Add an extra desktop page and save with explicitly empty dock
            val addPageBtn = device.wait(Until.findObject(By.desc("+ Página")), 3000)
            assertNotNull(addPageBtn)
            addPageBtn.click()
            assertNotNull(device.wait(Until.findObject(By.textContains("Página 1")), 3000))

            val saveBtn = device.wait(Until.findObject(By.desc("Guardar")), 3000)
            assertNotNull(saveBtn)
            saveBtn.click()

            // Wait for Edit Mode to close and Dock vacío message to appear
            assertNotNull(device.wait(Until.findObject(By.textContains("Dock vacío")), 5000))

            // Recreate Activity in SAME process -> must preserve empty dock & extra page (G1 single source of truth!)
            scenario.recreate()
            assertNotNull(device.wait(Until.findObject(By.textContains("Dock vacío")), 5000))
            val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as LauncherApp
            val state = app.widgetCoordinator.currentSnapshot().state
            assertTrue("Expected dockConfigured=true after recreate", state.dockConfigured)
            assertEquals("Expected 0 favorites after recreate", 0, state.favorites.size)
            assertEquals("Expected 1 extra desktop page after recreate", 1, state.desktopPages.size)
        }
    }

    @Test
    fun editModeCancelPreservesPreviousSavedState() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as LauncherApp
            val beforePages = app.widgetCoordinator.currentSnapshot().state.desktopPages.size

            val editBtn = device.wait(Until.findObject(By.desc("Editar")), 5000)
            assertNotNull(editBtn)
            editBtn.click()
            assertNotNull(device.wait(Until.findObject(By.textContains("Modo edición")), 3000))

            device.findObject(By.desc("+ Página"))?.click()
            val cancelBtn = device.wait(Until.findObject(By.desc("Cancelar")), 3000)
            assertNotNull(cancelBtn)
            cancelBtn.click()

            assertNotNull(device.wait(Until.findObject(By.desc("Editar")), 3000))
            assertEquals(
                "Cancel must preserve previous desktopPages count",
                beforePages,
                app.widgetCoordinator.currentSnapshot().state.desktopPages.size
            )
        }
    }

    @Test
    fun gesturesConfigureReassignAndResetInControl() {
        ActivityScenario.launch(MainActivity::class.java).use {
            val ctrl = device.wait(Until.findObject(By.desc("Control")), 5000)
            assertNotNull(ctrl)
            ctrl.click()
            assertNotNull(device.wait(Until.findObject(By.textContains("Gestos en D·Home")), 3000))
            val upSearch = device.wait(Until.findObject(By.desc("Gesto arriba Buscar")), 3000)
            assertNotNull(upSearch)
            upSearch.click()
            assertNotNull(device.wait(Until.findObject(By.textContains("Arriba: OPEN_SEARCH")), 3000))

            val resetBtn = device.wait(Until.findObject(By.desc("Restablecer")), 3000)
            assertNotNull(resetBtn)
            resetBtn.click()
            assertNotNull(device.wait(Until.findObject(By.textContains("Arriba: OPEN_DRAWER")), 3000))
        }
    }
}
