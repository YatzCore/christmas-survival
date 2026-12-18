package com.christmassurvival.sculpt;

import com.christmassurvival.client.shader.ShaderPackLights;
import com.christmassurvival.entity.wildlife.BlizzWispRules;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SculptingRecipesTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void iceAndSnowChiselsAcceptRespectiveMaterialsAndHaveRecipes() {
        assertTrue(SculptingRecipes.acceptsMaterial(SculptingRecipes.Material.ICE, new ItemStack(Items.PACKED_ICE)));
        assertFalse(SculptingRecipes.acceptsMaterial(SculptingRecipes.Material.ICE, new ItemStack(Items.SNOW_BLOCK)));

        assertTrue(SculptingRecipes.acceptsMaterial(SculptingRecipes.Material.SNOW, new ItemStack(Items.SNOW_BLOCK)));
        assertFalse(SculptingRecipes.acceptsMaterial(SculptingRecipes.Material.SNOW, new ItemStack(Items.ICE)));

        assertFalse(SculptingRecipes.forMaterial(SculptingRecipes.Material.ICE).isEmpty());
        assertFalse(SculptingRecipes.forMaterial(SculptingRecipes.Material.SNOW).isEmpty());
    }

    @Test
    void carvedIceLanternGetsShaderSupportAndIsProtectedFromWisps() {
        assertTrue(ShaderPackLights.inject("block.10902=a\nblock.10904=a\nblock.10906=a\nblock.10910=a\nblock.10912=a\nblock.10916=a\nblock.10918=a\nblock.10922=a\n")
                .contains("christmassurvival:ice_lantern"));
        assertFalse(BlizzWispRules.isSnuffableLight(net.minecraft.world.level.block.Blocks.ICE.defaultBlockState()));
    }
}
