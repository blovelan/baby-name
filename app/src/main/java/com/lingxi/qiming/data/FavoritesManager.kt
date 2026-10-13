package com.lingxi.qiming.data

import android.content.Context
import android.content.SharedPreferences

data class SavedName(
    val surname: String,
    val char1: String,
    val strokes1: Int,
    val pinyin1: String,
    val char2: String,
    val strokes2: Int,
    val pinyin2: String,
    val gender: Int = 0 // 0: None, 1: Boy, 2: Girl
) {
    val fullName: String
        get() = "$surname$char1$char2"

    val fullPinyin: String
        get() {
            val sPinyin = if (surnamePinyinMap.containsKey(surname)) {
                surnamePinyinMap[surname] ?: surname
            } else {
                surname.map { char ->
                    val info = NameDatabase.hanziList.find { it.char == char.toString() }
                    info?.pinyin?.split(",")?.firstOrNull()?.replaceFirstChar { it.titlecase() } ?: char.toString()
                }.joinToString("")
            }
            val p1 = formatSinglePinyin(pinyin1)
            val p2 = formatSinglePinyin(pinyin2)
            return "$sPinyin $p1 $p2"
        }

    val displayStrokes: String
        get() {
            val sStrokes = if (surnameStrokesMap.containsKey(surname)) {
                surnameStrokesMap[surname] ?: 0
            } else {
                var total = 0
                surname.forEach { char ->
                    val info = NameDatabase.hanziList.find { it.char == char.toString() }
                    total += info?.strokes ?: 0
                }
                total
            }
            return "$surname($sStrokes) - $char1($strokes1) - $char2($strokes2) 画"
        }

    val score: Int
        get() {
            val sStrokes = surnameStrokesMap[surname] ?: 7
            val totalStrokes = sStrokes + strokes1 + strokes2
            val luckyNumbers = setOf(11, 13, 15, 16, 18, 21, 23, 24, 25, 29, 31, 32, 33, 35, 37, 39, 41, 45, 47, 48, 52, 57, 61, 63, 65, 67, 68, 81)
            var base = 82
            if (totalStrokes in luckyNumbers) {
                base += 6
            }
            if (kotlin.math.abs(strokes1 - strokes2) <= 4) {
                base += 4
            }
            val hashOffset = kotlin.math.abs(fullName.hashCode()) % 8
            return (base + hashOffset).coerceIn(82, 99)
        }

    val surnameWuxing: String
        get() {
            val sStrokes = surnameStrokesMap[surname] ?: 7
            return getWuxingForChar(surname, sStrokes)
        }

    val char1Wuxing: String
        get() = getWuxingForChar(char1, strokes1)

    val char2Wuxing: String
        get() = getWuxingForChar(char2, strokes2)

    val wuxingCombo: String
        get() = "$surnameWuxing$char1Wuxing$char2Wuxing"

    val wuxingComment: String
        get() {
            val isGen1 = isWuxingGenerating(surnameWuxing, char1Wuxing)
            val isGen2 = isWuxingGenerating(char1Wuxing, char2Wuxing)
            return when {
                isGen1 && isGen2 -> "三才相生 大吉"
                isGen1 || isGen2 -> "相生补运 吉"
                else -> "五行平稳"
            }
        }

    fun serialize(): String {
        return "$surname|$char1|$strokes1|$pinyin1|$char2|$strokes2|$pinyin2|$gender"
    }

    companion object {
        private val surnamePinyinMap = mapOf(
            "赵" to "Zhào", "钱" to "Qián", "孙" to "Sūn", "李" to "Lǐ", "周" to "Zhōu", "吴" to "Wú", "郑" to "Zhèng", "王" to "Wáng",
            "冯" to "Féng", "陈" to "Chén", "褚" to "Chǔ", "卫" to "Wèi", "蒋" to "Jiǎng", "沈" to "Shěn", "韩" to "Hán", "杨" to "Yáng",
            "朱" to "Zhū", "秦" to "Qín", "尤" to "Yóu", "许" to "Xǔ", "何" to "Hé", "吕" to "Lǚ", "施" to "Shī", "张" to "Zhāng",
            "傅" to "Fù", "皮" to "Pí", "卞" to "Biàn", "齐" to "Qí", "康" to "Kāng", "伍" to "Wǔ", "余" to "Yú", "元" to "Yuán",
            "卜" to "Bǔ", "顾" to "Gù", "孟" to "Mèng", "平" to "Píng", "黄" to "Huáng", "和" to "Hé", "穆" to "Mù", "萧" to "Xiāo",
            "尹" to "Yǐn", "姚" to "Yáo", "邵" to "Shào", "湛" to "Zhàn", "汪" to "Wāng", "祁" to "Qí", "毛" to "Máo", "禹" to "Yǔ",
            "戚" to "Qī", "谢" to "Xiè", "邹" to "Zōu", "喻" to "Yù", "柏" to "Bǎi", "水" to "Shuǐ", "窦" to "Dòu", "章" to "Zhāng",
            "云" to "Yún", "苏" to "Sū", "潘" to "Pān", "葛" to "Gě", "奚" to "Xī", "范" to "Fàn", "彭" to "Péng", "郎" to "Láng",
            "鲁" to "Lǔ", "韦" to "Wéi", "昌" to "Chāng", "马" to "Mǎ", "苗" to "Miáo", "凤" to "Fèng", "花" to "Huā", "方" to "Fāng",
            "汤" to "Tāng", "滕" to "Téng", "殷" to "Yīn", "罗" to "Luó", "毕" to "Bì", "郝" to "Hǎo", "邬" to "Wū", "安" to "Ān",
            "常" to "Cháng", "乐" to "Yuè", "于" to "Yú", "时" to "Shí", "狄" to "Dí", "米" to "Mǐ", "贝" to "Bèi", "明" to "Míng",
            "臧" to "Zāng", "计" to "Jì", "伏" to "Fú", "成" to "Chéng", "戴" to "Dài", "谈" to "Tán", "宋" to "Sòng", "茅" to "Máo",
            "庞" to "Páng", "熊" to "Xióng", "纪" to "Jǐ", "舒" to "Shū", "屈" to "Qū", "项" to "Xiàng", "祝" to "Zhù", "董" to "Dǒng",
            "梁" to "Liáng", "杜" to "Dù", "阮" to "Ruǎn", "蓝" to "Lán", "闵" to "Mǐn", "席" to "Xí", "季" to "Jì", "麻" to "Má",
            "强" to "Qiáng", "贾" to "Jiǎ", "路" to "Lù", "娄" to "Lóu", "危" to "Wēi", "江" to "Jiāng", "童" to "Tóng", "颜" to "Yán",
            "郭" to "Guō", "梅" to "Méi", "盛" to "Shèng", "林" to "Lín", "刁" to "Diāo", "钟" to "Zhōng", "徐" to "Xú", "邱" to "Qiū",
            "骆" to "Luò", "高" to "Gāo", "夏" to "Xià", "蔡" to "Cài", "田" to "Tián", "胡" to "Hú", "凌" to "Líng", "霍" to "Huò",
            "虞" to "Yú", "万" to "Wàn", "支" to "Zhī", "柯" to "Kē", "昝" to "Zǎn", "管" to "Guǎn", "仇" to "Qiú", "暴" to "Bào",
            "甘" to "Gān", "斜" to "Xié", "厉" to "Lì", "戎" to "Róng", "祖" to "Zǔ", "武" to "Wǔ", "符" to "Fú", "刘" to "Liú",
            "景" to "Jǐng", "詹" to "Zhān", "束" to "Shù", "龙" to "Lóng", "叶" to "Yè", "幸" to "Xìng", "司" to "Sī", "韶" to "Sháo",
            "郜" to "Gào", "黎" to "Lí", "蓟" to "Jì", "薄" to "Bó", "印" to "Yìn", "宿" to "Sù", "白" to "Bái", "怀" to "Huái",
            "蒲" to "Pú", "邰" to "Tái", "从" to "Cóng", "鄂" to "È", "索" to "Suǒ", "咸" to "Xián", "籍" to "Jí", "赖" to "Lài",
            "卓" to "Zhuó", "蔺" to "Lìn", "屠" to "Tú", "蒙" to "Méng", "池" to "Chí", "乔" to "Qiáo", "牧" to "Mù", "隗" to "Kuí",
            "山" to "Shān", "谷" to "Gǔ", "车" to "Chē", "侯" to "Hóu", "宓" to "Mì", "蓬" to "Péng", "全" to "Quán", "郗" to "Xī",
            "班" to "Bān", "仰" to "Yǎng", "秋" to "Qiū", "仲" to "Zhòng", "伊" to "Yī", "宫" to "Gōng", "宁" to "Níng", "栾" to "Luán",
            "温" to "Wēn", "别" to "Bié", "庄" to "Zhuāng", "晏" to "Yàn", "柴" to "Chái", "瞿" to "Qú", "阎" to "Yán", "充" to "Chōng",
            "慕" to "Mù", "连" to "Lián", "茹" to "Rú", "习" to "Xí", "宦" to "Huàn", "艾" to "Ài", "鱼" to "Yú", "容" to "Róng",
            "向" to "Xiàng", "古" to "Gǔ", "易" to "Yì", "慎" to "Shèn", "戈" to "Gē", "廖" to "Liào", "庾" to "Yǔ", "终" to "Zhōng",
            "暨" to "Jì", "居" to "Jū", "衡" to "Héng", "步" to "Bù", "都" to "Dū", "耿" to "Gěng", "满" to "Mǎn", "弘" to "Hóng",
            "匡" to "Kuāng", "国" to "Guó", "文" to "Wén", "寇" to "Kòu", "广" to "Guǎng", "禄" to "Lù", "阙" to "Què", "东" to "Dōng",
            "红" to "Hóng", "游" to "Yóu", "竺" to "Zhú", "权" to "Quán", "逯" to "Lù", "盖" to "Gài", "益" to "Yì", "桓" to "Huán",
            "公" to "Gōng", "万俟" to "Mòqí", "司马" to "Sīmǎ", "上官" to "Shàngguān", "欧阳" to "Ōuyáng", "夏侯" to "Xiàhóu",
            "诸葛" to "Zhūgě", "闻人" to "Wénrén", "东方" to "Dōngfāng", "赫连" to "Hèlián", "皇甫" to "Huángfǔ", "尉迟" to "Yùchí",
            "公羊" to "Gōngyáng", "阴" to "Yīn", "郁" to "Yù", "胥" to "Xū", "能" to "Nài", "苍" to "Cāng", "双" to "Shuāng", "闻" to "Wén",
            "莘" to "Shēn", "党" to "Dǎng", "翟" to "Zhái", "谭" to "Tán", "贡" to "Gòng", "劳" to "Láo", "逄" to "Páng", "姬" to "Jī",
            "申" to "Shēn", "扶" to "Fú", "堵" to "Dǔ", "冉" to "Rǎn", "宰" to "Zǎi", "郦" to "Lì", "雍" to "Yōng", "却" to "Què",
            "璩" to "Qú", "桑" to "Sāng", "桂" to "Guì", "濮" to "Pú", "牛" to "Niú", "寿" to "Shòu", "通" to "Tōng", "边" to "Biān",
            "扈" to "Hù", "燕" to "Yān", "冀" to "Jì", "郏" to "Jiá", "浦" to "Pǔ", "尚" to "Shàng", "农" to "Nóng", "那" to "Nā",
            "简" to "Jiǎn", "饶" to "Ráo", "空" to "Kōng", "曾" to "Zēng", "毋" to "Wú", "沙" to "Shā", "乜" to "Niè", "养" to "Yǎng",
            "鞠" to "Jū", "须" to "Xū", "丰" to "Fēng", "巢" to "Cháo", "关" to "Guān", "蒯" to "Kuǎi", "相" to "Xiàng", "查" to "Zhā",
            "后" to "Hòu", "荆" to "Jīng", "郤" to "Xì"
        )

        private val surnameStrokesMap = mapOf(
            "赵" to 9, "钱" to 10, "孙" to 6, "李" to 7, "周" to 8, "吴" to 7, "郑" to 8, "王" to 4,
            "冯" to 5, "陈" to 7, "褚" to 13, "卫" to 3, "蒋" to 12, "沈" to 7, "韩" to 12, "杨" to 7,
            "朱" to 6, "秦" to 10, "尤" to 4, "许" to 6, "何" to 7, "吕" to 6, "施" to 9, "张" to 7,
            "傅" to 12, "皮" to 5, "卞" to 4, "齐" to 6, "康" to 11, "伍" to 6, "余" to 7, "元" to 4,
            "卜" to 2, "顾" to 10, "孟" to 8, "平" to 5, "黄" to 11, "和" to 8, "穆" to 16, "萧" to 11,
            "尹" to 4, "姚" to 9, "邵" to 7, "湛" to 12, "汪" to 7, "祁" to 6, "毛" to 4, "禹" to 9,
            "戚" to 11, "谢" to 12, "邹" to 7, "喻" to 12, "柏" to 9, "水" to 4, "窦" to 13, "章" to 11,
            "云" to 4, "苏" to 7, "潘" to 15, "葛" to 12, "奚" to 10, "范" to 8, "彭" to 12, "郎" to 8,
            "鲁" to 12, "韦" to 4, "昌" to 8, "马" to 3, "苗" to 8, "凤" to 4, "花" to 7, "方" to 4,
            "汤" to 6, "滕" to 13, "殷" to 10, "罗" to 8, "毕" to 6, "郝" to 9, "邬" to 6, "安" to 6,
            "常" to 11, "乐" to 5, "于" to 3, "时" to 7, "狄" to 7, "米" to 6, "贝" to 4, "明" to 8,
            "臧" to 14, "计" to 4, "伏" to 6, "成" to 6, "戴" to 17, "谈" to 10, "宋" to 7, "茅" to 8,
            "庞" to 8, "熊" to 14, "纪" to 6, "舒" to 12, "屈" to 8, "项" to 9, "祝" to 9, "董" to 12,
            "梁" to 11, "杜" to 7, "阮" to 6, "蓝" to 13, "闵" to 7, "席" to 10, "季" to 8, "麻" to 11,
            "强" to 12, "贾" to 10, "路" to 13, "娄" to 9, "危" to 6, "江" to 6, "童" to 12, "颜" to 15,
            "郭" to 10, "梅" to 11, "盛" to 11, "林" to 8, "刁" to 2, "钟" to 9, "徐" to 10, "邱" to 7,
            "骆" to 9, "高" to 10, "夏" to 10, "蔡" to 14, "田" to 5, "胡" to 9, "凌" to 10, "霍" to 16,
            "虞" to 13, "万" to 3, "支" to 4, "柯" to 9, "昝" to 9, "管" to 14, "仇" to 4, "暴" to 15,
            "甘" to 5, "斜" to 11, "厉" to 5, "戎" to 6, "祖" to 9, "武" to 8, "符" to 11, "刘" to 6,
            "景" to 12, "詹" to 13, "束" to 7, "龙" to 5, "叶" to 5, "幸" to 8, "司" to 5, "韶" to 14,
            "郜" to 9, "黎" to 15, "蓟" to 13, "薄" to 16, "印" to 5, "宿" to 11, "白" to 5, "怀" to 7,
            "蒲" to 13, "邰" to 8, "从" to 4, "鄂" to 11, "索" to 10, "咸" to 9, "籍" to 20, "赖" to 13,
            "卓" to 8, "蔺" to 14, "屠" to 11, "蒙" to 13, "池" to 6, "乔" to 6, "牧" to 8, "隗" to 13,
            "山" to 3, "谷" to 7, "车" to 4, "侯" to 9, "宓" to 8, "蓬" to 13, "全" to 6, "郗" to 10,
            "班" to 10, "仰" to 6, "秋" to 9, "仲" to 6, "伊" to 6, "宫" to 10, "宁" to 5, "栾" to 10,
            "温" to 12, "别" to 7, "庄" to 6, "晏" to 10, "柴" to 10, "瞿" to 18, "阎" to 11, "充" to 6,
            "慕" to 14, "连" to 7, "茹" to 9, "习" to 3, "宦" to 9, "艾" to 5, "鱼" to 8, "容" to 10,
            "向" to 6, "古" to 5, "易" to 8, "慎" to 13, "戈" to 4, "廖" to 14, "庾" to 12, "终" to 8,
            "暨" to 14, "居" to 8, "衡" to 16, "步" to 7, "都" to 10, "耿" to 10, "满" to 13, "弘" to 5,
            "匡" to 6, "国" to 8, "文" to 4, "寇" to 11, "广" to 3, "禄" to 12, "阙" to 13, "东" to 5,
            "红" to 6, "游" to 12, "竺" to 8, "权" to 6, "逯" to 12, "盖" to 11, "益" to 10, "桓" to 10,
            "公" to 4, "万俟" to 9, "司马" to 8, "上官" to 11, "欧阳" to 13, "夏侯" to 19, "诸葛" to 24,
            "闻人" to 16, "东方" to 8, "赫连" to 17, "皇甫" to 16, "尉迟" to 22, "公羊" to 10,
            "阴" to 6, "郁" to 8, "胥" to 9, "能" to 10, "苍" to 7, "双" to 4, "闻" to 9, "莘" to 10,
            "党" to 10, "翟" to 14, "谭" to 14, "贡" to 7, "劳" to 7, "逄" to 9, "姬" to 10, "申" to 5,
            "扶" to 7, "堵" to 11, "冉" to 5, "宰" to 10, "郦" to 10, "雍" to 13, "却" to 7, "璩" to 18,
            "桑" to 10, "桂" to 10, "濮" to 17, "牛" to 4, "寿" to 7, "通" to 10, "边" to 5, "扈" to 11,
            "燕" to 16, "冀" to 16, "郏" to 8, "浦" to 10, "尚" to 8, "农" to 6, "那" to 6, "简" to 13,
            "饶" to 9, "空" to 8, "曾" to 12, "毋" to 4, "沙" to 7, "乜" to 3, "养" to 9, "鞠" to 17,
            "须" to 9, "丰" to 4, "巢" to 11, "关" to 6, "蒯" to 13, "相" to 9, "查" to 9, "后" to 6,
            "荆" to 9, "郤" to 7
        )

        fun deserialize(serialized: String): SavedName? {
            val parts = serialized.split("|")
            if (parts.size < 7) return null
            return try {
                SavedName(
                    surname = parts[0],
                    char1 = parts[1],
                    strokes1 = parts[2].toInt(),
                    pinyin1 = parts[3],
                    char2 = parts[4],
                    strokes2 = parts[5].toInt(),
                    pinyin2 = parts[6],
                    gender = if (parts.size >= 8) parts[7].toInt() else 0
                )
            } catch (e: Exception) {
                null
            }
        }

        private fun formatSinglePinyin(pinyin: String): String {
            if (pinyin.isEmpty()) return ""
            val first = pinyin.split(",").firstOrNull()?.trim() ?: pinyin
            return first.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }
}

class FavoritesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("naming_app_prefs", Context.MODE_PRIVATE)

    companion object {
        const val GENDER_BOY = 1
        const val GENDER_GIRL = 2
    }

    fun getFavorites(gender: Int = 0): List<SavedName> {
        val key = when (gender) {
            GENDER_BOY -> "favorites_boy"
            GENDER_GIRL -> "favorites_girl"
            else -> "favorites" // Legacy or combined
        }
        val set = prefs.getStringSet(key, emptySet()) ?: emptySet()
        return set.mapNotNull { SavedName.deserialize(it) }.sortedBy { it.fullName }
    }

    fun addFavorite(name: SavedName, gender: Int) {
        val key = if (gender == GENDER_BOY) "favorites_boy" else "favorites_girl"
        val current = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
        // Ensure the gender is set correctly in the saved object
        val nameToSave = name.copy(gender = gender)
        current.add(nameToSave.serialize())
        prefs.edit().putStringSet(key, current).apply()
    }

    fun removeFavorite(name: SavedName, gender: Int) {
        val key = if (gender == GENDER_BOY) "favorites_boy" else "favorites_girl"
        val current = prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()
        
        // Find by full name or serialize with specific gender
        val serialized = name.copy(gender = gender).serialize()
        current.remove(serialized)
        
        // Also try to find by identifying fields if serialize doesn't match perfectly due to gender diff
        val iterator = current.iterator()
        while(iterator.hasNext()) {
            val item = SavedName.deserialize(iterator.next())
            if (item?.fullName == name.fullName) {
                iterator.remove()
                break
            }
        }
        
        prefs.edit().putStringSet(key, current).apply()
    }

    fun isFavorite(name: SavedName, gender: Int): Boolean {
        val key = if (gender == GENDER_BOY) "favorites_boy" else "favorites_girl"
        val set = prefs.getStringSet(key, emptySet()) ?: emptySet()
        return set.any { 
            val item = SavedName.deserialize(it)
            item?.fullName == name.fullName
        }
    }
}

class HistoryManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("naming_app_history_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LAST_SURNAME = "last_surname"
        private const val KEY_LAST_GENDER = "last_gender"
        private const val KEY_LAST_CHAR1_STROKES = "last_char1_strokes"
        private const val KEY_LAST_CHAR2_STROKES = "last_char2_strokes"
        private const val KEY_LAST_POSITION = "last_position"
        private const val KEY_SEEN_HISTORY = "seen_history"
    }

    fun saveState(
        surname: String,
        gender: Int,
        char1Strokes: String,
        char2Strokes: String,
        position: Int,
        seenHistory: Set<String>
    ) {
        prefs.edit()
            .putString(KEY_LAST_SURNAME, surname)
            .putInt(KEY_LAST_GENDER, gender)
            .putString(KEY_LAST_CHAR1_STROKES, char1Strokes)
            .putString(KEY_LAST_CHAR2_STROKES, char2Strokes)
            .putInt(KEY_LAST_POSITION, position)
            .putStringSet(KEY_SEEN_HISTORY, seenHistory)
            .apply()
    }

    fun getLastSurname(): String = prefs.getString(KEY_LAST_SURNAME, "张") ?: "张"
    fun getLastGender(): Int = prefs.getInt(KEY_LAST_GENDER, 0)
    fun getLastChar1Strokes(): String = prefs.getString(KEY_LAST_CHAR1_STROKES, "不限") ?: "不限"
    fun getLastChar2Strokes(): String = prefs.getString(KEY_LAST_CHAR2_STROKES, "不限") ?: "不限"
    fun getLastPosition(): Int = prefs.getInt(KEY_LAST_POSITION, 0)
    fun getSeenHistory(): Set<String> = prefs.getStringSet(KEY_SEEN_HISTORY, emptySet()) ?: emptySet()

    fun clearHistory() {
        prefs.edit().remove(KEY_SEEN_HISTORY).remove(KEY_LAST_POSITION).apply()
    }
}

