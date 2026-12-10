package com.christmassurvival.thermal;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class FrostPatternTest {
    private static boolean[][] rect(int cols, int rows) {
        boolean[][] c = new boolean[cols][rows];
        for (boolean[] col : c) java.util.Arrays.fill(col, true);
        return c;
    }

    private static int coverage(FrostPattern p, float amount) {
        int n = 0;
        for (int y = 0; y < p.height; y++) for (int x = 0; x < p.width; x++) if ((p.argb(x, y, amount, 1f) >>> 24) > 0) n++;
        return n;
    }

    @Test
    void frostGrowsWithTheAmount() {
        FrostPattern p = FrostPattern.grow(rect(3, 2), 7L);
        assertEquals(0, coverage(p, 0f));
        int a = coverage(p, 0.3f), b = coverage(p, 0.6f), c = coverage(p, 1f);
        assertTrue(0 < a && a < b && b < c, a + " < " + b + " < " + c);
        assertTrue(c > p.width * p.height * 0.8, "a blizzard frosts nearly the whole window");
    }

    @Test
    void oneWindowStartsAtItsBottomCornersNotAtEverySeam() {
        FrostPattern p = FrostPattern.grow(rect(3, 2), 7L);
        float early = 0.12f;
        int px = FrostPattern.PX;
        // Some frost right in the window's bottom-left corner already...
        int corner = 0;
        for (int y = p.height - 8; y < p.height; y++) for (int x = 0; x < 8; x++) if ((p.argb(x, y, early, 1f) >>> 24) > 0) corner++;
        assertTrue(corner > 0);
        // ...but none along the seam between the panes high up in the middle of the window
        int seam = 0;
        for (int y = 2; y < px - 2; y++) for (int x = px - 2; x <= px + 2; x++) if ((p.argb(x, y, early, 1f) >>> 24) > 0) seam++;
        for (int y = 2; y < px - 2; y++) for (int x = 2 * px - 2; x <= 2 * px + 2; x++) if ((p.argb(x, y, early, 1f) >>> 24) > 0) seam++;
        assertEquals(0, seam, "inner seams are glass, not frame: no ferns root there");
    }

    @Test
    void sameWindowSameFrostAndHolesClearIt() {
        FrostPattern a = FrostPattern.grow(rect(2, 2), 42L), b = FrostPattern.grow(rect(2, 2), 42L);
        for (int y = 0; y < a.height; y += 3) for (int x = 0; x < a.width; x += 3) assertEquals(a.argb(x, y, 0.7f, 1f), b.argb(x, y, 0.7f, 1f));
        assertEquals(0, a.argb(a.width - 1, a.height - 1, 1f, 0f));
    }

    @Test
    void oddShapesStayInside() {
        boolean[][] l = rect(3, 3);
        l[2][2] = false;   // an L-shaped window: the top-right cell is wall
        FrostPattern p = FrostPattern.grow(l, 3L);
        int px = FrostPattern.PX;
        for (int y = 0; y < px; y++) for (int x = 2 * px; x < 3 * px; x++) assertEquals(0, p.argb(x, y, 1f, 1f));
    }

    /** Writes previews to common/build/frost-preview (windows of several shapes at light, medium and hard frost). */
    @Test
    void writePreview() throws Exception {
        boolean[][] l = rect(4, 3);
        l[3][2] = false;
        boolean[][][] windows = {rect(1, 1), rect(1, 2), rect(2, 2), rect(3, 2), l};
        float[] amounts = {0.25f, 0.5f, 0.75f, 1f};
        int px = FrostPattern.PX, gap = 8;
        int w = gap, h = gap;
        for (boolean[][] win : windows) w += win.length * px + gap;
        h += amounts.length * (3 * px + gap);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) img.setRGB(x, y, 0xFF22344C);
        int oy = gap;
        for (float amount : amounts) {
            int ox = gap;
            for (int k = 0; k < windows.length; k++) {
                FrostPattern p = FrostPattern.grow(windows[k], 1000L + k);
                for (int y = 0; y < p.height; y++) {
                    for (int x = 0; x < p.width; x++) {
                        int bg = p.inside(x, y) ? 0xFF3A5878 : 0xFF22344C;
                        int c = p.argb(x, y, amount, 1f);
                        float a = (c >>> 24) / 255f;
                        int r = Math.round(((c >> 16) & 255) * a + ((bg >> 16) & 255) * (1 - a));
                        int g = Math.round(((c >> 8) & 255) * a + ((bg >> 8) & 255) * (1 - a));
                        int b = Math.round((c & 255) * a + (bg & 255) * (1 - a));
                        img.setRGB(ox + x, oy + y, 0xFF000000 | (r << 16) | (g << 8) | b);
                    }
                }
                ox += p.width + gap;
            }
            oy += 3 * px + gap;
        }
        File dir = new File("build/frost-preview");
        dir.mkdirs();
        ImageIO.write(img, "png", new File(dir, "windows.png"));
        assertTrue(new File(dir, "windows.png").exists());
    }
}
