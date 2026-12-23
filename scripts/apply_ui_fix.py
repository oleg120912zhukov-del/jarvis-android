import pathlib

p = pathlib.Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
s = p.read_text()
if len(s) < 1000 or s.strip() == "PLACEHOLDER":
    raise SystemExit("MainActivity missing")

if "contentWindowInsets" not in s:
    s = s.replace(
        """                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {""",
        """                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                        topBar = {"""
    )
    print("scaffold insets fixed")

old_bb = """                            Surface(
                                tonalElevation = 0.dp,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66F4C8DC)),
                                color = Color(0x33FFFFFF),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                    topStart = 32.dp,
                                    topEnd = 32.dp
                                )
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {"""

new_bb = """                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .imePadding(),
                                tonalElevation = 0.dp,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                color = Color.White.copy(alpha = 0.14f),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                    topStart = 28.dp,
                                    topEnd = 28.dp
                                )
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {"""

if old_bb in s:
    s = s.replace(old_bb, new_bb)
    print("bottomBar ime fixed")
else:
    s2 = s.replace(
        "Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 10.dp)",
        "Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)"
    )
    if s2 != s:
        s = s2
        print("bottomBar row padding simplified")
    else:
        print("bottomBar pattern missing")

old_tf = """                                    OutlinedTextField(
                                        value = draft,
                                        onValueChange = { draft = it },
                                        modifier = Modifier.weight(1f),
                                        placeholder = { Text("Расскажи, что нужно…") },
                                        maxLines = 5,
                                        shape = MaterialTheme.shapes.extraLarge
                                    )"""
new_tf = """                                    OutlinedTextField(
                                        value = draft,
                                        onValueChange = { draft = it },
                                        modifier = Modifier.weight(1f),
                                        placeholder = { Text("Расскажи, что нужно…", color = Color.White.copy(alpha = 0.45f)) },
                                        maxLines = 5,
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.White.copy(alpha = 0.12f),
                                            unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                                            focusedBorderColor = Color.White.copy(alpha = 0.35f),
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                                            focusedTextColor = Color(UiPrefs.textColor(this@MainActivity)),
                                            unfocusedTextColor = Color(UiPrefs.textColor(this@MainActivity)),
                                            cursorColor = Color(0xFFF0A9C9)
                                        )
                                    )"""
if old_tf in s:
    s = s.replace(old_tf, new_tf)
    print("text field glass fixed")
else:
    print("text field pattern missing")

s = s.replace(
    'GlassSurface(Modifier.widthIn(max = 340.dp), corner = 26.dp, alpha = if (message.role == "user") 0.42f else 0.22f) {\n                                        Text(message.content, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),',
    'GlassSurface(Modifier.widthIn(max = 320.dp), corner = 22.dp, alpha = if (message.role == "user") 0.34f else 0.20f) {\n                                        Text(message.content, modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),'
)
print("bubbles tuned")

s = s.replace(
    "contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)",
    "contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)"
)

p.write_text(s)
print("ui fix done", len(s))
