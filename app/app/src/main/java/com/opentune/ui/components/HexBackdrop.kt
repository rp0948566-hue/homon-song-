package com.opentune.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color

/** Plain near-black page for the Apple look (name kept from when it drew hexagons; those were dropped on request). */
fun Modifier.hexBackdrop(): Modifier = drawBehind { drawRect(Color(0xFF050507)) }
