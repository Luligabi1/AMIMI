package me.luligabi.amimi.common.viewer.emi;

import aztech.modern_industrialization.MIItem;
import aztech.modern_industrialization.compat.rei.machines.ReiMachineRecipes;
import brachy.modularui.integration.emi.recipe.ModularUIEmiRecipe;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import me.luligabi.amimi.common.AMIMI;
import me.luligabi.amimi.common.util.Lang;
import me.luligabi.amimi.common.util.MultiblockSet;
import me.luligabi.amimi.common.viewer.MultiblockPreviewWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;
import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.stream.Stream;

public class MultiblockInfoEmiCategory extends EmiRecipeCategory {

    public static final MultiblockInfoEmiCategory INSTANCE = new MultiblockInfoEmiCategory();

    private MultiblockInfoEmiCategory() {
        super(AMIMI.id("multiblock_info"), EmiStack.of(MIItem.WRENCH.asItem()));
    }

    public static void registerDisplays(EmiRegistry registry) {
        // Filter out hidden through tags and EmiRegistry#isStackDisabled
        final List<MultiblockSet> visible = MultiblockSet.fromShapes(ReiMachineRecipes.multiblockShapes, Minecraft.getInstance().level.registryAccess()).stream()
                .filter(ms -> !isHidden(registry, ms))
                .toList();

        // Entries removed through EmiRegistry#removeEmiStacks (e.g. KubeJS RecipeViewerEvents.removeEntries/removeEntriesCompletely)
        // are not visible to EmiRegistry#isStackDisabled, so they must be checked after every plugin has registered.
        // Tested in Statech Industry 2
        registry.addDeferredRecipes(consumer -> visible.stream()
                .filter(ms -> !isRemovedByPlugin(ms))
                .map(MultiblockInfoEmiWrapper::new)
                .forEach(consumer));
    }

    @Override
    public Component getName() {
        return Lang.CATEGORY_NAME.text();
    }

    public static class MultiblockInfoEmiWrapper extends ModularUIEmiRecipe {

        private final MultiblockSet multiblockSet;
        private final EmiStack controllerStack;
        private final List<List<EmiIngredient>> inputsByShape;
        private final AtomicInteger selectedShapeIndex;

        public MultiblockInfoEmiWrapper(final MultiblockSet multiblockSet) {
            this(multiblockSet, new AtomicInteger());
        }

        private MultiblockInfoEmiWrapper(final MultiblockSet multiblockSet, final AtomicInteger selectedShapeIndex) {
            super(multiblockSet.machine(), () -> new MultiblockPreviewWidget(multiblockSet, null, 150, 135, selectedShapeIndex::set));
            this.multiblockSet = multiblockSet;
            this.selectedShapeIndex = selectedShapeIndex;
            this.controllerStack = EmiStack.of(BuiltInRegistries.ITEM.get(multiblockSet.machine()).getDefaultInstance());
            this.inputsByShape = multiblockSet.materialsByShape().stream()
                .map(materials -> Stream.concat(
                        Stream.of((EmiIngredient) controllerStack),
                        materials.entrySet().stream().map(e -> EmiIngredient.of(e.getKey(), e.getValue())))
                    .toList())
                .toList();
        }

        @Override
        public EmiRecipeCategory getCategory() {
            return INSTANCE;
        }

        @Override
        public @Nullable ResourceLocation getId() {
            return this.multiblockSet.getCategoryId();
        }

        @Override
        public List<EmiIngredient> getInputs() {
            if (inputsByShape.isEmpty()) return List.of(controllerStack);
            return inputsByShape.get(Math.clamp(selectedShapeIndex.get(), 0, inputsByShape.size() - 1));
        }

        @Override
        public List<EmiStack> getOutputs() {
            return List.of(controllerStack);
        }
    }

    @SuppressWarnings({"UnstableApiUsage", "deprecation"})
    private static boolean isHidden(EmiRegistry registry, MultiblockSet ms) {
        final Item item = BuiltInRegistries.ITEM.get(ms.machine());
        if (registry.isStackDisabled(EmiStack.of(item)) || item.builtInRegistryHolder().is(Tags.Items.HIDDEN_FROM_RECIPE_VIEWERS)) return true;

        final Block block = BuiltInRegistries.BLOCK.get(ms.machine());
        return block.builtInRegistryHolder().is(Tags.Blocks.HIDDEN_FROM_RECIPE_VIEWERS);
    }

    @SuppressWarnings("unchecked")
    private static boolean isRemovedByPlugin(MultiblockSet ms) {
        try {
            final Field field = Class.forName("dev.emi.emi.registry.EmiStackList").getField("invalidators");
            final List<Predicate<EmiStack>> invalidators = (List<Predicate<EmiStack>>) field.get(null);
            final EmiStack stack = EmiStack.of(BuiltInRegistries.ITEM.get(ms.machine()));
            return invalidators.stream().anyMatch(p -> p.test(stack));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }
}