package com.procreate.android

enum class Tool { BRUSH, ERASER, LINE, RECT, CIRCLE, FILL }

data class ToolItem(val tool: Tool, val glyph: String, val label: String)