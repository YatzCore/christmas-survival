package com.christmassurvival.wearable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/** Gear or winter costume the owner puts on a tamed pet (collar, harness bells, costumes) or mount (reindeer tack). */
public class PetGearItem extends Item {
    public enum Kind {
        COLLAR,
        TACK,
        /** Harness Bells: sled dogs only. */
        HARNESS,
        DOG_COSTUME,
        CAT_COSTUME;

        public boolean isCostume() {
            return this == DOG_COSTUME || this == CAT_COSTUME;
        }
    }

    private final Kind kind;
    private final int effectLines;

    public PetGearItem(Properties properties, Kind kind, int effectLines) {
        super(properties);
        this.kind = kind;
        this.effectLines = effectLines;
    }

    public Kind getKind() {
        return kind;
    }

    /** Can this gear go on that animal (ignoring ownership)? */
    public boolean fits(Entity entity) {
        return fits(kind, entity.getType());
    }

    public static boolean fits(Kind kind, EntityType<?> type) {
        boolean isReindeer = com.christmassurvival.registry.ModEntities.REINDEER != null
                && type == com.christmassurvival.registry.ModEntities.REINDEER.get();
        return switch (kind) {
            case COLLAR -> type == EntityType.WOLF || type == EntityType.CAT;
            case TACK -> type == EntityType.HORSE || type == EntityType.DONKEY || type == EntityType.MULE || isReindeer;
            case HARNESS -> type == EntityType.WOLF || isReindeer;
            case DOG_COSTUME -> type == EntityType.WOLF;
            case CAT_COSTUME -> type == EntityType.CAT;
        };
    }

    public static boolean isTamedBy(Entity entity, net.minecraft.world.entity.player.Player player) {
        if (entity instanceof TamableAnimal t) return t.isTame() && t.isOwnedBy(player);
        if (entity instanceof AbstractHorse h) {
            return h.isTamed() && (h.getOwnerUUID() == null || h.getOwnerUUID().equals(player.getUUID()));
        }
        if (entity instanceof com.christmassurvival.entity.wildlife.WildReindeerEntity r) {
            return r.isTamed() && (r.getOwnerUUID() == null || r.getOwnerUUID().equals(player.getUUID()));
        }
        return false;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        InteractionResult linked = WearableLightLink.useOn(context);
        return linked != InteractionResult.PASS ? linked : super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        WearableTooltips.appendEffects(this, effectLines, tooltip);
        if (Boolean.TRUE.equals(stack.get(ModDataComponents.LIGHT_STRUNG.get()))) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.light_strung").withStyle(ChatFormatting.YELLOW));
        }
        if (stack.has(ModDataComponents.LIGHT_LINK.get())) {
            tooltip.add(Component.translatable("tooltip.christmassurvival.light_link").withStyle(ChatFormatting.AQUA));
        }
    }
}
