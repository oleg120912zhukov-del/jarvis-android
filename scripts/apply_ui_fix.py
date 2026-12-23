import pathlib

p = pathlib.Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
s = p.read_text()
if len(s) < 1000 or s.strip() == "PLACEHOLDER":
    raise SystemExit("MainActivity missing")

if "contentWindowInsets" not in s:
    s = s.replace(
        """                    Scaffold(\n                        containerColor = Color.Transparent,\n                        topBar = {""",
        """                    Scaffold(\n                        containerColor = Color.Transparent,\n                        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),\n                        topBar = {"""
    )
    print("scaffold insets")

old_title = """                                title = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("JARVIS", style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            if (busy) "Выполняю запрос…" else statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },"""

new_title = """                                title = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("JARVIS", style = MaterialTheme.typography.titleLarge)
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val chatSelected = !voiceMode
                                            Box(
                                                Modifier
                                                    .background(
                                                        if (chatSelected) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
                                                        androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                                                    )
                                                    .clickable { if (voiceMode) stopVoice() }
                                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                            ) { Text("Чат", color = Color.White, fontSize = 13.sp) }
                                            Box(
                                                Modifier
                                                    .background(
                                                        if (voiceMode) Color(0x887B61FF) else Color.White.copy(alpha = 0.08f),
                                                        androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                                                    )
                                                    .clickable { startVoiceMode() }
                                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                            ) { Text("Live", color = Color.White, fontSize = 13.sp) }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            if (busy) "Выполняю запрос…" else statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },"""

if old_title in s:
    s = s.replace(old_title, new_title)
    print("top Chat/Live tabs")
else:
    print("title pattern missing")

s2 = s.replace(
    """                                    IconButton(
                                        onClick = { startVoiceMode() },
                                        enabled = !busy
                                    ) {
                                        Icon(Icons.Filled.Mic, contentDescription = "Голосовой ввод", tint = Color(UiPrefs.textColor(this@MainActivity)))
                                    }""",
    """                                    IconButton(
                                        onClick = { requestVoiceInput(fromAssistant = true) },
                                        enabled = !busy
                                    ) {
                                        Icon(Icons.Filled.Mic, contentDescription = "Голосовой ввод в чат", tint = Color(UiPrefs.textColor(this@MainActivity)))
                                    }"""
)
if s2 != s:
    s = s2
    print("mic -> chat voice")
else:
    print("mic pattern missing")

if ".imePadding()" in s:
    s = s.replace(".navigationBarsPadding().imePadding()", ".navigationBarsPadding()")
    s = s.replace(".imePadding().navigationBarsPadding()", ".navigationBarsPadding()")
    s = s.replace(
        """.fillMaxWidth()
                                    .navigationBarsPadding()
                                    .imePadding()""",
        """.fillMaxWidth()
                                    .navigationBarsPadding()"""
    )
    s = s.replace(".imePadding()", "")
    print("removed imePadding (adjustResize)")

old_surf = """                            Surface(
                                tonalElevation = 0.dp,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66F4C8DC)),
                                color = Color(0x33FFFFFF),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                    topStart = 32.dp,
                                    topEnd = 32.dp
                                )
                            )"""
new_surf = """                            Surface(
                                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                                tonalElevation = 0.dp,
                                border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
                                color = Color.White.copy(alpha = 0.12f),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                    topStart = 26.dp,
                                    topEnd = 26.dp
                                )
                            )"""
if old_surf in s:
    s = s.replace(old_surf, new_surf)
    print("bottom surface glass")
else:
    old_surf2 = """                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding(),
                                tonalElevation = 0.dp,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                color = Color.White.copy(alpha = 0.14f),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(
                                    topStart = 28.dp,
                                    topEnd = 28.dp
                                )
                            )"""
    if old_surf2 in s:
        s = s.replace(old_surf2, new_surf)
        print("bottom surface glass v2")

s = s.replace(
    "Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp)",
    "Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)"
)
s = s.replace(
    "Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)",
    "Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)"
)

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
                                        placeholder = { Text("Расскажи, что нужно…", color = Color.White.copy(alpha = 0.4f)) },
                                        maxLines = 5,
                                        shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.White.copy(alpha = 0.10f),
                                            unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
                                            disabledContainerColor = Color.Transparent,
                                            focusedBorderColor = Color.White.copy(alpha = 0.30f),
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                                            focusedTextColor = Color(UiPrefs.textColor(this@MainActivity)),
                                            unfocusedTextColor = Color(UiPrefs.textColor(this@MainActivity)),
                                            cursorColor = Color(0xFFF0A9C9)
                                        )
                                    )"""
if old_tf in s:
    s = s.replace(old_tf, new_tf)
    print("textfield")

s = s.replace(
    'GlassSurface(Modifier.widthIn(max = 340.dp), corner = 26.dp, alpha = if (message.role == "user") 0.42f else 0.22f)',
    'GlassSurface(Modifier.widthIn(max = 320.dp), corner = 20.dp, alpha = if (message.role == "user") 0.26f else 0.16f)'
)
s = s.replace(
    'GlassSurface(Modifier.widthIn(max = 320.dp), corner = 22.dp, alpha = if (message.role == "user") 0.34f else 0.20f)',
    'GlassSurface(Modifier.widthIn(max = 320.dp), corner = 20.dp, alpha = if (message.role == "user") 0.26f else 0.16f)'
)

if "import androidx.compose.foundation.clickable" not in s:
    s = s.replace(
        "import androidx.compose.foundation.background",
        "import androidx.compose.foundation.background\nimport androidx.compose.foundation.clickable"
    )

p.write_text(s)
print("done", len(s), "imePadding left", s.count("imePadding"))
