package com.christmassurvival.client.wearable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.christmassurvival.client.KarmaTiersClient;
import com.christmassurvival.client.LightGroupsClient;
import com.christmassurvival.karma.KarmaTier;
import com.christmassurvival.lights.LightColors;
import com.christmassurvival.lights.LightGroup;
import com.christmassurvival.lights.LightMode;
import com.christmassurvival.lights.LightShow;
import com.christmassurvival.season.ChristmasSeason;
import com.christmassurvival.wearable.ModDataComponents;
import com.christmassurvival.wearable.SweaterPattern;
import com.christmassurvival.wearable.WearableQuery;
import com.christmassurvival.wearable.WearableTags;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;

import java.util.List;
import java.util.UUID;

/**
 * Draws worn wearables on a humanoid: base skin, dye tint, sweater stencils, emissive parts and bulbs,
 * enchantment glint, light-strung wrap, and the karma overlays (halo at Saint, coal smudges at War Criminal).
 */
public final class WearableRenderer {
    private static final int[] CLASSIC = LightColors.palette(LightColors.Preset.CLASSIC, List.of());

    private WearableRenderer() {}

    public static void renderAll(PoseStack ps, MultiBufferSource buffers, int light, LivingEntity entity,
                                 HumanoidModel<?> parent, float partialTick) {
        if (entity.isInvisible()) return;
        List<ItemStack> worn = WearableQuery.allWorn(entity, !WearableQuery.bridge().rendersOwnSlots());
        if (worn.isEmpty()) return;
        WearablePhysics.beginEntity(entity);
        KarmaTier tier = entity instanceof Player p ? KarmaTiersClient.get(p.getUUID()) : KarmaTier.NEUTRAL;
        boolean festive = false;
        for (ItemStack stack : worn) {
            renderStack(ps, buffers, light, entity, parent, stack, partialTick, tier);
            festive |= stack.is(WearableTags.FESTIVE);
        }
        if (festive && tier == KarmaTier.SAINT) {
            WearableModel halo = WearableModels.get("halo");
            if (halo != null) {
                halo.pose(parent);
                ps.pushPose();
                ps.translate(0, Mth.sin((entity.tickCount + partialTick) * 0.08f) * 0.02f, 0);
                halo.render(ps, buffers.getBuffer(RenderType.eyes(WearableModels.texture("halo_glow"))),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, true);
                ps.popPose();
            }
        }
    }

