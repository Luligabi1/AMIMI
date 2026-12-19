package me.luligabi.amimi.client.hologram;

import aztech.modern_industrialization.client.util.RenderHelper;
import aztech.modern_industrialization.machines.multiblocks.HatchBlockEntity;
import aztech.modern_industrialization.machines.multiblocks.HatchFlags;
import aztech.modern_industrialization.machines.multiblocks.MultiblockMachineBlockEntity;
import aztech.modern_industrialization.machines.multiblocks.ShapeMatcher;
import aztech.modern_industrialization.machines.multiblocks.ShapeTemplate;
import aztech.modern_industrialization.machines.multiblocks.SimpleMember;
import aztech.modern_industrialization.util.TextHelper;
import brachy.modularui.factory.ClientGUI;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import me.luligabi.amimi.client.AMIMIKeybinds;
import me.luligabi.amimi.client.ClientConfig;
import me.luligabi.amimi.common.util.Lang;
import me.luligabi.amimi.common.util.MultiblockSet;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public final class HologramRenderer {

    private static final MultiBufferSource.BufferSource BUFFER =
        MultiBufferSource.immediate(new ByteBufferBuilder(128));
    private static final VertexSorting REVERSE_SORTING =
        RenderHelper.reverseVertexSorting(VertexSorting.DISTANCE_TO_ORIGIN);

    private static @Nullable Map<BlockPos, HologramMember> hologram;
    private static @Nullable List<Component> hoveredTooltip;

    private static @Nullable HologramTemplate hologramTemplate;
    private static BlockPos controllerPos = BlockPos.ZERO;
    private static Direction controllerFacing = Direction.NORTH;

    private record HologramTemplate(Block controller, ShapeTemplate template) {}

    private record HologramMember(BlockPos relative,
                                  BlockState templateState,
                                  BlockState state,
                                  @Nullable SimpleMember member,
                                  @Nullable HatchFlags flags,
                                  List<Component> tooltip) {}

    private HologramRenderer() {
    }

    public static void place(final MultiblockSet set, final int shapeIndex) {
        final Minecraft client = Minecraft.getInstance();
        build(toShape(set, shapeIndex), findAnchor(client), client.player.getDirection().getOpposite());
    }

    private static HologramTemplate toShape(final MultiblockSet set, final int shapeIndex) {
        return new HologramTemplate(BuiltInRegistries.BLOCK.get(set.machine()), set.shapeTemplates().get(shapeIndex));
    }

    public static void createOrManage() {
        if (hologramTemplate == null) {
            createFromHoveredController();
            return;
        }
        ClientGUI.open(HologramManageScreen.create());
    }

    private static void createFromHoveredController() {
        final Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;
        if (!(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        if (!(client.level.getBlockEntity(hit.getBlockPos()) instanceof MultiblockMachineBlockEntity controller)) return;

        if (controller.isShapeValid()) {
            displayActionBarMessage(Lang.HOLOGRAM_MULTIBLOCK_ALREADY_DONE.text().withStyle(ChatFormatting.RED));
            return;
        }

        final ResourceLocation machineId = BuiltInRegistries.BLOCK.getKey(controller.getBlockState().getBlock());
        final MultiblockSet set = MultiblockSet.all().stream()
            .filter(s -> s.machine().equals(machineId))
            .findFirst()
            .orElse(null);
        if (set == null) return;

        final int index = Math.max(0, set.shapeIds().indexOf(controller.getActiveShapeId()));
        build(toShape(set, index), hit.getBlockPos(), controller.orientation.facingDirection);

        final Component machineName = controller.getBlockState().getBlock().getName().withStyle(TextHelper.NUMBER_TEXT);
        client.player.displayClientMessage(Lang.HOLOGRAM_CREATED_FOR.text(machineName).withStyle(TextHelper.NEUTRONS), true);
    }

    public static BlockPos getPosition() {
        return controllerPos;
    }

    public static void setPosition(final BlockPos pos) {
        if (hologramTemplate == null) return;
        reposition(pos, controllerFacing);
    }

    public static void rotate() {
        if (hologramTemplate == null) return;
        reposition(controllerPos, controllerFacing.getClockWise());
        displayActionBarMessage(Lang.HOLOGRAM_ROTATED);
    }

    public static void clear() {
        hologram = null;
        hologramTemplate = null;
        hoveredTooltip = null;
    }

    public static void clearWithMessage() {
        if (!isActive()) return;
        clear();
        Minecraft.getInstance().setScreen(null);
        displayActionBarMessage(Lang.HOLOGRAM_CLEARED);
    }

    public static boolean isActive() {
        return hologram != null;
    }

    public static void onRenderLevelStage(final RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        hoveredTooltip = null;
        final Map<BlockPos, HologramMember> blocks = hologram;
        if (blocks == null) return;

        final Minecraft mc = Minecraft.getInstance();
        final Level level = mc.level;
        final Player player = mc.player;
        if (level == null || player == null) {
            hologram = null;
            return;
        }

        final Vec3 eye = player.getEyePosition();
        final Vec3 end = eye.add(player.getViewVector(1f).scale(player.blockInteractionRange()));
        double bestDist = Double.MAX_VALUE;
        double realDist = Double.MAX_VALUE;
        BlockPos realPos = null;
        if (mc.hitResult instanceof BlockHitResult realHit && realHit.getType() == HitResult.Type.BLOCK) {
            realDist = realHit.getLocation().distanceToSqr(eye);
            realPos = realHit.getBlockPos();
        }
        BlockPos hoveredPos = null;
        AABB hoveredBox = null;
        HologramMember hoveredMember = null;

        RenderSystem.clear(256, Minecraft.ON_OSX);

        final Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        final PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.mulPose(event.getModelViewMatrix());

        boolean complete = true;
        for (final Map.Entry<BlockPos, HologramMember> entry : blocks.entrySet()) {
            final BlockPos pos = entry.getKey();
            final HologramMember hologramMember = entry.getValue();
            final BlockState current = level.getBlockState(pos);

            final boolean missing = current.isAir();
            if (!missing && isCorrect(level, pos, current, hologramMember)) continue;
            complete = false;

            if (hologramMember.state().getRenderShape() != RenderShape.MODEL) continue;

            final AABB box = new AABB(0.25, 0.25, 0.25, 0.75, 0.75, 0.75);
            final Optional<Vec3> clip = box.move(pos).clip(eye, end);
            if (clip.isPresent()) {
                final double dist = clip.get().distanceToSqr(eye);
                if (dist < bestDist && (pos.equals(realPos) || dist < realDist)) {
                    bestDist = dist;
                    hoveredPos = pos;
                    hoveredBox = box;
                    hoveredMember = hologramMember;
                }
            }

            poseStack.pushPose();
            poseStack.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);
            poseStack.translate(0.25, 0.25, 0.25);
            poseStack.scale(0.5f, 0.5f, 0.5f);
            if (missing && pos.equals(controllerPos)) {
                poseStack.translate(0.5, 0, 0.5);
                poseStack.mulPose(Axis.YP.rotationDegrees(180f - controllerFacing.toYRot()));
                poseStack.translate(-0.5, 0, -0.5);
            }
            if (missing) {
                mc.getBlockRenderer().renderSingleBlock(hologramMember.state(), poseStack,
                    BUFFER, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            } else {
                RenderHelper.drawCube(poseStack, BUFFER, 1, 50f / 256, 50f / 256, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
            poseStack.popPose();
        }

        if (hoveredPos != null) {
            poseStack.pushPose();
            poseStack.translate(hoveredPos.getX() - cam.x, hoveredPos.getY() - cam.y, hoveredPos.getZ() - cam.z);
            LevelRenderer.renderLineBox(poseStack, BUFFER.getBuffer(RenderType.lines()), hoveredBox, 1f, 1f, 1f, 1f);
            poseStack.popPose();
            hoveredTooltip = hoveredMember.tooltip();
        }

        poseStack.popPose();

        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(RenderSystem.getProjectionMatrix(), REVERSE_SORTING);
        BUFFER.endBatch();
        RenderSystem.restoreProjectionMatrix();

        if (complete) {
            clear();
            displayActionBarMessage(Lang.HOLOGRAM_COMPLETED);
        }
    }

    public static void renderTooltipOverlay(final GuiGraphics graphics,
                                            final DeltaTracker delta) {
        final List<Component> tooltip = hoveredTooltip;
        if (tooltip == null || tooltip.isEmpty()) return;
        final Minecraft client = Minecraft.getInstance();
        if (client.screen != null || client.options.hideGui) return;
        graphics.renderComponentTooltip(client.font, tooltip, graphics.guiWidth() / 2 + 8, graphics.guiHeight() / 2 + 8);
    }

    private static void build(final HologramTemplate hologramTemplate,
                              final BlockPos anchor,
                              final Direction facing) {
        final Map<BlockPos, HologramMember> result = new LinkedHashMap<>();
        final Level level = Minecraft.getInstance().level;
        final BlockState controllerState = hologramTemplate.controller().defaultBlockState();
        result.put(anchor, new HologramMember(
            BlockPos.ZERO,
            controllerState,
            ShapeMatcher.toWorldState(level, anchor, controllerState, facing),
            null, null, List.of(hologramTemplate.controller().getName())));
        for (final Map.Entry<BlockPos, SimpleMember> entry : hologramTemplate.template().simpleMembers.entrySet()) {
            final BlockPos worldPos = ShapeMatcher.toWorldPos(anchor, facing, entry.getKey());
            final SimpleMember member = entry.getValue();
            final HatchFlags flags = hologramTemplate.template().hatchFlags.get(entry.getKey());
            result.put(worldPos, new HologramMember(
                entry.getKey(),
                member.getPreviewState(),
                ShapeMatcher.toWorldState(level, worldPos, member.getPreviewState(), facing),
                member,
                flags,
                TextHelper.getMultiblockMemberTooltip(level.registryAccess(), member, flags)));
        }
        HologramRenderer.hologramTemplate = hologramTemplate;
        controllerPos = anchor;
        controllerFacing = facing;
        hologram = result;

        if (!ClientConfig.INSTANCE.dismissHologramTip.getAsBoolean()) {
            final Component dismiss = Lang.HOLOGRAM_TIP_2.text().withStyle(TextHelper.NUMBER_TEXT)
                .withStyle(style -> style
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/amimi_client dismissHologramTip"))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/amimi_client dismissHologramTip")))
                );

            final Component message = ComponentUtils.formatList(List.of(
                Lang.HOLOGRAM_TIP_1.text(AMIMIKeybinds.translateKeybind(AMIMIKeybinds.MANAGE)).withStyle(ChatFormatting.GRAY),
                dismiss
            ), Component.literal("\n"), Function.identity());

            Minecraft.getInstance().player.displayClientMessage(message, false);
        }
    }

    private static void reposition(final BlockPos anchor, final Direction facing) {
        final Map<BlockPos, HologramMember> blocks = hologram;
        if (blocks == null) return;
        final Level level = Minecraft.getInstance().level;
        final Map<BlockPos, HologramMember> result = new LinkedHashMap<>();
        for (final HologramMember old : blocks.values()) {
            final BlockPos worldPos = old.relative().equals(BlockPos.ZERO)
                ? anchor
                : ShapeMatcher.toWorldPos(anchor, facing, old.relative());
            result.put(worldPos, new HologramMember(
                old.relative(),
                old.templateState(),
                ShapeMatcher.toWorldState(level, worldPos, old.templateState(), facing),
                old.member(),
                old.flags(),
                old.tooltip()));
        }
        controllerPos = anchor;
        controllerFacing = facing;
        hologram = result;
    }

    private static boolean isCorrect(final Level level, final BlockPos pos, final BlockState current, final HologramMember hologramMember) {
        final SimpleMember member = hologramMember.member();
        if (member == null) return current.is(hologramMember.state().getBlock());

        final BlockEntity be = level.getBlockEntity(pos);
        final HatchFlags flags = hologramMember.flags();
        if (flags != null && be instanceof HatchBlockEntity hatch && flags.allows(hatch.getHatchType())) {
            return true;
        }
        return member.matchesState(ShapeMatcher.toTemplateState(level, pos, current, controllerFacing), be);
    }

    private static BlockPos findAnchor(final Minecraft client) {
        if (client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            return hit.getBlockPos().relative(hit.getDirection());
        }
        return client.player.blockPosition().relative(client.player.getDirection(), 2);
    }

    private static void displayActionBarMessage(final Lang lang) {
        displayActionBarMessage(lang.text().withStyle(TextHelper.NUMBER_TEXT));
    }

    private static void displayActionBarMessage(final Component component) {
        Minecraft.getInstance().player.displayClientMessage(component, true);
    }

}
