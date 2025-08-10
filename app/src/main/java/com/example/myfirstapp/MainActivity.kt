package com.example.myfirstapp  // ← あなたのパッケージ名に変更

import androidx.compose.runtime.toMutableStateList
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                App()
            }
        }
    }
}

enum class ItemState { DEFAULT, PLANNED, BOUGHT } // グレー/オレンジ/緑
data class Item(var name: String, var state: ItemState, var updatedAtMillis: Long)

/* ---------- ルート ---------- */
@Composable
fun App() {
    val ctx = LocalContext.current
    // ✅ Composeの監視が効くリスト（警告「MutableState with mutable collection」回避）
    val items = remember { mutableStateListOf<Item>().apply { addAll(loadItems(ctx)) } }
    var showSettings by remember { mutableStateOf(false) }

    if (showSettings) {
        SettingsScreen(
            initialNames = items.map { it.name },
            onCancel = { showSettings = false },
            onSave = { newNames ->
                for (i in items.indices) items[i] = items[i].copy(name = newNames[i])
                saveItems(ctx, items)
                showSettings = false
            }
        )
    } else {
        MainScreen(
            items = items,
            onAdvanceState = { index ->
                items[index] = items[index].copy(
                    state = nextState(items[index].state),
                    updatedAtMillis = System.currentTimeMillis()
                )
                saveItems(ctx, items)
            },
            onOpenSettings = { showSettings = true }
        )
    }
}

/* ---------- メイン（2×3・スワイプのみ） ---------- */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    items: List<Item>,
    onAdvanceState: (Int) -> Unit,
    onOpenSettings: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ショピショピ", fontWeight = FontWeight.Bold) },
                actions = { TextButton(onClick = onOpenSettings) { Text("設定") } }
            )
        }
    ) { inner ->
        val density = LocalDensity.current
        val swipeThresholdPx = with(density) { 48.dp.toPx() } // 誤作動防止
        val haptics = LocalHapticFeedback.current

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(12.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(items, key = { index, _ -> index }) { index, item ->
                    val (bg, fg) = colorsFor(item.state)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(bg)
                            .padding(12.dp)
                            .pointerInput(index, item.state) {
                                var totalDx = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { totalDx = 0f },
                                    onHorizontalDrag = { _, delta -> totalDx += delta },
                                    onDragEnd = {
                                        if (abs(totalDx) >= swipeThresholdPx) {
                                            onAdvanceState(index)
                                            haptics.performHapticFeedback(
                                                HapticFeedbackType.TextHandleMove
                                            )
                                        }
                                    }
                                )
                            }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = item.name.ifBlank { "未設定" },
                                color = fg,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 22.sp,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = formatTime(item.updatedAtMillis),
                                color = fg,
                                fontSize = 22.sp, // 時刻は大きめ
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/* ---------- 設定（6品名編集） ---------- */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    initialNames: List<String>,
    onCancel: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val texts = remember(initialNames) { initialNames.toMutableStateList() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("品名の編集") },
                navigationIcon = { TextButton(onClick = onCancel) { Text("戻る") } },
                actions = { TextButton(onClick = { onSave(sanitized(texts)) }) { Text("保存") } }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("配置：1 2 / 3 4 / 5 6", fontSize = 14.sp)
            for (i in 0 until 6) {
                OutlinedTextField(
                    value = texts[i],
                    onValueChange = { if (it.length <= 12) texts[i] = it },
                    singleLine = true,
                    label = { Text("[${i + 1}] の品名") },
                    trailingIcon = {
                        if (texts[i].isNotBlank()) {
                            TextButton(onClick = { texts[i] = "" }) { Text("クリア") }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("キャンセル") }
                Button(onClick = { onSave(sanitized(texts)) }, modifier = Modifier.weight(1f)) { Text("保存") }
            }
        }
    }
}

/* ---------- ユーティリティ ---------- */
private fun nextState(s: ItemState): ItemState = when (s) {
    ItemState.DEFAULT -> ItemState.PLANNED
    ItemState.PLANNED -> ItemState.BOUGHT
    ItemState.BOUGHT -> ItemState.DEFAULT
}

private fun colorsFor(s: ItemState): Pair<Color, Color> = when (s) {
    ItemState.DEFAULT -> Color(0xFFB0B0B0) to Color(0xFF111111) // グレー/黒
    ItemState.PLANNED -> Color(0xFFFFA500) to Color(0xFF111111) // オレンジ/黒
    ItemState.BOUGHT  -> Color(0xFF2E7D32) to Color.White       // 緑/白
}

private fun formatTime(millis: Long): String {
    if (millis <= 0L) return "--/-- --:--"
    val sdf = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}

private fun sanitized(names: List<String>): List<String> = names.map { it.trim() }

/* ---------- 永続保存（SharedPreferences） ---------- */
@Suppress("SpellCheckingInspection") // 「shopishopi」表記は意図的
private const val PREF = "shopishopi_prefs"
private fun keyName(i: Int) = "name_$i"
private fun keyState(i: Int) = "state_$i"
private fun keyTime(i: Int) = "time_$i"

private fun defaultNames(): List<String> =
    listOf("水", "米", "肉", "魚", "珈琲", "野菜")

private fun defaultItems(): MutableList<Item> = MutableList(6) { idx ->
    Item(defaultNames()[idx], ItemState.DEFAULT, 0L)
}

private fun loadItems(ctx: Context): MutableList<Item> {
    val sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    val list = defaultItems()
    for (i in 0 until 6) {
        val n = sp.getString(keyName(i), list[i].name) ?: list[i].name
        val sOrdinal = sp.getInt(keyState(i), list[i].state.ordinal)
        val state = ItemState.entries.getOrElse(sOrdinal) { ItemState.DEFAULT } // Kotlin 1.9+
        val t = sp.getLong(keyTime(i), list[i].updatedAtMillis)
        list[i] = Item(name = n, state = state, updatedAtMillis = t)
    }
    return list
}

private fun saveItems(ctx: Context, items: List<Item>) {
    val sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    sp.edit {
        for (i in items.indices) {
            putString(keyName(i), items[i].name)
            putInt(keyState(i), items[i].state.ordinal)
            putLong(keyTime(i), items[i].updatedAtMillis)
        }
    }
}
