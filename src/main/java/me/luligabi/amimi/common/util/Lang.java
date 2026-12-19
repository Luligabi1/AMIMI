package me.luligabi.amimi.common.util;

import lombok.Getter;
import me.luligabi.amimi.common.AMIMI;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

public enum Lang {
    ALL_LAYERS("Show all layers"),
    BUTTON_CLEAR("Clear"),
    BUTTON_ROTATE("Rotate"),
    CATEGORY_NAME("Multiblock Information"),
    CREATE_IN_WORLD_HOLOGRAM_1("Create in-world hologram"),
    CREATE_IN_WORLD_HOLOGRAM_2("Alternatively, press %s while hovering a placed controller block"),
    HIDE_HATCH_PLACEMENTS("Hide Hatch Placements"),
    HOLOGRAM_CLEARED("Cleared hologram"),
    HOLOGRAM_COMPLETED("Multiblock completed! Clearing hologram..."),
    HOLOGRAM_CREATED_FOR("Created %s hologram"),
    HOLOGRAM_MULTIBLOCK_ALREADY_DONE("Cannot create hologram for a complete multiblock"),
    HOLOGRAM_ROTATED("Rotated hologram"),
    HOLOGRAM_TIP_1("Press %s to manage hologram"),
    HOLOGRAM_TIP_2("Click here to dismiss this message"),
    HOLOGRAM_TIP_DISMISSED("Hologram tip dismissed"),
    KEY_CREATE_AND_MANAGE_HOLOGRAM("Create and Manage hologram"),
    MOVE_HOLOGRAM_TITLE("Move hologram"),
    OPEN_GUIDE("Open guide page"),
    SHOW_HATCH_PLACEMENTS("Show Hatch Placements"),
    SHOW_LAYER("Show layer %s"),
    SHOW_NEXT_SHAPE("Show next shape"),
    SHOW_PREVIOUS_SHAPE("Show previous shape"),
    TIER_INDEX("%s (%d/%d)");

    private final String root;
    @Getter
    private final String englishText;
    @Getter
    private final List<String> additionalTranslationsKey;

    Lang(String englishText, String... additionalTranslationKey) {
        this.root = "text." + AMIMI.ID;
        this.englishText = englishText;
        this.additionalTranslationsKey = List.of(additionalTranslationKey);
    }

    public String getTranslationKey() {
        return this.root + '.' + name().toLowerCase();
    }

    public MutableComponent text() {
        return Component.translatable(getTranslationKey());
    }

    public MutableComponent text(Object... args) {
        return Component.translatable(getTranslationKey(), args);
    }
}
