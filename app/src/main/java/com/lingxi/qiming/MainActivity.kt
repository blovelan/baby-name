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
import com.lingxi.qiming.data.FavoritesManager
import com.lingxi.qiming.data.NameDatabase
import com.lingxi.qiming.data.SavedName
import com.lingxi.qiming.ui.theme.MyApplicationTheme
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    NamingApp(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NamingApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val favoritesManager = remember { FavoritesManager(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedSurname by remember { mutableStateOf("欧阳") }
    var char1Strokes by remember { mutableStateOf("不限") }
    var char2Strokes by remember { mutableStateOf("不限") }

    var generatedNames by remember { mutableStateOf(emptyList<SavedName>()) }
    var boyFavorites by remember { mutableStateOf(emptyList<SavedName>()) }
    var girlFavorites by remember { mutableStateOf(emptyList<SavedName>()) }

    // Navigation state
    var showResults by remember { mutableStateOf(false) }

    // Load favorites on start
    LaunchedEffect(Unit) {
        boyFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_BOY)
        girlFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_GIRL)
    }

    // Colors
    val primaryIndigo = Color(0xFF4F46E5)
    val secondaryIndigo = Color(0xFF6366F1)
    val bgGradient = Brush.verticalGradient(
        listOf(Color(0xFFEEF2F6), Color(0xFFF8FAFC))
    )
    val buttonGradient = Brush.horizontalGradient(
        listOf(secondaryIndigo, primaryIndigo)
    )

    if (showResults) {
        ResultsPage(
            generatedNames = generatedNames,
            boyFavorites = boyFavorites,
            girlFavorites = girlFavorites,
            surname = selectedSurname,
            onBack = { showResults = false },
            onRefresh = {
                generatedNames = generateNames(
                    selectedSurname,
                    char1Strokes,
                    char2Strokes,
                    count = 30
                )
            },
            onLoadMore = {
                val newNames = generateNames(
                    selectedSurname,
                    char1Strokes,
                    char2Strokes,
                    count = 20
                )
                generatedNames = generatedNames + newNames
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
        // App Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(primaryIndigo, secondaryIndigo)
                    )
                )
                .padding(vertical = 20.dp, horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "灵犀起名",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "传承经典 臻选美名",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.8f),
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
                text = { Text("智能起名", fontSize = 16.sp, fontWeight = FontWeight.Medium) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = {
                    selectedTab = 1
                    boyFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_BOY)
                    girlFavorites = favoritesManager.getFavorites(FavoritesManager.GENDER_GIRL)
                },
                text = { Text("我的收藏 (${boyFavorites.size + girlFavorites.size})", fontSize = 16.sp, fontWeight = FontWeight.Medium) }
            )
        }

        // Tab Content
        Box(modifier = Modifier.fillMaxSize()) {
            if (selectedTab == 0) {
                // Name Generator Tab
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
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
                            generatedNames = generateNames(
                                selectedSurname,
                                char1Strokes,
                                char2Strokes,
                                count = 30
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
                                text = "✨ 一键起名",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Hint area
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "🎋",
                                fontSize = 48.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "选择姓氏和笔画后",
                                color = Color(0xFF94A3B8),
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "点击「一键起名」即可生成30个美名",
                                color = Color(0xFF94A3B8),
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center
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
                                .padding(vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = primaryIndigo)
                        ) {
                            Text("复制本类全部姓名")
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
                                    }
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
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onFavoriteClick: (SavedName, Int) -> Unit
) {
    val listState = rememberLazyListState()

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

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(secondaryIndigo, primaryIndigo)))
                    .statusBarsPadding()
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
                        text = "${surname}氏 · 向上滑动加载更多",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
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
                    onFavoriteClick = onFavoriteClick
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
    onFavoriteClick: (SavedName, Int) -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = name.surname, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "${name.char1} ${name.char2}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4F46E5))
                }
                Text(text = name.fullPinyin, fontSize = 14.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
                Text(text = name.displayStrokes, fontSize = 12.sp, color = Color(0xFF94A3B8))
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // Clipboard
                IconButton(onClick = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Name", name.fullName))
                    Toast.makeText(context, "已复制", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = "Copy", tint = Color(0xFF64748B))
                }

                // Boy Favorite
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = { onFavoriteClick(name, FavoritesManager.GENDER_BOY) }) {
                        Icon(
                            imageVector = if (isBoyFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Boy",
                            tint = if (isBoyFavorite) Color(0xFF3B82F6) else Color(0xFF64748B)
                        )
                    }
                    Text("男名", fontSize = 10.sp, color = if (isBoyFavorite) Color(0xFF3B82F6) else Color(0xFF64748B))
                }

                // Girl Favorite
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onClick = { onFavoriteClick(name, FavoritesManager.GENDER_GIRL) }) {
                        Icon(
                            imageVector = if (isGirlFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Girl",
                            tint = if (isGirlFavorite) Color(0xFFEC4899) else Color(0xFF64748B)
                        )
                    }
                    Text("女名", fontSize = 10.sp, color = if (isGirlFavorite) Color(0xFFEC4899) else Color(0xFF64748B))
                }
            }
        }
    }
}

fun generateNames(
    surname: String,
    strokes1: String,
    strokes2: String,
    count: Int
): List<SavedName> {
    val database = NameDatabase.hanziList
    val groupMap = NameDatabase.strokeMap
    val candidates1 = if (strokes1 == "不限") database else groupMap[strokes1.toInt()] ?: database
    val candidates2 = if (strokes2 == "不限") database else groupMap[strokes2.toInt()] ?: database
    if (candidates1.isEmpty() || candidates2.isEmpty()) return emptyList()
    val result = mutableListOf<SavedName>()
    for (i in 1..count) {
        val c1 = candidates1[Random.nextInt(candidates1.size)]
        val c2 = candidates2[Random.nextInt(candidates2.size)]
        result.add(SavedName(surname, c1.char, c1.strokes, c1.pinyin, c2.char, c2.strokes, c2.pinyin))
    }
    return result
}
