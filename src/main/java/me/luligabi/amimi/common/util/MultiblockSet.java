package me.luligabi.amimi.common.util;


import aztech.modern_industrialization.compat.rei.machines.ReiMachineRecipes;
import aztech.modern_industrialization.machines.multiblocks.ShapeTemplate;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.*;
import java.util.stream.Collectors;

public record MultiblockSet(ResourceLocation machine,
                            List<ShapeTemplate> shapeTemplates,
                            List<String> shapeIds,
                            List<Map<Ingredient, Integer>> materialsByShape) {

    public ResourceLocation getCategoryId() {
        final ResourceLocation id = this.machine();
        return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "/multi_info/" + id.getPath());
    }

    private static List<MultiblockSet> all;

    public static List<MultiblockSet> all() {
        if (all == null) {
            all = fromShapes(ReiMachineRecipes.multiblockShapes, Minecraft.getInstance().level.registryAccess());
        }
        return all;
    }

    private static List<MultiblockSet> fromShapes(final List<ReiMachineRecipes.MultiblockShape> shapes,
                                                 final RegistryAccess registries) {
        return shapes.stream()
            .sorted(Comparator.comparing(
                ReiMachineRecipes.MultiblockShape::alternative,
                Comparator.nullsFirst(String::compareTo)
            ))
            .collect(Collectors.groupingBy(
                ReiMachineRecipes.MultiblockShape::machine,
                LinkedHashMap::new,
                Collectors.toList()
            ))
            .entrySet().stream()
            .map(entry -> {
                final List<ShapeTemplate> templates = entry.getValue().stream()
                    .map(ReiMachineRecipes.MultiblockShape::shapeTemplate)
                    .toList();

                final List<String> shapeIds = entry.getValue().stream()
                    .map(ReiMachineRecipes.MultiblockShape::alternative)
                    .toList();

                final List<Map<Ingredient, Integer>> materialsByShape = templates.stream()
                    .map(template -> {
                        final Map<Ingredient, Integer> counts = new LinkedHashMap<>();
                        template.simpleMembers.values().stream()
                            .map(member -> member.getItemPreviewState(registries))
                            .filter(ing -> !ing.isEmpty())
                            .forEach(ing -> counts.merge(ing, 1, Integer::sum));
                        return counts;
                    })
                    .toList();

                return new MultiblockSet(entry.getKey(), templates, shapeIds, materialsByShape);
            })
            .toList();
    }
}
