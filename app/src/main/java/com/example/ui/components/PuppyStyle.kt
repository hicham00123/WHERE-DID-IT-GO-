package com.example.ui.components

import androidx.compose.ui.graphics.Color

enum class PuppyStyle(val label: String, val fur: Color, val cream: Color, val dark: Color, val collar: Color) {
    HONEY("Casual hoodie", Color(0xFFE5A45D), Color(0xFFFFE6BC), Color(0xFFAA6339), Color(0xFF54C8B1)),
    COCOA("Explorer jacket", Color(0xFF986445), Color(0xFFF0D2AC), Color(0xFF65412E), Color(0xFFEC89AE)),
    SNOW("Winter coat", Color(0xFFE3E0DA), Color(0xFFFFF9EC), Color(0xFFAAA4A0), Color(0xFF7E9CFF)),
    CHARCOAL("Streetwear", Color(0xFF666879), Color(0xFFC8C9D8), Color(0xFF414252), Color(0xFFF0AE5C)),
    CARAMEL("Sportswear", Color(0xFFD08143), Color(0xFFFFDAA2), Color(0xFF914E2C), Color(0xFF9C87F5)),
    ROSE("Blossom Pup", Color(0xFFE59A9F), Color(0xFFFFD8D4), Color(0xFFB86173), Color(0xFF76BCA7)),
    LAVENDER("Dream Mage", Color(0xFFAA95DF), Color(0xFFE9DCFF), Color(0xFF725CA6), Color(0xFFF3B574)),
    SKY("Sky Pilot", Color(0xFF83B9DC), Color(0xFFDDF3FF), Color(0xFF5184B0), Color(0xFFF29491)),
    MINT("Forest Sprite", Color(0xFF80C6A7), Color(0xFFDDF6DE), Color(0xFF4E9179), Color(0xFFB297F0)),
    PEACH("Sunset Idol", Color(0xFFF2AD86), Color(0xFFFFE3C9), Color(0xFFC17758), Color(0xFF79A7ED));

    val motionLabel: String get() = when (this) {
        HONEY -> "Star hops"
        COCOA -> "Moon glide"
        SNOW -> "Cloud float"
        CHARCOAL -> "Ninja dash"
        CARAMEL -> "Spring bounce"
        ROSE -> "Petal sway"
        LAVENDER -> "Magic twirl"
        SKY -> "Airplane tilt"
        MINT -> "Forest skip"
        PEACH -> "Idol dance"
    }

    companion object {
        val availableForSelection = listOf(HONEY, COCOA, SNOW, CHARCOAL, CARAMEL)
    }
}
