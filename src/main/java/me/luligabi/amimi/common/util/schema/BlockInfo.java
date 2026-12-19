package me.luligabi.amimi.common.util.schema;

import aztech.modern_industrialization.machines.multiblocks.HatchFlags;
import aztech.modern_industrialization.machines.multiblocks.ShapeMatcher;
import aztech.modern_industrialization.machines.multiblocks.SimpleMember;
import aztech.modern_industrialization.util.TextHelper;
import com.mojang.datafixers.util.Pair;
import me.luligabi.amimi.common.util.HatchColorUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/*
 * This file is adapted code originally part of GregTech:CEu, hosted at https://github.com/GregTechCEu/GregTech-Modern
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
public class BlockInfo {

    public static final FakeBlockTintGetter FAKE_LEVEL = new FakeBlockTintGetter();

    public static final BlockInfo EMPTY = new BlockInfo(Blocks.AIR);

    @Getter
    private final BlockState blockState;
    private final @Nullable ItemStack itemStack;
    @Getter
    private final @Nullable BlockEntity blockEntity;

    @Getter
    private final List<Component> tooltip;
    @Getter
    private final Ingredient memberIngredient;
    @Getter
    private final @Nullable Integer color;
    @Getter
    private final @Nullable HatchFlags flags;

    public BlockInfo(final Block block) {
        this(block.defaultBlockState());
    }

    public BlockInfo(BlockState state) {
        this(state, List.of(state.getBlock().getName()), null, null);
    }

    public BlockInfo(BlockState blockState,
                     List<Component> tooltip,
                     @Nullable Integer color,
                     @Nullable HatchFlags flags) {
        this(blockState, null, null, tooltip, null, color, flags);
    }

    public BlockInfo(BlockState blockState,
                     @Nullable ItemStack itemStack,
                     @Nullable BlockEntity blockEntity,
                     List<Component> tooltip,
                     Ingredient memberIngredient,
                     @Nullable Integer color,
                     @Nullable HatchFlags flags) {
        this.blockState = blockState;
        this.itemStack = itemStack;
        this.blockEntity = blockEntity;
        this.tooltip = tooltip;
        this.memberIngredient = memberIngredient;
        this.color = color;
        this.flags = flags;

        FAKE_LEVEL.setState(blockState);
    }

    public static Pair<BlockPos, BlockInfo> fromSimpleMemberWithPos(final BlockPos pos,
                                                                    final SimpleMember member,
                                                                    final HatchFlags flags,
                                                                    final Level level) {
        final BlockPos finalPos = ShapeMatcher.toWorldPos(BlockPos.ZERO, Direction.NORTH, pos);
        final BlockState state = ShapeMatcher.toWorldState(level, finalPos, member.getPreviewState(), Direction.NORTH);

        final Ingredient previewState = member.getItemPreviewState(level.registryAccess());
        final Ingredient memberIngredient = previewState.getItems().length > 1 ? previewState : null;

        return Pair.of(
            finalPos,
            new BlockInfo(
                state,
                null,
                member.newBlockEntity(level.registryAccess(), level, finalPos, state),
                TextHelper.getMultiblockMemberTooltip(level.registryAccess(), member, flags),
                memberIngredient,
                HatchColorUtils.getHatchColor(flags),
                flags
            )
        );
    }

    public static BlockInfo fromBlockState(BlockState state) {
        return new BlockInfo(state);
    }

    public static BlockInfo fromBlock(Block block) {
        return fromBlockState(block.defaultBlockState());
    }

    @Override
    public boolean equals(@Nullable Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        BlockInfo blockInfo = (BlockInfo) o;
        return Objects.equals(this.blockState, blockInfo.blockState);
    }

    @Override
    public int hashCode() {
        return this.blockState.hashCode();
    }
}