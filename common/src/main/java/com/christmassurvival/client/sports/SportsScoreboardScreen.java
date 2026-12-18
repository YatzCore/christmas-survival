package com.christmassurvival.client.sports;

import com.christmassurvival.network.SportsMatchActionPayload;
import com.christmassurvival.network.SyncSportsMatchPayload;
import com.christmassurvival.platform.Services;
import com.christmassurvival.sports.SportsMatchManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Interactive Ice Sports Scoreboard & Team Control GUI (opened via Sneak + Right-Click with Referee Whistle):
 * - Razor-sharp panel & text (renders panel/scores cleanly after Minecraft 1.21.1's single background blur pass)
 * - Fully localized EN / RU labels
 * - Join Red Team / Blue Team / Spectate, switch Hockey/Curling, 3:00/5:00 timer, Faceoff, Curling End & Resurface Ice!
 */
public class SportsScoreboardScreen extends Screen {
    private static final int PANEL_W = 304;
    private static final int PANEL_H = 236;

    public SportsScoreboardScreen() {
        super(Component.translatable("screen.christmassurvival.sports_scoreboard"));
    }

    private void send(int actionId) {
        Services.PLATFORM.sendToServer(new SportsMatchActionPayload(actionId));
    }

    @Override
    protected void init() {
        super.init();
        int x0 = (this.width - PANEL_W) / 2;
        int y0 = (this.height - PANEL_H) / 2;

        // Row 1: Team selection
        addRenderableWidget(Button.builder(Component.translatable("screen.christmassurvival.sports.join_red"),
                b -> send(SportsMatchActionPayload.ACTION_JOIN_RED)).bounds(x0 + 12, y0 + 106, 90, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.christmassurvival.sports.spectate"),
                b -> send(SportsMatchActionPayload.ACTION_LEAVE_TEAM)).bounds(x0 + 107, y0 + 106, 90, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.christmassurvival.sports.join_blue"),
                b -> send(SportsMatchActionPayload.ACTION_JOIN_BLUE)).bounds(x0 + 202, y0 + 106, 90, 20).build());

        // Row 2: Match timer & mode
        addRenderableWidget(Button.builder(Component.translatable("screen.christmassurvival.sports.mode"),
                b -> send(SportsMatchActionPayload.ACTION_TOGGLE_MODE)).bounds(x0 + 12, y0 + 131, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("3:00"),
                b -> send(SportsMatchActionPayload.ACTION_START_3M)).bounds(x0 + 107, y0 + 131, 43, 20).build());
        addRenderableWidget(Button.builder(Component.literal("5:00"),
                b -> send(SportsMatchActionPayload.ACTION_START_5M)).bounds(x0 + 154, y0 + 131, 43, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.christmassurvival.sports.pause"),
                b -> send(SportsMatchActionPayload.ACTION_PAUSE_RESUME)).bounds(x0 + 202, y0 + 131, 90, 20).build());

        // Row 3: Quick actions (Faceoff Puck / Curling End / Reset)
        addRenderableWidget(Button.builder(Component.translatable("screen.christmassurvival.sports.drop_puck"),
                b -> { send(SportsMatchActionPayload.ACTION_DROP_PUCK); onClose(); }).bounds(x0 + 12, y0 + 156, 112, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.christmassurvival.sports.score_end"),
                b -> send(SportsMatchActionPayload.ACTION_SCORE_CURLING_END)).bounds(x0 + 129, y0 + 156, 105, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.christmassurvival.sports.reset"),
                b -> send(SportsMatchActionPayload.ACTION_RESET)).bounds(x0 + 239, y0 + 156, 53, 20).build());

        // Row 4: Manual Score Adjustments + Resurface Ice
        addRenderableWidget(Button.builder(Component.translatable("screen.christmassurvival.sports.add_red"),
                b -> send(SportsMatchActionPayload.ACTION_ADD_RED)).bounds(x0 + 12, y0 + 181, 86, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.christmassurvival.sports.add_blue"),
                b -> send(SportsMatchActionPayload.ACTION_ADD_BLUE)).bounds(x0 + 103, y0 + 181, 86, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.christmassurvival.sports.resurface"),
                b -> send(SportsMatchActionPayload.ACTION_RESURFACE_RINK)).bounds(x0 + 194, y0 + 181, 98, 20).build());

        // Row 5: Done
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),
                b -> onClose()).bounds(x0 + 92, y0 + 208, 120, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Run Minecraft 1.21.1's world blur ONCE before any widgets or crisp panel graphics are drawn
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int x0 = (this.width - PANEL_W) / 2;
        int y0 = (this.height - PANEL_H) / 2;
        g.fill(x0 - 2, y0 - 2, x0 + PANEL_W + 2, y0 + PANEL_H + 2, 0xFF8CC8FF);
        g.fill(x0, y0, x0 + PANEL_W, y0 + PANEL_H, 0xF0101929);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        int x0 = (this.width - PANEL_W) / 2;
        int y0 = (this.height - PANEL_H) / 2;
        SyncSportsMatchPayload st = ClientSportsState.get();

        Component titleComp = st.mode() == SportsMatchManager.MODE_CURLING
                ? Component.translatable("screen.christmassurvival.sports.title_curling", st.period())
                : Component.translatable("screen.christmassurvival.sports.title_hockey", st.period());
        g.drawCenteredString(this.font, titleComp, x0 + PANEL_W / 2, y0 + 10, 0xFFEAF6FF);

        // Big Team Score Boxes
        g.fill(x0 + 14, y0 + 26, x0 + 114, y0 + 62, 0xEEB82528);
        g.drawCenteredString(this.font, Component.translatable("screen.christmassurvival.sports.team_red"), x0 + 64, y0 + 31, 0xFFFFFFFF);
        g.drawCenteredString(this.font, String.valueOf(st.redScore()), x0 + 64, y0 + 46, 0xFFFFF2B8);

        g.fill(x0 + PANEL_W - 114, y0 + 26, x0 + PANEL_W - 14, y0 + 62, 0xEE1E5AB8);
        g.drawCenteredString(this.font, Component.translatable("screen.christmassurvival.sports.team_blue"), x0 + PANEL_W - 64, y0 + 31, 0xFFFFFFFF);
        g.drawCenteredString(this.font, String.valueOf(st.blueScore()), x0 + PANEL_W - 64, y0 + 46, 0xFFFFF2B8);

        // Center clock
        Component clock = ClientSportsState.formatClockComponent(st.timerTicks());
        g.drawCenteredString(this.font, clock, x0 + PANEL_W / 2, y0 + 34, st.running() ? 0xFF8CFFAD : 0xFFEAF6FF);
        Component stateLabel = Component.translatable(st.running()
                ? "screen.christmassurvival.sports.live"
                : "screen.christmassurvival.sports.paused");
        g.drawCenteredString(this.font, stateLabel, x0 + PANEL_W / 2, y0 + 48, st.running() ? 0xFF8CFFAD : 0xFFB0C8E0);

        // Rosters box
        g.fill(x0 + 14, y0 + 68, x0 + PANEL_W - 14, y0 + 100, 0xBB0A101B);
        String noneHint = Component.translatable("screen.christmassurvival.sports.roster_empty").getString();
        String redList = st.redRosterCsv().isEmpty() ? noneHint : st.redRosterCsv().replace(",", ", ");
        String blueList = st.blueRosterCsv().isEmpty() ? noneHint : st.blueRosterCsv().replace(",", ", ");
        String redLine = Component.translatable("screen.christmassurvival.sports.roster_red", trim(redList, 34)).getString();
        String blueLine = Component.translatable("screen.christmassurvival.sports.roster_blue", trim(blueList, 34)).getString();
        g.drawString(this.font, redLine, x0 + 20, y0 + 73, 0xFFFFA8A8, false);
        g.drawString(this.font, blueLine, x0 + 20, y0 + 86, 0xFFA4D0FF, false);
    }

    private static String trim(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
