#!/usr/bin/env python3
"""Top bar: logo left, Nova + Chat/Live shifted right and higher."""
from pathlib import Path
import re

p = Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
s = p.read_text()
if len(s) < 1000:
    raise SystemExit("MainActivity missing")

if "import androidx.compose.foundation.layout.width" not in s:
    s = s.replace(
        "import androidx.compose.foundation.layout.height",
        "import androidx.compose.foundation.layout.height\nimport androidx.compose.foundation.layout.width",
        1,
    )
if "import androidx.compose.ui.graphics.Brush" not in s:
    s = s.replace(
        "import androidx.compose.ui.graphics.Color",
        "import androidx.compose.ui.graphics.Brush\nimport androidx.compose.ui.graphics.Color",
        1,
    )

pat = re.compile(
    r"CenterAlignedTopAppBar\([\s\S]*?title = \{[\s\S]*?\},(\s*)actions = \{",
    re.MULTILINE,
)

new_top = r'''TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.Transparent,
                                    titleContentColor = Color(0xFFFFEAF2),
                                    actionIconContentColor = Color(0xFFF0A9C9),
                                    navigationIconContentColor = Color(0xFFA7D4FF)
                                ),
                                navigationIcon = {
                                    Box(
                                        Modifier
                                            .padding(start = 8.dp)
                                            .size(40.dp)
                                            .background(
                                                brush = Brush.verticalGradient(
                                                    listOf(Color(0xFF4264F0), Color(0xFFA7D4FF))
                                                ),
                                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Box(
                                                Modifier
                                                    .width(5.dp)
                                                    .height(14.dp)
                                                    .background(Color(0xFFF2F5FA), androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                                            )
                                            Box(
                                                Modifier
                                                    .width(5.dp)
                                                    .height(14.dp)
                                                    .background(Color(0xFFF2F5FA), androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                                            )
                                        }
                                    }
                                },
                                title = {
                                    Column(
                                        horizontalAlignment = Alignment.Start,
                                        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
                                    ) {
                                        Text("Nova", style = MaterialTheme.typography.titleLarge)
                                        Spacer(Modifier.height(10.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                            ) { Text("Чат", color = Color.White, fontSize = 13.sp) }
                                            Box(
                                                Modifier
                                                    .background(
                                                        if (voiceMode) Color(0x887B61FF) else Color.White.copy(alpha = 0.08f),
                                                        androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                                                    )
                                                    .clickable { startVoiceMode() }
                                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                            ) { Text("Live", color = Color.White, fontSize = 13.sp) }
                                        }
                                    }
                                },
                                actions = {'''

m = pat.search(s)
if m:
    s = s[:m.start()] + new_top + s[m.end():]
    print("topBar replaced")
else:
    print("WARN topBar pattern not found")
    print("CenterAligned", "CenterAlignedTopAppBar" in s)

p.write_text(s)
print("done", len(s))
