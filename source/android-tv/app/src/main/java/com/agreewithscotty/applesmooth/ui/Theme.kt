package com.agreewithscotty.applesmooth.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Room {
    val Black = Color(0xFF070709)
    val Panel = Color(0xFF121218)
    val Tile = Color(0xFF1C1C24)
    val Ivory = Color(0xFFF4EFE4)
    val Mute = Color(0xFFB7B1A6)
    val Focus = Color(0xFFF7F1E4)
    val Accent = Color(0xFFE4C98A)
    val Rail = Color(0xFF0C0C10)
    val Overscan = 48.dp
}

object Type {
    val Display = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        color = Room.Ivory,
    )
    val Title = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        color = Room.Ivory,
    )
    val Body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        color = Room.Mute,
    )
    val Meta = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        color = Room.Accent,
    )
    val Rail = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        color = Room.Ivory,
    )
}
