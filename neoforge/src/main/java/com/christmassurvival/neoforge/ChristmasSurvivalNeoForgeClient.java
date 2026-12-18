package com.christmassurvival.neoforge;

import com.christmassurvival.ChristmasSurvival;
import com.christmassurvival.client.ChristmasTreeRenderer;
import com.christmassurvival.client.SniperGlintRenderer;
import com.christmassurvival.client.SnowloggedBlockEntityRenderer;
import com.christmassurvival.client.SnowyFoliageColor;
import com.christmassurvival.client.SnowyGrassColor;
import com.christmassurvival.client.WallLightsRenderer;
import com.christmassurvival.client.WinterAmbienceClient;
import com.christmassurvival.client.entity.EvilSnowmanModel;
import com.christmassurvival.client.entity.EvilSnowmanRenderer;
import com.christmassurvival.client.entity.KrampusModel;
import com.christmassurvival.client.entity.KrampusRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

public final class ChristmasSurvivalNeoForgeClient {
    private ChristmasSurvivalNeoForgeClient() {}

    @EventBusSubscriber(modid = ChristmasSurvival.MOD_ID, value = Dist.CLIENT)
    public static final class ModEvents {
        @SubscribeEvent
        public static void onRegisterParticles(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(ChristmasSurvivalNeoForge.BANYA_STEAM.get(), com.christmassurvival.client.particle.BanyaSteamParticle.Provider::new);
            event.registerSpriteSet(ChristmasSurvivalNeoForge.BANYA_SMOKE.get(), com.christmassurvival.client.particle.BanyaSteamParticle.SmokeProvider::new);
            event.registerSpriteSet(ChristmasSurvivalNeoForge.VENIK_LEAF.get(), com.christmassurvival.client.particle.VenikLeafParticle.Provider::new);
        }

        @SubscribeEvent
        public static void onRegisterKeys(net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) {
            event.register(com.christmassurvival.client.wearable.WearableKeys.OPEN_SACK);
            event.register(com.christmassurvival.client.sculpt.PaintPreview.OPEN_PALETTE);
            event.register(com.christmassurvival.client.config.ConfigScreenOpener.OPEN_CONFIG);
            event.register(com.christmassurvival.client.vehicle.VehicleKeys.BOOST);
            event.register(com.christmassurvival.client.vehicle.VehicleKeys.BRAKE);
            event.register(com.christmassurvival.client.vehicle.VehicleKeys.JUMP);
            event.register(com.christmassurvival.client.vehicle.VehicleKeys.DISMOUNT);
        }

