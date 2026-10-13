package com.lingxi.qiming

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.lingxi.qiming.data.FavoritesManager
import com.lingxi.qiming.data.HistoryManager
import com.lingxi.qiming.data.NameDatabase
import com.lingxi.qiming.data.SavedName
import com.lingxi.qiming.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            MyApplicationTheme {
                NamingApp(modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NamingApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val favoritesManager = remember { FavoritesManager(context) }
    val historyManager = remember { HistoryManager(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedSurname by remember { mutableStateOf("张") }
    var selectedGender by remember { mutableIntStateOf(0) }
    var selectedWuxings by remember { mutableStateOf(setOf<String>()) }
    var classicGender by remember { mutableIntStateOf(0) }
    var classicQuery by remember { mutableStateOf("") }
    var char1Strokes by remember { mutableStateOf("不限") }
    var char2Strokes by remember { mutableStateOf("不限") }

    var generatedNames by remember { mutableStateOf(emptyList<SavedName>()) }
    var boyFavorites by remember { mutableStateOf(emptyList<SavedName>()) }
    var girlFavorites by remember { mutableStateOf(emptyList<SavedName>()) }

    // History tracking to eliminate repeats
    var seenHistory by remember { mutableStateOf(setOf<String>()) }
    var initialPosition by remember { mutableIntStateOf(0) }

    // Navigation state
    var showResults by remember { mutableStateOf(false) }

    // Load favorites and history on start
    LaunchedEffect(Unit) {
        boyFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_BOY)
        girlFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_GIRL)

        // Restore last session history and position
        val savedSurname = historyManager.getLastSurname()
        val savedGender = historyManager.getLastGender()
        val savedChar1 = historyManager.getLastChar1Strokes()
        val savedChar2 = historyManager.getLastChar2Strokes()
        val savedPos = historyManager.getLastPosition()
        val savedHistory = historyManager.getSeenHistory()

        if (savedHistory.isNotEmpty()) {
            selectedSurname = savedSurname
            selectedGender = savedGender
            char1Strokes = savedChar1
            char2Strokes = savedChar2
            seenHistory = savedHistory
            initialPosition = savedPos

            val targetCount = (savedPos + 30).coerceAtLeast(30)
            val initialNames = generateNames(
                savedSurname,
                savedChar1,
                savedChar2,
                savedGender,
                selectedWuxings,
                count = targetCount,
                history = emptySet()
            )
            if (initialNames.isNotEmpty()) {
                generatedNames = initialNames
                showResults = true
            }
        }
    }

    // VIP Premium Colors
    val primaryIndigo = Color(0xFF312E81)
    val secondaryIndigo = Color(0xFF4338CA)
    val vipGold = Color(0xFFB45309)
    val bgGradient = Brush.verticalGradient(
        listOf(Color(0xFFFAF5FF), Color(0xFFFFFBEB), Color(0xFFF8FAFC))
    )
    val headerGradient = Brush.horizontalGradient(
        listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF312E81))
    )
    val buttonGradient = Brush.horizontalGradient(
        listOf(Color(0xFFF59E0B), Color(0xFFD97706), Color(0xFFB45309))
    )

    var selectedDetailName by remember { mutableStateOf<SavedName?>(null) }

    if (selectedDetailName != null) {
        NameDetailPage(
            name = selectedDetailName!!,
            isBoyFavorite = boyFavorites.any { it.fullName == selectedDetailName!!.fullName },
            isGirlFavorite = girlFavorites.any { it.fullName == selectedDetailName!!.fullName },
            onBack = { selectedDetailName = null },
            onFavoriteClick = { name, gender ->
                val list = if (gender == FavoritesManager.GENDER_BOY) boyFavorites else girlFavorites
                val isFav = list.any { it.fullName == name.fullName }
                if (isFav) {
                    favoritesManager.removeFavorite(name, gender)
                } else {
                    favoritesManager.addFavorite(name, gender)
                }
                boyFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_BOY)
                girlFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_GIRL)
            }
        )
        return
    }

    if (showResults) {
        ResultsPage(
            generatedNames = generatedNames,
            boyFavorites = boyFavorites,
            girlFavorites = girlFavorites,
            surname = selectedSurname,
            totalExploredCount = seenHistory.size,
            initialPosition = initialPosition,
            onCardClick = { name -> selectedDetailName = name },
            onPositionChanged = { pos ->
                initialPosition = pos
                historyManager.saveState(
                    selectedSurname,
                    selectedGender,
                    char1Strokes,
                    char2Strokes,
                    pos,
                    seenHistory
                )
            },
            onJumpToRequested = { targetIndex ->
                if (targetIndex >= generatedNames.size) {
                    val neededCount = targetIndex - generatedNames.size + 30
                    val extraNames = generateNames(
                        selectedSurname,
                        char1Strokes,
                        char2Strokes,
                        selectedGender,
                        selectedWuxings,
                        count = neededCount,
                        history = seenHistory
                    )
                    if (extraNames.isNotEmpty()) {
                        generatedNames = generatedNames + extraNames
                        seenHistory = seenHistory + extraNames.map { it.fullName }
                    }
                }
            },
            onBack = { showResults = false },
            onRefresh = {
                val newNames = generateNames(
                    selectedSurname,
                    char1Strokes,
                    char2Strokes,
                    selectedGender,
                    selectedWuxings,
                    count = 30,
                    history = seenHistory
                )
                if (newNames.isEmpty()) {
                    Toast.makeText(context, "可选名已看遍，为您自动重置历史库", Toast.LENGTH_SHORT).show()
                    seenHistory = emptySet()
                    val retry = generateNames(selectedSurname, char1Strokes, char2Strokes, selectedGender, selectedWuxings, count = 30, history = emptySet())
                    generatedNames = retry
                    seenHistory = retry.map { it.fullName }.toSet()
                } else {
                    generatedNames = newNames
                    seenHistory = seenHistory + newNames.map { it.fullName }
                    Toast.makeText(context, "已为您换一批新名字 (已排除看过名字)", Toast.LENGTH_SHORT).show()
                }
                initialPosition = 0
                historyManager.saveState(selectedSurname, selectedGender, char1Strokes, char2Strokes, 0, seenHistory)
            },
            onLoadMore = {
                val newNames = generateNames(
                    selectedSurname,
                    char1Strokes,
                    char2Strokes,
                    selectedGender,
                    selectedWuxings,
                    count = 20,
                    history = seenHistory
                )
                if (newNames.isNotEmpty()) {
                    generatedNames = generatedNames + newNames
                    seenHistory = seenHistory + newNames.map { it.fullName }
                    historyManager.saveState(selectedSurname, selectedGender, char1Strokes, char2Strokes, initialPosition, seenHistory)
                }
            },
            onFavoriteClick = { name, gender ->
                val list = if (gender == FavoritesManager.GENDER_BOY) boyFavorites else girlFavorites
                val isFav = list.any { it.fullName == name.fullName }
                if (isFav) {
                    favoritesManager.removeFavorite(name, gender)
                } else {
                    favoritesManager.addFavorite(name, gender)
                }
                boyFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_BOY)
                girlFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_GIRL)
            }
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgGradient)
    ) {
        // App Header (Immersive Status Bar Clearance)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerGradient)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 12.dp, bottom = 18.dp, start = 20.dp, end = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "灵犀起名",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = Color(0xFFFEF3C7),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B))
                    ) {
                        Text(
                            text = "👑 VIP 尊享版",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFB45309),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "典藏名库 · 智能音律算法 · 大师级精选",
                    fontSize = 12.sp,
                    color = Color(0xFFFDE68A),
                    letterSpacing = 1.sp
                )
            }
        }

        // Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.White,
            contentColor = primaryIndigo,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = primaryIndigo
                )
            }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("智能起名", fontSize = 15.sp, fontWeight = FontWeight.Medium) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("经典搭配", fontSize = 15.sp, fontWeight = FontWeight.Medium) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = {
                    selectedTab = 2
                    boyFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_BOY)
                    girlFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_GIRL)
                },
                text = { Text("我的收藏 (${boyFavorites.size + girlFavorites.size})", fontSize = 15.sp, fontWeight = FontWeight.Medium) }
            )
        }

        // Tab Content
        Box(modifier = Modifier.fillMaxSize()) {
            if (selectedTab == 0) {
                // Name Generator Tab
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // VIP Privilege Banner
                    Surface(
                        color = Color(0xFFFEF3C7),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("👑 VIP 尊享权益", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("全库音律避忌 · 0重复率 · 序号无限跳转", fontSize = 11.sp, color = Color(0xFF78350F), fontWeight = FontWeight.Medium)
                        }
                    }

                    // Settings Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Surname Input
                            Text(
                                text = "宝宝姓氏",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF334155)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = selectedSurname,
                                onValueChange = {
                                    if (it.length <= 2) selectedSurname = it
                                },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("请输入姓氏", color = Color.LightGray) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = primaryIndigo,
                                    unfocusedBorderColor = Color(0xFFE2E8F0)
                                )
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Gender Selector
                            Text(
                                text = "宝宝性别",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF334155)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val genders = listOf("不限" to 0, "男宝宝 ♂" to 1, "女宝宝 ♀" to 2)
                                genders.forEach { (label, genderVal) ->
                                    val isSelected = selectedGender == genderVal
                                    OutlinedButton(
                                        onClick = { selectedGender = genderVal },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isSelected) primaryIndigo.copy(alpha = 0.1f) else Color.Transparent,
                                            contentColor = if (isSelected) primaryIndigo else Color(0xFF64748B)
                                        ),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) primaryIndigo else Color(0xFFE2E8F0)
                                        ),
                                        contentPadding = PaddingValues(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Wuxing Multi-Selector
                            Text(
                                text = "喜用五行 (支持多选 / 缺啥补啥)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E1B4B)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val wuxingOptions = listOf("金 🪙", "木 🌲", "水 💧", "火 🔥", "土 ⛰️")
                                val isAllSelected = selectedWuxings.isEmpty()

                                OutlinedButton(
                                    onClick = { selectedWuxings = emptySet() },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isAllSelected) Color(0xFFFEF3C7) else Color.Transparent,
                                        contentColor = if (isAllSelected) Color(0xFFB45309) else Color(0xFF64748B)
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isAllSelected) Color(0xFFF59E0B) else Color(0xFFE2E8F0)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 1.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "不限",
                                        fontSize = 11.sp,
                                        fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }

                                wuxingOptions.forEach { wx ->
                                    val isSelected = selectedWuxings.contains(wx)
                                    OutlinedButton(
                                        onClick = {
                                            selectedWuxings = if (isSelected) {
                                                selectedWuxings - wx
                                            } else {
                                                selectedWuxings + wx
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isSelected) Color(0xFFFEF3C7) else Color.Transparent,
                                            contentColor = if (isSelected) Color(0xFFB45309) else Color(0xFF64748B)
                                        ),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) Color(0xFFF59E0B) else Color(0xFFE2E8F0)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 1.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = wx,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Stroke selectors
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "第二字笔画",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF334155)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    StrokeDropdown(
                                        selectedValue = char1Strokes,
                                        onSelected = { char1Strokes = it }
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "第三字笔画",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF334155)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    StrokeDropdown(
                                        selectedValue = char2Strokes,
                                        onSelected = { char2Strokes = it }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Generate Button
                    Button(
                        onClick = {
                            if (selectedSurname.isBlank()) {
                                Toast.makeText(context, "请输入姓氏", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            val newNames = generateNames(
                                selectedSurname,
                                char1Strokes,
                                char2Strokes,
                                selectedGender,
                                selectedWuxings,
                                count = 30,
                                history = seenHistory
                            )
                            if (newNames.isEmpty()) {
                                Toast.makeText(context, "可选名已看遍，为您自动重置历史库", Toast.LENGTH_SHORT).show()
                                seenHistory = emptySet()
                                val retry = generateNames(
                                    selectedSurname,
                                    char1Strokes,
                                    char2Strokes,
                                    selectedGender,
                                    selectedWuxings,
                                    count = 30,
                                    history = emptySet()
                                )
                                generatedNames = retry
                                seenHistory = retry.map { it.fullName }.toSet()
                            } else {
                                generatedNames = newNames
                                seenHistory = seenHistory + newNames.map { it.fullName }
                            }
                            historyManager.saveState(
                                selectedSurname,
                                selectedGender,
                                char1Strokes,
                                char2Strokes,
                                0,
                                seenHistory
                            )
                            showResults = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(buttonGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✨ 尊享一键起名",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                        }
                    }

                    if (seenHistory.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = primaryIndigo.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, primaryIndigo.copy(alpha = 0.2f))
                            ) {
                                Text(
                                    text = "🔍 本次已探索 ${seenHistory.size} 个不重样美名",
                                    fontSize = 12.sp,
                                    color = primaryIndigo,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            } else if (selectedTab == 1) {
                // Classic Pairs Tab (不限笔画)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Filter Header Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "宝宝姓氏",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF334155)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = selectedSurname,
                                        onValueChange = { if (it.length <= 2) selectedSurname = it },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                        placeholder = { Text("姓氏", color = Color.LightGray) }
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "关键词搜索",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF334155)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedTextField(
                                        value = classicQuery,
                                        onValueChange = { classicQuery = it },
                                        placeholder = { Text("搜索汉字", color = Color.LightGray) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Gender Selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val genders = listOf("不限" to 0, "男宝宝 ♂" to 1, "女宝宝 ♀" to 2)
                                genders.forEach { (label, gVal) ->
                                    val isSelected = classicGender == gVal
                                    OutlinedButton(
                                        onClick = { classicGender = gVal },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isSelected) primaryIndigo.copy(alpha = 0.1f) else Color.Transparent,
                                            contentColor = if (isSelected) primaryIndigo else Color(0xFF64748B)
                                        ),
                                        border = BorderStroke(1.dp, if (isSelected) primaryIndigo else Color(0xFFE2E8F0)),
                                        contentPadding = PaddingValues(vertical = 6.dp)
                                    ) {
                                        Text(text = label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val matchedClassicList = NameDatabase.curatedNameList.filter { name ->
                        (classicGender == 0 || name.gender == 0 || name.gender == classicGender) &&
                        (classicQuery.isBlank() || "${name.char1}${name.char2}".contains(classicQuery))
                    }.map { c ->
                        SavedName(
                            surname = selectedSurname,
                            char1 = c.char1,
                            strokes1 = c.strokes1,
                            pinyin1 = c.pinyin1,
                            char2 = c.char2,
                            strokes2 = c.strokes2,
                            pinyin2 = c.pinyin2,
                            gender = c.gender
                        )
                    }.sortedByDescending { it.score }

                    Text(
                        text = "📖 金牌固定搭配名录 (${matchedClassicList.size}个) · 无笔画限制",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(matchedClassicList) { name ->
                            val isBoyFav = boyFavorites.any { it.fullName == name.fullName }
                            val isGirlFav = girlFavorites.any { it.fullName == name.fullName }
                            NameCard(
                                name = name,
                                isBoyFavorite = isBoyFav,
                                isGirlFavorite = isGirlFav,
                                onFavoriteClick = { _, g ->
                                    val list = if (g == FavoritesManager.GENDER_BOY) boyFavorites else girlFavorites
                                    val isFav = list.any { it.fullName == name.fullName }
                                    if (isFav) {
                                        favoritesManager.removeFavorite(name, g)
                                    } else {
                                        favoritesManager.addFavorite(name, g)
                                    }
                                    boyFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_BOY)
                                    girlFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_GIRL)
                                },
                                onCardClick = { clicked -> selectedDetailName = clicked }
                            )
                        }
                    }
                }
            } else {
                // Favorites Tab
                var favTypeTab by remember { mutableIntStateOf(0) }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    SecondaryTabRow(
                        selectedTabIndex = favTypeTab,
                        containerColor = Color.Transparent,
                        divider = {}
                    ) {
                        Tab(selected = favTypeTab == 0, onClick = { favTypeTab = 0 }) {
                            Text("男宝宝 (${boyFavorites.size})", modifier = Modifier.padding(vertical = 12.dp))
                        }
                        Tab(selected = favTypeTab == 1, onClick = { favTypeTab = 1 }) {
                            Text("女宝宝 (${girlFavorites.size})", modifier = Modifier.padding(vertical = 12.dp))
                        }
                    }

                    val currentList = if (favTypeTab == 0) boyFavorites else girlFavorites
                    val currentGender = if (favTypeTab == 0) FavoritesManager.GENDER_BOY else FavoritesManager.GENDER_GIRL

                    if (currentList.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "暂无收藏",
                                color = Color(0xFF94A3B8),
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        // Copy Button
                        Button(
                            onClick = {
                                val allNamesText = currentList.joinToString("\n") {
                                    "${it.fullName} (${it.fullPinyin})"
                                }
                                val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Favorites", allNamesText)
                                clipboardManager.setPrimaryClip(clip)
                                Toast.makeText(context, "已复制全部收藏", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(buttonGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✨ 复制本类全部姓名", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(currentList) { name ->
                                NameCard(
                                    name = name,
                                    isBoyFavorite = favTypeTab == 0,
                                    isGirlFavorite = favTypeTab == 1,
                                    onFavoriteClick = { _, gender ->
                                        favoritesManager.removeFavorite(name, gender)
                                        boyFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_BOY)
                                        girlFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_GIRL)
                                    },
                                    onCardClick = { clicked -> selectedDetailName = clicked }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsPage(
    generatedNames: List<SavedName>,
    boyFavorites: List<SavedName>,
    girlFavorites: List<SavedName>,
    surname: String,
    totalExploredCount: Int,
    initialPosition: Int = 0,
    onPositionChanged: (Int) -> Unit = {},
    onJumpToRequested: (Int) -> Unit = {},
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onFavoriteClick: (SavedName, Int) -> Unit,
    onCardClick: (SavedName) -> Unit = {}
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var showJumpDialog by remember { mutableStateOf(false) }
    var jumpInputText by remember { mutableStateOf("") }

    LaunchedEffect(initialPosition) {
        if (initialPosition > 0 && initialPosition < generatedNames.size) {
            listState.scrollToItem(initialPosition)
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
            if (generatedNames.isNotEmpty()) {
                onPositionChanged(index)
            }
        }
    }

    val shouldLoadMore = remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItemsNumber = layoutInfo.totalItemsCount
            val lastVisibleItemIndex = (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1
            lastVisibleItemIndex > totalItemsNumber - 5
        }
    }

    LaunchedEffect(shouldLoadMore.value) {
        if (shouldLoadMore.value && generatedNames.isNotEmpty()) {
            onLoadMore()
        }
    }

    BackHandler(onBack = onBack)

    val primaryIndigo = Color(0xFF4F46E5)
    val secondaryIndigo = Color(0xFF6366F1)

    if (showJumpDialog) {
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("跳转到指定序号", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("输入想查看的名字序号（如第 50 个名）：", fontSize = 14.sp, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = jumpInputText,
                        onValueChange = { jumpInputText = it.filter { c -> c.isDigit() } },
                        placeholder = { Text("例如 50") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val targetNum = jumpInputText.toIntOrNull()
                    if (targetNum != null && targetNum > 0) {
                        val zeroIndex = targetNum - 1
                        showJumpDialog = false
                        jumpInputText = ""
                        onJumpToRequested(zeroIndex)
                        coroutineScope.launch {
                            listState.scrollToItem(zeroIndex.coerceAtLeast(0))
                        }
                    }
                }) {
                    Text("跳转", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(secondaryIndigo, primaryIndigo)))
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "精选美名 (${generatedNames.size})",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "${surname}氏 · 已看 ${totalExploredCount} 个不重样名",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                TextButton(
                    onClick = { showJumpDialog = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                ) {
                    Text("📍跳转", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onRefresh) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "重新生成", tint = Color.White)
                }
            }
        },
        containerColor = Color(0xFFF8FAFC)
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(generatedNames) { name ->
                val isBoyFav = boyFavorites.any { it.fullName == name.fullName }
                val isGirlFav = girlFavorites.any { it.fullName == name.fullName }
                NameCard(
                    name = name,
                    isBoyFavorite = isBoyFav,
                    isGirlFavorite = isGirlFav,
                    onFavoriteClick = onFavoriteClick,
                    onCardClick = onCardClick
                )
            }

            item {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = primaryIndigo, strokeWidth = 2.dp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrokeDropdown(
    selectedValue: String,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val options = remember {
        listOf("不限") + (6..16).map { it.toString() }
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = if (selectedValue == "不限") "不限" else "${selectedValue}画",
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF4F46E5),
                unfocusedBorderColor = Color(0xFFCBD5E1)
            ),
            textStyle = LocalTextStyle.current.copy(fontSize = 15.sp, color = Color(0xFF334155))
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(if (option == "不限") "不限" else "${option}画", fontSize = 15.sp) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun NameCard(
    name: SavedName,
    isBoyFavorite: Boolean,
    isGirlFavorite: Boolean,
    onFavoriteClick: (SavedName, Int) -> Unit,
    onCardClick: (SavedName) -> Unit = {}
) {
    val context = LocalContext.current
    val isHighScore = name.score >= 95

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (isHighScore) Color(0xFFF59E0B) else Color(0xFFFDE68A), RoundedCornerShape(16.dp))
            .clickable { onCardClick(name) },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // 1. Top Meta Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Score Badge
                Surface(
                    color = if (isHighScore) Color(0xFFFEF3C7) else Color(0xFFEEF2FF),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isHighScore) Color(0xFFF59E0B) else Color(0xFFC7D2FE)
                    )
                ) {
                    Text(
                        text = if (isHighScore) "✨ ${name.score}分 大吉" else "${name.score}分 上吉",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isHighScore) Color(0xFFB45309) else Color(0xFF4338CA),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                // Gender Badge & Copy
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (name.gender == 1) {
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                        ) {
                            Text(
                                text = "♂ 男宝",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2563EB),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else if (name.gender == 2) {
                        Surface(
                            color = Color(0xFFFDF2F8),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFFBCFE8))
                        ) {
                            Text(
                                text = "♀ 女宝",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFDB2777),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Name", name.fullName))
                            Toast.makeText(context, "已复制名字", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Copy",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Main Name Section & Favorite Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = name.surname,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${name.char1}${name.char2}",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF312E81)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = name.fullPinyin,
                        fontSize = 14.sp,
                        color = Color(0xFF64748B),
                        fontWeight = FontWeight.Medium
                    )
                }

                // Favorite Action Buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onFavoriteClick(name, FavoritesManager.GENDER_BOY) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isBoyFavorite) Color(0xFFEFF6FF) else Color.Transparent,
                            contentColor = if (isBoyFavorite) Color(0xFF2563EB) else Color(0xFF64748B)
                        ),
                        border = BorderStroke(1.dp, if (isBoyFavorite) Color(0xFF3B82F6) else Color(0xFFE2E8F0)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isBoyFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Boy",
                            tint = if (isBoyFavorite) Color(0xFF2563EB) else Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("男名", fontSize = 12.sp, fontWeight = if (isBoyFavorite) FontWeight.Bold else FontWeight.Normal)
                    }

                    OutlinedButton(
                        onClick = { onFavoriteClick(name, FavoritesManager.GENDER_GIRL) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isGirlFavorite) Color(0xFFFDF2F8) else Color.Transparent,
                            contentColor = if (isGirlFavorite) Color(0xFFDB2777) else Color(0xFF64748B)
                        ),
                        border = BorderStroke(1.dp, if (isGirlFavorite) Color(0xFFEC4899) else Color(0xFFE2E8F0)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isGirlFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Girl",
                            tint = if (isGirlFavorite) Color(0xFFDB2777) else Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("女名", fontSize = 12.sp, fontWeight = if (isGirlFavorite) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // 3. Bottom Specs & Horoscope Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "笔画: ${name.displayStrokes}",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "☯ 五行: ${name.wuxingCombo} · ${name.wuxingComment}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFB45309)
                    )
                }

                Surface(
                    color = Color(0xFFFEF3C7),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B))
                ) {
                    Text(
                        text = "周易详批 >",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB45309),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

fun generateNames(
    surname: String,
    strokes1: String,
    strokes2: String,
    genderFilter: Int = 0,
    wuxingFilter: Set<String> = emptySet(),
    count: Int,
    history: Set<String> = emptySet()
): List<SavedName> {
    val database = NameDatabase.hanziList
    val groupMap = NameDatabase.strokeMap
    val targetWxs = wuxingFilter.map { it.take(1) }.toSet()

    val candidates1 = if (strokes1 == "不限") database else groupMap[strokes1.toInt()] ?: database
    val candidates2 = if (strokes2 == "不限") database else groupMap[strokes2.toInt()] ?: database
    if (candidates1.isEmpty() || candidates2.isEmpty()) return emptyList()

    val resultList = mutableListOf<SavedName>()
    val seenNames = history.toMutableSet()

    // 1. 优先提取符合性别、笔画和多选五行要求的精选典雅好名
    val curatedMatches = NameDatabase.curatedNameList.filter { name ->
        val saved = SavedName(surname, name.char1, name.strokes1, name.pinyin1, name.char2, name.strokes2, name.pinyin2, name.gender)
        val matchesWx = targetWxs.isEmpty() || targetWxs.contains(saved.char1Wuxing) || targetWxs.contains(saved.char2Wuxing)
        (genderFilter == 0 || name.gender == 0 || name.gender == genderFilter) &&
        (strokes1 == "不限" || name.strokes1 == strokes1.toInt()) &&
        (strokes2 == "不限" || name.strokes2 == strokes2.toInt()) &&
        matchesWx
    }.shuffled()

    for (c in curatedMatches) {
        val saved = SavedName(
            surname = surname,
            char1 = c.char1,
            strokes1 = c.strokes1,
            pinyin1 = c.pinyin1,
            char2 = c.char2,
            strokes2 = c.strokes2,
            pinyin2 = c.pinyin2,
            gender = if (c.gender != 0) c.gender else genderFilter
        )
        if (seenNames.add(saved.fullName)) {
            resultList.add(saved)
        }
    }

    // 2. 音律避忌校验（规避双三声等吃力连读）
    fun isToneHarmonious(p1: String, p2: String): Boolean {
        val thirdTones = setOf('ǎ', 'ě', 'ǐ', 'ǒ', 'ǔ', 'ǚ')
        val isP1Third = p1.any { it in thirdTones }
        val isP2Third = p2.any { it in thirdTones }
        if (isP1Third && isP2Third) return false
        return true
    }

    // 3. 算法离散组合符合音律和多选五行的名字
    var attempts = 0
    val maxAttempts = count * 40
    while (resultList.size < count + 10 && attempts < maxAttempts) {
        attempts++
        val c1 = candidates1[Random.nextInt(candidates1.size)]
        val c2 = candidates2[Random.nextInt(candidates2.size)]

        if (c1.char == c2.char) continue
        if (!isToneHarmonious(c1.pinyin, c2.pinyin)) continue

        val saved = SavedName(
            surname = surname,
            char1 = c1.char,
            strokes1 = c1.strokes,
            pinyin1 = c1.pinyin,
            char2 = c2.char,
            strokes2 = c2.strokes,
            pinyin2 = c2.pinyin,
            gender = genderFilter
        )
        val matchesWx = targetWxs.isEmpty() || targetWxs.contains(saved.char1Wuxing) || targetWxs.contains(saved.char2Wuxing)
        if (!matchesWx && attempts < maxAttempts / 2) continue

        if (seenNames.add(saved.fullName)) {
            resultList.add(saved)
        }
    }

    // 4. 按综合评分降序排列输出，优质好名排最前
    return resultList.sortedByDescending { it.score }.take(count)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NameDetailPage(
    name: SavedName,
    isBoyFavorite: Boolean,
    isGirlFavorite: Boolean,
    onBack: () -> Unit,
    onFavoriteClick: (SavedName, Int) -> Unit
) {
    val context = LocalContext.current
    val headerGradient = Brush.horizontalGradient(
        listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF312E81))
    )
    val buttonGradient = Brush.horizontalGradient(
        listOf(Color(0xFFF59E0B), Color(0xFFD97706), Color(0xFFB45309))
    )

    BackHandler(onBack = onBack)

    val sStrokes = if (name.surname.length == 1) {
        (name.displayStrokes.substringAfter("(").substringBefore(")").toIntOrNull() ?: 7)
    } else 10

    val tianGe = sStrokes + 1
    val renGe = sStrokes + name.strokes1
    val diGe = name.strokes1 + name.strokes2
    val waiGe = name.strokes2 + 1
    val zongGe = sStrokes + name.strokes1 + name.strokes2

    fun getGeLucky(num: Int): String {
        val luckySet = setOf(11, 13, 15, 16, 18, 21, 23, 24, 25, 29, 31, 32, 33, 35, 37, 39, 41, 45, 47, 48, 52, 57, 61, 63, 65, 67, 68, 81)
        return if (num in luckySet) "【大吉】" else "【吉】"
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerGradient)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = Color.White)
                }
                Text(
                    text = "☯ 周易天机 · 详批解名",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = Color(0xFFFEF3C7),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B))
                ) {
                    Text(
                        text = "👑 大师亲批",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB45309),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        },
        containerColor = Color(0xFFFAF5FF)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, Color(0xFFF59E0B), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = name.fullName,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1B4B),
                        letterSpacing = 4.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = name.fullPinyin,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B))
                        ) {
                            Text(
                                text = "✨ 综合评分: ${name.score}分 (${if (name.score >= 95) "大吉" else "上吉"})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            color = Color(0xFFFFFBEB),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.5.dp, Color(0xFFFCD34D))
                        ) {
                            Text(
                                text = "☯ 五行: ${name.wuxingCombo}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF78350F),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 三才五格数理解析 Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📐 三才五格数理解析", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1B4B))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("(传统数理算命)", fontSize = 12.sp, color = Color(0xFF94A3B8))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val geList = listOf(
                        "天格 (祖先余荫)" to "$tianGe 画 ${getGeLucky(tianGe)} - 根基深厚，承袭尊长福祉",
                        "人格 (主运性格)" to "$renGe 画 ${getGeLucky(renGe)} - 才智出众，吉星高照，意志坚定",
                        "地格 (前运婚姻)" to "$diGe 画 ${getGeLucky(diGe)} - 家庭和睦，感情顺遂，早年得志",
                        "外格 (副运社交)" to "$waiGe 画 ${getGeLucky(waiGe)} - 贵人相助，名利双收，社交广泛",
                        "总格 (后运终局)" to "$zongGe 画 ${getGeLucky(zongGe)} - 大展宏图，晚运昌隆，福寿绵长"
                    )

                    geList.forEach { (title, desc) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309), modifier = Modifier.width(110.dp))
                            Text(desc, fontSize = 13.sp, color = Color(0xFF334155), modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 0.5.dp)
                    }
                }
            }

            // 周易卦象与八字相生 Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("☯ 周易卦象与气运批注", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1B4B))
                    Spacer(modifier = Modifier.height(12.dp))

                    val analyses = listOf(
                        "【易理卦象】" to "本名得【乾坤相济卦】。代表自强不息、厚德载物。寓意此人为人坦荡，胸怀大志，能成就非凡事业。",
                        "【五行运势】" to "五行属 ${name.wuxingCombo}，${name.wuxingComment}。喜用神契合度极高，可补全先天命格缺憾，带来顺遂吉运。",
                        "【音律气场】" to "名字读音为 ${name.fullPinyin}，平仄相间，朗朗上口，音调响亮悠扬，极具亲和力与威严感。"
                    )

                    analyses.forEach { (tag, detail) ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(tag, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(detail, fontSize = 13.sp, color = Color(0xFF475569), lineHeight = 18.sp)
                        }
                    }
                }
            }

            // Action Buttons
            Button(
                onClick = {
                    val targetGender = if (name.gender != 0) name.gender else FavoritesManager.GENDER_BOY
                    onFavoriteClick(name, targetGender)
                    Toast.makeText(context, "已加入收藏", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(buttonGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Text("⭐ 收藏此名并查看命格", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}
