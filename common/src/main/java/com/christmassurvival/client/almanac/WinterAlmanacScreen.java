package com.christmassurvival.client.almanac;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.almanac.AlmanacContent;
import com.christmassurvival.almanac.AlmanacContent.*;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.season.WinterWeatherPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Classical Patchouli-inspired leather & parchment Winter Almanac v2 (400x244).
 * Zero vanilla grey buttons: uses custom brass clasps, parchment page-turn curls,
 * a parchment-framed borderless search bar, 8 embossed chapter bookmark tabs,
 * live RecipeManager 3x3 grids, interactive 3D multiblock blueprints, and live-weather crystal snow.
 */
public class WinterAlmanacScreen extends Screen {
    private static final ResourceLocation BOOK_TEX = ChristmasSurvival.id("textures/gui/almanac_book.png");
    private static final int BOOK_W = 400;
    private static final int BOOK_H = 244;
    private static final int LEFT_PAGE_X = 22;
    private static final int RIGHT_PAGE_X = 214;
    private static final int PAGE_W = 164;

    private record InteractiveSlot(int x, int y, ItemStack stack, Target link) {}
    private record RectAction(int x, int y, int w, int h, Runnable action, Component tooltip) {}
    private record SearchHit(int chapterIdx, int entryIdx, String iconId, Component title) {}

    private final AlmanacSnowFx snowFx = new AlmanacSnowFx();
    private final Deque<Target> history = new ArrayDeque<>();
    private final List<InteractiveSlot> activeSlots = new ArrayList<>();
    private final List<RectAction> clickZones = new ArrayList<>();
    private final Map<String, Integer> blueprintLayers = new HashMap<>();

    // Navigation state:
    // chapterIndex == -1 -> Cover Spread (Intro + Live Weather | 8-Chapter Index)
    // chapterIndex >= 0, entryIndex == -1 -> Chapter Entry Index
    // chapterIndex >= 0, entryIndex >= 0 -> Entry Reading Spread
    private int chapterIndex = -1;
    private int entryIndex = -1;
    private int spreadIndex = 0;
    private float pageFlipTicks = 0f;

    private EditBox searchBox;

    public WinterAlmanacScreen() {
        super(Component.translatable("screen.christmassurvival.almanac.title"));
    }

    @Override
    protected void init() {
        int left = bookLeft();
        int top = bookTop();
        snowFx.init(this.width, this.height);

        // Borderless transparent EditBox drawn inside our custom parchment search ribbon above the right page
        this.searchBox = new EditBox(this.font, left + RIGHT_PAGE_X + 14, top - 14, 146, 10,
                Component.translatable("screen.christmassurvival.almanac.search"));
        this.searchBox.setBordered(false);
        this.searchBox.setMaxLength(32);
        this.searchBox.setTextColor(0xFF2B1B12);
        this.searchBox.setTextColorUneditable(0xFF6B5238);
        this.addRenderableWidget(this.searchBox);
    }

    private int bookLeft() {
        return (this.width - BOOK_W) / 2 + 8;
    }

    private int bookTop() {
        return (this.height - BOOK_H) / 2 + 6;
    }

    private void navigateTo(int targetChapter, int targetEntry, int targetSpread, boolean recordHistory) {
        if (recordHistory && (targetChapter != this.chapterIndex
                || targetEntry != this.entryIndex
                || targetSpread != this.spreadIndex)) {
            history.push(new Target(this.chapterIndex, this.entryIndex, this.spreadIndex));
            if (history.size() > 32) history.removeLast();
        }
        this.chapterIndex = targetChapter;
        this.entryIndex = targetEntry;
        this.spreadIndex = Math.max(0, targetSpread);
        this.pageFlipTicks = 6.0f;
        playPageTurn();
    }

