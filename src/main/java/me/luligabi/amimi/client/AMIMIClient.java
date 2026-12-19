package me.luligabi.amimi.client;

import me.luligabi.amimi.client.hologram.HologramRenderer;
import me.luligabi.amimi.common.AMIMI;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = AMIMI.ID, dist = { Dist.CLIENT })
public class AMIMIClient {

    public AMIMIClient(final IEventBus modEventBus,
                       final ModContainer modContainer) {
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, HologramRenderer::onRenderLevelStage);
        modEventBus.addListener((RegisterGuiLayersEvent event) -> {
            event.registerAbove(VanillaGuiLayers.HOTBAR,
                                AMIMI.id("hologram_highlight_tooltip"),
                                HologramRenderer::renderTooltipOverlay);
        });

        modEventBus.addListener(RegisterKeyMappingsEvent.class, AMIMIKeybinds::register);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, AMIMIKeybinds::onClientTick);

        ClientCommand.init();

        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

}
