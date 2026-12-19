package me.luligabi.amimi.client.hologram;

import brachy.modularui.api.drawable.Text;
import brachy.modularui.screen.ModularPanel;
import brachy.modularui.screen.ModularScreen;
import brachy.modularui.utils.Alignment;
import brachy.modularui.value.IntValue;
import brachy.modularui.widget.Widget;
import brachy.modularui.widgets.ButtonWidget;
import brachy.modularui.widgets.TextWidget;
import brachy.modularui.widgets.textfield.TextFieldWidget;
import brachy.modularui.widgets.layout.Flow;
import me.luligabi.amimi.common.AMIMI;
import me.luligabi.amimi.common.util.Lang;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;

import java.util.function.ToIntFunction;

public class HologramManageScreen {

    private static final int LABEL_WIDTH = 10;
    private static final int ROW_WIDTH = LABEL_WIDTH + 60 + 28 + 2 * 2;

    public static ModularScreen create() {
        final ModularPanel<?> panel = ModularPanel.defaultPanel("amimi_hologram_manage").fullScreenInvisible();
        panel.child(
            Flow.col()
                .coverChildren()
                .right(10)
                .bottom(10)
                .childPadding(2)
                .crossAxisAlignment(Alignment.CrossAxis.CENTER)
                .child(new TextWidget<>(Lang.MOVE_HOLOGRAM_TITLE.text())
                    .color(0xFFFFFFFF)
                    .shadow(true))
                .child(axisField("X:", Vec3i::getX, (pos, x) -> new BlockPos(x, pos.getY(), pos.getZ())))
                .child(axisField("Y:", Vec3i::getY, (pos, y) -> new BlockPos(pos.getX(), y, pos.getZ())))
                .child(axisField("Z:", Vec3i::getZ, (pos, z) -> new BlockPos(pos.getX(), pos.getY(), z)))
                .child(new Widget<>().size(1, 6))
                .child(actionButton(HologramRenderer::rotate, Lang.BUTTON_ROTATE))
                .child(actionButton(HologramRenderer::clearWithMessage, Lang.BUTTON_CLEAR))
        );
        return new ModularScreen(AMIMI.ID, panel);
    }

    private static Flow axisField(final String label,
                                  final ToIntFunction<BlockPos> getter,
                                  final PosSetter setter) {
        return Flow.row()
            .coverChildren()
            .childPadding(2)
            .crossAxisAlignment(Alignment.CrossAxis.CENTER)
            .child(new TextWidget<>(label)
                .width(LABEL_WIDTH)
                .color(0xFFFFFFFF)
                .shadow(true))
            .child(textField(getter, setter))
            .child(Flow.row()
                .coverChildren()
                .child(stepButton("-", -1, getter, setter))
                .child(stepButton("+", 1, getter, setter)));
    }

    private static ButtonWidget<?> stepButton(final String label,
                                              final int direction,
                                              final ToIntFunction<BlockPos> getter,
                                              final PosSetter setter) {
        return new ButtonWidget<>()
            .size(14, 14)
            .overlay(Text.str(label))
            .onMousePressed((c, b) -> {
                if (b != 0) return false;
                final BlockPos pos = HologramRenderer.getPosition();
                final int step = direction * (Screen.hasShiftDown() ? 10 : 1);
                applyAxis(setter, getter.applyAsInt(pos) + step);
                return true;
            });
    }

    private static ButtonWidget<?> actionButton(final Runnable action,
                                                final Lang lang) {
        return new ButtonWidget<>()
            .size(ROW_WIDTH, 18)
            .overlay(Text.of(lang.text()))
            .onMousePressed((c, b) -> {
                if (b != 0) return false;
                action.run();
                return true;
            });
    }

    private static TextFieldWidget textField(final ToIntFunction<BlockPos> getter,
                                             final PosSetter setter) {
        return new TextFieldWidget()
            .size(60, 14)
            .setNumbers(-Level.MAX_LEVEL_SIZE, Level.MAX_LEVEL_SIZE)
            .autoUpdateOnChange(true)
            .value(new IntValue.Dynamic(
                () -> getter.applyAsInt(HologramRenderer.getPosition()),
                v -> applyAxis(setter, v)
            ));
    }

    private static void applyAxis(final PosSetter setter, final int value) {
        HologramRenderer.setPosition(setter.apply(HologramRenderer.getPosition(), value));
    }

    @FunctionalInterface
    private interface PosSetter {
        BlockPos apply(BlockPos pos, int value);
    }

}