fun getWuxingForChar(char: String, strokes: Int): String {
    val jinChars = setOf("鑫", "晨", "瑞", "铭", "铠", "睿", "铮", "锐", "姝", "锦", "镇", "然", "剑", "初", "朝", "宣", "畅", "成", "修", "崇", "齐", "如", "字", "存")
    val muChars = setOf("林", "梓", "霖", "楚", "桐", "梦", "雅", "萱", "薇", "棋", "景", "艺", "芬", "芝", "柏", "栖", "竹", "果", "乔", "卿", "冠", "柔")
    val shuiChars = setOf("泽", "涵", "浩", "润", "沛", "溪", "汐", "冰", "渊", "清", "淘", "游", "汝", "沐", "海", "涛", "波", "泉", "源", "洋", "潇", "淼", "帆")
    val huoChars = setOf("阳", "晴", "灿", "曦", "炫", "哲", "熠", "烨", "念", "朗", "易", "卓", "智", "炎", "煜", "灵", "婷", "瑶", "宁", "显", "德", "日")
    val tuChars = setOf("宇", "安", "怡", "培", "坤", "禹", "轩", "辰", "墨", "玮", "远", "悠", "伟", "圣", "坦", "岩", "羽", "容", "佑", "勋", "佳")

    if (jinChars.contains(char)) return "金"
    if (muChars.contains(char)) return "木"
    if (shuiChars.contains(char)) return "水"
    if (huoChars.contains(char)) return "火"
    if (tuChars.contains(char)) return "土"

    return when (strokes % 10) {
        1, 2 -> "木"
        3, 4 -> "火"
        5, 6 -> "土"
        7, 8 -> "金"
        else -> "水"
    }
}

fun isWuxingGenerating(w1: String, w2: String): Boolean {
    return (w1 == "木" && w2 == "火") ||
           (w1 == "火" && w2 == "土") ||
           (w1 == "土" && w2 == "金") ||
           (w1 == "金" && w2 == "水") ||
           (w1 == "水" && w2 == "木")
}
