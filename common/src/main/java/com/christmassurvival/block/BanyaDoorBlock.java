package com.christmassurvival.block;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/**
 * The banya door: a birch frame around a big glass pane, so you can see the steam swirling inside. Closed, it seals
 * the steam room like any wall; open it and the heat and steam pour out (see {@link com.christmassurvival.thermal.RoomScan}).
 */
public class BanyaDoorBlock extends DoorBlock {
    public static final MapCodec<BanyaDoorBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BlockSetType.CODEC.fieldOf("block_set_type").forGetter(DoorBlock::type),
            propertiesCodec()).apply(i, BanyaDoorBlock::new));

    public BanyaDoorBlock(BlockSetType type, Properties properties) {
        super(type, properties);
    }

    @Override
    public MapCodec<? extends DoorBlock> codec() {
        return CODEC;
    }
}
