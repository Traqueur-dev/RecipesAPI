package fr.traqueur.recipes.api;

/**
 * The kind of a recipe, which is also the block that makes it.
 */
public enum RecipeType {

    /** Crafting table, with a pattern. */
    SHAPED,
    /** Crafting table, in any order. */
    SHAPELESS,
    /** Furnace. */
    SMELTING,
    /** Blast furnace. */
    BLASTING,
    /** Smoker. */
    SMOKING,
    /** Campfire and soul campfire. */
    CAMPFIRE,
    /** Stonecutter. */
    STONECUTTING,
    /** Smithing table. */
    SMITHING;

    /**
     * Tells whether this kind of recipe cooks an item for some time.
     *
     * @return true for furnaces, blast furnaces, smokers and campfires
     */
    public boolean isCooking() {
        return this == SMELTING || this == BLASTING || this == SMOKING || this == CAMPFIRE;
    }
}
