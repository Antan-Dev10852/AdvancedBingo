package antan.advancedbingo.client.gui;

import antan.advancedbingo.match.Completion;
import antan.advancedbingo.network.SummaryPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.BitSet;

public final class SummaryScreen extends BingoScreen {
    private static final int CELL = 18;
    private static final int PER_PAGE = 7;
    private final SummaryPayload summary;
    private boolean showLog;
    private int page;

    public SummaryScreen(SummaryPayload summary) {
        super("screen.advancedbingo.summary");
        this.summary = summary;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new BingoButton(left + 12, top + 212, 108, Component.translatable(showLog ? "screen.advancedbingo.show_card" : "screen.advancedbingo.show_log"), () -> {
            showLog = !showLog;
            rebuildWidgets();
        }));
        addRenderableWidget(new BingoButton(left + 156, top + 212, 72, Component.translatable("gui.done"), this::onClose));
        if (showLog) {
            addRenderableWidget(new BingoButton(left + 124, top + 212, 20, Component.literal(">"), () -> {
                page = (page + 1) % Math.max(1, (summary.log().size() + PER_PAGE - 1) / PER_PAGE);
            }));
        }
    }

    @Override
    public void tick() {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Component heading = summary.winner().isEmpty()
                ? Component.translatable("message.advancedbingo.draw")
                : Component.translatable("message.advancedbingo.winner", summary.winner());
        graphics.drawCenteredString(font, heading, width / 2, top + 6, BingoTextures.ACCENT);
        String time = String.format("%d:%02d", summary.seconds() / 60, summary.seconds() % 60);
        graphics.drawCenteredString(font, Component.translatable("screen.advancedbingo.summary_info", time, Long.toString(summary.seed())), width / 2, top + 17, BingoTextures.TEXT);
        if (showLog) {
            renderLog(graphics);
        } else {
            renderCard(graphics, mouseX, mouseY);
        }
    }

    private void renderLog(GuiGraphics graphics) {
        for (int row = 0; row < PER_PAGE && page * PER_PAGE + row < summary.log().size(); row++) {
            Completion entry = summary.log().get(page * PER_PAGE + row);
            int y = top + 32 + row * 25;
            graphics.renderItem(GoalDisplay.icon(entry.goal()), left + 10, y + 2);
            String who = String.format("%d:%02d %s (%s)", entry.seconds() / 60, entry.seconds() % 60, entry.player(), entry.team());
            graphics.drawString(font, font.plainSubstrByWidth(who, 198), left + 32, y, BingoTextures.TEXT);
            graphics.drawString(font, font.plainSubstrByWidth(GoalDisplay.name(entry.goal()).getString(), 198), left + 32, y + 11, BingoTextures.ACCENT);
        }
    }

    private void renderCard(GuiGraphics graphics, int mouseX, int mouseY) {
        BitSet done = BitSet.valueOf(summary.completed());
        int x = left + (BingoTextures.PANEL_WIDTH - summary.size() * CELL) / 2;
        int hovered = -1;
        for (int i = 0; i < summary.card().size(); i++) {
            int cellX = x + i % summary.size() * CELL;
            int cellY = top + 30 + i / summary.size() * CELL;
            BingoTextures.draw(graphics, (done.get(i) ? "cell_done_" : "cell_") + CELL, cellX, cellY, CELL, CELL);
            graphics.renderItem(GoalDisplay.icon(summary.card().get(i)), cellX + 1, cellY + 1);
            if (mouseX >= cellX && mouseX < cellX + CELL && mouseY >= cellY && mouseY < cellY + CELL) {
                hovered = i;
            }
        }
        if (hovered >= 0) {
            graphics.renderTooltip(font, GoalDisplay.name(summary.card().get(hovered)), mouseX, mouseY);
        }
    }
}
