package com.benharrington.modernliteralversion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.BaselineShift
import kotlinx.coroutines.delay
import modernliteralversion.composeapp.generated.resources.Res

private val SoftBlue = Color(0xFF7EB8D4)
private val NotesBlue = Color(0xFF1565C0)
private val ChristRed = Color(0xFFC62828)

private enum class HighlightColor(val color: Color, val numberColor: Color) {
    YELLOW(Color(0xFFFFEE88), Color(0xFF8B6914)),
    PINK(Color(0xFFFFB3C6), Color(0xFF8B0030)),
    GREEN(Color(0xFFB5EAD7), Color(0xFF2D6B52)),
    BLUE(Color(0xFFBDE0FE), Color(0xFF1565C0)),
    PURPLE(Color(0xFFDDB4F4), Color(0xFF6A2A9B))
}

private fun stripHtml(html: String): String = buildString {
    var i = 0
    while (i < html.length) {
        if (html[i] == '<') {
            val end = html.indexOf('>', i)
            if (end == -1) { append(html[i]); i++; continue }
            i = end + 1
        } else {
            val nextTag = html.indexOf('<', i)
            append(if (nextTag == -1) html.substring(i) else html.substring(i, nextTag))
            i = if (nextTag == -1) html.length else nextTag
        }
    }
}

private fun parseVerseHtml(html: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < html.length) {
        if (html[i] == '<') {
            val end = html.indexOf('>', i)
            if (end == -1) { append(html[i]); i++; continue }
            when (val tag = html.substring(i + 1, end).trim()) {
                "i" -> pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                "i class=\"notes\"" -> pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = NotesBlue))
                "span class=\"Christ\"" -> pushStyle(SpanStyle(color = ChristRed))
                "sup" -> pushStyle(SpanStyle(fontSize = 10.sp, baselineShift = BaselineShift.Superscript))
                else -> if (tag.startsWith("/")) pop()
            }
            i = end + 1
        } else {
            val nextTag = html.indexOf('<', i)
            append(if (nextTag == -1) html.substring(i) else html.substring(i, nextTag))
            i = if (nextTag == -1) html.length else nextTag
        }
    }
}

private enum class Screen { SPLASH, MENU, READ, CHAPTERS, VERSES }

private val BOOKS = listOf(
    "Genesis", "Exodus", "Leviticus", "Numbers", "Deuteronomy",
    "Joshua", "Judges", "Ruth", "1 Samuel", "2 Samuel",
    "1 Kings", "2 Kings", "1 Chronicles", "2 Chronicles", "Ezra",
    "Nehemiah", "Esther", "Job", "Psalms", "Proverbs",
    "Ecclesiastes", "Song of Solomon", "Isaiah", "Jeremiah", "Lamentations",
    "Ezekiel", "Daniel", "Hosea", "Joel", "Amos",
    "Obadiah", "Jonah", "Micah", "Nahum", "Habakkuk",
    "Zephaniah", "Haggai", "Zechariah", "Malachi",
    "Matthew", "Mark", "Luke", "John", "Acts",
    "Romans", "1 Corinthians", "2 Corinthians", "Galatians", "Ephesians",
    "Philippians", "Colossians", "1 Thessalonians", "2 Thessalonians",
    "1 Timothy", "2 Timothy", "Titus", "Philemon", "Hebrews",
    "James", "1 Peter", "2 Peter", "1 John", "2 John", "3 John",
    "Jude", "Revelation"
)

private const val OT_COUNT = 39

// chapter count per book, index 0 = Genesis, matches books.json order
private val CHAPTER_COUNTS = listOf(
    50, 40, 27, 36, 34, 24, 21, 4, 31, 24,
    22, 25, 29, 36, 10, 13, 10, 42, 150, 31,
    12, 8, 66, 52, 5, 48, 12, 14, 3, 9,
    1, 4, 7, 3, 3, 3, 2, 14, 4,
    28, 16, 24, 21, 28, 16, 16, 13, 6, 6,
    4, 4, 5, 3, 6, 4, 3, 1, 13, 5,
    5, 3, 5, 1, 1, 1, 22
)

@Composable
fun App() {
    MaterialTheme {
        var screen by remember { mutableStateOf(Screen.SPLASH) }
        var selectedBookIndex by remember { mutableStateOf(0) }
        var selectedChapter by remember { mutableStateOf(1) }
        var bibleData by remember { mutableStateOf<Map<String, Map<String, List<String>>>?>(null) }
        var activeColor by remember { mutableStateOf(HighlightColor.YELLOW) }
        var highlightedVerses by remember {
            mutableStateOf(
                HighlightStore.load().mapNotNull { (k, v) ->
                    try { k to HighlightColor.valueOf(v) } catch (_: Exception) { null }
                }.toMap()
            )
        }

        AnimatedContent(
            targetState = screen,
            transitionSpec = { fadeIn() togetherWith fadeOut() }
        ) { target ->
            when (target) {
                Screen.SPLASH -> SplashScreen(onFinished = { screen = Screen.MENU })
                Screen.MENU -> MenuScreen(onRead = { screen = Screen.READ })
                Screen.READ -> BookSelectScreen(
                    onBack = { screen = Screen.MENU },
                    onBookSelected = { index ->
                        selectedBookIndex = index
                        screen = Screen.CHAPTERS
                    }
                )
                Screen.CHAPTERS -> ChapterSelectScreen(
                    bookName = BOOKS[selectedBookIndex],
                    chapterCount = CHAPTER_COUNTS[selectedBookIndex],
                    onBack = { screen = Screen.READ },
                    onChapterSelected = { chapter ->
                        selectedChapter = chapter
                        screen = Screen.VERSES
                    }
                )
                Screen.VERSES -> VerseScreen(
                    bookName = BOOKS[selectedBookIndex],
                    bookKey = "${selectedBookIndex + 1}",
                    chapter = selectedChapter,
                    bibleData = bibleData,
                    highlightedVerses = highlightedVerses,
                    activeColor = activeColor,
                    onColorSelected = { activeColor = it },
                    onHighlightToggle = { verseKey ->
                        val updated = highlightedVerses.toMutableMap()
                        if (updated[verseKey] == activeColor) updated.remove(verseKey)
                        else updated[verseKey] = activeColor
                        highlightedVerses = updated
                        HighlightStore.save(updated.mapValues { it.value.name })
                    },
                    onBibleLoaded = { bibleData = it },
                    onBack = { screen = Screen.CHAPTERS }
                )
            }
        }
    }
}

