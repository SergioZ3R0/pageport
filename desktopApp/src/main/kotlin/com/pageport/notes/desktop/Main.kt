package com.pageport.notes.desktop

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.pageport.notes.core.PageportLog

fun main() {
  DesktopLog.init(DesktopStore.dataDir(), APP_VERSION)
  PageportLog.sink = { tag, message -> DesktopLog.log(tag, message) }
  application {
    val env = remember { DesktopEnvironment() }
    val activeId = env.activeProfileId
    val container = remember(activeId) { DesktopContainer(env.profileDir(activeId)) }
    val controller = remember(activeId) { DesktopController(container, env) }
    val systemDark = remember { systemPrefersDark() }
    DisposableEffect(activeId) {
      onDispose { controller.dispose() }
    }
    val profile = env.activeProfile
    Window(
      onCloseRequest = ::exitApplication,
      title = if (profile.isDefault) "Pageport" else "Pageport - ${profile.name}",
      icon = painterResource("pageport.png"),
      state = rememberWindowState(width = 1120.dp, height = 780.dp),
      onPreviewKeyEvent = { event ->
        if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
          when {
            event.key == Key.V && event.isShiftPressed -> {
              controller.togglePreview()
              true
            }
            event.key == Key.N && event.isShiftPressed -> {
              controller.showNewFolderDialog = true
              true
            }
            event.key == Key.N -> {
              controller.newNote()
              true
            }
            event.key == Key.S -> {
              controller.refreshNow()
              true
            }
            event.key == Key.B -> {
              controller.toggleSidebar()
              true
            }
            event.key == Key.W -> {
              controller.activeNoteId?.let { controller.closeTab(it) }
              true
            }
            event.key == Key.P -> {
              controller.requestSearchFocus()
              true
            }
            else -> false
          }
        } else {
          false
        }
      },
    ) {
      DesktopTheme(themePreference = controller.themePreference, systemDark = systemDark) {
        DesktopApp(controller)
      }
    }
  }
}
