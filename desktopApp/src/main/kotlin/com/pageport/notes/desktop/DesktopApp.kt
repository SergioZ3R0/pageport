package com.pageport.notes.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import com.pageport.notes.core.AvailableUpdate
import com.pageport.notes.core.LocalNote
import com.pageport.notes.core.Markdown
import com.pageport.notes.core.SyncSummary
import com.pageport.notes.core.TaskStatus
import com.pageport.notes.core.ThemeCatalog
import com.pageport.notes.core.ThemeId
import com.pageport.notes.core.ThemePalette
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private const val SETUP_STEPS =
  "1. Open console.cloud.google.com and create (or pick) a project.\n" +
    "2. Enable the Google Drive API.\n" +
    "3. Configure the OAuth consent screen (External), add your Gmail as a test user, add the scope …/auth/drive.file and publish the app to production when you are ready.\n" +
    "4. Credentials → Create credentials → OAuth client ID → Desktop app. Copy the Client ID and the Client secret."

@Composable
fun DesktopApp(controller: DesktopController) {
  Box(Modifier.fillMaxSize()) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
      if (controller.showSetup) SetupPane(controller) else MainShell(controller)
    }
    controller.dragState?.let { drag -> DragGhost(drag) }
    controller.taskDrag?.let { drag -> TaskDragGhost(drag) }
  }
  if (controller.showThemeDialog) {
    DesktopThemeDialog(
      currentPreference = controller.themePreference,
      onSelect = { controller.setTheme(it) },
      onDismiss = { controller.showThemeDialog = false },
    )
  }
  controller.availableUpdate?.let { update ->
    UpdateAvailableDialog(
      update = update,
      onOpen = controller::openUpdatePage,
      onSkip = controller::skipUpdateVersion,
      onLater = controller::dismissUpdate,
    )
  }
  controller.updateMessage?.let { message ->
    AlertDialog(
      onDismissRequest = controller::dismissUpdateMessage,
      title = { Text("Updates") },
      text = { Text(message) },
      confirmButton = { TextButton(onClick = controller::dismissUpdateMessage) { Text("OK") } },
    )
  }
}

@Composable
private fun UpdateAvailableDialog(update: AvailableUpdate, onOpen: () -> Unit, onSkip: () -> Unit, onLater: () -> Unit) {
  AlertDialog(
    onDismissRequest = onLater,
    title = { Text("Update available: Pageport ${update.version}") },
    text = {
      Column(Modifier.widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "You have Pageport $APP_VERSION installed. Version ${update.version} is available on GitHub.",
          style = MaterialTheme.typography.bodyMedium,
        )
        update.releaseName?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
        Text(
          "Open the release page to download and install it. If you skip this release you won't be reminded again until a newer version comes out.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = { Button(onClick = onOpen) { Text("Open release page") } },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onSkip) { Text("Don't show again for ${update.version}") }
        TextButton(onClick = onLater) { Text("Later") }
      }
    },
  )
}

// ---- Setup -----------------------------------------------------------------------------------

@Composable
private fun SetupPane(controller: DesktopController) {
  Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Google Cloud setup", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = { controller.showThemeDialog = true }) { Text("Theme") }
      }
      Text(
        "Profile: ${controller.activeProfile.name}" + if (controller.activeProfile.isDefault) "" else " (separate Google account, Drive and notes database)",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )
      if (controller.connected) {
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
          Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text("Connected as ${controller.email ?: "your Google account"}", style = MaterialTheme.typography.titleSmall)
            Text("Using your own OAuth client", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
      Text(
        "Pageport works with your own Google Cloud project. Create an OAuth client of type “Desktop app” in your project and paste its credentials here. They are stored only on this computer.",
        style = MaterialTheme.typography.bodyMedium,
      )
      Text(SETUP_STEPS, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 19.sp)
      OutlinedTextField(
        value = controller.setupClientId,
        onValueChange = {
          controller.setupClientId = it
          controller.setupMessage = null
        },
        label = { Text("Client ID") },
        singleLine = true,
        enabled = !controller.setupBusy,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = controller.setupClientSecret,
        onValueChange = {
          controller.setupClientSecret = it
          controller.setupMessage = null
        },
        label = { Text("Client secret") },
        singleLine = true,
        enabled = !controller.setupBusy,
        modifier = Modifier.fillMaxWidth(),
      )
      if (controller.setupBusy) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
          Spacer(Modifier.width(10.dp))
          Text("Complete the sign-in in your browser…", style = MaterialTheme.typography.bodyMedium)
        }
      } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = controller::signIn,
            enabled = controller.setupClientId.isNotBlank() && controller.setupClientSecret.isNotBlank(),
          ) {
            Text("Sign in with Google")
          }
          if (controller.connected) {
            OutlinedButton(onClick = controller::closeSetup) { Text("Back to notes") }
          }
        }
      }
      controller.setupMessage?.let { message ->
        Text(
          message,
          style = MaterialTheme.typography.bodyMedium,
          color = if (controller.setupError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
      }
      if (controller.connected) {
        TextButton(onClick = controller::disconnect) { Text("Disconnect from Google Drive") }
      }
    }
  }
}

// ---- Main shell: top bar + sidebar tree + tabs/editor + status bar --------------------------

