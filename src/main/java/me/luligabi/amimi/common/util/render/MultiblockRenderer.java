package me.luligabi.amimi.common.util.render;

import brachy.modularui.drawable.SchemaRenderer;
import brachy.modularui.drawable.schema.BlockHighlight;
import brachy.modularui.screen.viewport.GuiContext;
import brachy.modularui.theme.WidgetTheme;
import brachy.modularui.utils.Color;
import brachy.modularui.widget.sizer.Area;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import me.luligabi.amimi.client.ClientConfig;
import me.luligabi.amimi.common.mixin.BaseSchemaRendererAccessor;
import me.luligabi.amimi.common.util.HatchColorUtils;
import me.luligabi.amimi.common.util.schema.BlockInfo;
import me.luligabi.amimi.common.util.schema.MultiblockSchemaInfo;
import me.luligabi.amimi.common.viewer.MultiblockPreviewWidget;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.*;

/*
 * This file is adapted code originally part of Modular UI Modern, hosted at https://github.com/brachy84/ModularUI-Modern
 *
 * This file is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This file is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this program. If not, see
 * <https://www.gnu.org/licenses/lgpl-3.0.html>.
 */
public class MultiblockRenderer extends SchemaRenderer {

    private final Map<BlockPos, BlockInfo> structureBlocks;

    public MultiblockRenderer(MultiblockSchemaInfo.SchemaData schemaData) {
        super(schemaData.mapSchema());
        this.structureBlocks = schemaData.structureBlocks();
        this.addHighlightCache(this.structureBlocks);
        this.highlightRenderer(new BlockHighlight(Color.withAlpha(Color.WHITE.main, 0.2f), 1));
    }

    @Override
    protected void drawAdditional(PoseStack poseStack) {
        if (MultiblockPreviewWidget.isRenderHatches()) {
            final boolean uniqueColors = ClientConfig.INSTANCE.uniqueHatchColors.getAsBoolean();
            final Vector3f cameraPos = camera().pos();
            for (final Map.Entry<BlockPos, BlockInfo> blocks : structureBlocks.entrySet()) {
                if (blocks.getValue().getColor() == null) continue;
                if (!this.renderFilter().shouldRender(blocks.getKey(), null)) continue;

                final CulledBlockHighlight highlight = uniqueColors ?
                    highlightCache.getOrDefault(blocks.getValue().getColor(), defaultHighlight) :
                    defaultHighlight;

                highlight.renderHighlight(poseStack, blocks.getKey(), null, cameraPos);
            }
        }
    }

    private void addHighlightCache(final Map<BlockPos, BlockInfo> structureBlocks) {
        if (structureBlocks == null) return;
        for (final BlockInfo info : structureBlocks.values()) {
            if (info.getColor() == null) continue;
            highlightCache.computeIfAbsent(info.getColor(), hc -> {
                return new CulledBlockHighlight(Color.withAlpha(info.getColor(), 0.9f), true, 1 / 16f);
            });
        }
    }

    private static final CulledBlockHighlight defaultHighlight = new CulledBlockHighlight(Color.withAlpha(HatchColorUtils.DEFAULT_COLOR, 0.9f), true, 1 / 16f);
    private static final Map<Integer, CulledBlockHighlight> highlightCache = new HashMap<>();

}
