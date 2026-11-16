package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalPreferencesRepository
import com.example.data.model.SavedCube
import com.example.data.model.SolveRecord
import com.example.ui.i18n.AppStrings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Rubik Master", appName)
  }

  @Test
  fun `guest mode persists offline data locally without authentication`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = LocalPreferencesRepository(context)

    prefsRepo.setGuestMode(true)
    assertTrue(prefsRepo.preferencesFlow.first().guestMode)

    val cubeId = prefsRepo.saveGuestCube(
      SavedCube(
        name = "Offline 3x3",
        puzzleId = "cube_3x3",
        dimension = 3L,
        stateString = "UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB",
        solutionMoves = "R U R'",
        moveCount = 3L
      )
    ).getOrThrow()

    val recordId = prefsRepo.addGuestSolveRecord(
      SolveRecord(
        puzzleId = "cube_3x3",
        dimension = 3L,
        scramble = "R U R'",
        durationMs = 12340L
      )
    ).getOrThrow()

    val savedCubes = prefsRepo.guestSavedCubesFlow.first()
    val solveRecords = prefsRepo.guestSolveRecordsFlow.first()
    assertTrue(savedCubes.any { it.id == cubeId && it.name == "Offline 3x3" })
    assertTrue(solveRecords.any { it.id == recordId && it.durationMs == 12340L })
  }

  @Test
  fun `language and theme customization persist and resolve strings`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = LocalPreferencesRepository(context)

    prefsRepo.setLanguage("en")
    prefsRepo.setThemeMode("light")
    prefsRepo.setAccentTheme("emerald")

    val prefs = prefsRepo.preferencesFlow.first()
    assertEquals("en", prefs.language)
    assertEquals("light", prefs.themeMode)
    assertEquals("emerald", prefs.accentTheme)

    val enStrings = AppStrings.forLanguage(prefs.language)
    assertTrue(enStrings.isEn)
    assertEquals("Settings", enStrings.settings)

    prefsRepo.setLanguage("vi")
    val viStrings = AppStrings.forLanguage(prefsRepo.preferencesFlow.first().language)
    assertFalse(viStrings.isEn)
    assertEquals("Cài đặt", viStrings.settings)
  }
}
