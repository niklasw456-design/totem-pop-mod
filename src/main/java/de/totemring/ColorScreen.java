package de.totemring;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ColorScreen extends Screen {
    public ColorScreen() {
        super(Component.literal("Totem Ring Farbe"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = height / 2 - 60;
        addRenderableWidget(new ColorSlider(x, y, "Rot", 16));
        addRenderableWidget(new ColorSlider(x, y + 24, "Grün", 8));
        addRenderableWidget(new ColorSlider(x, y + 48, "Blau", 0));
        addRenderableWidget(Button.builder(Component.literal("Fertig"), b -> onClose())
                .bounds(x, y + 110, 200, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, height / 2 - 80, 0xFFFFFFFF);
        graphics.fill(width / 2 - 100, height / 2 + 16, width / 2 + 100, height / 2 + 40,
                0xFF000000 | TotemRing.color);
    }

    @Override
    public void onClose() {
        TotemRing.save();
        super.onClose();
    }

    private static class ColorSlider extends AbstractSliderButton {
        private final String name;
        private final int shift;

        ColorSlider(int x, int y, String name, int shift) {
            super(x, y, 200, 20, Component.empty(), ((TotemRing.color >> shift) & 255) / 255.0);
            this.name = name;
            this.shift = shift;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(name + ": " + (int) Math.round(value * 255)));
        }

        @Override
        protected void applyValue() {
            int part = (int) Math.round(value * 255);
            TotemRing.color = (TotemRing.color & ~(255 << shift)) | (part << shift);
        }
    }
}