    private void playPageTurn() {
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.72f, 0.96f + (float) Math.random() * 0.08f);
        }
    }

    private void goBack() {
        if (history.isEmpty()) return;
        Target t = history.pop();
        navigateTo(t.chapterIndex(), t.entryIndex(), t.spreadIndex(), false);
    }

    private void turnPage(int delta) {
        List<Chapter> chapters = AlmanacContent.chapters();
        if (chapters.isEmpty()) return;

        if (chapterIndex < 0) {
            if (delta > 0) navigateTo(0, -1, 0, true);
            return;
        }

        Chapter ch = chapters.get(chapterIndex);
        if (entryIndex < 0) {
            // Currently on Chapter Index
            if (delta > 0) {
                if (!ch.entries().isEmpty()) {
                    navigateTo(chapterIndex, 0, 0, true);
                }
            } else {
                if (chapterIndex > 0) {
                    Chapter prevCh = chapters.get(chapterIndex - 1);
                    int lastEn = prevCh.entries().size() - 1;
                    int lastSp = lastEn >= 0 ? prevCh.entries().get(lastEn).spreads().size() - 1 : 0;
                    navigateTo(chapterIndex - 1, lastEn, Math.max(0, lastSp), true);
                } else {
                    navigateTo(-1, -1, 0, true);
                }
            }
            return;
        }

        Entry en = ch.entries().get(entryIndex);
        int nextSp = spreadIndex + delta;
        if (nextSp >= 0 && nextSp < en.spreads().size()) {
            navigateTo(chapterIndex, entryIndex, nextSp, true);
        } else if (delta > 0) {
            if (entryIndex + 1 < ch.entries().size()) {
                navigateTo(chapterIndex, entryIndex + 1, 0, true);
            } else if (chapterIndex + 1 < chapters.size()) {
                navigateTo(chapterIndex + 1, -1, 0, true);
            }
        } else {
            if (entryIndex > 0) {
                Entry prevEn = ch.entries().get(entryIndex - 1);
                navigateTo(chapterIndex, entryIndex - 1, Math.max(0, prevEn.spreads().size() - 1), true);
            } else {
                navigateTo(chapterIndex, -1, 0, true);
            }
        }
    }

    private boolean canTurnPrev() {
        return chapterIndex >= 0;
    }

    private boolean canTurnNext() {
        List<Chapter> chapters = AlmanacContent.chapters();
        if (chapters.isEmpty()) return false;
        if (chapterIndex < 0) return true;
        if (chapterIndex < chapters.size() - 1) return true;
        Chapter lastCh = chapters.get(chapterIndex);
        if (entryIndex < 0) return !lastCh.entries().isEmpty();
        if (entryIndex < lastCh.entries().size() - 1) return true;
        Entry lastEn = lastCh.entries().get(entryIndex);
        return spreadIndex < lastEn.spreads().size() - 1;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // MC 1.21.1 single-blur rule: draw backdrop snow, book, tabs & pages right after super.renderBackground
        super.renderBackground(g, mouseX, mouseY, partialTick);
        snowFx.renderBackdrop(g, this.width, this.height);

        int left = bookLeft();
        int top = bookTop();
        activeSlots.clear();
        clickZones.clear();

        // 1. Custom parchment search ribbon above the right page
        renderSearchRibbon(g, left + RIGHT_PAGE_X - 2, top - 17, 166, 14);

        // 2. Left-edge embossed chapter bookmark tabs (behind book spine edge)
        renderChapterTabs(g, left, top, mouseX, mouseY);

        // 3. Stitched crimson-leather & parchment open grimoire (400x244)
        g.blit(BOOK_TEX, left, top, 0, 0, BOOK_W, BOOK_H, BOOK_W, BOOK_H);

        // 4. Page-turn shadow sweep animation
        if (pageFlipTicks > 0f) {
            int alpha = (int) (pageFlipTicks / 6.0f * 75f);
            int sweepX = left + BOOK_W / 2 - (int) ((6.0f - pageFlipTicks) * 14f);
            g.fill(sweepX, top + 12, sweepX + 18, top + BOOK_H - 14, (alpha << 24) | 0x3A2516);
        }

        // 5. Render current spread (Search overlay, Cover, Chapter Index, or Entry Spread)
        String query = searchBox != null ? searchBox.getValue().trim() : "";
        if (!query.isEmpty()) {
            renderCoverLeft(g, left + LEFT_PAGE_X, top + 18);
            renderSearchResults(g, left + RIGHT_PAGE_X, top + 18, query, mouseX, mouseY);
        } else if (chapterIndex < 0) {
            renderCoverLeft(g, left + LEFT_PAGE_X, top + 18);
            renderCoverRight(g, left + RIGHT_PAGE_X, top + 18, mouseX, mouseY);
        } else if (entryIndex < 0) {
            renderChapterIndex(g, left, top, mouseX, mouseY);
        } else {
            renderEntrySpread(g, left, top, mouseX, mouseY);
        }

        // 6. Custom brass clasps & parchment page-turn arrows (zero vanilla buttons!)
        renderFooterNavigation(g, left, top, mouseX, mouseY);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        snowFx.tick(Math.min(1.5f, Math.max(0.05f, partialTick)));
        if (pageFlipTicks > 0f) {
            pageFlipTicks = Math.max(0f, pageFlipTicks - Math.min(1.0f, partialTick));
        }

        // Calls renderBackground(...) once, then draws our borderless EditBox cleanly on top
        super.render(g, mouseX, mouseY, partialTick);

        int left = bookLeft();
        int top = bookTop();
        snowFx.renderForeground(g, left, top, BOOK_W, BOOK_H);

        // Hover tooltips for items and custom controls
        for (InteractiveSlot slot : activeSlots) {
            if (mouseX >= slot.x() && mouseX < slot.x() + 16 && mouseY >= slot.y() && mouseY < slot.y() + 16) {
                g.renderTooltip(this.font, slot.stack(), mouseX, mouseY);
                return;
            }
        }
        for (RectAction z : clickZones) {
            if (z.tooltip() != null && mouseX >= z.x() && mouseX < z.x() + z.w()
                    && mouseY >= z.y() && mouseY < z.y() + z.h()) {
                g.renderTooltip(this.font, z.tooltip(), mouseX, mouseY);
                return;
            }
        }
    }

    private void renderSearchRibbon(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFFF3E6CA);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x66FFFFFF);
        g.renderOutline(x, y, w, h, 0xFF7D5A36);
        // Tiny warm ink magnifying glass glyph on left of ribbon
        g.renderOutline(x + 4, y + 3, 5, 5, 0xFF6B4C32);
        g.fill(x + 8, y + 8, x + 10, y + 10, 0xFF6B4C32);
        // Crisp shadowless sepia placeholder when empty & unfocused
        if (searchBox != null && searchBox.getValue().isEmpty() && !searchBox.isFocused()) {
            String ph = this.font.plainSubstrByWidth(
                    Component.translatable("screen.christmassurvival.almanac.search").getString(), w - 20);
            g.drawString(this.font, ph, x + 16, y + 3, 0xFF8C7355, false);
        }
    }

    private void renderChapterTabs(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        List<Chapter> chapters = AlmanacContent.chapters();
        int step = chapters.size() <= 8 ? 26 : 23;
        int baseTy = top + (chapters.size() <= 8 ? 18 : 16);
        for (int i = 0; i < chapters.size(); i++) {
            Chapter ch = chapters.get(i);
            int ty = baseTy + i * step;
            boolean selected = (i == chapterIndex);
            boolean hover = mouseX >= left - 22 && mouseX < left + 2 && mouseY >= ty && mouseY < ty + 22;
            int tx = left - (selected ? 21 : (hover ? 19 : 17));
            int tw = (left + 3) - tx;

            g.fill(tx, ty, tx + tw, ty + 22, ch.accentRgb());
            g.fill(tx, ty, tx + tw, ty + 1, 0xAAFFE3A8);
            g.fill(tx, ty, tx + 1, ty + 22, 0xAAFFE3A8);
            g.fill(tx, ty + 21, tx + tw, ty + 22, 0x88241008);
            if (selected) {
                g.fill(tx + 2, ty + 2, tx + 3, ty + 20, 0xFFFFE39C);
            }
            ItemStack icon = resolveStack(ch.iconItemId());
            if (!icon.isEmpty()) {
                g.renderItem(icon, tx + 3, ty + 3);
            }
            int idx = i;
            clickZones.add(new RectAction(tx, ty, tw, 22,
                    () -> {
                        if (searchBox != null) searchBox.setValue("");
                        navigateTo(idx, -1, 0, true);
                    },
                    Component.translatable(ch.titleKey())));
        }
    }

    private void renderCoverLeft(GuiGraphics g, int px, int py) {
        ItemStack bookIcon = resolveStack("christmassurvival:winter_almanac");
        if (!bookIcon.isEmpty()) {
            g.renderItem(bookIcon, px, py - 4);
        }
        g.drawString(this.font, Component.translatable("screen.christmassurvival.almanac.title"),
                px + 20, py, 0xFF6E1E1A, false);

        int y = py + 20;
        y = drawWrapped(g, Component.translatable("screen.christmassurvival.almanac.intro"), px, y, PAGE_W, 0xFF2B1B12, 10);

        // Live Weather Card (dynamically sized to fit all wrapped hint lines cleanly)
        WinterWeatherPhase phase = ChristmasSeason.getClientPhase();
        String hintKey = phase.isStormy()
                ? "screen.christmassurvival.almanac.weather_hint_storm"
                : "screen.christmassurvival.almanac.weather_hint_calm";
        List<FormattedCharSequence> hintLines = this.font.split(Component.translatable(hintKey), PAGE_W - 14);
        int cardH = 30 + hintLines.size() * 9 + 5;
        y = Math.min(Math.max(y + 8, py + 114), py + 194 - cardH);
        g.fill(px, y, px + PAGE_W, y + cardH, 0xFFE9DEC1);
        g.fill(px, y, px + 3, y + cardH, 0xFF2B6E94);
        g.renderOutline(px, y, PAGE_W, cardH, 0xFF9E835C);

        g.drawString(this.font, Component.translatable("screen.christmassurvival.almanac.weather_now"),
                px + 8, y + 5, 0xFF1E5678, false);
        g.drawString(this.font, Component.translatable(phase.getTranslationKey()),
                px + 8, y + 16, 0xFF2B1B12, false);
        int hy = y + 28;
        for (FormattedCharSequence line : hintLines) {
            g.drawString(this.font, line, px + 8, hy, 0xFF5A4330, false);
            hy += 9;
        }
    }

    private void renderCoverRight(GuiGraphics g, int px, int py, int mouseX, int mouseY) {
        g.drawString(this.font, Component.translatable("screen.christmassurvival.almanac.chapters_heading"),
                px, py, 0xFF6E1E1A, false);

        List<Chapter> chapters = AlmanacContent.chapters();
        int rowH = chapters.size() <= 8 ? 21 : 19;
        int y = py + (chapters.size() <= 8 ? 20 : 18);
        for (int i = 0; i < chapters.size(); i++) {
            Chapter ch = chapters.get(i);
            boolean hover = mouseX >= px - 2 && mouseX < px + PAGE_W + 2 && mouseY >= y && mouseY < y + rowH;
            if (hover) {
                g.fill(px - 2, y, px + PAGE_W + 2, y + rowH, 0x2E8C5B32);
                g.fill(px - 2, y, px, y + rowH, ch.accentRgb());
            }
            ItemStack icon = resolveStack(ch.iconItemId());
            if (!icon.isEmpty()) {
                g.renderItem(icon, px + 1, y + 2);
            }
            String title = Component.translatable(ch.titleKey()).getString();
            String trimmed = this.font.plainSubstrByWidth(title, PAGE_W - 32);
            g.drawString(this.font, trimmed, px + 21, y + 6, hover ? 0xFF6E1E1A : 0xFF2B1B12, false);

            String countBadge = String.valueOf(ch.entries().size());
            g.drawString(this.font, countBadge, px + PAGE_W - this.font.width(countBadge) - 2, y + 6, 0xFF8A6F4F, false);

            int idx = i;
            clickZones.add(new RectAction(px - 2, y, PAGE_W + 4, rowH,
                    () -> navigateTo(idx, -1, 0, true), null));
            y += rowH;
        }
    }

    private void renderChapterIndex(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        Chapter ch = AlmanacContent.chapters().get(chapterIndex);
        int lx = left + LEFT_PAGE_X;
        int ly = top + 14;

        // Left page: Chapter heraldry, title & literary overview
        ItemStack chIcon = resolveStack(ch.iconItemId());
        if (!chIcon.isEmpty()) {
            g.renderItem(chIcon, lx, ly);
        }
        String chHeader = this.font.plainSubstrByWidth(Component.translatable(ch.titleKey()).getString(), PAGE_W - 20);
        g.drawString(this.font, chHeader, lx + 20, ly + 4, 0xFF6E1E1A, false);

        drawWrapped(g, Component.translatable(ch.subtitleKey()), lx, ly + 25, PAGE_W, 0xFF2B1B12, 10);

        // Instruction note positioned dynamically above the footer clasps so it never overlaps
        List<FormattedCharSequence> pickLines = this.font.split(
                Component.translatable("screen.christmassurvival.almanac.pick_entry"), PAGE_W);
        int hintY = top + BOOK_H - 32 - pickLines.size() * 9;
        g.fill(lx, hintY - 5, lx + PAGE_W, hintY - 4, 0x558B6B43);
        int curY = hintY;
        for (FormattedCharSequence line : pickLines) {
            g.drawString(this.font, line, lx, curY, 0xFF6B5238, false);
            curY += 9;
        }

        // Right page: Clickable Entry cards
        int rx = left + RIGHT_PAGE_X;
        int ry = top + 18;
        g.drawString(this.font, Component.translatable("screen.christmassurvival.almanac.entries_heading"),
                rx, ry, 0xFF6E1E1A, false);

        int y = ry + 20;
        List<Entry> entries = ch.entries();
        int cardH = entries.size() <= 3 ? 52 : 41;
        int maxLines = entries.size() <= 3 ? 3 : 2;
        for (int ei = 0; ei < entries.size(); ei++) {
            Entry en = entries.get(ei);
            boolean hover = mouseX >= rx - 2 && mouseX < rx + PAGE_W + 2 && mouseY >= y && mouseY < y + cardH - 4;
            g.fill(rx - 2, y, rx + PAGE_W + 2, y + cardH - 4, hover ? 0xFFE6D5B0 : 0xFFEEE3C8);
            g.fill(rx - 2, y, rx, y + cardH - 4, hover ? 0xFF7B241C : ch.accentRgb());
            g.renderOutline(rx - 2, y, PAGE_W + 4, cardH - 4, hover ? 0xFF7B241C : 0x669E835C);

            ItemStack icon = resolveStack(en.iconItemId());
            if (!icon.isEmpty()) {
                g.renderItem(icon, rx + 4, y + (cardH - 20) / 2);
            }
            String title = this.font.plainSubstrByWidth(Component.translatable(en.titleKey()).getString(), PAGE_W - 28);
            g.drawString(this.font, title, rx + 24, y + 4, hover ? 0xFF6E1E1A : 0xFF2B1B12, false);

            List<FormattedCharSequence> sumLines = this.font.split(Component.translatable(en.summaryKey()), PAGE_W - 28);
            for (int li = 0; li < Math.min(maxLines, sumLines.size()); li++) {
                g.drawString(this.font, sumLines.get(li), rx + 24, y + 15 + li * 9, 0xFF5D4633, false);
            }

            int chosenEntry = ei;
            clickZones.add(new RectAction(rx - 2, y, PAGE_W + 4, cardH - 4,
                    () -> navigateTo(chapterIndex, chosenEntry, 0, true), null));
            y += cardH;
        }
    }

    private void renderEntrySpread(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        Chapter ch = AlmanacContent.chapters().get(chapterIndex);
        int safeEntry = Math.max(0, Math.min(entryIndex, ch.entries().size() - 1));
        Entry en = ch.entries().get(safeEntry);
        int safeSpread = Math.max(0, Math.min(spreadIndex, en.spreads().size() - 1));
        Spread sp = en.spreads().get(safeSpread);

        int lx = left + LEFT_PAGE_X;
        int rx = left + RIGHT_PAGE_X;
        int hy = top + 14;

        // Left header: entry icon + entry title (aligned above the book's gilded divider at top+32)
        ItemStack icon = resolveStack(en.iconItemId());
        if (!icon.isEmpty()) {
            g.renderItem(icon, lx, hy);
        }
        String entryTitle = this.font.plainSubstrByWidth(Component.translatable(en.titleKey()).getString(), PAGE_W - 20);
        g.drawString(this.font, entryTitle, lx + 19, hy + 4, 0xFF6E1E1A, false);

        // Right header: clickable parent chapter breadcrumb
        String chTitle = this.font.plainSubstrByWidth(Component.translatable(ch.titleKey()).getString(), PAGE_W - 24);
        boolean hoverCrumb = mouseX >= rx && mouseX < rx + PAGE_W && mouseY >= hy + 2 && mouseY < hy + 16;
        g.drawString(this.font, chTitle, rx, hy + 4, hoverCrumb ? 0xFF7B241C : 0xFF7A6146, false);
        clickZones.add(new RectAction(rx, hy + 2, PAGE_W, 14,
                () -> navigateTo(chapterIndex, -1, 0, true),
                Component.translatable("screen.christmassurvival.almanac.chapter_index_tip")));

        String entryPos = (safeEntry + 1) + "/" + ch.entries().size();
        g.drawString(this.font, entryPos, rx + PAGE_W - this.font.width(entryPos), hy + 4, 0xFF8A6F4F, false);

        renderBlocks(g, sp.left(), lx, hy + 23, top + BOOK_H - 28, mouseX, mouseY);
        renderBlocks(g, sp.right(), rx, hy + 23, top + BOOK_H - 28, mouseX, mouseY);
    }

    private void renderBlocks(GuiGraphics g, List<PageBlock> blocks, int x, int startY, int maxY, int mouseX, int mouseY) {
        int y = startY;
        for (PageBlock b : blocks) {
            if (y >= maxY - 6) break;
            if (b instanceof Heading h) {
                g.drawString(this.font, Component.translatable(h.textKey()), x, y, 0xFF6E1E1A, false);
                y += 11;
            } else if (b instanceof Paragraph p) {
                y = drawWrapped(g, Component.translatable(p.textKey()), x, y, PAGE_W, 0xFF2B1B12, 9);
                y += 4;
            } else if (b instanceof TipCallout tip) {
                List<FormattedCharSequence> lines = this.font.split(Component.translatable(tip.textKey()), PAGE_W - 10);
                int boxH = Math.max(16, lines.size() * 9 + 6);
                g.fill(x, y, x + PAGE_W, y + boxH, 0xFFE9DEC1);
                g.fill(x, y, x + 3, y + boxH, tip.accentRgb());
                g.renderOutline(x, y, PAGE_W, boxH, 0x669E835C);
                int ty = y + 3;
                for (FormattedCharSequence line : lines) {
                    g.drawString(this.font, line, x + 6, ty, 0xFF3A2416, false);
                    ty += 9;
                }
                y += boxH + 5;
            } else if (b instanceof ShadedPlate plate) {
                int pw = 156;
                int ph = 72;
                int px = x + (PAGE_W - pw) / 2;
                ResourceLocation tex = ChristmasSurvival.id(plate.texturePath());
                g.fill(px - 1, y - 1, px + pw + 1, y + ph + 1, 0xFF8B6B43);
                g.blit(tex, px, y, 0, 0, pw, ph, pw, ph);
                snowFx.renderDiagramFx(g, px, y, pw, ph, plate.fxKind());
                y += ph + 3;
                y = drawCenteredWrapped(g, Component.translatable(plate.captionKey()), x, y, PAGE_W, 0xFF6B5238, 9);
                y += 3;
            } else if (b instanceof MultiblockBlueprint bp) {
                int bw = 156;
                int bh = 78;
                int bx = x + (PAGE_W - bw) / 2;
                int currentLayer = blueprintLayers.getOrDefault(bp.blueprintId(), -1);
                AlmanacMultiblockWidget.render(
                        g, this.font, bx, y, bw, bh,
                        bp.blueprintId(), currentLayer, snowFx.getAnimTicks(),
                        mouseX, mouseY,
                        (px, py, pw, ph, onClick) -> clickZones.add(new RectAction(px, py, pw, ph, onClick, null)),
                        newLayer -> {
                            blueprintLayers.put(bp.blueprintId(), newLayer);
                            playPageTurn();
                        }
                );
                y += bh + 3;
                y = drawCenteredWrapped(g, Component.translatable(bp.captionKey()), x, y, PAGE_W, 0xFF6B5238, 9);
                y += 3;
            } else if (b instanceof CraftingRecipe cr) {
                if (cr.titleKey() != null && !cr.titleKey().isEmpty()) {
                    g.drawString(this.font, Component.translatable(cr.titleKey()), x, y, 0xFF6B5238, false);
                    y += 10;
                }
                AlmanacRecipeWidget.renderCrafting(
                        g, x, y, PAGE_W, cr.resultItemId(), snowFx.getAnimTicks(),
                        (sx, sy, stack, id) -> activeSlots.add(new InteractiveSlot(sx, sy, stack, AlmanacContent.findItemTarget(id)))
                );
                y += AlmanacRecipeWidget.CRAFT_H + 5;
            } else if (b instanceof PechRecipe pr) {
                if (pr.titleKey() != null && !pr.titleKey().isEmpty()) {
                    g.drawString(this.font, Component.translatable(pr.titleKey()), x, y, 0xFF6B5238, false);
                    y += 10;
                }
                AlmanacRecipeWidget.renderPechRecipe(
                        g, x, y, PAGE_W, pr.inputItemId(), pr.resultItemId(),
                        (sx, sy, stack, id) -> activeSlots.add(new InteractiveSlot(sx, sy, stack, AlmanacContent.findItemTarget(id)))
                );
                y += AlmanacRecipeWidget.PECH_H + 5;
            } else if (b instanceof ItemGrid grid) {
                if (grid.titleKey() != null && !grid.titleKey().isEmpty()) {
                    g.drawString(this.font, Component.translatable(grid.titleKey()), x, y, 0xFF6B5238, false);
                    y += 10;
                }
                int col = 0;
                int rowY = y;
                for (String itemId : grid.itemIds()) {
                    int sx = x + col * 20;
                    int sy = rowY;
                    boolean hover = mouseX >= sx && mouseX < sx + 18 && mouseY >= sy && mouseY < sy + 18;
                    g.fill(sx, sy, sx + 18, sy + 18, hover ? 0xFFE3CE9E : 0xFFEDE0C2);
                    g.renderOutline(sx, sy, 18, 18, hover ? 0xFF7B241C : 0xFF9E835C);
                    ItemStack st = resolveStack(itemId);
                    if (!st.isEmpty()) {
                        g.renderItem(st, sx + 1, sy + 1);
                        activeSlots.add(new InteractiveSlot(sx + 1, sy + 1, st, AlmanacContent.findItemTarget(itemId)));
                    }
                    col++;
                    if (col >= 8) {
                        col = 0;
                        rowY += 20;
                    }
                }
                y = (col == 0 ? rowY : rowY + 20) + 4;
            }
        }
    }

    private void renderSearchResults(GuiGraphics g, int px, int py, String query, int mouseX, int mouseY) {
        g.drawString(this.font, Component.translatable("screen.christmassurvival.almanac.search_results"),
                px, py, 0xFF6E1E1A, false);

        String q = query.toLowerCase(Locale.ROOT);
        List<SearchHit> hits = new ArrayList<>();
        List<Chapter> chapters = AlmanacContent.chapters();
        for (int ci = 0; ci < chapters.size(); ci++) {
            Chapter ch = chapters.get(ci);
            for (int ei = 0; ei < ch.entries().size(); ei++) {
                Entry en = ch.entries().get(ei);
                String t = Component.translatable(en.titleKey()).getString().toLowerCase(Locale.ROOT);
                String s = Component.translatable(en.summaryKey()).getString().toLowerCase(Locale.ROOT);
                String chName = Component.translatable(ch.titleKey()).getString().toLowerCase(Locale.ROOT);
                boolean matched = t.contains(q) || s.contains(q) || chName.contains(q) || en.id().contains(q);
                if (!matched) {
                    matched = entryContainsItemQuery(en, q);
                }
                if (matched) {
                    hits.add(new SearchHit(ci, ei, en.iconItemId(), Component.translatable(en.titleKey())));
                }
            }
        }

        if (hits.isEmpty()) {
            drawWrapped(g, Component.translatable("screen.christmassurvival.almanac.no_results"),
                    px, py + 28, PAGE_W, 0xFF6B5238, 10);
            return;
        }

        int y = py + 22;
        int maxHits = Math.min(8, hits.size());
        for (int i = 0; i < maxHits; i++) {
            SearchHit hit = hits.get(i);
            int rowH = 20;
            boolean hover = mouseX >= px - 2 && mouseX < px + PAGE_W + 2 && mouseY >= y && mouseY < y + rowH;
            if (hover) {
                g.fill(px - 2, y, px + PAGE_W + 2, y + rowH, 0x2E8C5B32);
            }
            ItemStack icon = resolveStack(hit.iconId());
            if (!icon.isEmpty()) {
                g.renderItem(icon, px + 1, y + 2);
            }
            String label = this.font.plainSubstrByWidth(hit.title().getString(), PAGE_W - 24);
            g.drawString(this.font, label, px + 21, y + 6, hover ? 0xFF6E1E1A : 0xFF2B1B12, false);
            clickZones.add(new RectAction(px - 2, y, PAGE_W + 4, rowH, () -> {
                if (searchBox != null) searchBox.setValue("");
                navigateTo(hit.chapterIdx(), hit.entryIdx(), 0, true);
            }, null));
            y += rowH;
        }
    }

    private boolean entryContainsItemQuery(Entry en, String q) {
        for (Spread sp : en.spreads()) {
            if (blocksContainItemQuery(sp.left(), q) || blocksContainItemQuery(sp.right(), q)) return true;
        }
        return false;
    }

    private boolean blocksContainItemQuery(List<PageBlock> blocks, String q) {
        for (PageBlock b : blocks) {
            if (b instanceof CraftingRecipe cr && itemMatches(cr.resultItemId(), q)) return true;
            if (b instanceof PechRecipe pr && (itemMatches(pr.inputItemId(), q) || itemMatches(pr.resultItemId(), q))) return true;
            if (b instanceof ItemGrid ig) {
                for (String id : ig.itemIds()) {
                    if (itemMatches(id, q)) return true;
                }
            }
        }
        return false;
    }

    private boolean itemMatches(String fullId, String q) {
        if (fullId.toLowerCase(Locale.ROOT).contains(q)) return true;
        ItemStack st = resolveStack(fullId);
        return !st.isEmpty() && st.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q);
    }

    private void renderFooterNavigation(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        int fy = top + BOOK_H - 24;

        // Back brass clasp (left page bottom-left)
        if (!history.isEmpty()) {
            int bx = left + LEFT_PAGE_X;
            boolean hover = mouseX >= bx && mouseX < bx + 16 && mouseY >= fy && mouseY < fy + 14;
            g.blit(AlmanacRecipeWidget.WIDGETS_TEX, bx, fy, hover ? 16 : 0, 14, 16, 14,
                    AlmanacRecipeWidget.WIDGETS_W, AlmanacRecipeWidget.WIDGETS_H);
            clickZones.add(new RectAction(bx, fy, 16, 14, this::goBack,
                    Component.translatable("screen.christmassurvival.almanac.back")));
        }

        // Home brass clasp (left page next to back)
        if (chapterIndex >= 0) {
            int hx = left + LEFT_PAGE_X + 22;
            boolean hover = mouseX >= hx && mouseX < hx + 16 && mouseY >= fy && mouseY < fy + 14;
            g.blit(AlmanacRecipeWidget.WIDGETS_TEX, hx, fy, hover ? 48 : 32, 14, 16, 14,
                    AlmanacRecipeWidget.WIDGETS_W, AlmanacRecipeWidget.WIDGETS_H);
            clickZones.add(new RectAction(hx, fy, 16, 14,
                    () -> navigateTo(-1, -1, 0, true),
                    Component.translatable("screen.christmassurvival.almanac.home")));
        }

        // Prev page-turn curl (right page bottom-right area)
        if (canTurnPrev()) {
            int px = left + RIGHT_PAGE_X + PAGE_W - 44;
            int py = fy + 1;
            boolean hover = mouseX >= px && mouseX < px + 18 && mouseY >= py && mouseY < py + 12;
            g.blit(AlmanacRecipeWidget.WIDGETS_TEX, px, py, hover ? 18 : 0, 0, 18, 12,
                    AlmanacRecipeWidget.WIDGETS_W, AlmanacRecipeWidget.WIDGETS_H);
            clickZones.add(new RectAction(px, py, 18, 12, () -> turnPage(-1),
                    Component.translatable("screen.christmassurvival.almanac.prev_page")));
        }

        // Next page-turn curl
        if (canTurnNext()) {
            int nx = left + RIGHT_PAGE_X + PAGE_W - 20;
            int py = fy + 1;
            boolean hover = mouseX >= nx && mouseX < nx + 18 && mouseY >= py && mouseY < py + 12;
            g.blit(AlmanacRecipeWidget.WIDGETS_TEX, nx, py, hover ? 54 : 36, 0, 18, 12,
                    AlmanacRecipeWidget.WIDGETS_W, AlmanacRecipeWidget.WIDGETS_H);
            clickZones.add(new RectAction(nx, py, 18, 12, () -> turnPage(1),
                    Component.translatable("screen.christmassurvival.almanac.next_page")));
        }
    }

    private int drawWrapped(GuiGraphics g, Component text, int x, int y, int width, int color, int lineH) {
        List<FormattedCharSequence> lines = this.font.split(text, width);
        for (FormattedCharSequence line : lines) {
            g.drawString(this.font, line, x, y, color, false);
            y += lineH;
        }
        return y;
    }

    private int drawCenteredWrapped(GuiGraphics g, Component text, int x, int y, int width, int color, int lineH) {
        List<FormattedCharSequence> lines = this.font.split(text, width);
        for (FormattedCharSequence line : lines) {
            int lw = this.font.width(line);
            g.drawString(this.font, line, x + (width - lw) / 2, y, color, false);
            y += lineH;
        }
        return y;
    }

    private static ItemStack resolveStack(String fullId) {
        ResourceLocation rl = ResourceLocation.tryParse(fullId);
        if (rl == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.getOptional(rl).orElse(Items.AIR);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (InteractiveSlot slot : activeSlots) {
                if (mouseX >= slot.x() && mouseX < slot.x() + 16 && mouseY >= slot.y() && mouseY < slot.y() + 16) {
                    if (slot.link() != null) {
                        Target t = slot.link();
                        if (t.chapterIndex() != this.chapterIndex || t.entryIndex() != this.entryIndex || t.spreadIndex() != this.spreadIndex) {
                            navigateTo(t.chapterIndex(), t.entryIndex(), t.spreadIndex(), true);
                            return true;
                        }
                    }
                }
            }
            for (RectAction z : clickZones) {
                if (mouseX >= z.x() && mouseX < z.x() + z.w() && mouseY >= z.y() && mouseY < z.y() + z.h()) {
                    z.action().run();
                    return true;
                }
            }
        } else if (button == 1 && chapterIndex >= 0) {
            // Right-click anywhere steps back (classic Patchouli muscle memory!)
            if (!history.isEmpty()) {
                goBack();
            } else if (entryIndex >= 0) {
                navigateTo(chapterIndex, -1, 0, true);
            } else {
                navigateTo(-1, -1, 0, true);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY < 0) {
            turnPage(1);
            return true;
        } else if (scrollY > 0) {
            turnPage(-1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox != null && searchBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                searchBox.setFocused(false);
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_D) {
            turnPage(1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_A) {
            turnPage(-1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            goBack();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
