package com.christmassurvival.lights;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LightLinkerOrderTest {
    @Test
    void straightChainStartsFromItsEnd() {
        Map<Long, List<Long>> n = Map.of(1L, List.of(2L), 2L, List.of(1L, 3L), 3L, List.of(2L, 4L), 4L, List.of(3L));
        assertEquals(List.of(1L, 2L, 3L, 4L), LightLinker.orderChain(3L, n::get));
    }

    @Test
    void loopVisitsEachOnce() {
        Map<Long, List<Long>> n = Map.of(1L, List.of(2L, 3L), 2L, List.of(1L, 3L), 3L, List.of(2L, 1L));
        List<Long> order = LightLinker.orderChain(2L, n::get);
        assertEquals(3, order.size());
        assertEquals(3, new HashSet<>(order).size());
        assertEquals(2L, order.get(0));
    }

    @Test
    void singleBlockIsItself() {
        assertEquals(List.of(7L), LightLinker.orderChain(7L, k -> List.of()));
    }
}
