package com.christmassurvival.client;

import com.christmassurvival.karma.DeedEntry;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.network.SyncLedgerPayload;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public class SantasLedgerScreen extends Screen {
    private static final int PANEL_WIDTH = 310;
    private static final int PANEL_HEIGHT = 238;
    private static final int VISIBLE_ROWS = 7;

    private final SyncLedgerPayload data;
    private int scrollOffset = 0;

    public SantasLedgerScreen(SyncLedgerPayload data) {
        super(Component.translatable("screen.christmassurvival.ledger.title"));
        this.data = data;
    }

    /** Returns true when delivery countdown and weather badge fit side-by-side inside the ledger panel. */
    static boolean fitsOnOneRow(int leftWidth, int rightWidth, int usableWidth) {
        return leftWidth + 12 + rightWidth <= usableWidth;
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), btn -> this.onClose())
                .bounds(left + (PANEL_WIDTH - 90) / 2, top + PANEL_HEIGHT - 26, 90, 20)
                .build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int maxScroll = Math.max(0, data.entries().size() - VISIBLE_ROWS);
        if (scrollY < 0) {
            scrollOffset = Math.min(maxScroll, scrollOffset + 1);
        } else if (scrollY > 0) {
            scrollOffset = Math.max(0, scrollOffset - 1);
        }
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int usableWidth = PANEL_WIDTH - 24;

        // Festive leather outer frame + warm parchment interior
        graphics.fill(left - 3, top - 3, left + PANEL_WIDTH + 3, top + PANEL_HEIGHT + 3, 0xFF5A1616);
        graphics.fill(left - 1, top - 1, left + PANEL_WIDTH + 1, top + PANEL_HEIGHT + 1, 0xFFD4AF37);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xFFF4E8C8);

        // Header banner
        graphics.fill(left, top, left + PANEL_WIDTH, top + 24, 0xFF7B1B1B);
        graphics.drawCenteredString(this.font, this.title, left + PANEL_WIDTH / 2, top + 8, 0xFFFFE7A0);

        KarmaTier tier = KarmaTier.fromScore(data.score());

        // Tier & numeric rating
        Component tierLabel = Component.translatable("screen.christmassurvival.ledger.status")
                .append(": ")
                .append(Component.translatable(tier.getTranslationKey()));
        graphics.drawString(this.font, tierLabel, left + 12, top + 32, 0xFF000000 | tier.getColorRgb(), false);

        String scoreText = (data.score() > 0 ? "+" : "") + data.score();
        graphics.drawString(this.font, scoreText, left + PANEL_WIDTH - 12 - this.font.width(scoreText), top + 32, 0xFF2B1B12, false);

        // Score bar (-1000 to +1000)
        int barLeft = left + 12;
        int barTop = top + 45;
        int barWidth = usableWidth;
        int barHeight = 8;
        graphics.fill(barLeft - 1, barTop - 1, barLeft + barWidth + 1, barTop + barHeight + 1, 0xFF4A3728);
        graphics.fill(barLeft, barTop, barLeft + barWidth / 2, barTop + barHeight, 0xFF9E2A2B);
        graphics.fill(barLeft + barWidth / 2, barTop, barLeft + barWidth, barTop + barHeight, 0xFF2D6A4F);

        // Center notch & player score marker
        int centerX = barLeft + barWidth / 2;
        graphics.fill(centerX, barTop - 1, centerX + 1, barTop + barHeight + 1, 0xFFF4E8C8);
        float norm = (data.score() + 1000f) / 2000f;
        int markerX = barLeft + Math.round(norm * (barWidth - 4));
        graphics.fill(markerX, barTop - 2, markerX + 4, barTop + barHeight + 2, 0xFFFFD700);

        // Delivery countdown, Winter Weather badge & Anchor info (auto-wraps weather badge if strings ever grow wide)
        int cursorY = top + 59;
        Component deliveryText = data.daysUntilDelivery() <= 0
                ? Component.translatable("screen.christmassurvival.ledger.delivery_tonight")
                : Component.translatable("screen.christmassurvival.ledger.delivery_days", data.daysUntilDelivery());
        graphics.drawString(this.font, deliveryText, left + 12, cursorY, 0xFF3A281A, false);

        if (ChristmasSeason.isClientActive()) {
            WinterWeatherPhase phase = ChristmasSeason.getClientPhase();
            Component phaseLabel = Component.translatable(phase.getTranslationKey());
            int phaseColor = switch (phase) {
                case BLIZZARD -> 0xFF1D5B8A;
                case BLIZZARD_EASING -> 0xFF2B6E94;
                case HEAVY_SNOW -> 0xFF2E5E84;
                case AFTER_BLIZZARD_CALM -> 0xFF2D6A4F;
                case LIGHT_SNOW -> 0xFF3E6C8E;
                case CLEAR -> 0xFF5A4230;
            };
            if (fitsOnOneRow(this.font.width(deliveryText), this.font.width(phaseLabel), usableWidth)) {
                graphics.drawString(this.font, phaseLabel, left + PANEL_WIDTH - 12 - this.font.width(phaseLabel), cursorY, phaseColor, false);
            } else {
                cursorY += 11;
                graphics.drawString(this.font, phaseLabel, left + 12, cursorY, phaseColor, false);
            }
        }
        cursorY += 12;

        String anchorKey = switch (data.anchorStatus()) {
            case 2 -> "screen.christmassurvival.ledger.anchor_tree";
            case 1 -> "screen.christmassurvival.ledger.anchor_stocking";
            default -> "screen.christmassurvival.ledger.anchor_none";
        };
        int anchorColor = data.anchorStatus() == 0 ? 0xFF9E2A2B : 0xFF1F6F3D;
        graphics.drawString(this.font, Component.translatable(anchorKey), left + 12, cursorY, anchorColor, false);
        cursorY += 13;

        // Santa's personal note for current tier
        graphics.fill(left + 10, cursorY, left + PANEL_WIDTH - 10, cursorY + 1, 0xFFB89E72);
        Component note = Component.translatable(tier.getNoteTranslationKey());
        int noteY = cursorY + 5;
        graphics.drawWordWrap(this.font, note, left + 12, noteY, usableWidth, 0xFF5A4230);
        int noteHeight = Math.max(18, this.font.wordWrapHeight(note, usableWidth));

        // Surveillance Log box
        int logTop = noteY + noteHeight + 5;
        int logHeight = Math.max(40, (top + PANEL_HEIGHT - 32) - logTop);
        graphics.fill(left + 10, logTop, left + PANEL_WIDTH - 10, logTop + logHeight, 0xFFE8D8B0);
        graphics.fill(left + 10, logTop, left + PANEL_WIDTH - 10, logTop + 1, 0xFFB89E72);

        List<DeedEntry> entries = data.entries();
        if (entries.isEmpty()) {
            // Crisp shadow-free parchment ink so thin Cyrillic/Latin glyphs never smudge on light beige
            Component emptyMsg = Component.translatable("screen.christmassurvival.ledger.empty");
            int emptyX = left + (PANEL_WIDTH - this.font.width(emptyMsg)) / 2;
            int emptyY = logTop + (logHeight - this.font.lineHeight) / 2;
            graphics.drawString(this.font, emptyMsg, emptyX, emptyY, 0xFF4A3624, false);
        } else {
            int maxRows = Math.min(VISIBLE_ROWS, Math.max(1, (logHeight - 8) / 11));
            int rowY = logTop + 5;
            for (int i = scrollOffset; i < Math.min(entries.size(), scrollOffset + maxRows); i++) {
                DeedEntry entry = entries.get(i);
                Component name = Component.translatable(entry.getTranslationKey());
                if (entry.count() > 1) {
                    name = name.copy().append(" x" + entry.count());
                }
                String deltaStr = (entry.delta() > 0 ? "+" : "") + entry.delta();
                int deltaW = this.font.width(deltaStr);
                int deltaColor = entry.delta() >= 0 ? 0xFF1E7B34 : 0xFFB01E1E;

                int maxNameW = PANEL_WIDTH - 36 - deltaW;
                if (this.font.width(name) > maxNameW) {
                    String clipped = this.font.plainSubstrByWidth(name.getString(), Math.max(16, maxNameW - this.font.width("…"))) + "…";
                    graphics.drawString(this.font, clipped, left + 15, rowY, 0xFF2B1B12, false);
                } else {
                    graphics.drawString(this.font, name, left + 15, rowY, 0xFF2B1B12, false);
                }
                graphics.drawString(this.font, deltaStr, left + PANEL_WIDTH - 15 - deltaW, rowY, deltaColor, false);
                rowY += 11;
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
