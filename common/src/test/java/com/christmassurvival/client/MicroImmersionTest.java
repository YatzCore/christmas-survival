package com.christmassurvival.client;

import com.christmassurvival.block.IcicleBlock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MicroImmersionTest {

    @Test
    void icicleTipOffsetsDecreaseWithSize() {
        assertTrue(IcicleBlock.tipYOffset(1) > IcicleBlock.tipYOffset(2));
        assertTrue(IcicleBlock.tipYOffset(2) > IcicleBlock.tipYOffset(3));
        assertTrue(IcicleBlock.tipYOffset(3) > 0.0);
    }
}
