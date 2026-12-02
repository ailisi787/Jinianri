package com.ailisi.jinianri.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 全应用共用的设计常量：纸、墨、细线，加一个陶土色。
 *
 * 取自「纸面排版」的方向：暖白纸底（#FAF9F5）、墨色正文（#141413）、
 * 发丝细线分节；彩色只留在主题主色（操作/选中）、分类小圆点，
 * 以及偶尔出现的陶土色记号（空状态、品牌标记）。
 */
val AppPaper = Color(0xFFFAF9F5)

/** 卡片、输入框的纸白：比纸面再亮一点，靠细线而不是阴影浮起来 */
val AppCard = Color(0xFFFFFEFA)

/** 分组底、日历格等软纸色 */
val AppSoft = Color(0xFFF3F1EA)

/** 墨色：标题与数字 */
val AppInk = Color(0xFF141413)

/** 次级文字（对纸面 5.4:1，过 AA） */
val AppMuted = Color(0xFF6B665B)

/** 发丝线：比阴影安静 */
val AppHairline = Color(0xFFE4E0D5)

/** 模板里的陶土记号色，只用于装饰性笔画，不承载文字 */
val AppClay = Color(0xFFCC785C)

/** 加深的陶土：可作正文/按钮底色（白字 5.2:1） */
val AppClayDeep = Color(0xFFA94F33)
