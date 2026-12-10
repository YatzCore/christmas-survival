package com.christmassurvival.client.wearable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.christmassurvival.client.LightGroupsClient;
import com.christmassurvival.lights.LightColors;
import com.christmassurvival.lights.LightGroup;
import com.christmassurvival.lights.LightMode;
import com.christmassurvival.lights.LightShow;
import com.christmassurvival.mixin.HorseModelAccessor;
import com.christmassurvival.wearable.ModDataComponents;
import com.christmassurvival.wearable.ModWearables;
import com.christmassurvival.wearable.PetGear;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.OcelotModel;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Render layers for pet gear and winter costumes: Jingle Collar (wolf, cat), Harness Bells (wolf),
 * Reindeer Tack (horse, donkey, mule), and 3D winter costumes with smart combined outer collar/harness & light wraps.
 */
public final class PetGearLayers {
    private static final int[] CLASSIC = LightColors.palette(LightColors.Preset.CLASSIC, List.of());

    private PetGearLayers() {}

    /** The pet-gear/costume layer for this entity type's renderer, or null if that type wears no gear. */
    @Nullable
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static RenderLayer<?, ?> layerFor(EntityType<?> type, LivingEntityRenderer<?, ?> renderer, EntityModelSet models) {
        if (type == EntityType.WOLF) {
            PetGearModels.bakeCostumes(models);
            return new Collar(renderer, PetGearModels.WOLF_BAND, PetGearModels.WOLF_BELL, PetGearModels.WOLF_HARNESS);
        }
        if (type == EntityType.CAT) {
            PetGearModels.bakeCostumes(models);
            return new Collar(renderer, PetGearModels.CAT_BAND, PetGearModels.CAT_BELL, null);
        }
        if ((type == EntityType.HORSE || type == EntityType.DONKEY || type == EntityType.MULE)
                && renderer.getModel() instanceof HorseModel) {
            return new Tack((RenderLayerParent) renderer, models);
        }
        return null;
    }

    /**
     * When no winter costume is worn: draws the vanilla-surface Jingle Collar or Harness Bells overlay.
     * When a winter costume is worn: draws the 3D costume (with dye tint, emissive glow, springs, foil),
     * plus smart combined 3D outer Jingle Collar / Harness Bells and optional Christmas Lights wrap outside the costume.
     */
    public static final class Collar<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
        private final ResourceLocation band;
        private final ResourceLocation bell;
        @Nullable
        private final ResourceLocation harness;

        public Collar(RenderLayerParent<T, M> parent, ResourceLocation band, ResourceLocation bell, @Nullable ResourceLocation harness) {
            super(parent);
            this.band = band;
            this.bell = bell;
            this.harness = harness;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffers, int light, T entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) return;
            ItemStack gear = PetGear.get(entity);
            ItemStack costume = PetGear.getCostume(entity);

