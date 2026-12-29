package antan.advancedbingo.client.gui;

import antan.advancedbingo.network.PreviewPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class PreviewScreen extends BingoScreen {
    private static final int CELL = 18;
    private final PreviewPayload preview;

    public PreviewScreen(PreviewPayload preview) {
        super("screen.advancedbingo.preview");
        this.preview = preview;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new BingoButton(left + 156, top + 212, 72, Component.translatable("gui.back"), () -> minecraft.setScreen(new AdminScreen())));
    }

    @Override
    public void tick() {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, Component.translatable("commands.advancedbingo.preview.seed", Long.toString(preview.seed())), width / 2, top + 12, BingoTextures.ACCENT);
        int x = left + (BingoTextures.PANEL_WIDTH - preview.size() * CELL) / 2;
        int hovered = -1;
        for (int i = 0; i < preview.goals().size(); i++) {
            int cellX = x + i % preview.size() * CELL;
            int cellY = top + 30 + i / preview.size() * CELL;
            BingoTextures.draw(graphics, "cell_" + CELL, cellX, cellY, CELL, CELL);
            graphics.renderItem(GoalDisplay.icon(preview.goals().get(i)), cellX + 1, cellY + 1);
            if (mouseX >= cellX && mouseX < cellX + CELL && mouseY >= cellY && mouseY < cellY + CELL) {
                hovered = i;
            }
        }
        if (hovered >= 0) {
            graphics.renderTooltip(font, GoalDisplay.name(preview.goals().get(hovered)), mouseX, mouseY);
        }
    }
}
