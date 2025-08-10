package com.example.myfirstapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ShoppingGrid()
                }
            }
        }
    }
}

data class ItemState(
    var name: String,
    var state: Int, // 0=グレー, 1=オレンジ, 2=緑
    var time: String
)

@Composable
fun ShoppingGrid() {

    val initialItems = remember {
        mutableStateListOf(
            ItemState("水", 0, ""),
            ItemState("米", 0, ""),
            ItemState("肉", 0, ""),
            ItemState("魚", 0, ""),
            ItemState("珈琲", 0, ""),
            ItemState("野菜", 0, "")
        )
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(
            start = 12.dp + PaddingValues().calculateStartPadding(LocalLayoutDirection.current),
            top = 12.dp + PaddingValues().calculateTopPadding(),
            end = 12.dp + PaddingValues().calculateEndPadding(LocalLayoutDirection.current),
            bottom = 12.dp + PaddingValues().calculateBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(initialItems, key = { index, _ -> index }) { _, item ->
            val (bg, fg) = colorsFor(item.state)

            Box(
                modifier = Modifier
                    .size(140.dp)
                    .background(bg)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                // 状態を循環（0→1→2→0）
                                item.state = (item.state + 1) % 3
                                item.time = getCurrentTime()
                            },
                            onHorizontalDrag = { _, _ ->
                                // 距離は今回は使わない
                            }
                        )
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.name,
                        fontSize = 20.sp,
                        color = fg
                    )
                    Text(
                        text = item.time,
                        fontSize = 22.sp,
                        color = fg
                    )
                }
            }
        }
    }
}

fun colorsFor(state: Int): Pair<Color, Color> {
    return when (state) {
        0 -> Color(0xFFB0B0B0) to Color.Black // グレー
        1 -> Color(0xFFFFA500) to Color.Black // オレンジ
        2 -> Color(0xFF2E7D32) to Color.White // 緑
        else -> Color.Gray to Color.Black
    }
}

fun getCurrentTime(): String {
    val sdf = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
    return sdf.format(Date())
}