    /** Renders one wearable stack (also used by the Accessories renderer). */
    public static void renderStack(PoseStack ps, MultiBufferSource buffers, int light, LivingEntity entity,
                                   HumanoidModel<?> parent, ItemStack stack, float partialTick, KarmaTier tier) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        boolean bare = WearableModels.has(id + BARE) && !hasSleeves(entity);
        WearableModel model = WearableModels.get(bare ? id + BARE : id);
        if (model == null) return;
        model.pose(parent);
        if (bare && isSlim(entity)) model.slimArms();
        WearablePhysics.apply(entity, model, partialTick);
        drawLayers(ps, buffers, light, entity, model, m -> m.pose(parent), id, stack, partialTick, tier);
    }

    /** Mesh suffix of hand wearables' bare-arm variant (hugs the hand instead of a chestplate sleeve). */
    private static final String BARE = "_bare";

    /** A chestplate sleeve is drawn on the arms (vanilla armor or one of our chest wearables). */
    private static boolean hasSleeves(LivingEntity entity) {
        return entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() instanceof net.minecraft.world.item.ArmorItem;
    }

    private static boolean isSlim(LivingEntity entity) {
        return entity instanceof net.minecraft.client.player.AbstractClientPlayer p
                && p.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
    }

    /**
     * Gloves fit the vanilla arm. When playing hockey, also show the sweater ending at the glove cuff.
     */
    public static void renderFirstPersonArm(PoseStack ps, MultiBufferSource buffers, int light,
                                            net.minecraft.client.player.AbstractClientPlayer player,
                                            net.minecraft.client.model.geom.ModelPart arm, boolean right) {
        if (player.isInvisible() || player.isSpectator()) return;
        KarmaTier tier = KarmaTiersClient.get(player.getUUID());
        float partialTick = net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        for (ItemStack stack : WearableQuery.allWorn(player, true)) {
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            boolean jersey = id.startsWith("hockey_jersey_") && SkiAnimation.isRenderingFirstPersonArm()
                    && com.christmassurvival.client.sports.HockeyAnimation.isHockeyStick(player.getMainHandItem());
            WearableModel model = WearableModels.get(jersey ? id : id + BARE);
            if (model == null) continue;
            java.util.function.Consumer<WearableModel> poser = m -> m.poseSingleArm(right, arm, isSlim(player));
            poser.accept(model);
            drawLayers(ps, buffers, light, player, model, poser, id, stack, partialTick, tier);
        }
    }

    private static void drawLayers(PoseStack ps, MultiBufferSource buffers, int light, LivingEntity entity,
                                   WearableModel model, java.util.function.Consumer<WearableModel> poser,
                                   String id, ItemStack stack, float partialTick, KarmaTier tier) {
        int overlay = OverlayTexture.NO_OVERLAY;
        float time = entity.level().getGameTime() + partialTick;

        ResourceLocation base = WearableModels.texture(baseTexture(id, tier));
        model.render(ps, buffers.getBuffer(RenderType.entityTranslucent(base)), light, overlay, 0xFFFFFFFF, true);

        int flags = model.spec.flags();
        if ((flags & WearableMeshes.TINT) != 0) {
            int dye = FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, 0xFFFFFF));
            model.render(ps, buffers.getBuffer(RenderType.entityTranslucent(WearableModels.texture(id + "_tint"))),
                    light, overlay, dye, true);
        }
        SweaterPattern pattern = stack.get(ModDataComponents.SWEATER_PATTERN.get());
        if (pattern != null) {
            for (int i = 0; i < pattern.layers().size(); i++) {
                SweaterPattern.Layer layer = pattern.layers().get(i);
                ResourceLocation tex = WearableModels.texture("ugly_sweater_pattern_" + layer.pattern().getSerializedName() + "_" + i);
                model.render(ps, buffers.getBuffer(RenderType.entityTranslucent(tex)), light, overlay,
                        FastColor.ARGB32.opaque(layer.color().getTextureDiffuseColor()), true);
            }
        }
        if ((flags & WearableMeshes.GLOW) != 0) {
            int glowColor = id.equals("karma_badge") ? FastColor.ARGB32.opaque(tier.getColorRgb()) : 0xFFFFFFFF;
            var glow = buffers.getBuffer(RenderType.eyes(WearableModels.texture(id + "_glow")));
            model.render(ps, glow, LightTexture.FULL_BRIGHT, overlay, glowColor, false);
            renderBulbs(ps, glow, model, stack.get(ModDataComponents.LIGHT_LINK.get()), time);
        }
        if (Boolean.TRUE.equals(stack.get(ModDataComponents.LIGHT_STRUNG.get()))) {
            WearableModel wrap = WearableModels.get("light_wrap");
            if (wrap != null) {
                poser.accept(wrap);
                wrap.render(ps, buffers.getBuffer(RenderType.entityTranslucent(WearableModels.texture("light_wrap"))),
                        light, overlay, 0xFFFFFFFF, true);
                renderBulbs(ps, buffers.getBuffer(RenderType.eyes(WearableModels.texture("light_wrap_glow"))),
                        wrap, stack.get(ModDataComponents.LIGHT_LINK.get()), time);
            }
        }
        boolean festive = stack.is(WearableTags.FESTIVE);
        if (festive && tier == KarmaTier.WAR_CRIMINAL) {
            model.render(ps, buffers.getBuffer(RenderType.entityTranslucent(WearableModels.texture(id + "_smudge"))),
                    light, overlay, 0xFFFFFFFF, true);
            if (id.equals("santa_hat") && entity.getRandom().nextFloat() < 0.03f) {
                entity.level().addParticle(entity.getRandom().nextBoolean() ? ParticleTypes.SMOKE : ParticleTypes.SMALL_FLAME,
                        entity.getX() + (entity.getRandom().nextDouble() - 0.5) * 0.4, entity.getEyeY() + 0.45,
                        entity.getZ() + (entity.getRandom().nextDouble() - 0.5) * 0.4, 0, 0.02, 0);
            }
        }
        if (stack.is(WearableTags.FROSTY) && ChristmasSeason.isAuroraAndSleighActive()
                && entity.level() instanceof net.minecraft.client.multiplayer.ClientLevel cl && cl.getStarBrightness(partialTick) > 0.25f) {
            float hue = (time * 0.004f) % 1f;
            int rgb = Mth.hsvToRgb(0.35f + 0.3f * Mth.sin(hue * Mth.TWO_PI), 0.6f, 1.0f);
            int alpha = (int) (60 + 40 * Mth.sin(time * 0.05f));
            model.render(ps, buffers.getBuffer(RenderType.entityTranslucentEmissive(base)), LightTexture.FULL_BRIGHT,
                    overlay, FastColor.ARGB32.color(alpha, rgb), true);
        }
        if (stack.hasFoil()) {
            model.render(ps, buffers.getBuffer(RenderType.armorEntityGlint()), light, overlay, 0xFFFFFFFF, true);
        }
    }

    private static String baseTexture(String id, KarmaTier tier) {
        if (id.equals("santa_hat")) {
            if (tier == KarmaTier.SAINT) return "santa_hat_saint";
            if (tier == KarmaTier.WAR_CRIMINAL) return "santa_hat_charred";
        }
        return id;
    }

    private static void renderBulbs(PoseStack ps, com.mojang.blaze3d.vertex.VertexConsumer glow, WearableModel model,
                                    UUID link, float time) {
        if (model.bulbCount() == 0) return;
        com.christmassurvival.lights.LightShowOverride.ActiveShow show = link == null ? null
                : com.christmassurvival.lights.LightShowOverride.resolveClient(link, null, (long) time);
        LightGroup group = link == null ? null : LightGroupsClient.get(link);
        for (int i = 0; i < model.bulbCount(); i++) {
            LightShow.BulbState b;
            if (show != null) {
                b = com.christmassurvival.lights.LightShowOverride.bulb(show, time, i);
            } else if (group != null) {
                b = LightShow.bulb(group.mode, group.palette(), group.speed, group.brightness / 100f, group.power, time, i);
            } else {
                b = LightShow.bulb(LightMode.TWINKLE, CLASSIC, 5, 1f, true, time, i);
            }
            int r = (int) (((b.rgb() >> 16) & 0xFF) * b.brightness());
            int g = (int) (((b.rgb() >> 8) & 0xFF) * b.brightness());
            int bl = (int) ((b.rgb() & 0xFF) * b.brightness());
            model.renderBulb(i, ps, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, r, g, bl));
        }
    }
}
