package com.christmassurvival.wearable;

import com.christmassurvival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A thermometer: worn as a charm (or just held) it shows the air temperature next to the hotbar; used on a wall,
 * floor or ceiling it is placed there as a block.
 */
public class ThermometerItem extends TrinketItem {
    public ThermometerItem(Properties properties) {
        super(properties, TrinketSlot.CHARM, 2);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (ModBlocks.THERMOMETER == null) return InteractionResult.PASS;
        BlockPlaceContext place = new BlockPlaceContext(context);
        if (!place.canPlace()) return InteractionResult.FAIL;
        Block block = ModBlocks.THERMOMETER.get();
        BlockState state = block.getStateForPlacement(place);
        Level level = context.getLevel();
        BlockPos pos = place.getClickedPos();
        if (state == null || !state.canSurvive(level, pos)) return InteractionResult.FAIL;
        if (!level.setBlock(pos, state, Block.UPDATE_ALL_IMMEDIATE)) return InteractionResult.FAIL;
        Player player = context.getPlayer();
        SoundType sound = state.getSoundType();
        level.playSound(player, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1f) / 2f, sound.getPitch() * 0.8f);
        level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, state));
        ItemStack stack = context.getItemInHand();
        if (player == null || !player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