        @SubscribeEvent
        public static void onRegisterMenuScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
            event.register(ChristmasSurvivalNeoForge.GIFT_PACKING_MENU.get(), com.christmassurvival.client.gift.GiftPackingScreen::new);
            event.register(ChristmasSurvivalNeoForge.PECH_MENU.get(), com.christmassurvival.client.PechScreen::new);
            event.register(ChristmasSurvivalNeoForge.ROD_TACKLE_MENU.get(), com.christmassurvival.client.fishing.RodTackleScreen::new);
            event.register(ChristmasSurvivalNeoForge.SCULPTING_MENU.get(), com.christmassurvival.client.sculpt.SculptingScreen::new);
            event.register(ChristmasSurvivalNeoForge.ADVENT_CALENDAR_MENU.get(), com.christmassurvival.client.AdventCalendarPackScreen::new);
        }

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            // Mods list -> Config opens the mod's settings screen
            net.neoforged.fml.ModList.get().getModContainerById(ChristmasSurvival.MOD_ID).ifPresent(container ->
                    container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                            (mod, parent) -> new com.christmassurvival.client.config.ModConfigScreen(parent)));
            com.christmassurvival.block.KamenkaBlockEntity.clientTicker = com.christmassurvival.client.thermal.KamenkaSteamFx::tick;
            com.christmassurvival.block.PechBlockEntity.clientTicker = com.christmassurvival.client.thermal.PechSmokeFx::tick;
            com.christmassurvival.vehicle.SledEntity.clientEffects = com.christmassurvival.client.vehicle.SledEffects.INSTANCE;
            event.enqueueWork(() -> {
                for (net.minecraft.world.item.Item vehicleItem : new net.minecraft.world.item.Item[]{ChristmasSurvivalNeoForge.SLED_ITEM.get(),
                        ChristmasSurvivalNeoForge.SLEIGH_ITEM.get(), ChristmasSurvivalNeoForge.CHEST_SLEIGH_ITEM.get(),
                        ChristmasSurvivalNeoForge.SANTA_SLEIGH_ITEM.get()}) {
                    net.minecraft.client.renderer.item.ItemProperties.register(vehicleItem, ChristmasSurvival.id("dyed"),
                            (stack, level, entity, seed) -> stack.has(net.minecraft.core.component.DataComponents.DYED_COLOR) ? 1f : 0f);
                }
                for (net.minecraft.world.item.Item giftBoxItem : new net.minecraft.world.item.Item[]{
                        ChristmasSurvivalNeoForge.PAPER_GIFT_BOX_ITEM.get(),
                        ChristmasSurvivalNeoForge.WOODEN_GIFT_BOX_ITEM.get(),
                        ChristmasSurvivalNeoForge.IRON_GIFT_BOX_ITEM.get(),
                        ChristmasSurvivalNeoForge.REINFORCED_GIFT_BOX_ITEM.get()}) {
                    net.minecraft.client.renderer.item.ItemProperties.register(giftBoxItem, ChristmasSurvival.id("wrap"),
                            (stack, level, entity, seed) -> (float) com.christmassurvival.gift.PlayerGiftBoxItem.getPayload(stack).wrapStyle().getIndex());
                }
                for (net.minecraft.world.item.Item sculptureItem : new net.minecraft.world.item.Item[]{
                        ChristmasSurvivalNeoForge.ICE_SCULPTURE_ITEM.get(),
                        ChristmasSurvivalNeoForge.SNOW_SCULPTURE_ITEM.get()}) {
                    net.minecraft.client.renderer.item.ItemProperties.register(sculptureItem, ChristmasSurvival.id("motif"),
                            (stack, level, entity, seed) -> com.christmassurvival.item.WinterSculptureItem.modelPredicate(stack));
                }
                net.minecraft.client.renderer.item.ItemProperties.register(
                        ChristmasSurvivalNeoForge.SPARKLER.get(), ChristmasSurvival.id("lit"),
                        (stack, level, entity, seed) -> com.christmassurvival.item.SparklerItem.isLit(stack) ? 1f : 0f);
                net.minecraft.client.renderer.item.ItemProperties.register(
                        ChristmasSurvivalNeoForge.HAND_WARMER.get(), ChristmasSurvival.id("warm"),
                        (stack, level, entity, seed) -> com.christmassurvival.item.HandWarmerItem.isWarm(stack) ? 1f : 0f);
                if (com.christmassurvival.platform.Services.PLATFORM.isModLoaded("accessories")) {
                    com.christmassurvival.compat.accessories.AccessoriesClientCompat.init();
                }
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.CHRISTMAS_STOCKING.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.FESTIVE_SAPLING.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.CHRISTMAS_WREATH.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.WALL_CHRISTMAS_GARLAND.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.WALL_CHRISTMAS_TINSEL.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.WALL_FESTIVE_BOWS.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.WALL_CHRISTMAS_BAUBLES.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.WALL_FESTIVE_ORNAMENTS.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.WALL_SOVIET_GLASS_ORNAMENTS.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.SNOWLOGGED_BLOCK.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.THIN_ICE.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.LAKE_ICE.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.ICICLE.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.GORKA_ICE.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.USHAT.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.BANYA_DOOR.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.GORKA_ICE_SLAB.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.GORKA_ICE_STAIRS.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.MILK_AND_COOKIES_PLATE.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PITKA.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.SAMOVAR.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_KARAVAI.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_KULICH.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_COZONAC.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_BANITSA.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_FRUITCAKE.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_BLINY.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_OLIVIER_SALAD.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_HERRING_UNDER_FUR_COAT.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_KUTIA.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_BORSCHT.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_KASHA.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_UZVAR.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_CLAY_POT.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_MUGS.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.ICE_HOLE.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.ICE_STOOL.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.ICE_TENT.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.ICE_TENT_PART.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.BIRD_FEEDER.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.ICE_LANTERN.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.FISH_TROPHY_PLAQUE.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_UKHA.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_CAVIAR_BLINY.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_COOKED_FISH.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_FISH_PIE.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_JELLIED_FISH.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_FISH_CUTLETS.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.WALL_CHRISTMAS_LIGHTS.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.CHRISTMAS_TREE.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.CHRISTMAS_TREE_PART.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.CARVED_ICE_LANTERN.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.ICE_SCULPTURE.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.SNOW_SCULPTURE.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.CARVED_ICE.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.CHOPPING_BLOCK.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.FIREWOOD_PILE.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.CLEMENTINE_SAPLING.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.CLEMENTINE_LEAVES.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.ICE_CELLAR_BOX.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.ICE_CELLAR_PART.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.GREENHOUSE_HEATER.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.BRASS_GRAMOPHONE.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.HOCKEY_GOAL.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.CURLING_HOUSE.get(), RenderType.cutout());
                com.christmassurvival.item.AuroraBrushItem.openPalette = com.christmassurvival.client.sculpt.PaintPreview::open;
                com.christmassurvival.item.RefereeWhistleItem.openScoreboardClient = () ->
                        net.minecraft.client.Minecraft.getInstance().setScreen(new com.christmassurvival.client.sports.SportsScoreboardScreen());
                com.christmassurvival.item.HockeyStickItem.onClientShotRelease = () ->
                        com.christmassurvival.client.sports.HockeyAnimation.triggerShotFollowThrough(true);
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.FESTIVE_MAILBOX.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.ADVENT_CALENDAR.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.MASLENITSA_EFFIGY.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_STROGANINA.get(), RenderType.cutout());
                ItemBlockRenderTypes.setRenderLayer(ChristmasSurvivalNeoForge.PLACED_KHOLODETS.get(), RenderType.cutout());
            });
        }

        @SubscribeEvent
        public static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
            event.register(
                    new SnowyFoliageColor(SnowyFoliageColor.LeafSpecies.EVERGREEN),
                    Blocks.SPRUCE_LEAVES
            );
            event.register(
                    new SnowyFoliageColor(SnowyFoliageColor.LeafSpecies.BIRCH),
                    Blocks.BIRCH_LEAVES
            );
            event.register(
                    new SnowyFoliageColor(SnowyFoliageColor.LeafSpecies.BIOME_FOLIAGE),
                    Blocks.OAK_LEAVES,
                    Blocks.JUNGLE_LEAVES,
                    Blocks.ACACIA_LEAVES,
                    Blocks.DARK_OAK_LEAVES,
                    Blocks.MANGROVE_LEAVES,
                    Blocks.VINE
            );
            event.register(
                    new SnowyGrassColor(SnowyGrassColor.GrassKind.GRASS_BLADE),
                    Blocks.SHORT_GRASS,
                    Blocks.TALL_GRASS,
                    Blocks.FERN,
                    Blocks.LARGE_FERN
            );
            event.register(
                    new SnowyGrassColor(SnowyGrassColor.GrassKind.GRASS_BLOCK),
                    Blocks.GRASS_BLOCK
            );
            event.register(
                    (state, level, pos, tintIndex) -> tintIndex == 0 && level != null && pos != null
                            ? net.minecraft.util.FastColor.ARGB32.opaque(com.christmassurvival.fishing.IceTentBlock.dyeColorAt(level, pos))
                            : -1,
                    ChristmasSurvivalNeoForge.ICE_TENT.get(), ChristmasSurvivalNeoForge.ICE_TENT_PART.get()
            );
        }

        @SubscribeEvent
        public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(EvilSnowmanModel.LAYER_LOCATION, EvilSnowmanModel::createBodyLayer);
            event.registerLayerDefinition(KrampusModel.LAYER_LOCATION, KrampusModel::createBodyLayer);
            event.registerLayerDefinition(com.christmassurvival.client.entity.DedMorozModel.LAYER_LOCATION,
                    com.christmassurvival.client.entity.DedMorozModel::createBodyLayer);
            event.registerLayerDefinition(com.christmassurvival.client.entity.SnegurochkaModel.LAYER_LOCATION,
                    com.christmassurvival.client.entity.SnegurochkaModel::createBodyLayer);
            event.registerLayerDefinition(com.christmassurvival.client.wildlife.BullfinchModel.LAYER_LOCATION,
                    com.christmassurvival.client.wildlife.BullfinchModel::createBodyLayer);
            event.registerLayerDefinition(com.christmassurvival.client.wildlife.WildReindeerModel.LAYER_LOCATION,
                    com.christmassurvival.client.wildlife.WildReindeerModel::createBodyLayer);
            event.registerLayerDefinition(com.christmassurvival.client.wildlife.HearthSpiritModel.LAYER_LOCATION,
                    com.christmassurvival.client.wildlife.HearthSpiritModel::createBodyLayer);
            event.registerLayerDefinition(com.christmassurvival.client.wildlife.NutcrackerModel.LAYER_LOCATION,
                    com.christmassurvival.client.wildlife.NutcrackerModel::createBodyLayer);
            event.registerLayerDefinition(com.christmassurvival.client.wildlife.BlizzWispModel.LAYER_LOCATION,
                    com.christmassurvival.client.wildlife.BlizzWispModel::createBodyLayer);
            event.registerLayerDefinition(com.christmassurvival.client.wildlife.FriendlySnowmanModel.LAYER_LOCATION,
                    com.christmassurvival.client.wildlife.FriendlySnowmanModel::createBodyLayer);
            event.registerLayerDefinition(com.christmassurvival.client.entity.WinterPeddlerModel.LAYER_LOCATION,
                    com.christmassurvival.client.entity.WinterPeddlerModel::createBodyLayer);
            event.registerLayerDefinition(com.christmassurvival.client.entity.VillagerWinterWardrobeLayer.LAYER_LOCATION,
                    com.christmassurvival.client.entity.VillagerWinterWardrobeLayer::createLayer);
            event.registerLayerDefinition(com.christmassurvival.client.vehicle.TroikaSleighModel.SLEIGH_LAYER,
                    com.christmassurvival.client.vehicle.TroikaMesh::createSleighLayer);
            event.registerLayerDefinition(com.christmassurvival.client.vehicle.TroikaSleighModel.DUGA_LAYER,
                    com.christmassurvival.client.vehicle.TroikaMesh::createDugaLayer);
            event.registerLayerDefinition(com.christmassurvival.client.vehicle.TroikaHorseModel.LAYER,
                    com.christmassurvival.client.vehicle.TroikaMesh::createHorseLayer);
            event.registerLayerDefinition(com.christmassurvival.client.vehicle.SledModel.LAYER, com.christmassurvival.client.vehicle.SledMesh::createLayer);
            event.registerLayerDefinition(com.christmassurvival.client.vehicle.SleighModel.LAYER, com.christmassurvival.client.vehicle.SleighMesh::createLayer);
            event.registerLayerDefinition(com.christmassurvival.client.vehicle.SleighModel.CHEST_LAYER, com.christmassurvival.client.vehicle.SleighMesh::createChestLayer);
            event.registerLayerDefinition(com.christmassurvival.client.vehicle.SantaSleighModel.LAYER, com.christmassurvival.client.vehicle.SantaSleighMesh::createSleighLayer);
            event.registerLayerDefinition(com.christmassurvival.client.vehicle.ReindeerModel.LAYER, com.christmassurvival.client.vehicle.SantaSleighMesh::createReindeerLayer);
            event.registerLayerDefinition(com.christmassurvival.client.vehicle.LedyankaModel.LAYER, com.christmassurvival.client.vehicle.LedyankaMesh::createLayer);
            com.christmassurvival.client.wearable.WearableModels.registerLayers(event::registerLayerDefinition);
        }

        @SubscribeEvent
        public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
            var models = event.getEntityModels();
            for (net.minecraft.client.resources.PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> renderer) {
                    addWearables(renderer, models);
                }
            }
            if (event.getRenderer(net.minecraft.world.entity.EntityType.ARMOR_STAND) instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> renderer) {
                addWearables(renderer, models);
            }
            for (var type : java.util.List.of(net.minecraft.world.entity.EntityType.WOLF, net.minecraft.world.entity.EntityType.CAT,
                    net.minecraft.world.entity.EntityType.HORSE, net.minecraft.world.entity.EntityType.DONKEY,
                    net.minecraft.world.entity.EntityType.MULE)) {
                if (event.getRenderer(type) instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> renderer) {
                    var layer = com.christmassurvival.client.wearable.PetGearLayers.layerFor(type, renderer, models);
                    if (layer != null) ((net.minecraft.client.renderer.entity.LivingEntityRenderer) renderer).addLayer(layer);
                }
            }
            if (event.getRenderer(net.minecraft.world.entity.EntityType.VILLAGER) instanceof net.minecraft.client.renderer.entity.VillagerRenderer vr) {
                vr.addLayer(new com.christmassurvival.client.entity.VillagerWinterWardrobeLayer(vr, models));
            }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static void addWearables(net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> renderer,
                                         net.minecraft.client.model.geom.EntityModelSet models) {
            var layer = com.christmassurvival.client.wearable.WearableClient.layerFor(renderer, models);
            if (layer != null) ((net.minecraft.client.renderer.entity.LivingEntityRenderer) renderer).addLayer(layer);
        }

        @SubscribeEvent
        public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
            event.register(com.christmassurvival.item.AuroraBrushItem::itemColor, ChristmasSurvivalNeoForge.AURORA_BRUSH.get());
            event.register(com.christmassurvival.client.wearable.WearableClient::itemColor,
                    com.christmassurvival.client.wearable.WearableClient.dyeableItems());
            event.register(com.christmassurvival.client.wearable.WearableClient::itemColor, ChristmasSurvivalNeoForge.SLED_ITEM.get(),
                    ChristmasSurvivalNeoForge.SLEIGH_ITEM.get(), ChristmasSurvivalNeoForge.CHEST_SLEIGH_ITEM.get(),
                    ChristmasSurvivalNeoForge.SANTA_SLEIGH_ITEM.get());
            event.register(
                    (stack, tintIndex) -> tintIndex == 0
                            ? net.minecraft.util.FastColor.ARGB32.opaque(net.minecraft.world.item.component.DyedItemColor.getOrDefault(
                                    stack, com.christmassurvival.fishing.IceTentBlockEntity.DEFAULT_COLOR))
                            : -1,
                    ChristmasSurvivalNeoForge.ICE_FISHING_TENT.get()
            );
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.CHRISTMAS_TREE_BE.get(), NeoForgeChristmasTreeRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.PECH_BE.get(), com.christmassurvival.client.PechRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.THERMOMETER_BE.get(), com.christmassurvival.client.ThermometerRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.WALL_LIGHTS_BE.get(), WallLightsRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.SNOWLOGGED_BE.get(), SnowloggedBlockEntityRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.HANGING_DECOR_BE.get(), com.christmassurvival.client.garland.HangingDecorRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.MUG_CLUSTER_BE.get(), com.christmassurvival.client.MugClusterRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.ICE_HOLE_BE.get(), com.christmassurvival.client.fishing.IceHoleRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.ICE_TENT_BE.get(), NeoForgeIceTentRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.FISH_TROPHY_PLAQUE_BE.get(), com.christmassurvival.client.fishing.FishTrophyPlaqueRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.PLACED_COOKED_FISH_BE.get(), com.christmassurvival.client.fishing.PlacedCookedFishRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.CARVED_VOXEL_BE.get(), com.christmassurvival.client.sculpt.CarvedVoxelRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.PRESET_SCULPTURE_BE.get(), com.christmassurvival.client.sculpt.PresetSculptureRenderer::new);
            event.registerBlockEntityRenderer(ChristmasSurvivalNeoForge.CHOPPING_BLOCK_BE.get(), com.christmassurvival.client.sculpt.ChoppingBlockRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.EVIL_SNOWMAN.get(), EvilSnowmanRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.EVIL_SNOWBALL.get(), ThrownItemRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.THROWN_FRUITCAKE.get(), ThrownItemRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.KRAMPUS.get(), KrampusRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.DED_MOROZ.get(), com.christmassurvival.client.entity.DedMorozRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.SNEGUROCHKA.get(), com.christmassurvival.client.entity.SnegurochkaRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.BULLFINCH.get(), com.christmassurvival.client.wildlife.BullfinchRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.REINDEER.get(), com.christmassurvival.client.wildlife.WildReindeerRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.DOMOVOI.get(), com.christmassurvival.client.wildlife.HearthSpiritRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.BANNIK.get(), com.christmassurvival.client.wildlife.HearthSpiritRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.NUTCRACKER.get(), com.christmassurvival.client.wildlife.NutcrackerRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.BLIZZ_WISP.get(), com.christmassurvival.client.wildlife.BlizzWispRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.FRIENDLY_SNOWMAN.get(), com.christmassurvival.client.wildlife.FriendlySnowmanRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.WINTER_PEDDLER.get(), com.christmassurvival.client.entity.WinterPeddlerRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.SKY_LANTERN.get(), com.christmassurvival.client.SkyLanternRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.HOCKEY_PUCK.get(), com.christmassurvival.client.IceSportsRenderers.PuckRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.CURLING_STONE.get(), com.christmassurvival.client.IceSportsRenderers.CurlingStoneRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.MOROZ_TROIKA.get(), com.christmassurvival.client.vehicle.MorozTroikaRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.SLED.get(), com.christmassurvival.client.vehicle.SledRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.SLEIGH.get(), context -> new com.christmassurvival.client.vehicle.SleighRenderer<>(context, false));
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.CHEST_SLEIGH.get(), context -> new com.christmassurvival.client.vehicle.SleighRenderer<>(context, true));
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.SANTA_SLEIGH.get(), com.christmassurvival.client.vehicle.SantaSleighRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.LEDYANKA.get(), com.christmassurvival.client.vehicle.LedyankaRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.SEAT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
            event.registerEntityRenderer(ChristmasSurvivalNeoForge.TROIKA.get(), com.christmassurvival.client.vehicle.TroikaSleighRenderer::new);
        }
    }

    @EventBusSubscriber(modid = ChristmasSurvival.MOD_ID, value = Dist.CLIENT)
    public static final class GameEvents {
        @SubscribeEvent
        public static void onRenderLevelStage(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
                com.christmassurvival.client.garland.HangingGarlandRenderer.renderOpaque(
                        event.getPoseStack(), event.getCamera(),
                        net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource(),
                        event.getPartialTick().getGameTimeDeltaPartialTick(false));
                com.christmassurvival.client.wearable.SkiAnimation.renderFirstPersonSkis(
                        event.getPoseStack(), event.getCamera(),
                        net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource(),
                        event.getPartialTick().getGameTimeDeltaPartialTick(false));
            } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
                SniperGlintRenderer.render(event.getPoseStack(), event.getCamera());
                com.christmassurvival.client.wearable.WearableClientEffects.renderThinIceOutlines(event.getPoseStack(), event.getCamera());
                com.christmassurvival.client.vehicle.TrackRenderer.render(event.getPoseStack(), event.getCamera());
                com.christmassurvival.client.vehicle.SkySantaRenderer.render(event.getPoseStack(), event.getCamera(),
                        event.getPartialTick().getGameTimeDeltaPartialTick(false));
                com.christmassurvival.client.thermal.IceCrystalEntityRenderer.render(
                        event.getPoseStack(), event.getCamera(),
                        net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource(),
                        event.getPartialTick().getGameTimeDeltaPartialTick(false));
                com.christmassurvival.client.garland.HangingGarlandRenderer.renderTranslucent(
                        event.getPoseStack(), event.getCamera(),
                        net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource(),
                        event.getPartialTick().getGameTimeDeltaPartialTick(false));
                com.christmassurvival.client.thermal.GlassFog.render(event.getPoseStack(), event.getCamera(),
                        net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource());
                com.christmassurvival.client.thermal.WindowFrost.render(event.getPoseStack(), event.getCamera(),
                        net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource());
            }
        }

        @SubscribeEvent
        public static void onRegisterClientCommands(net.neoforged.neoforge.client.event.RegisterClientCommandsEvent event) {
            event.getDispatcher().register(net.minecraft.commands.Commands.literal("christmasconfig").executes(ctx -> {
                com.christmassurvival.client.config.ConfigScreenOpener.requestOpen();
                return 1;
            }));
        }

        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            WinterAmbienceClient.onClientTick();
            com.christmassurvival.client.config.ConfigScreenOpener.onClientTick();
            com.christmassurvival.client.wearable.WearableKeys.onClientTick();
            com.christmassurvival.client.sculpt.PaintPreview.onClientTick();
            com.christmassurvival.client.vehicle.TrackRenderer.onClientTick();
            com.christmassurvival.client.garland.ClientGarlandState.onClientTick(net.minecraft.client.Minecraft.getInstance());
            com.christmassurvival.client.thermal.ClientThermalState.onClientTick();
            com.christmassurvival.client.thermal.ClientBanyaState.onClientTick();
            com.christmassurvival.client.thermal.WindowFrost.onClientTick();
            com.christmassurvival.client.fishing.ClientIceFishingState.onClientTick();
        }

        /** Breathe a peephole into a frosted window (client only, cosmetic). */
        @SubscribeEvent
        public static void onRightClickBlock(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
            if (!event.getLevel().isClientSide() || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND
                    || !event.getEntity().getMainHandItem().isEmpty() || event.getEntity().isSpectator()) return;
            if (com.christmassurvival.client.thermal.WindowFrost.breathe(event.getLevel(), event.getEntity(), event.getHitVec())) {
                event.setCanceled(true);
                event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
            }
        }

        @SubscribeEvent
        public static void onClientDisconnect(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
            com.christmassurvival.client.thermal.ClientThermalState.clear();
            com.christmassurvival.client.thermal.ClientBanyaState.clear();
            com.christmassurvival.lights.LightShowOverride.clearClient();
            com.christmassurvival.client.GramophoneSoundInstance.clearAll();
            com.christmassurvival.client.fishing.ClientIceFishingState.clear();
            com.christmassurvival.client.sports.ClientSportsState.reset();
        }

        @SubscribeEvent
        public static void onRenderGui(net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) {
            com.christmassurvival.client.wearable.WearableHud.render(event.getGuiGraphics());
            com.christmassurvival.client.thermal.ThermalHudRenderer.render(event.getGuiGraphics());
            com.christmassurvival.client.thermal.BanyaHud.render(event.getGuiGraphics());
            com.christmassurvival.client.fishing.IceFishingHud.render(event.getGuiGraphics());
            com.christmassurvival.client.sports.SportsHudOverlay.render(event.getGuiGraphics());
            com.christmassurvival.client.sculpt.PaintPreview.hud(event.getGuiGraphics());
        }
    }
}
