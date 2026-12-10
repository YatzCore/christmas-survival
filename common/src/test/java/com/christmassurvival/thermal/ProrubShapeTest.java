package com.christmassurvival.thermal;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProrubShapeTest {
    private static char[][] parse(String... rows) {
        char[][] g = new char[rows.length][];
        for (int i = 0; i < rows.length; i++) g[i] = rows[i].toCharArray();
        return g;
    }

    @Test
    void detectsMinimalAndExtendedCrossesCutInIce() {
        char[][] minimal = parse(
                "IIIII",
                "IIWII",
                "IWWWI",
                "IIWII",
                "IIIII"
        );
        assertTrue(ProrubShape.isCrossProrub(minimal, 2, 2));
        assertTrue(ProrubShape.isCrossProrub(minimal, 2, 1));
        assertTrue(ProrubShape.isCrossProrub(minimal, 3, 2));

        char[][] tallCross = parse(
                "IIIII",
                "IIWII",
                "IWWWI",
                "IIWII",
                "IIWII",
                "IIIII"
        );
        assertTrue(ProrubShape.isCrossProrub(tallCross, 2, 4));
    }

    @Test
    void rejectsSquarePondAndNonIceSurroundings() {
        char[][] squarePond = parse(
                "IIIII",
                "IWWWI",
                "IWWWI",
                "IWWWI",
                "IIIII"
        );
        assertFalse(ProrubShape.isCrossProrub(squarePond, 2, 2));

        char[][] dirtBorder = parse(
                "IIDII",
                "IIWII",
                "IWWWI",
                "IIWII",
                "IIIII"
        );
        assertFalse(ProrubShape.isCrossProrub(dirtBorder, 2, 2));
    }
}