@Composable
private fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(2000)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary)
            .clickable { onFinished() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Modern Literal Version",
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Scripture for every reader",
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun MenuScreen(onRead: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Modern Literal Version",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(48.dp))

        MenuButton(label = "Read") { onRead() }
        Spacer(modifier = Modifier.height(16.dp))
        MenuButton(label = "About") { /* TODO */ }
        Spacer(modifier = Modifier.height(16.dp))
        MenuButton(label = "Settings") { /* TODO */ }
        Spacer(modifier = Modifier.height(16.dp))
        MenuButton(label = "Privacy") { /* TODO */ }
    }
}

@Composable
private fun MenuButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = SoftBlue)
    ) {
        Text(text = label, fontSize = 18.sp)
    }
}

@Composable
private fun BookSelectScreen(onBack: () -> Unit, onBookSelected: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Text(text = "←", fontSize = 22.sp)
            }
            Text(
                text = "Select a Book",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        HorizontalDivider()

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            itemsIndexed(BOOKS) { index, book ->
                if (index == 0) {
                    SectionHeader("Old Testament")
                } else if (index == OT_COUNT) {
                    SectionHeader("New Testament")
                }
                BookRow(title = book, onClick = { onBookSelected(index) })
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    )
}

@Composable
private fun BookRow(title: String, onClick: () -> Unit) {
    Text(
        text = title,
        fontSize = 17.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp)
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun ChapterSelectScreen(bookName: String, chapterCount: Int, onBack: () -> Unit, onChapterSelected: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Text(text = "←", fontSize = 22.sp)
            }
            Text(
                text = bookName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }

        HorizontalDivider()

        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items((1..chapterCount).toList()) { chapter ->
                OutlinedButton(
                    onClick = { onChapterSelected(chapter) },
                    modifier = Modifier.aspectRatio(1f),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(text = "$chapter", fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun ColorPicker(activeColor: HighlightColor, onColorSelected: (HighlightColor) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HighlightColor.entries.forEach { hc ->
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(hc.color)
                    .then(
                        if (hc == activeColor)
                            Modifier.border(2.dp, Color(0xFF444444), CircleShape)
                        else
                            Modifier
                    )
                    .clickable { onColorSelected(hc) }
            )
        }
    }
}

@Composable
private fun VerseScreen(
    bookName: String,
    bookKey: String,
    chapter: Int,
    bibleData: Map<String, Map<String, List<String>>>?,
    highlightedVerses: Map<String, HighlightColor>,
    activeColor: HighlightColor,
    onColorSelected: (HighlightColor) -> Unit,
    onHighlightToggle: (String) -> Unit,
    onBibleLoaded: (Map<String, Map<String, List<String>>>) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(Unit) {
        if (bibleData == null) {
            val parsed = mutableMapOf<String, MutableMap<String, MutableList<String>>>()
            Res.readBytes("files/bible.tsv").decodeToString().lines().forEach { line ->
                if (line.isBlank()) return@forEach
                val parts = line.split("\t", limit = 4)
                parsed.getOrPut(parts[0]) { mutableMapOf() }
                      .getOrPut(parts[1]) { mutableListOf() }
                      .add(parts[3])
            }
            onBibleLoaded(parsed)
        }
    }

    val verses = bibleData?.get(bookKey)?.get("$chapter")
    var isSpeaking by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { TtsPlayer.stop() }
    }

    fun toggleTts() {
        if (isSpeaking) {
            TtsPlayer.stop()
            isSpeaking = false
        } else if (verses != null) {
            val text = verses.mapIndexed { i, v -> "${i + 1}. ${stripHtml(v)}" }.joinToString(" ")
            isSpeaking = true
            TtsPlayer.speak(text) { isSpeaking = false }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Text(text = "←", fontSize = 22.sp)
            }
            Text(
                text = "$bookName $chapter",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            )
            IconButton(
                onClick = { toggleTts() },
                enabled = verses != null
            ) {
                Text(text = if (isSpeaking) "⏹" else "▶", fontSize = 22.sp)
            }
        }

        HorizontalDivider()

        ColorPicker(activeColor = activeColor, onColorSelected = onColorSelected)

        HorizontalDivider()

        if (verses == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(verses) { index, verse ->
                    val verseKey = "$bookKey:$chapter:$index"
                    val highlight = highlightedVerses[verseKey]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onHighlightToggle(verseKey) }
                            .background(highlight?.color ?: Color.Transparent)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Text(
                            text = "${index + 1}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = highlight?.numberColor ?: MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .width(28.dp)
                                .padding(top = 3.dp)
                        )
                        Text(
                            text = parseVerseHtml(verse),
                            fontSize = 16.sp,
                            lineHeight = 24.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