            if (costume.isEmpty()) {
                if (harness != null && gear.is(ModWearables.HARNESS_BELLS.get())) {
                    renderColoredCutoutModel(this.getParentModel(), this.harness, poseStack, buffers, light, entity, -1);
                    return;
                }
                if (!gear.is(ModWearables.JINGLE_COLLAR.get())) return;
                int color = FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(gear, 0xB3312C));
                renderColoredCutoutModel(this.getParentModel(), this.band, poseStack, buffers, light, entity, color);
                renderColoredCutoutModel(this.getParentModel(), this.bell, poseStack, buffers, light, entity, -1);
                return;
            }

            String id = BuiltInRegistries.ITEM.getKey(costume.getItem()).getPath();
            PetCostumeModel model = PetGearModels.costume(id);
            if (model == null) return;

            WearablePhysics.beginEntity(entity);
            poseForParent(model);
            WearablePhysics.apply(entity, id, model.springs(), partialTick);

            int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
            boolean baby = entity.isBaby();

            model.render(poseStack, buffers.getBuffer(RenderType.entityTranslucent(PetGearModels.costumeTexture(id))),
                    light, overlay, 0xFFFFFFFF, baby, true);

            int flags = model.spec.flags();
            if ((flags & PetCostumeMeshes.TINT) != 0) {
                int dye = FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(costume, 0xFFFFFF));
                model.render(poseStack, buffers.getBuffer(RenderType.entityTranslucent(PetGearModels.costumeTexture(id + "_tint"))),
                        light, overlay, dye, baby, true);
            }
            if ((flags & PetCostumeMeshes.GLOW) != 0) {
                model.render(poseStack, buffers.getBuffer(RenderType.eyes(PetGearModels.costumeTexture(id + "_glow"))),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, baby, true);
            }
            if (costume.hasFoil()) {
                model.render(poseStack, buffers.getBuffer(RenderType.armorEntityGlint()),
                        light, overlay, 0xFFFFFFFF, baby, true);
            }

            // Smart combined outer Jingle Collar or Harness Bells seated cleanly over the costume
            boolean isWolf = model.spec.species() == PetCostumeMeshes.Species.WOLF;
            if (gear.is(ModWearables.JINGLE_COLLAR.get())) {
                String collarId = isWolf ? "collar_over_dog" : "collar_over_cat";
                PetCostumeModel collarModel = PetGearModels.costume(collarId);
                if (collarModel != null) {
                    poseForParent(collarModel);
                    collarModel.scaleCollarRing(model.spec.collarScale());
                    int collarDye = FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(gear, 0xB3312C));
                    collarModel.render(poseStack, buffers.getBuffer(RenderType.entityTranslucent(PetGearModels.costumeTexture(collarId + "_tint"))),
                            light, overlay, collarDye, baby, true);
                    collarModel.render(poseStack, buffers.getBuffer(RenderType.entityTranslucent(PetGearModels.costumeTexture(collarId))),
                            light, overlay, 0xFFFFFFFF, baby, true);
                }
            } else if (isWolf && gear.is(ModWearables.HARNESS_BELLS.get())) {
                PetCostumeModel harnessModel = PetGearModels.costume("harness_over_dog");
                if (harnessModel != null) {
                    poseForParent(harnessModel);
                    harnessModel.scaleHarness(model.spec.harnessScale());
                    harnessModel.render(poseStack, buffers.getBuffer(RenderType.entityTranslucent(PetGearModels.costumeTexture("harness_over_dog"))),
                            light, overlay, 0xFFFFFFFF, baby, true);
                }
            }

            // Christmas Lights Wrap over the costumed pet
            if (Boolean.TRUE.equals(costume.get(ModDataComponents.LIGHT_STRUNG.get()))) {
                String wrapId = isWolf ? "light_wrap_dog" : "light_wrap_cat";
                PetCostumeModel wrapModel = PetGearModels.costume(wrapId);
                if (wrapModel != null) {
                    poseForParent(wrapModel);
                    wrapModel.render(poseStack, buffers.getBuffer(RenderType.entityTranslucent(PetGearModels.costumeTexture(wrapId))),
                            light, overlay, 0xFFFFFFFF, baby, false);
                    var glow = buffers.getBuffer(RenderType.eyes(PetGearModels.costumeTexture(wrapId + "_glow")));
                    float time = entity.level().getGameTime() + partialTick;
                    renderBulbs(poseStack, glow, wrapModel, costume.get(ModDataComponents.LIGHT_LINK.get()), time, baby);
                }
            }
        }

        private void poseForParent(PetCostumeModel model) {
            M parent = this.getParentModel();
            if (parent instanceof WolfModel<?> wolf) {
                model.poseWolf(wolf);
            } else if (parent instanceof OcelotModel<?> cat) {
                model.poseCat(cat);
            }
        }

        private static void renderBulbs(PoseStack ps, com.mojang.blaze3d.vertex.VertexConsumer glow,
                                        PetCostumeModel model, @Nullable UUID link, float time, boolean baby) {
            LightGroup group = link == null ? null : LightGroupsClient.get(link);
            for (int i = 0; i < model.bulbCount(); i++) {
                LightShow.BulbState b = group != null
                        ? LightShow.bulb(group.mode, group.palette(), group.speed, group.brightness / 100f, group.power, time, i)
                        : LightShow.bulb(LightMode.TWINKLE, CLASSIC, 5, 1f, true, time, i);
                int r = (int) (((b.rgb() >> 16) & 0xFF) * b.brightness());
                int g = (int) (((b.rgb() >> 8) & 0xFF) * b.brightness());
                int bl = (int) ((b.rgb() & 0xFF) * b.brightness());
                model.renderBulb(i, ps, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                        FastColor.ARGB32.color(255, r, g, bl), baby);
            }
        }
    }

    /** Antlers and a glowing red nose following the horse's head. */
    public static final class Tack<T extends AbstractHorse, M extends HorseModel<T>> extends RenderLayer<T, M> {
        private final ModelPart root;
        private final ModelPart headParts;

        public Tack(RenderLayerParent<T, M> parent, EntityModelSet models) {
            super(parent);
            this.root = models.bakeLayer(PetGearModels.TACK);
            this.headParts = this.root.getChild("head_parts");
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffers, int light, T entity, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (entity.isInvisible() || entity.isBaby()) return;
            if (!PetGear.get(entity).is(ModWearables.REINDEER_TACK.get())) return;
            this.headParts.copyFrom(((HorseModelAccessor) this.getParentModel()).christmassurvival$headParts());
            int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);
            this.root.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(PetGearModels.TACK_TEXTURE)), light, overlay);
            this.root.render(poseStack, buffers.getBuffer(RenderType.eyes(PetGearModels.TACK_GLOW)), light, OverlayTexture.NO_OVERLAY);
        }
    }
}
