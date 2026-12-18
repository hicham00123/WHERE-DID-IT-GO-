package com.example.ui.components

enum class CompanionSpecies(val label: String) {
    PUPPY("Puppy"), BIRD("Bird"), DRAGON("Dragon"), CAT("Cat"), FOX("Fox"),
    RABBIT("Rabbit"), PENGUIN("Penguin"), BEAR("Bear"), PANDA("Panda"), ROBOT("Robot"),
    MAGICAL("Magical girl"), KNIGHT("Fantasy knight")
}

enum class CompanionPower(val label: String) {
    AUTO("Automatic"), FIRE("Fire"), LIGHTNING("Lightning"), STAR("Stars"), AURORA("Aurora"),
    KAMEHAMEHA("Kamehameha"), NONE("None");

    fun forSpecies(species: CompanionSpecies): CompanionPower = if (this != AUTO) this else when (species) {
        CompanionSpecies.DRAGON -> FIRE
        CompanionSpecies.ROBOT -> LIGHTNING
        CompanionSpecies.BIRD, CompanionSpecies.RABBIT -> STAR
        else -> AURORA
    }
}