@Composable
private fun MainShell(c: DesktopController) {
  Column(Modifier.fillMaxSize()) {
    Row(
      Modifier.fillMaxWidth().padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TextButton(onClick = c::toggleSidebar, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
        Text("☰", style = MaterialTheme.typography.titleMedium)
      }
      Spacer(Modifier.width(4.dp))
      Text("Pageport", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
      Spacer(Modifier.weight(1f))
      // Google Drive sync status, Sync now and OAuth setup live in the bottom status bar.
      TextButton(onClick = c::toggleTaskBoard) { Text(if (c.showTaskBoard) "Notes" else "Tasks") }
      TextButton(onClick = c::togglePreview, enabled = c.activeNoteId != null) { Text(if (c.showPreview) "Edit" else "Preview") }
      TextButton(onClick = c::toggleOutline) { Text("Outline") }
      TextButton(onClick = { c.showThemeDialog = true }) { Text("Theme") }
      TextButton(onClick = { c.showFolderDialog = true }) { Text("Docs folder") }
      TextButton(onClick = { c.showLogsDialog = true }) { Text("Logs") }
    }
    HorizontalDivider()

    Row(Modifier.weight(1f).fillMaxWidth()) {
      if (c.sidebarVisible) {
        SidebarPane(c, Modifier.width(c.sidebarWidth.dp).fillMaxHeight())
        val density = LocalDensity.current
        Box(
          Modifier
            .width(5.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            .draggable(
              orientation = Orientation.Horizontal,
              state = rememberDraggableState { delta -> c.sidebarWidth = (c.sidebarWidth + delta / density.density).coerceIn(200f, 480f) },
            )
        )
      }
      Column(Modifier.weight(1f).fillMaxHeight()) {
        if (c.showTaskBoard) {
          TaskBoardPane(c, Modifier.weight(1f).fillMaxWidth())
        } else {
          TabStrip(c)
          HorizontalDivider()
          Box(Modifier.weight(1f).fillMaxWidth()) {
            if (c.activeNoteId == null) {
              EmptyEditor()
            } else {
              Row(Modifier.fillMaxSize()) {
                if (c.showPreview) {
                  PreviewPane(c, Modifier.weight(1f).fillMaxHeight())
                } else {
                  EditorPane(c, Modifier.weight(1f).fillMaxHeight())
                }
                if (c.showOutline) {
                  Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
                  OutlinePanel(c, Modifier.width(250.dp).fillMaxHeight())
                }
              }
            }
          }
        }
        HorizontalDivider()
        StatusBar(c)
      }
    }
  }

  if (c.showFolderDialog) {
    FolderBridgeDialog(c)
  }

  if (c.showProfilesDialog) {
    ProfilesDialog(c)
  }

  if (c.showLogsDialog) {
    LogsDialog(c)
  }

  if (c.showNewFolderDialog) {
    NewFolderDialog(
      onDismiss = { c.showNewFolderDialog = false },
      onCreate = { name ->
        c.createFolder(name)
        c.showNewFolderDialog = false
      },
    )
  }
  c.noteToDelete?.let { note ->
    AlertDialog(
      onDismissRequest = { c.noteToDelete = null },
      title = { Text("Delete note?") },
      text = { Text("“${note.title.ifBlank { "Untitled" }}” will be moved to the Google Drive trash on the next sync.") },
      confirmButton = {
        TextButton(onClick = {
          c.deleteNote(note)
          c.noteToDelete = null
        }) { Text("Delete") }
      },
      dismissButton = { TextButton(onClick = { c.noteToDelete = null }) { Text("Cancel") } },
    )
  }
  c.folderToDelete?.let { path ->
    AlertDialog(
      onDismissRequest = { c.folderToDelete = null },
      title = { Text("Delete folder?") },
      text = { Text("“${path.substringAfterLast('/')}” and everything inside it (notes and subfolders) will be moved to the Google Drive trash on the next sync.") },
      confirmButton = {
        TextButton(onClick = {
          c.deleteFolder(path)
          c.folderToDelete = null
        }) { Text("Delete") }
      },
      dismissButton = { TextButton(onClick = { c.folderToDelete = null }) { Text("Cancel") } },
    )
  }
  c.noteToMove?.let { note ->
    MoveDialog(
      note = note,
      folders = c.allFolderPaths,
      onDismiss = { c.noteToMove = null },
      onMove = { folder ->
        c.moveNote(note, folder)
        c.noteToMove = null
      },
    )
  }
  if (c.showBulkDeleteDialog) {
    val noteCount = c.selectionNoteCount
    val folderCount = c.selectionFolderCount
    val itemLabel = "${noteCount + folderCount} selected item" + if (noteCount + folderCount == 1) "" else "s"
    AlertDialog(
      onDismissRequest = { c.showBulkDeleteDialog = false },
      title = { Text("Delete $itemLabel?") },
      text = {
        Text(
          "$noteCount note(s) and $folderCount folder(s) will be moved to the Google Drive trash on the next sync." +
            if (folderCount > 0) " Selected folders are deleted together with everything inside them." else "",
        )
      },
      confirmButton = {
        TextButton(onClick = { c.deleteSelection() }) { Text("Delete") }
      },
      dismissButton = { TextButton(onClick = { c.showBulkDeleteDialog = false }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun SidebarPane(c: DesktopController, modifier: Modifier = Modifier) {
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(c.searchFocusRequest) {
    if (c.searchFocusRequest > 0) runCatching { focusRequester.requestFocus() }
  }
  Column(modifier) {
    Box(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp)) {
      var profileMenuOpen by remember { mutableStateOf(false) }
      TextButton(
        onClick = { profileMenuOpen = true },
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
      ) {
        Text(
          "Profile: ${c.activeProfile.name} ▾",
          style = MaterialTheme.typography.labelLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      DropdownMenu(expanded = profileMenuOpen, onDismissRequest = { profileMenuOpen = false }) {
        c.profiles.forEach { profile ->
          DropdownMenuItem(
            text = { Text(if (profile.id == c.activeProfile.id) "✓ ${profile.name}" else profile.name) },
            onClick = {
              profileMenuOpen = false
              if (profile.id != c.activeProfile.id) c.switchProfile(profile.id)
            },
          )
        }
        HorizontalDivider()
        DropdownMenuItem(
          text = { Text("Manage profiles…") },
          onClick = {
            profileMenuOpen = false
            c.showProfilesDialog = true
          },
        )
      }
    }
    Row(
      Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedButton(
        onClick = { c.newNote() },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        enabled = !c.selectionMode,
        modifier = Modifier.weight(1f),
      ) { Text("+ Note", maxLines = 1) }
      OutlinedButton(
        onClick = { c.showNewFolderDialog = true },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        enabled = !c.selectionMode,
        modifier = Modifier.weight(1f),
      ) { Text("+ Folder", maxLines = 1) }
      TextButton(
        onClick = c::toggleSelectionMode,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
      ) { Text(if (c.selectionMode) "Done" else "Select", style = MaterialTheme.typography.labelMedium, maxLines = 1) }
    }
    if (c.selectionMode) {
      Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          "${c.selection.count} selected",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f),
        )
        if (!c.selection.isEmpty) {
          TextButton(
            onClick = c::clearSelection,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
          ) { Text("Clear", style = MaterialTheme.typography.labelMedium) }
        }
        TextButton(
          onClick = { c.showBulkDeleteDialog = true },
          enabled = !c.selection.isEmpty,
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
        ) { Text("Delete…", style = MaterialTheme.typography.labelMedium) }
      }
      Spacer(Modifier.height(4.dp))
    }
    OutlinedTextField(
      value = c.searchQuery,
      onValueChange = { c.searchQuery = it },
      placeholder = { Text("Search notes (Ctrl+P)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
      singleLine = true,
      textStyle = MaterialTheme.typography.bodySmall,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).focusRequester(focusRequester),
    )
    Spacer(Modifier.height(6.dp))
    if (c.searchQuery.isNotBlank()) {
      val results = c.searchResults
      Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 6.dp)) {
        if (results.isEmpty()) {
          Text("No matches", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(10.dp))
        }
        results.forEach { note ->
          Column(
            Modifier.fillMaxWidth().padding(vertical = 1.dp).clip(RoundedCornerShape(6.dp)).clickable { c.openNote(note) }.padding(horizontal = 8.dp, vertical = 6.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                note.title.ifBlank { "Untitled" },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Text(
                if (note.folder.isEmpty()) "Pageport" else note.folder,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 100.dp),
              )
            }
            val snippet = c.snippetFor(note)
            if (snippet.isNotBlank()) {
              Text(
                snippet,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (note.tags.isNotEmpty()) {
              Text(
                note.tags.joinToString(" ") { "#$it" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
              )
            }
          }
        }
      }
    } else {
      Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 6.dp)) {
        val rootIsDropTarget = c.dropTargetFolder == ""
        Row(
          Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
            .background(
              when {
                rootIsDropTarget -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                c.selectedFolder.isEmpty() -> MaterialTheme.colorScheme.surfaceVariant
                else -> Color.Transparent
              }
            )
            .then(if (rootIsDropTarget) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp)) else Modifier)
            .clickable { c.selectFolder("") }
            .onGloballyPositioned { c.registerFolderBounds("", it.boundsInRoot()) }
            .padding(horizontal = 6.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("▾", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(16.dp))
          Text("Pageport", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        FolderChildren(c, folder = "", depth = 0)
        Spacer(Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun FolderChildren(c: DesktopController, folder: String, depth: Int) {
  val prefix = if (folder.isEmpty()) "" else "$folder/"
  val subfolders =
    c.allFolderPaths.filter { it.startsWith(prefix) && it.length > prefix.length && !it.substring(prefix.length).contains('/') }
  subfolders.forEach { path ->
    FolderNode(c, path = path, name = path.substringAfterLast('/'), depth = depth)
  }
  c.notesInFolder(folder).forEach { note ->
    TreeNoteRow(c, note = note, depth = depth)
  }
}

@Composable
private fun FolderNode(c: DesktopController, path: String, name: String, depth: Int) {
  val expanded = path in c.expandedFolders
  val selected = c.selectedFolder == path
  val isDropTarget = c.dropTargetFolder == path
  val checked = c.selectionMode && c.isFolderSelected(path)
  var rowCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
  Row(
    Modifier.fillMaxWidth().padding(start = (depth * 14).dp, top = 1.dp, bottom = 1.dp)
      .clip(RoundedCornerShape(6.dp))
      .background(
        when {
          isDropTarget -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
          checked -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
          selected && !c.selectionMode -> MaterialTheme.colorScheme.surfaceContainer
          else -> Color.Transparent
        }
      )
      .then(if (isDropTarget) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp)) else Modifier)
      .clickable {
        if (c.selectionMode) {
          c.toggleFolderSelected(path)
        } else {
          c.selectFolder(path)
          c.toggleFolder(path)
        }
      }
      .onGloballyPositioned {
        rowCoordinates = it
        c.registerFolderBounds(path, it.boundsInRoot())
      }
      .pointerInput(path, c.selectionMode) {
        detectDragGestures(
          onDragStart = { offset ->
            if (c.selectionMode) return@detectDragGestures
            val coordinates = rowCoordinates
            if (coordinates != null && coordinates.isAttached) {
              c.startFolderDrag(path, coordinates.localToRoot(offset))
            }
          },
          onDrag = { change, dragAmount ->
            change.consume()
            val current = c.dragState?.position ?: return@detectDragGestures
            c.updateDrag(current + dragAmount)
          },
          onDragEnd = { c.endDrag() },
          onDragCancel = { c.cancelDrag() },
        )
      }
      .padding(start = 6.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (c.selectionMode) {
      TreeCheck(checked = checked, onClick = { c.toggleFolderSelected(path) })
      Spacer(Modifier.width(4.dp))
    }
    Text(
      if (expanded) "▾" else "▸",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier =
        Modifier.width(16.dp).then(
          if (c.selectionMode) {
            Modifier.clip(RoundedCornerShape(3.dp)).clickable { c.toggleFolder(path) }.padding(horizontal = 2.dp)
          } else {
            Modifier
          }
        ),
    )
    Text(
      name,
      style = MaterialTheme.typography.bodyMedium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (!c.selectionMode) {
      SmallMenuButton(
        items =
          listOf(
            "New note" to {
              c.selectFolder(path)
              c.newNote()
            },
            "New folder" to {
              c.selectFolder(path)
              c.showNewFolderDialog = true
            },
            "Move to…" to {},
            "Delete folder…" to { c.folderToDelete = path },
          ).filter { it.first != "Move to…" },
      )
    }
  }
  if (expanded) FolderChildren(c, folder = path, depth = depth + 1)
}

@Composable
private fun TreeNoteRow(c: DesktopController, note: LocalNote, depth: Int) {
  val selected = c.activeNoteId == note.id
  val checked = c.selectionMode && c.isNoteSelected(note.id)
  var rowCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
  Row(
    Modifier.fillMaxWidth().padding(start = (depth * 14).dp, top = 1.dp, bottom = 1.dp)
      .clip(RoundedCornerShape(6.dp))
      .background(
        when {
          checked -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
          selected && !c.selectionMode -> MaterialTheme.colorScheme.surfaceContainer
          else -> Color.Transparent
        }
      )
      .clickable {
        if (c.selectionMode) c.toggleNoteSelected(note.id) else c.openNote(note)
      }
      .onGloballyPositioned { rowCoordinates = it }
      .pointerInput(note.id, c.selectionMode) {
        detectDragGestures(
          onDragStart = { offset ->
            if (c.selectionMode) return@detectDragGestures
            val coordinates = rowCoordinates
            if (coordinates != null && coordinates.isAttached) {
              c.startNoteDrag(note, coordinates.localToRoot(offset))
            }
          },
          onDrag = { change, dragAmount ->
            change.consume()
            val current = c.dragState?.position ?: return@detectDragGestures
            c.updateDrag(current + dragAmount)
          },
          onDragEnd = { c.endDrag() },
          onDragCancel = { c.cancelDrag() },
        )
      }
      .padding(start = if (c.selectionMode) 8.dp else 22.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (c.selectionMode) {
      TreeCheck(checked = checked, onClick = { c.toggleNoteSelected(note.id) })
      Spacer(Modifier.width(6.dp))
    }
    Text(
      note.title.ifBlank { "Untitled" },
      style = MaterialTheme.typography.bodyMedium,
      color = if (selected && !c.selectionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (note.dirty) {
      Text("●", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(horizontal = 3.dp))
    }
    if (!c.selectionMode) {
      SmallMenuButton(
        items =
          listOf(
            "Move to folder…" to { c.noteToMove = note },
            "Delete note…" to { c.noteToDelete = note },
          ),
      )
    }
  }
}

@Composable
private fun TreeCheck(checked: Boolean, onClick: () -> Unit) {
  Box(
    Modifier.size(16.dp).clip(RoundedCornerShape(3.dp))
      .background(if (checked) MaterialTheme.colorScheme.error else Color.Transparent)
      .border(1.dp, if (checked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline, RoundedCornerShape(3.dp))
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    if (checked) {
      Text("✓", color = MaterialTheme.colorScheme.onError, fontSize = 11.sp, lineHeight = 11.sp)
    }
  }
}

@Composable
private fun DragGhost(drag: DesktopController.DragState) {
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = MaterialTheme.colorScheme.primaryContainer,
    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    shadowElevation = 6.dp,
    modifier = Modifier.offset { IntOffset(drag.position.x.roundToInt() + 14, drag.position.y.roundToInt() + 10) },
  ) {
    Text(
      if (drag.kind == DesktopController.DragKind.FOLDER) "▸ ${drag.title}" else drag.title,
      style = MaterialTheme.typography.labelMedium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.widthIn(max = 200.dp).padding(horizontal = 10.dp, vertical = 5.dp),
    )
  }
}

@Composable
private fun SmallMenuButton(items: List<Pair<String, () -> Unit>>) {
  var open by remember { mutableStateOf(false) }
  Box {
    Text(
      "⋯",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { open = true }.padding(horizontal = 6.dp, vertical = 1.dp),
    )
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
      items.forEach { (label, action) ->
        DropdownMenuItem(
          text = { Text(label) },
          onClick = {
            open = false
            action()
          },
        )
      }
    }
  }
}

@Composable
private fun TabStrip(c: DesktopController) {
  if (c.openTabs.isEmpty()) return
  Row(
    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    c.openTabs.forEach { id ->
      val active = c.activeNoteId == id
      val note = c.allNotes.firstOrNull { it.id == id && !it.deleted }
      val title = if (active) c.editorTitle.ifBlank { "Untitled" } else note?.title?.ifBlank { "Untitled" } ?: "Untitled"
      Row(
        Modifier.padding(end = 4.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(if (active) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
          .clickable { c.activateTab(id) }
          .padding(start = 10.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          title,
          style = MaterialTheme.typography.bodySmall,
          color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.widthIn(max = 180.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          "×",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { c.closeTab(id) }.padding(horizontal = 4.dp),
        )
      }
    }
  }
}

@Composable
private fun EditorPane(c: DesktopController, modifier: Modifier = Modifier) {
  Column(modifier.padding(horizontal = 26.dp, vertical = 14.dp)) {
    BasicTextField(
      value = c.editorTitle,
      onValueChange = c::onTitleChange,
      textStyle = MaterialTheme.typography.headlineSmall.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold),
      cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
      decorationBox = { inner ->
        Box {
          if (c.editorTitle.isEmpty()) {
            Text("Title", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
          }
          inner()
        }
      },
    )
    Spacer(Modifier.height(4.dp))
    Text(
      "Folder: " + if (c.editorFolder.isEmpty()) "Pageport" else "Pageport / ${c.editorFolder}",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
      value = c.tagsText,
      onValueChange = c::onTagsChange,
      placeholder = { Text("Tags (comma separated)", style = MaterialTheme.typography.bodySmall) },
      singleLine = true,
      textStyle = MaterialTheme.typography.bodySmall,
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(6.dp))
    DesktopStatusDropdown(status = c.editorStatus, onSelect = c::onStatusChange)
    Spacer(Modifier.height(10.dp))
    HorizontalDivider()
    Spacer(Modifier.height(10.dp))
    BasicTextField(
      value = c.editorBody,
      onValueChange = c::onBodyChange,
      textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, lineHeight = 24.sp),
      cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
      modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
      decorationBox = { inner ->
        Box {
          if (c.editorBody.isEmpty()) {
            Text("Start writing…", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
          }
          inner()
        }
      },
    )
  }
}

@Composable
private fun PreviewPane(c: DesktopController, modifier: Modifier = Modifier) {
  val note = c.allNotes.firstOrNull { it.id == c.activeNoteId && !it.deleted }
  val blocks = remember(c.editorBody) { Markdown.parse(c.editorBody) }
  val listState = rememberLazyListState()
  LaunchedEffect(c.outlineScrollRequest) {
    if (c.outlineScrollRequest > 0 && c.outlineScrollIndex in blocks.indices) {
      listState.scrollToItem(c.outlineScrollIndex)
    }
  }
  Column(modifier.padding(horizontal = 26.dp, vertical = 14.dp)) {
    Text(
      c.editorTitle.ifBlank { "Untitled" },
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    if (c.editorTags.isNotEmpty()) {
      Spacer(Modifier.height(6.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        c.editorTags.forEach { tag ->
          Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(6.dp)) {
            Text(
              "#$tag",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.clickable { c.searchQuery = "tag:$tag"; c.requestSearchFocus() }.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }
    }
    Spacer(Modifier.height(10.dp))
    HorizontalDivider()
    Spacer(Modifier.height(10.dp))
    if (blocks.isEmpty()) {
      Text("Nothing to preview yet.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
      MarkdownPreview(
        blocks = blocks,
        listState = listState,
        onLink = { kind, target -> c.openLink(kind, target, note) },
        modifier = Modifier.fillMaxSize(),
      )
    }
  }
}

@Composable
private fun OutlinePanel(c: DesktopController, modifier: Modifier = Modifier) {
  val blocks = remember(c.editorBody) { Markdown.parse(c.editorBody) }
  val outline = remember(blocks) { Markdown.outline(blocks) }
  val backlinks = c.backlinks
  Column(modifier.background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp)) {
    Text("Outline", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(6.dp))
    if (outline.isEmpty()) {
      Text("No headings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
      Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        outline.forEach { item ->
          Text(
            text = item.text.ifBlank { "-" },
            style = MaterialTheme.typography.bodySmall,
            color = if (item.level == 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(start = ((item.level - 1) * 10).dp, top = 1.dp, bottom = 1.dp)
              .clip(RoundedCornerShape(4.dp)).clickable { c.jumpToHeading(item.blockIndex) }.padding(horizontal = 4.dp, vertical = 4.dp),
          )
        }
      }
    }
    Spacer(Modifier.height(12.dp))
    HorizontalDivider()
    Spacer(Modifier.height(10.dp))
    Text("Backlinks", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(6.dp))
    if (backlinks.isEmpty()) {
      Text("No notes link here", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
      backlinks.forEach { note ->
        Text(
          text = note.title.ifBlank { "Untitled" },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).clickable { c.openNote(note) }.padding(horizontal = 4.dp, vertical = 4.dp),
        )
      }
    }
  }
}

@Composable
private fun EmptyEditor() {
  Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
    Text("No note open", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(6.dp))
    Text(
      "Pick a note in the sidebar or create a new one. Drag a note or a folder onto a folder to move it. Ctrl+N new note · Ctrl+Shift+N new folder · Ctrl+P search · Ctrl+B toggle sidebar · Ctrl+W close tab · Ctrl+S sync now · Ctrl+Shift+V preview",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun StatusLink(text: String, onClick: () -> Unit) {
  Text(
    text,
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.primary,
    maxLines = 1,
    modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 2.dp),
  )
}

@Composable
private fun StatusBar(c: DesktopController) {
  Row(
    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Bottom-left corner: current version (click it to check for updates manually).
    StatusLink("Pageport $APP_VERSION", onClick = { c.checkForUpdates(manual = true) })
    Spacer(Modifier.width(6.dp))
    if (c.syncState is DesktopSyncState.Syncing) {
      CircularProgressIndicator(Modifier.size(11.dp), strokeWidth = 1.5.dp)
      Spacer(Modifier.width(4.dp))
    }
    Text(syncText(c), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    if (c.connected && c.syncState !is DesktopSyncState.Syncing) {
      Spacer(Modifier.width(4.dp))
      StatusLink("Sync now", onClick = c::refreshNow)
    }
    c.lastDeleted?.let { batch ->
      Spacer(Modifier.width(8.dp))
      Text(batch.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
      StatusLink("Undo", onClick = c::undoDelete)
    }
    Spacer(Modifier.weight(1f))
    if (c.activeNoteId != null) {
      val words = c.editorBody.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
      Text("$words words  ·  Markdown", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(Modifier.width(14.dp))
    }
    Text(
      "Folder: " + if (c.selectedFolder.isEmpty()) "Pageport" else "Pageport / ${c.selectedFolder}",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (c.localFolder != null) {
      Spacer(Modifier.width(14.dp))
      Text(
        c.folderStatus ?: "Docs folder active",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = 260.dp),
      )
    }
    Spacer(Modifier.width(10.dp))
    StatusLink(if (c.connected) "Google Cloud OAuth setup" else "Connect Google Drive", onClick = c::openSetup)
  }
}

// ---- Local docs folder dialog ----------------------------------------------------------------

@Composable
private fun FolderBridgeDialog(c: DesktopController) {
  var path by remember { mutableStateOf(c.localFolder.orEmpty()) }
  // Existing configurations keep their current mapping; for a new path the Pageport folder
  // defaults to the local folder's own name (e.g. .../ldap_docu -> Pageport / ldap_docu).
  var target by remember { mutableStateOf(if (c.localFolder != null) c.localFolderTarget else "") }
  // Keep a configured target when changing paths; with no target yet (new config or legacy
  // root mapping) typing a path suggests the folder's own name (e.g. ldap_docu).
  var targetEdited by remember { mutableStateOf(c.localFolder != null && c.localFolderTarget.isNotEmpty()) }
  val normalizedTarget = LocalFolderBridge.normalizeTarget(target)
  AlertDialog(
    onDismissRequest = { c.showFolderDialog = false },
    title = { Text("Local docs folder") },
    text = {
      Column(Modifier.widthIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          "Point this at a normal folder on disk. Pageport exports your notes there as Markdown and imports changes made outside (Zed, VS Code, AI agents…); imported changes are uploaded to Google Drive on the next sync.",
          style = MaterialTheme.typography.bodySmall,
        )
        OutlinedTextField(
          value = path,
          onValueChange = { value ->
            path = value
            if (!targetEdited) target = LocalFolderBridge.defaultTargetFolder(value)
          },
          label = { Text("Folder path") },
          placeholder = {
            Text(
              if (System.getProperty("os.name").lowercase().contains("win")) "For example Documents\\ldap_docu"
              else "For example ~/ldap_docu"
            )
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(
          "Accepts ~, \$HOME, file:// paths, quotes and relative paths (resolved from your home folder). Symlinked folders are followed.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = target,
          onValueChange = {
            target = it
            targetEdited = true
          },
          label = { Text("Folder in Pageport (optional)") },
          placeholder = { Text("Leave empty for the Pageport root") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(
          if (normalizedTarget.isEmpty()) "Files map to the Pageport root (top level)."
          else "Files map inside Pageport / $normalizedTarget; that parent folder and its subfolders are created automatically. Leave empty to map to the root.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          "New .md files become new notes (title from the first “# Heading” or the file name). Deleting a note in Pageport deletes its file; deleting a file here does not delete the note; it is exported again.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        c.folderStatus?.let { status ->
          Text(status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Button(onClick = {
            c.configureLocalFolder(path, normalizedTarget)
            c.showFolderDialog = false
          }, enabled = path.isNotBlank()) { Text("Use folder") }
          if (c.localFolder != null) {
            OutlinedButton(onClick = { c.syncLocalFolderNow() }) { Text("Sync now") }
            TextButton(onClick = {
              c.configureLocalFolder(null)
              c.showFolderDialog = false
            }) { Text("Disable") }
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = { TextButton(onClick = { c.showFolderDialog = false }) { Text("Close") } },
  )
}

// ---- Task board -----------------------------------------------------------------------------

private fun desktopTaskStatusColor(status: String): Color =
  when (status) {
    TaskStatus.TODO -> Color(0xFF2563EB)
    TaskStatus.IN_PROGRESS -> Color(0xFF7C3AED)
    TaskStatus.ON_HOLD -> Color(0xFFD97706)
    TaskStatus.DONE -> Color(0xFF16A34A)
    else -> Color(0xFF6B7280)
  }

@Composable
private fun DesktopStatusDropdown(
  status: String,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
  includeNone: Boolean = true,
) {
  var open by remember { mutableStateOf(false) }
  Box(modifier) {
    OutlinedButton(
      onClick = { open = true },
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
    ) {
      Text(
        if (status.isEmpty()) "Task: none" else "Task: ${TaskStatus.label(status)}",
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
      )
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
      if (includeNone) {
        DropdownMenuItem(
          text = { Text("Remove from board") },
          onClick = {
            open = false
            onSelect("")
          },
        )
      }
      TaskStatus.ALL.forEach { option ->
        DropdownMenuItem(
          text = { Text(TaskStatus.label(option)) },
          onClick = {
            open = false
            onSelect(option)
          },
        )
      }
    }
  }
}

@Composable
private fun TaskBoardPane(c: DesktopController, modifier: Modifier = Modifier) {
  var showNewTask by remember { mutableStateOf(false) }
  Column(modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
      Text("Tasks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
      Text(
        "Drag cards between columns to change status",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(end = 10.dp),
      )
      OutlinedButton(
        onClick = { showNewTask = true },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
      ) { Text("+ New task") }
    }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      TaskStatus.ALL.forEach { status ->
        val columnTasks = c.allTasks.filter { it.status == status }.sortedByDescending { it.updatedAt }
        val accent = desktopTaskStatusColor(status)
        val isDropTarget = c.taskDropTarget == status
        Surface(
          modifier =
            Modifier.weight(1f).fillMaxHeight()
              .onGloballyPositioned { c.registerTaskColumnBounds(status, it.boundsInRoot()) }
              .then(if (isDropTarget) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier),
          shape = RoundedCornerShape(12.dp),
          color =
            if (isDropTarget) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ) {
          Column(Modifier.fillMaxSize().padding(8.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
              Box(Modifier.size(9.dp).clip(CircleShape).background(accent))
              Spacer(Modifier.width(6.dp))
              Text(TaskStatus.label(status), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
              Text(columnTasks.size.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (columnTasks.isEmpty()) {
              Text("No tasks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp))
            } else {
              Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                columnTasks.forEach { note -> DesktopTaskCard(c, note, accent) }
              }
            }
          }
        }
      }
    }
  }
  if (showNewTask) {
    DesktopNewTaskDialog(
      onDismiss = { showNewTask = false },
      onCreate = { title, status ->
        c.createTask(title, status)
        showNewTask = false
      },
    )
  }
}

@Composable
private fun TaskDragGhost(drag: DesktopController.TaskDragState) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.primaryContainer,
    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    shadowElevation = 6.dp,
    modifier = Modifier.offset { IntOffset(drag.position.x.roundToInt() + 14, drag.position.y.roundToInt() + 10) },
  ) {
    Text(
      drag.title,
      style = MaterialTheme.typography.labelMedium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.widthIn(max = 220.dp).padding(horizontal = 10.dp, vertical = 6.dp),
    )
  }
}

@Composable
private fun DesktopTaskCard(c: DesktopController, note: LocalNote, accent: Color) {
  var cardCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surface,
    shadowElevation = 1.dp,
    modifier =
      Modifier.fillMaxWidth()
        .onGloballyPositioned { cardCoordinates = it }
        .clip(RoundedCornerShape(8.dp))
        .clickable { c.openNote(note) }
        .pointerInput(note.id) {
          detectDragGestures(
            onDragStart = { offset ->
              val coordinates = cardCoordinates
              if (coordinates != null && coordinates.isAttached) {
                c.startTaskDrag(note, coordinates.localToRoot(offset))
              }
            },
            onDrag = { change, dragAmount ->
              change.consume()
              val current = c.taskDrag?.position ?: return@detectDragGestures
              c.updateTaskDrag(current + dragAmount)
            },
            onDragEnd = { c.endTaskDrag() },
            onDragCancel = { c.cancelTaskDrag() },
          )
        },
  ) {
    Column(Modifier.fillMaxWidth().padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp)) {
      Row(verticalAlignment = Alignment.Top) {
        Text(
          note.title.ifBlank { "Untitled" },
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(top = 2.dp),
        )
        SmallMenuButton(
          items =
            buildList {
              TaskStatus.ALL.forEach { option ->
                add((if (option == note.status) "✓ " else "") + TaskStatus.label(option) to { c.setTaskStatus(note, option) })
              }
              add("Remove from board" to { c.setTaskStatus(note, "") })
            }
        )
      }
      if (note.body.isNotBlank()) {
        Text(
          note.body.trim(),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(end = 8.dp),
        )
      }
      val meta =
        listOfNotNull(
            note.folder.takeIf { it.isNotEmpty() },
            note.tags.takeIf { it.isNotEmpty() }?.joinToString(" ") { "#$it" },
          )
          .joinToString("  ")
      if (meta.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
          Spacer(Modifier.width(5.dp))
          Text(
            meta,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun DesktopNewTaskDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
  var title by remember { mutableStateOf("") }
  var status by remember { mutableStateOf(TaskStatus.TODO) }
  val clean = title.trim()
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("New task") },
    text = {
      Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Task title (e.g. Review nodo3)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        DesktopStatusDropdown(status = status, onSelect = { status = it.ifEmpty { TaskStatus.TODO } }, includeNone = false)
      }
    },
    confirmButton = {
      Button(onClick = { onCreate(clean, status) }, enabled = clean.isNotEmpty()) { Text("Create") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

// ---- Logs dialog ----------------------------------------------------------------------------

@Composable
private fun LogsDialog(c: DesktopController) {
  AlertDialog(
    onDismissRequest = { c.showLogsDialog = false },
    title = { Text("Logs") },
    text = {
      Column(Modifier.widthIn(max = 760.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          "Log file: ${DesktopLog.path()?.toString() ?: "(not initialised)"}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SelectionContainer {
          Text(
            DesktopLog.recentLines(),
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
          )
        }
      }
    },
    confirmButton = { TextButton(onClick = { c.showLogsDialog = false }) { Text("Close") } },
  )
}

// ---- Profiles dialog ------------------------------------------------------------------------

@Composable
private fun ProfilesDialog(c: DesktopController) {
  var newName by remember { mutableStateOf("") }
  var reuseClient by remember { mutableStateOf(true) }
  var renamingId by remember { mutableStateOf<String?>(null) }
  var renameText by remember { mutableStateOf("") }
  var deletingId by remember { mutableStateOf<String?>(null) }
  AlertDialog(
    onDismissRequest = { c.showProfilesDialog = false },
    title = { Text("Profiles") },
    text = {
      Column(
        Modifier.widthIn(max = 600.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          "Each profile has its own Google account, Drive, notes database, settings and local docs folder. Theme is shared by all profiles.",
          style = MaterialTheme.typography.bodySmall,
        )
        c.profiles.forEach { profile ->
          val isActive = profile.id == c.activeProfile.id
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              if (renamingId == profile.id) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Profile name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                  )
                  Button(
                    onClick = {
                      c.renameProfile(profile.id, renameText)
                      renamingId = null
                    },
                    enabled = renameText.isNotBlank(),
                  ) { Text("Save") }
                  TextButton(onClick = { renamingId = null }) { Text("Cancel") }
                }
              } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Column(Modifier.weight(1f)) {
                    Text(profile.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                      when {
                        isActive -> "Active"
                        profile.isDefault -> "Default profile"
                        else -> "Separate profile"
                      },
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  if (!isActive) {
                    TextButton(onClick = { c.switchProfile(profile.id) }) { Text("Switch") }
                  }
                  TextButton(onClick = {
                    renamingId = profile.id
                    renameText = profile.name
                    deletingId = null
                  }) { Text("Rename") }
                  if (!profile.isDefault) {
                    TextButton(onClick = {
                      deletingId = if (deletingId == profile.id) null else profile.id
                      renamingId = null
                    }) { Text("Delete") }
                  }
                }
              }
              if (deletingId == profile.id) {
                Text(
                  "Delete “${profile.name}” from this computer? Its local notes database, sign-in and docs folder link are removed. Files in that Google Drive stay untouched.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  Button(onClick = {
                    c.deleteProfile(profile.id)
                    deletingId = null
                  }) { Text("Delete local data") }
                  TextButton(onClick = { deletingId = null }) { Text("Cancel") }
                }
              }
            }
          }
        }
        HorizontalDivider()
        Text("New profile", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
          value = newName,
          onValueChange = { newName = it },
          label = { Text("Name (for example Work)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(
            checked = reuseClient && c.hasOAuthClient,
            onCheckedChange = { reuseClient = it },
            enabled = c.hasOAuthClient,
          )
          Text(
            "Use the same OAuth client as “${c.activeProfile.name}” (then just sign in with the other Google account)",
            style = MaterialTheme.typography.bodySmall,
          )
        }
        Button(
          onClick = {
            c.createProfile(newName, reuseClient && c.hasOAuthClient)
            newName = ""
          },
          enabled = newName.isNotBlank(),
        ) { Text("Create & switch") }
      }
    },
    confirmButton = {},
    dismissButton = { TextButton(onClick = { c.showProfilesDialog = false }) { Text("Close") } },
  )
}

// ---- Dialogs ---------------------------------------------------------------------------------

@Composable
private fun NewFolderDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
  var name by remember { mutableStateOf("") }
  val normalized = DesktopStore.normalizeFolder(name)
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("New folder") },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        singleLine = true,
        placeholder = { Text("Folder name (use / for subfolders)") },
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      TextButton(onClick = { onCreate(normalized) }, enabled = normalized.isNotEmpty()) { Text("Create") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun MoveDialog(note: LocalNote, folders: List<String>, onDismiss: () -> Unit, onMove: (String) -> Unit) {
  var newFolder by remember { mutableStateOf("") }
  val normalized = DesktopStore.normalizeFolder(newFolder)
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Move to folder") },
    text = {
      Column(Modifier.widthIn(max = 460.dp)) {
        Text(
          note.title.ifBlank { "Untitled" },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Column(Modifier.verticalScroll(rememberScrollState()).height(220.dp)) {
          FolderChoice("Pageport (root)", selected = note.folder.isEmpty()) { onMove("") }
          folders.forEach { folder ->
            FolderChoice(folder, selected = note.folder == folder) { onMove(folder) }
          }
        }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = newFolder,
          onValueChange = { newFolder = it },
          singleLine = true,
          placeholder = { Text("New folder (use / for subfolders)") },
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = { onMove(normalized) }, enabled = normalized.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
          Text("Create & move")
        }
      }
    },
    confirmButton = {},
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun FolderChoice(label: String, selected: Boolean, onClick: () -> Unit) {
  Text(
    text = (if (selected) "● " else "○ ") + label,
    style = MaterialTheme.typography.bodyMedium,
    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 7.dp, horizontal = 4.dp),
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
  )
}

@Composable
private fun DesktopThemeDialog(currentPreference: String?, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
  val selected = ThemeCatalog.normalizePreference(currentPreference)
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Theme") },
    text = {
      Column(Modifier.verticalScroll(rememberScrollState())) {
        ThemeChoiceRow(
          label = "System (follow light/dark mode)",
          selected = selected == ThemeCatalog.PREF_SYSTEM,
          left = ThemeCatalog.palette(ThemeId.GITHUB_LIGHT_HIGH_CONTRAST),
          right = ThemeCatalog.palette(ThemeId.GITHUB_DARK_HIGH_CONTRAST),
          onClick = { onSelect(ThemeCatalog.PREF_SYSTEM) },
        )
        ThemeCatalog.all.forEach { palette ->
          ThemeChoiceRow(
            label = palette.displayName,
            selected = selected == palette.id.storageKey,
            left = palette,
            right = null,
            onClick = { onSelect(palette.id.storageKey) },
          )
        }
      }
    },
    confirmButton = {},
    dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
  )
}

@Composable
private fun ThemeChoiceRow(label: String, selected: Boolean, left: ThemePalette, right: ThemePalette?, onClick: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      Modifier.size(width = 52.dp, height = 30.dp)
        .clip(RoundedCornerShape(6.dp))
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
    ) {
      ThemeSwatchHalf(left, Modifier.weight(1f))
      if (right != null) ThemeSwatchHalf(right, Modifier.weight(1f))
    }
    Spacer(Modifier.width(12.dp))
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    RadioButton(selected = selected, onClick = null)
  }
}

@Composable
private fun ThemeSwatchHalf(palette: ThemePalette, modifier: Modifier) {
  Box(modifier.fillMaxHeight().background(Color(palette.background)), contentAlignment = Alignment.Center) {
    Text("Aa", color = Color(palette.primary), fontSize = 10.sp, fontWeight = FontWeight.Bold)
  }
}

// ---- Text helpers ----------------------------------------------------------------------------

private fun syncText(controller: DesktopController): String =
  when (val state = controller.syncState) {
    is DesktopSyncState.Syncing -> "Syncing with Google Drive…"
    is DesktopSyncState.Success -> summaryText(state.summary, state.at)
    is DesktopSyncState.Error -> state.message
    DesktopSyncState.Idle ->
      if (controller.connected) "Connected as ${controller.email ?: "your Google account"}" else "Not connected"
  }

private fun summaryText(summary: SyncSummary, at: Long): String {
  val parts = ArrayList<String>()
  if (summary.uploaded > 0) parts += "${summary.uploaded} uploaded"
  if (summary.downloaded > 0) parts += "${summary.downloaded} downloaded"
  val deleted = summary.deletedRemotely + summary.deletedLocally
  if (deleted > 0) parts += "$deleted deleted"
  if (summary.conflicts > 0) parts += "${summary.conflicts} conflict(s) resolved"
  val base = if (parts.isEmpty()) "Everything synced" else "Synced: " + parts.joinToString(", ")
  return "$base · ${formatTime(at)}"
}

private fun formatTime(millis: Long): String =
  DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault()).format(Date(millis))
