package com.alarmo.screens

import com.alarmo.update.Changelog
import com.alarmo.ui.WhatsNewDialog
import com.alarmo.data.Settings
import com.alarmo.data.AppSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.app.ActivityOptionsCompat
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.alarmo.data.AccentColor
import com.alarmo.data.Alarm
import com.alarmo.data.AlarmRepository
import com.alarmo.data.MathMission
import com.alarmo.ring.RingScreen
import com.alarmo.ui.AdvancedSettingsScreen
import com.alarmo.ui.AlarmEditorScreen
import com.alarmo.ui.AlarmListScreen
import com.alarmo.ui.AlarmoTheme
import com.alarmo.ui.AppColors
import com.alarmo.ui.appBackground
import com.alarmo.ui.ColorWheelDialog
import com.alarmo.ui.MathMissionSheet
import com.alarmo.ui.QuickAlarmSheet
import com.alarmo.ui.SettingsScreen
import com.android.resources.NightMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Renders each screen in dark and light so the UI can be checked without a phone:
 * ./gradlew recordPaparazziDebug -Pscreenshots  -> app/src/test/snapshots/images
 */
@RunWith(Parameterized::class)
class ScreenshotTest(private val dark: Boolean, private val accent: AccentColor) {
    companion object {
        @JvmStatic @Parameterized.Parameters(name = "dark={0},accent={1}")
        fun modes() = AccentColor.entries.flatMap { a -> listOf(arrayOf<Any>(true, a), arrayOf<Any>(false, a)) }
    }

    @get:Rule val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(nightMode = if (dark) NightMode.NIGHT else NightMode.NOTNIGHT),
        theme = "android:Theme.Material.NoActionBar",
    )

    /** The sound pickers need somewhere to register; nothing is ever launched in a screenshot. */
    private val fakeRegistryOwner = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) = Unit
        }
    }

    private val daily = (1..7).toSet()
    private val sample = listOf(
        Alarm(id = 1, hour = 4, minute = 48, days = daily, mission = null),
        Alarm(id = 2, hour = 4, minute = 53, days = daily, mission = null),
        Alarm(id = 3, hour = 4, minute = 56, days = daily, mission = MathMission()),
        Alarm(id = 6, hour = 10, minute = 35, mission = null, quickAt = System.currentTimeMillis() + 1_800_000),
        Alarm(id = 4, hour = 17, minute = 57, days = setOf(3, 6), label = "Tower", mission = null),
        Alarm(id = 5, hour = 16, minute = 39, enabled = false, mission = null),
    )

    private val morning = listOf(
        Alarm(id = 1, hour = 4, minute = 50, days = daily, mission = null),
        Alarm(id = 2, hour = 4, minute = 54, days = daily, mission = null, linkedTo = 1),
        Alarm(id = 3, hour = 4, minute = 59, days = daily, mission = MathMission(), linkedTo = 1),
        Alarm(id = 4, hour = 17, minute = 57, days = setOf(3, 6), label = "Tower", mission = null, enabled = false),
    )
    private val linkedOn = Settings(accent = accent, linkedAlarms = true, latestBuild = 99)

    private fun shot(alarms: List<Alarm> = sample, settings: Settings = Settings(accent = accent), content: @Composable () -> Unit) {
        AlarmRepository.showForPreview(alarms)
        AppSettings.showForPreview(settings)
        paparazzi.snapshot {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides fakeRegistryOwner) {
                AlarmoTheme(dark, accent) { Box(Modifier.fillMaxSize().appBackground()) { content() } }
            }
        }
    }

    @Test fun colorWheel() = shot { ColorWheelDialog(0xFF4DABF7.toInt(), onPick = {}, onDismiss = {}) }
    @Test fun listLinked() = shot(morning, linkedOn) { AlarmListScreen(onEdit = {}, onAdd = {}) }
    @Test fun listLinkedClosed() = shot(morning.map { if (it.id == 1) it.copy(linkOpen = false) else it }, linkedOn.copy(latestBuild = 0)) {
        AlarmListScreen(onEdit = {}, onAdd = {})
    }
    @Test fun editorLinked() = shot(morning, linkedOn) { AlarmEditorScreen(morning[1].copy(minute = 40), defaultsMode = false, onClose = {}) }
    @Test fun whatsNew() = shot { WhatsNewDialog(Changelog.entries) {} }
    @Test fun list() = shot { AlarmListScreen(onEdit = {}, onAdd = {}) }
    @Test fun editor() = shot { AlarmEditorScreen(sample[2].copy(label = "Gym"), defaultsMode = false, onClose = {}) }
    @Test fun mission() = shot { MathMissionSheet(MathMission(), onClose = {}, onComplete = {}, onPreview = {}) }
    @Test fun quick() = shot { QuickAlarmSheet(onClose = {}) }
    @Test fun ringing() = shot { RingScreen(sample[4].copy(snooze = true), preview = true, muted = true, {}, {}, {}, {}, onSnooze = {}) }
    @Test fun settings() = shot { SettingsScreen({}, {}, {}) }
    @Test fun advanced() = shot { AdvancedSettingsScreen(onBack = {}) }
}
