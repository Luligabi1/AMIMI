package me.luligabi.amimi.client;

import aztech.modern_industrialization.util.TextHelper;
import com.mojang.blaze3d.platform.InputConstants;
import me.luligabi.amimi.client.hologram.HologramRenderer;
import me.luligabi.amimi.common.util.Lang;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.util.Lazy;
import org.lwjgl.glfw.GLFW;

public final class AMIMIKeybinds {

    public static final Lazy<KeyMapping> MANAGE = create(Lang.KEY_CREATE_AND_MANAGE_HOLOGRAM, GLFW.GLFW_KEY_KP_7);

    public static final String CATEGORY_KEY = "key.categories.amimi";

    public static void register(final RegisterKeyMappingsEvent event) {
        event.register(MANAGE.get());
    }

    public static void onClientTick(final ClientTickEvent.Post event) {
        while (MANAGE.get().consumeClick()) HologramRenderer.createOrManage();
    }

    public static Component translateKeybind(final Lazy<KeyMapping> mapping) {
        return mapping.get().getTranslatedKeyMessage().copy().withStyle(TextHelper.NUMBER_TEXT);
    }

    private static Lazy<KeyMapping> create(final Lang lang,
                                           final int key) {
        return Lazy.of(() -> new KeyMapping(lang.getTranslationKey(),
                                            InputConstants.Type.KEYSYM,
                                            key,
                                            CATEGORY_KEY));
    }

    private AMIMIKeybinds() {
    }

}
