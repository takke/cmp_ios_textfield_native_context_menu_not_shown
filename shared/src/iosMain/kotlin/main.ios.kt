import androidx.compose.foundation.ComposeFoundationFlags
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.Button
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.text.input.PlatformImeOptions
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.usingNativeTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.coroutines.delay

// Reproduction conditions:
// 1. usingNativeTextInput(true)
// 2. ComposeFoundationFlags.isNewContextMenuEnabled = true
// 3. LaunchedEffect requests focus 500ms after composition
//    (this is the same pattern used in our app at the moment of bug discovery)
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
fun MainViewController() = ComposeUIViewController {
  ComposeFoundationFlags.isNewContextMenuEnabled = true
  ReproApp()
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ReproApp() {
  MaterialTheme {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(16.dp)
    ) {
      Text("usingNativeTextInput(true) repro")
      Spacer(Modifier.height(4.dp))
      Text(
        "[Reproduction steps]\n" +
          "1. Copy something to the iOS pasteboard.\n" +
          "2. Type \"abc\", then tap at the end of the text. " +
          "Does the edit menu show \"Paste\"? (Expected: yes / Actual: only \"AutoFill\")\n" +
          "3. Double-tap \"abc\" to select it (the menu shows Cut/Copy/Paste/AutoFill — correct), " +
          "then tap somewhere to deselect, then tap the caret again. " +
          "The menu now shows Paste/Select All/AutoFill.\n" +
          "=> The Paste action is missing on the very first caret-tap, but appears " +
          "after a selection has been made at least once.",
        color = Color.Gray,
      )
      Spacer(Modifier.height(16.dp))

      val keyboardController = LocalSoftwareKeyboardController.current
      val focusManager = LocalFocusManager.current

      // Auto-focused TextField (mirrors the auto-focus pattern of our real app)
      val state1 = remember { mutableStateOf(TextFieldValue("")) }
      val focusRequester1 = remember { FocusRequester() }

      LaunchedEffect(Unit) {
        delay(500)
        focusRequester1.requestFocus()
      }

      TextFieldSection(
        title = "BasicTextField (auto focus 500ms after composition)",
        value = state1.value,
        onValueChange = { state1.value = it },
        focusRequester = focusRequester1,
        keyboardController = keyboardController,
        focusManager = focusManager,
      )
    }
  }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TextFieldSection(
  title: String,
  value: TextFieldValue,
  onValueChange: (TextFieldValue) -> Unit,
  focusRequester: FocusRequester,
  keyboardController: SoftwareKeyboardController?,
  focusManager: FocusManager,
) {
  Text(title)
  Spacer(Modifier.height(4.dp))

  // Toggle buttons to manually drive focus / IME state for further investigation
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Button(onClick = {
      focusRequester.requestFocus()
      keyboardController?.show()
    }) {
      Text("Focus + show IME")
    }
    Button(onClick = {
      keyboardController?.hide()
      focusManager.clearFocus()
    }) {
      Text("Hide IME")
    }
  }
  Spacer(Modifier.height(4.dp))

  // BasicTextField with usingNativeTextInput(true). Border added for visibility.
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(80.dp)
      .border(1.dp, Color.LightGray)
      .padding(8.dp)
  ) {
    BasicTextField(
      value = value,
      onValueChange = onValueChange,
      modifier = Modifier
        .fillMaxSize()
        .focusRequester(focusRequester),
      keyboardOptions = KeyboardOptions(
        platformImeOptions = PlatformImeOptions {
          usingNativeTextInput(true)
        }
      )
    )
  }
}
