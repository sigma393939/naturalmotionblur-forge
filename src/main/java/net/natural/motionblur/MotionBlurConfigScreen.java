package net.natural.motionblur;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class MotionBlurConfigScreen extends Screen {
    private final Screen parent;
    private EditBox strengthBox;

    public MotionBlurConfigScreen(Screen parent) {
        super(Component.literal("Natural Motion Blur"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 220;
        int x = this.width / 2 - w / 2;
        int y = this.height / 6;
        int step = 24;

        this.addRenderableWidget(CycleButton.onOffBuilder(MotionBlurConfig.ENABLED.get())
                .withTooltip(v -> Tooltip.create(Component.literal("Turns motion blur on or off.")))
                .create(x, y, w, 20, Component.literal("Motion Blur"), (b, v) -> MotionBlurConfig.ENABLED.set(v)));
        y += step;

        this.addRenderableWidget(CycleButton.onOffBuilder(MotionBlurConfig.RENDER_F5.get())
                .withTooltip(v -> Tooltip.create(Component.literal("Render the blur in third person (F5).")))
                .create(x, y, w, 20, Component.literal("Third Person"), (b, v) -> MotionBlurConfig.RENDER_F5.set(v)));
        y += step;

        this.addRenderableWidget(CycleButton.onOffBuilder(MotionBlurConfig.REFRESH_RATE_SCALING.get())
                .withTooltip(v -> Tooltip.create(Component.literal("Scale blur strength with FPS relative to your display refresh rate.")))
                .create(x, y, w, 20, Component.literal("Refresh Rate Scaling"), (b, v) -> MotionBlurConfig.REFRESH_RATE_SCALING.set(v)));
        y += step;

        this.addRenderableWidget(CycleButton.onOffBuilder(MotionBlurConfig.DEPTH_BLUR.get())
                .withTooltip(v -> Tooltip.create(Component.literal("Use depth for movement blur. If off, only camera rotation is blurred. Not compatible with Fabulous graphics.")))
                .create(x, y, w, 20, Component.literal("Depth Blur"), (b, v) -> MotionBlurConfig.DEPTH_BLUR.set(v)));
        y += step;

        this.addRenderableWidget(CycleButton.<MotionBlurConfig.BlurAlgorithm>builder(a -> Component.literal(a.name()))
                .withValues(MotionBlurConfig.BlurAlgorithm.values())
                .withInitialValue(MotionBlurConfig.ALGORITHM.get())
                .withTooltip(a -> Tooltip.create(Component.literal("BACKWARDS: fewer gaps, slight perceived input lag. CENTERED: more uniform, no perceived lag.")))
                .create(x, y, w, 20, Component.literal("Blur Algorithm"), (b, v) -> MotionBlurConfig.ALGORITHM.set(v)));
        y += step;

        this.strengthBox = new EditBox(this.font, x + w - 80, y, 80, 20, Component.literal("Strength"));
        this.strengthBox.setFilter(s -> s.isEmpty() || s.matches("\\d{0,4}(\\.\\d{0,3})?"));
        this.strengthBox.setValue(String.valueOf(MotionBlurConfig.STRENGTH.get().floatValue()));
        this.strengthBox.setTooltip(Tooltip.create(Component.literal("Blur intensity (0 - 1000). 1.0 = ideal for the framerate.")));
        this.addRenderableWidget(this.strengthBox);
        y += step + 12;

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
                .bounds(this.width / 2 - 100, y, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
        int labelY = this.height / 6 + 24 * 5 + 6;
        g.drawString(this.font, "Motion Blur Strength", this.width / 2 - 110, labelY, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        try {
            double v = Double.parseDouble(this.strengthBox.getValue());
            if (v >= 0.0D && v <= 1000.0D) MotionBlurConfig.STRENGTH.set(v);
        } catch (NumberFormatException ignored) {
        }
        MotionBlurConfig.save();
        this.minecraft.setScreen(this.parent);
    }
}
