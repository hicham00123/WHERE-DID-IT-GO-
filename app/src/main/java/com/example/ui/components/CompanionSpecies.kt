package com.example.ui.components

enum class CompanionSpecies(val label: String) {
    PUPPY("Puppy"), BIRD("Bird"), DRAGON("Dragon"), CAT("Cat"), FOX("Fox"),
    RABBIT("Rabbit"), PENGUIN("Penguin"), BEAR("Bear"), PANDA("Panda"), ROBOT("Robot"),
    SAIYAN("Saiyan hero"), SORCERER("Sorcerer"), HOODED_BOT("Hooded bot"),
    MONEY_CRAB("Money crab"), MONEY_PIG("Money pig"), USER("My Poppy"),
    MAGICAL("Magical girl"), KNIGHT("Fantasy knight")

    ;

    companion object {
        /** The compact character set selected for the companion studio. */
        val availableForSelection = listOf(SAIYAN, SORCERER, HOODED_BOT, MONEY_PIG, USER)
    }
}

enum class CompanionPower(val label: String) {
    AUTO("Automatic"), FIRE("Fire"), LIGHTNING("Lightning"), STAR("Stars"), AURORA("Aurora"),
    SUPER_SAIYAN("Super Saiyan"), ULTRA_INSTINCT("Ultra Instinct"), KAMEHAMEHA("Kamehameha"), NONE("None");

    fun forSpecies(species: CompanionSpecies): CompanionPower = if (this != AUTO) this else when (species) {
        CompanionSpecies.DRAGON -> FIRE
        CompanionSpecies.SAIYAN -> SUPER_SAIYAN
        CompanionSpecies.ROBOT -> LIGHTNING
        CompanionSpecies.HOODED_BOT -> LIGHTNING
        CompanionSpecies.MONEY_CRAB, CompanionSpecies.MONEY_PIG -> STAR
        CompanionSpecies.USER -> NONE
        CompanionSpecies.BIRD, CompanionSpecies.RABBIT -> STAR
        else -> AURORA
    }
}

enum class CompanionMood { IDLE, HAPPY, ANGRY }
