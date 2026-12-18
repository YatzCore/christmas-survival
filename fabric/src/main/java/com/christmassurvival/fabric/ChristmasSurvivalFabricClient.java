package com.christmassurvival.fabric;

import com.christmassurvival.client.ChristmasTreeRenderer;
import com.christmassurvival.client.ClientPacketHandlers;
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
import com.christmassurvival.network.SniperGlintPayload;
import com.christmassurvival.network.SyncLedgerPayload;
import com.christmassurvival.network.SyncSeasonStatePayload;
import com.christmassurvival.network.SyncTreeGuiPayload;
import com.christmassurvival.registry.ModBlockEntities;
import com.christmassurvival.registry.ModBlocks;
import com.christmassurvival.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.level.block.Blocks;

public class ChristmasSurvivalFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        com.christmassurvival.block.KamenkaBlockEntity.clientTicker = com.christmassurvival.client.thermal.KamenkaSteamFx::tick;
        com.christmassurvival.block.PechBlockEntity.clientTicker = com.christmassurvival.client.thermal.PechSmokeFx::tick;
        if (com.christmassurvival.platform.Services.PLATFORM.isModLoaded("accessories")) {
            com.christmassurvival.compat.accessories.AccessoriesClientCompat.init();
        }
        ClientPlayNetworking.registerGlobalReceiver(SniperGlintPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSniperGlint(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncKarmaTiersPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncKarmaTiers(payload));
        ClientPlayNetworking.registerGlobalReceiver(SyncLedgerPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncLedger(payload));
        ClientPlayNetworking.registerGlobalReceiver(SyncTreeGuiPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncTreeGui(payload));
        ClientPlayNetworking.registerGlobalReceiver(SyncSeasonStatePayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncSeasonState(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncBanyaPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncBanya(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncThermalStatePayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncThermalState(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncAirTempPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncAirTemp(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncFrozenMobPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncFrozenMob(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncLightGroupsPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncLightGroups(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.LightPasswordPromptPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleLightPasswordPrompt(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.OpenLightControllerPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleOpenLightController(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncGarlandSpansPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncGarlandSpans(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncPendingAnchorPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncPendingAnchor(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.YolkaShowPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleYolkaShow(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncIceFishingPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncIceFishing(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncMusicShowPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncMusicShow(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncAdventCalendarPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncAdventCalendar(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncCelebrationPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncCelebration(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.christmassurvival.network.SyncSportsMatchPayload.TYPE,
                (payload, context) -> ClientPacketHandlers.handleSyncSportsMatch(payload));
        com.christmassurvival.item.AuroraBrushItem.openPalette = com.christmassurvival.client.sculpt.PaintPreview::open;
        com.christmassurvival.item.RefereeWhistleItem.openScoreboardClient = () ->
                net.minecraft.client.Minecraft.getInstance().setScreen(new com.christmassurvival.client.sports.SportsScoreboardScreen());
        com.christmassurvival.item.HockeyStickItem.onClientShotRelease = () ->
                com.christmassurvival.client.sports.HockeyAnimation.triggerShotFollowThrough(true);

        ClientTickEvents.END_CLIENT_TICK.register(client -> WinterAmbienceClient.onClientTick());
        ClientTickEvents.END_CLIENT_TICK.register(client -> com.christmassurvival.client.vehicle.TrackRenderer.onClientTick());
        ClientTickEvents.END_CLIENT_TICK.register(com.christmassurvival.client.garland.ClientGarlandState::onClientTick);
        ClientTickEvents.END_CLIENT_TICK.register(client -> com.christmassurvival.client.thermal.ClientThermalState.onClientTick());
        ClientTickEvents.END_CLIENT_TICK.register(client -> com.christmassurvival.client.thermal.ClientBanyaState.onClientTick());
        ClientTickEvents.END_CLIENT_TICK.register(client -> com.christmassurvival.client.thermal.WindowFrost.onClientTick());
        ClientTickEvents.END_CLIENT_TICK.register(client -> com.christmassurvival.client.fishing.ClientIceFishingState.onClientTick());
        // Breathe a peephole into a frosted window (client only, cosmetic)
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) ->
                world.isClientSide() && hand == net.minecraft.world.InteractionHand.MAIN_HAND && player.getMainHandItem().isEmpty()
                        && !player.isSpectator() && com.christmassurvival.client.thermal.WindowFrost.breathe(world, player, hit)
                        ? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.PASS);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            com.christmassurvival.client.thermal.ClientThermalState.clear();
            com.christmassurvival.client.thermal.ClientBanyaState.clear();
            com.christmassurvival.lights.LightShowOverride.clearClient();
            com.christmassurvival.client.GramophoneSoundInstance.clearAll();
            com.christmassurvival.client.fishing.ClientIceFishingState.clear();
            com.christmassurvival.client.sports.ClientSportsState.reset();
        });
        net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(com.christmassurvival.client.wearable.WearableKeys.OPEN_SACK);
        net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(com.christmassurvival.client.sculpt.PaintPreview.OPEN_PALETTE);
        net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(com.christmassurvival.client.vehicle.VehicleKeys.BOOST);
        net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(com.christmassurvival.client.vehicle.VehicleKeys.BRAKE);
        net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(com.christmassurvival.client.vehicle.VehicleKeys.JUMP);
        net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(com.christmassurvival.client.vehicle.VehicleKeys.DISMOUNT);
        ClientTickEvents.END_CLIENT_TICK.register(client -> com.christmassurvival.client.wearable.WearableKeys.onClientTick());
        ClientTickEvents.END_CLIENT_TICK.register(client -> com.christmassurvival.client.sculpt.PaintPreview.onClientTick());
        // Settings screen: key (default O) and the client command /christmasconfig
        net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(com.christmassurvival.client.config.ConfigScreenOpener.OPEN_CONFIG);
        ClientTickEvents.END_CLIENT_TICK.register(client -> com.christmassurvival.client.config.ConfigScreenOpener.onClientTick());
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("christmasconfig")
                        .executes(ctx -> {
                            com.christmassurvival.client.config.ConfigScreenOpener.requestOpen();
                            return 1;
                        })));
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((graphics, delta) -> {
            com.christmassurvival.client.wearable.WearableHud.render(graphics);
            com.christmassurvival.client.thermal.ThermalHudRenderer.render(graphics);
            com.christmassurvival.client.thermal.BanyaHud.render(graphics);
            com.christmassurvival.client.fishing.IceFishingHud.render(graphics);
            com.christmassurvival.client.sports.SportsHudOverlay.render(graphics);
            com.christmassurvival.client.sculpt.PaintPreview.hud(graphics);
        });

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CHRISTMAS_STOCKING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.FESTIVE_SAPLING.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CHRISTMAS_WREATH.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.WALL_CHRISTMAS_GARLAND.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.WALL_CHRISTMAS_TINSEL.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.WALL_FESTIVE_BOWS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.WALL_CHRISTMAS_BAUBLES.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.WALL_FESTIVE_ORNAMENTS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.WALL_SOVIET_GLASS_ORNAMENTS.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.SNOWLOGGED_BLOCK.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.BANYA_DOOR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.THERMOMETER.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.THIN_ICE.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.LAKE_ICE.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.ICICLE.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.GORKA_ICE.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.GORKA_ICE_SLAB.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.GORKA_ICE_STAIRS.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.MILK_AND_COOKIES_PLATE.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.PITKA.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.SAMOVAR.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(),
                ModBlocks.PLACED_KARAVAI.get(), ModBlocks.PLACED_KULICH.get(), ModBlocks.PLACED_COZONAC.get(),
                ModBlocks.PLACED_BANITSA.get(), ModBlocks.PLACED_FRUITCAKE.get(), ModBlocks.PLACED_BLINY.get(),
                ModBlocks.PLACED_OLIVIER_SALAD.get(), ModBlocks.PLACED_HERRING_UNDER_FUR_COAT.get(), ModBlocks.PLACED_KUTIA.get(),
                ModBlocks.PLACED_BORSCHT.get(), ModBlocks.PLACED_KASHA.get(), ModBlocks.PLACED_UZVAR.get(),
                ModBlocks.PLACED_CLAY_POT.get(), ModBlocks.PLACED_MUGS.get(),
                ModBlocks.ICE_STOOL.get(), ModBlocks.ICE_TENT.get(), ModBlocks.ICE_TENT_PART.get(),
                ModBlocks.FISH_TROPHY_PLAQUE.get(), ModBlocks.PLACED_UKHA.get(), ModBlocks.PLACED_CAVIAR_BLINY.get(),
                ModBlocks.PLACED_COOKED_FISH.get(), ModBlocks.PLACED_FISH_PIE.get(),
                ModBlocks.PLACED_JELLIED_FISH.get(), ModBlocks.PLACED_FISH_CUTLETS.get(),
                ModBlocks.BIRD_FEEDER.get(), ModBlocks.ICE_LANTERN.get(),
                ModBlocks.SNOW_SCULPTURE.get(),
                ModBlocks.CHOPPING_BLOCK.get(), ModBlocks.FIREWOOD_PILE.get(),
                ModBlocks.CLEMENTINE_SAPLING.get(), ModBlocks.CLEMENTINE_LEAVES.get(),
                ModBlocks.ICE_CELLAR_BOX.get(), ModBlocks.ICE_CELLAR_PART.get(), ModBlocks.GREENHOUSE_HEATER.get(),
                ModBlocks.BRASS_GRAMOPHONE.get(), ModBlocks.HOCKEY_GOAL.get(), ModBlocks.CURLING_HOUSE.get(), ModBlocks.FESTIVE_MAILBOX.get(),
                ModBlocks.ADVENT_CALENDAR.get(), ModBlocks.MASLENITSA_EFFIGY.get(),
                ModBlocks.PLACED_STROGANINA.get(), ModBlocks.PLACED_KHOLODETS.get());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.ICE_HOLE.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CARVED_ICE_LANTERN.get(), RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.ICE_SCULPTURE.get(), RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CARVED_ICE.get(), RenderType.translucent());
        // Invisible shader-light probes (transparent texels must be cut out)
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ModBlocks.WALL_CHRISTMAS_LIGHTS.get(), ModBlocks.CHRISTMAS_TREE.get(), ModBlocks.CHRISTMAS_TREE_PART.get(), ModBlocks.GARLAND_LIGHT_NODE.get());

        // Realistic snowy & frosted leaf variants (100% compatible with Vanilla & Sodium 0.8.14)
        ColorProviderRegistry.BLOCK.register(
                new SnowyFoliageColor(SnowyFoliageColor.LeafSpecies.EVERGREEN),
                Blocks.SPRUCE_LEAVES
        );
        ColorProviderRegistry.BLOCK.register(
                new SnowyFoliageColor(SnowyFoliageColor.LeafSpecies.BIRCH),
                Blocks.BIRCH_LEAVES
        );
        ColorProviderRegistry.BLOCK.register(
                new SnowyFoliageColor(SnowyFoliageColor.LeafSpecies.BIOME_FOLIAGE),
                Blocks.OAK_LEAVES,
                Blocks.JUNGLE_LEAVES,
                Blocks.ACACIA_LEAVES,
                Blocks.DARK_OAK_LEAVES,
                Blocks.MANGROVE_LEAVES,
                Blocks.VINE
        );
        ColorProviderRegistry.BLOCK.register(
                new SnowyGrassColor(SnowyGrassColor.GrassKind.GRASS_BLADE),
                Blocks.SHORT_GRASS,
                Blocks.TALL_GRASS,
                Blocks.FERN,
                Blocks.LARGE_FERN
        );
        ColorProviderRegistry.BLOCK.register(
                new SnowyGrassColor(SnowyGrassColor.GrassKind.GRASS_BLOCK),
                Blocks.GRASS_BLOCK
        );

        ColorProviderRegistry.BLOCK.register(
                (state, level, pos, tintIndex) -> tintIndex == 0 && level != null && pos != null
                        ? net.minecraft.util.FastColor.ARGB32.opaque(com.christmassurvival.fishing.IceTentBlock.dyeColorAt(level, pos))
                        : -1,
                ModBlocks.ICE_TENT.get(), ModBlocks.ICE_TENT_PART.get()
        );
        ColorProviderRegistry.ITEM.register(com.christmassurvival.item.AuroraBrushItem::itemColor, com.christmassurvival.registry.ModItems.AURORA_BRUSH.get());
        ColorProviderRegistry.ITEM.register(
                (stack, tintIndex) -> tintIndex == 0
                        ? net.minecraft.util.FastColor.ARGB32.opaque(net.minecraft.world.item.component.DyedItemColor.getOrDefault(
                                stack, com.christmassurvival.fishing.IceTentBlockEntity.DEFAULT_COLOR))
                        : -1,
                com.christmassurvival.registry.ModItems.ICE_FISHING_TENT.get()
        );

        BlockEntityRenderers.register(ModBlockEntities.CHRISTMAS_TREE.get(), ChristmasTreeRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.PECH.get(), com.christmassurvival.client.PechRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.THERMOMETER.get(), com.christmassurvival.client.ThermometerRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.WALL_LIGHTS.get(), WallLightsRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.SNOWLOGGED.get(), SnowloggedBlockEntityRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.HANGING_DECOR.get(), com.christmassurvival.client.garland.HangingDecorRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.MUG_CLUSTER.get(), com.christmassurvival.client.MugClusterRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.ICE_HOLE.get(), com.christmassurvival.client.fishing.IceHoleRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.ICE_TENT.get(), com.christmassurvival.client.fishing.IceTentRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.FISH_TROPHY_PLAQUE.get(), com.christmassurvival.client.fishing.FishTrophyPlaqueRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.PLACED_COOKED_FISH.get(), com.christmassurvival.client.fishing.PlacedCookedFishRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.CARVED_VOXEL.get(), com.christmassurvival.client.sculpt.CarvedVoxelRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.PRESET_SCULPTURE.get(), com.christmassurvival.client.sculpt.PresetSculptureRenderer::new);
        BlockEntityRenderers.register(ModBlockEntities.CHOPPING_BLOCK.get(), com.christmassurvival.client.sculpt.ChoppingBlockRenderer::new);

        EntityModelLayerRegistry.registerModelLayer(EvilSnowmanModel.LAYER_LOCATION, EvilSnowmanModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(KrampusModel.LAYER_LOCATION, KrampusModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.entity.DedMorozModel.LAYER_LOCATION,
                com.christmassurvival.client.entity.DedMorozModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.entity.SnegurochkaModel.LAYER_LOCATION,
                com.christmassurvival.client.entity.SnegurochkaModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.wildlife.BullfinchModel.LAYER_LOCATION,
                com.christmassurvival.client.wildlife.BullfinchModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.wildlife.WildReindeerModel.LAYER_LOCATION,
                com.christmassurvival.client.wildlife.WildReindeerModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.wildlife.HearthSpiritModel.LAYER_LOCATION,
                com.christmassurvival.client.wildlife.HearthSpiritModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.wildlife.NutcrackerModel.LAYER_LOCATION,
                com.christmassurvival.client.wildlife.NutcrackerModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.wildlife.BlizzWispModel.LAYER_LOCATION,
                com.christmassurvival.client.wildlife.BlizzWispModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.wildlife.FriendlySnowmanModel.LAYER_LOCATION,
                com.christmassurvival.client.wildlife.FriendlySnowmanModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.entity.WinterPeddlerModel.LAYER_LOCATION,
                com.christmassurvival.client.entity.WinterPeddlerModel::createBodyLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.entity.VillagerWinterWardrobeLayer.LAYER_LOCATION,
                com.christmassurvival.client.entity.VillagerWinterWardrobeLayer::createLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.vehicle.TroikaSleighModel.SLEIGH_LAYER,
                com.christmassurvival.client.vehicle.TroikaMesh::createSleighLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.vehicle.TroikaSleighModel.DUGA_LAYER,
                com.christmassurvival.client.vehicle.TroikaMesh::createDugaLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.vehicle.TroikaHorseModel.LAYER,
                com.christmassurvival.client.vehicle.TroikaMesh::createHorseLayer);

        // Festive wearables: 3D worn models on players and armor stands, dyed icons
        com.christmassurvival.client.wearable.WearableModels.registerLayers((loc, def) ->
                EntityModelLayerRegistry.registerModelLayer(loc, def::get));
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
                (entityType, renderer, helper, context) -> {
                    if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer
                            || entityType == net.minecraft.world.entity.EntityType.ARMOR_STAND) {
                        var layer = com.christmassurvival.client.wearable.WearableClient.layerFor(renderer, context.getModelSet());
                        if (layer != null) helper.register(castLayer(layer));
                    }
                    var petLayer = com.christmassurvival.client.wearable.PetGearLayers.layerFor(entityType, renderer, context.getModelSet());
                    if (petLayer != null) helper.register(castLayer(petLayer));
                    if (renderer instanceof net.minecraft.client.renderer.entity.VillagerRenderer vr) {
                        helper.register(castLayer(new com.christmassurvival.client.entity.VillagerWinterWardrobeLayer(vr, context.getModelSet())));
                    }
                });
        ColorProviderRegistry.ITEM.register(com.christmassurvival.client.wearable.WearableClient::itemColor,
                com.christmassurvival.client.wearable.WearableClient.dyeableItems());

        EntityRendererRegistry.register(ModEntities.EVIL_SNOWMAN.get(), EvilSnowmanRenderer::new);
        EntityRendererRegistry.register(ModEntities.EVIL_SNOWBALL.get(), ThrownItemRenderer::new);
        EntityRendererRegistry.register(ModEntities.THROWN_FRUITCAKE.get(), ThrownItemRenderer::new);
        EntityRendererRegistry.register(ModEntities.KRAMPUS.get(), KrampusRenderer::new);
        EntityRendererRegistry.register(ModEntities.DED_MOROZ.get(), com.christmassurvival.client.entity.DedMorozRenderer::new);
        EntityRendererRegistry.register(ModEntities.SNEGUROCHKA.get(), com.christmassurvival.client.entity.SnegurochkaRenderer::new);
        EntityRendererRegistry.register(ModEntities.BULLFINCH.get(), com.christmassurvival.client.wildlife.BullfinchRenderer::new);
        EntityRendererRegistry.register(ModEntities.REINDEER.get(), com.christmassurvival.client.wildlife.WildReindeerRenderer::new);
        EntityRendererRegistry.register(ModEntities.DOMOVOI.get(), com.christmassurvival.client.wildlife.HearthSpiritRenderer::new);
        EntityRendererRegistry.register(ModEntities.BANNIK.get(), com.christmassurvival.client.wildlife.HearthSpiritRenderer::new);
        EntityRendererRegistry.register(ModEntities.NUTCRACKER.get(), com.christmassurvival.client.wildlife.NutcrackerRenderer::new);
        EntityRendererRegistry.register(ModEntities.BLIZZ_WISP.get(), com.christmassurvival.client.wildlife.BlizzWispRenderer::new);
        EntityRendererRegistry.register(ModEntities.FRIENDLY_SNOWMAN.get(), com.christmassurvival.client.wildlife.FriendlySnowmanRenderer::new);
        EntityRendererRegistry.register(ModEntities.WINTER_PEDDLER.get(), com.christmassurvival.client.entity.WinterPeddlerRenderer::new);
        EntityRendererRegistry.register(ModEntities.SKY_LANTERN.get(), com.christmassurvival.client.SkyLanternRenderer::new);
        EntityRendererRegistry.register(ModEntities.HOCKEY_PUCK.get(), com.christmassurvival.client.IceSportsRenderers.PuckRenderer::new);
        EntityRendererRegistry.register(ModEntities.CURLING_STONE.get(), com.christmassurvival.client.IceSportsRenderers.CurlingStoneRenderer::new);
        EntityRendererRegistry.register(ModEntities.SEAT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry.getInstance().register(
                com.christmassurvival.registry.ModParticles.BANYA_STEAM.get(), com.christmassurvival.client.particle.BanyaSteamParticle.Provider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry.getInstance().register(
                com.christmassurvival.registry.ModParticles.BANYA_SMOKE.get(), com.christmassurvival.client.particle.BanyaSteamParticle.SmokeProvider::new);
        net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry.getInstance().register(
                com.christmassurvival.registry.ModParticles.VENIK_LEAF.get(), com.christmassurvival.client.particle.VenikLeafParticle.Provider::new);
        EntityRendererRegistry.register(ModEntities.MOROZ_TROIKA.get(), com.christmassurvival.client.vehicle.MorozTroikaRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.vehicle.SledModel.LAYER, com.christmassurvival.client.vehicle.SledMesh::createLayer);
        EntityRendererRegistry.register(com.christmassurvival.vehicle.ModVehicles.SLED.get(), com.christmassurvival.client.vehicle.SledRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.vehicle.SleighModel.LAYER, com.christmassurvival.client.vehicle.SleighMesh::createLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.vehicle.SleighModel.CHEST_LAYER, com.christmassurvival.client.vehicle.SleighMesh::createChestLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.vehicle.SantaSleighModel.LAYER, com.christmassurvival.client.vehicle.SantaSleighMesh::createSleighLayer);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.vehicle.ReindeerModel.LAYER, com.christmassurvival.client.vehicle.SantaSleighMesh::createReindeerLayer);
        EntityRendererRegistry.register(com.christmassurvival.vehicle.ModVehicles.SLEIGH.get(), context -> new com.christmassurvival.client.vehicle.SleighRenderer<>(context, false));
        EntityRendererRegistry.register(com.christmassurvival.vehicle.ModVehicles.CHEST_SLEIGH.get(), context -> new com.christmassurvival.client.vehicle.SleighRenderer<>(context, true));
        EntityRendererRegistry.register(com.christmassurvival.vehicle.ModVehicles.SANTA_SLEIGH.get(), com.christmassurvival.client.vehicle.SantaSleighRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(com.christmassurvival.client.vehicle.LedyankaModel.LAYER, com.christmassurvival.client.vehicle.LedyankaMesh::createLayer);
        EntityRendererRegistry.register(com.christmassurvival.vehicle.ModVehicles.LEDYANKA.get(), com.christmassurvival.client.vehicle.LedyankaRenderer::new);
        EntityRendererRegistry.register(com.christmassurvival.vehicle.ModVehicles.TROIKA.get(), com.christmassurvival.client.vehicle.TroikaSleighRenderer::new);
        com.christmassurvival.vehicle.SledEntity.clientEffects = com.christmassurvival.client.vehicle.SledEffects.INSTANCE;
        ColorProviderRegistry.ITEM.register(com.christmassurvival.client.wearable.WearableClient::itemColor, com.christmassurvival.vehicle.ModVehicles.SLED_ITEM.get(),
                com.christmassurvival.vehicle.ModVehicles.SLEIGH_ITEM.get(), com.christmassurvival.vehicle.ModVehicles.CHEST_SLEIGH_ITEM.get(),
                com.christmassurvival.vehicle.ModVehicles.SANTA_SLEIGH_ITEM.get());
        for (net.minecraft.world.item.Item vehicleItem : new net.minecraft.world.item.Item[]{com.christmassurvival.vehicle.ModVehicles.SLED_ITEM.get(),
                com.christmassurvival.vehicle.ModVehicles.SLEIGH_ITEM.get(), com.christmassurvival.vehicle.ModVehicles.CHEST_SLEIGH_ITEM.get(),
                com.christmassurvival.vehicle.ModVehicles.SANTA_SLEIGH_ITEM.get()}) {
            net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry.register(
                    vehicleItem, com.christmassurvival.ChristmasSurvival.id("dyed"),
                    (stack, level, entity, seed) -> stack.has(net.minecraft.core.component.DataComponents.DYED_COLOR) ? 1f : 0f);
        }
        net.minecraft.client.gui.screens.MenuScreens.register(
                com.christmassurvival.registry.ModMenus.GIFT_PACKING.get(),
                com.christmassurvival.client.gift.GiftPackingScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.christmassurvival.registry.ModMenus.PECH.get(), com.christmassurvival.client.PechScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.christmassurvival.registry.ModMenus.ROD_TACKLE.get(), com.christmassurvival.client.fishing.RodTackleScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.christmassurvival.registry.ModMenus.SCULPTING.get(), com.christmassurvival.client.sculpt.SculptingScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(com.christmassurvival.registry.ModMenus.ADVENT_CALENDAR.get(), com.christmassurvival.client.AdventCalendarPackScreen::new);
        net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry.register(
                com.christmassurvival.registry.ModItems.SPARKLER.get(), com.christmassurvival.ChristmasSurvival.id("lit"),
                (stack, level, entity, seed) -> com.christmassurvival.item.SparklerItem.isLit(stack) ? 1f : 0f);
        net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry.register(
                com.christmassurvival.registry.ModItems.HAND_WARMER.get(), com.christmassurvival.ChristmasSurvival.id("warm"),
                (stack, level, entity, seed) -> com.christmassurvival.item.HandWarmerItem.isWarm(stack) ? 1f : 0f);
        for (net.minecraft.world.item.Item sculptureItem : new net.minecraft.world.item.Item[]{
                com.christmassurvival.registry.ModItems.ICE_SCULPTURE.get(),
                com.christmassurvival.registry.ModItems.SNOW_SCULPTURE.get()}) {
            net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry.register(
                    sculptureItem, com.christmassurvival.ChristmasSurvival.id("motif"),
                    (stack, level, entity, seed) -> com.christmassurvival.item.WinterSculptureItem.modelPredicate(stack));
        }
        for (net.minecraft.world.item.Item giftBoxItem : new net.minecraft.world.item.Item[]{
                com.christmassurvival.registry.ModItems.PAPER_GIFT_BOX.get(),
                com.christmassurvival.registry.ModItems.WOODEN_GIFT_BOX.get(),
                com.christmassurvival.registry.ModItems.IRON_GIFT_BOX.get(),
                com.christmassurvival.registry.ModItems.REINFORCED_GIFT_BOX.get()}) {
            net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry.register(
                    giftBoxItem, com.christmassurvival.ChristmasSurvival.id("wrap"),
                    (stack, level, entity, seed) -> (float) com.christmassurvival.gift.PlayerGiftBoxItem.getPayload(stack).wrapStyle().getIndex());
        }

        WorldRenderEvents.START.register(context -> ChristmasTreeRenderer.beginFrame());

        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.matrixStack() != null && context.consumers() != null) {
                ChristmasTreeRenderer.renderMissedTrees(
                        context.matrixStack(),
                        context.camera(),
                        context.consumers(),
                        context.tickCounter().getGameTimeDeltaPartialTick(false)
                );
                com.christmassurvival.client.garland.HangingGarlandRenderer.renderOpaque(
                        context.matrixStack(),
                        context.camera(),
                        context.consumers(),
                        context.tickCounter().getGameTimeDeltaPartialTick(false)
                );
                com.christmassurvival.client.wearable.SkiAnimation.renderFirstPersonSkis(
                        context.matrixStack(),
                        context.camera(),
                        context.consumers(),
                        context.tickCounter().getGameTimeDeltaPartialTick(false)
                );
            }
        });

        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> {
            if (context.matrixStack() != null) {
                SniperGlintRenderer.render(context.matrixStack(), context.camera());
                com.christmassurvival.client.wearable.WearableClientEffects.renderThinIceOutlines(context.matrixStack(), context.camera());
                com.christmassurvival.client.vehicle.TrackRenderer.render(context.matrixStack(), context.camera());
                com.christmassurvival.client.vehicle.SkySantaRenderer.render(context.matrixStack(), context.camera(),
                        context.tickCounter().getGameTimeDeltaPartialTick(false));
                if (context.consumers() != null) {
                    com.christmassurvival.client.thermal.IceCrystalEntityRenderer.render(
                            context.matrixStack(), context.camera(), context.consumers(),
                            context.tickCounter().getGameTimeDeltaPartialTick(false));
                    com.christmassurvival.client.garland.HangingGarlandRenderer.renderTranslucent(
                            context.matrixStack(), context.camera(), context.consumers(),
                            context.tickCounter().getGameTimeDeltaPartialTick(false));
                    com.christmassurvival.client.thermal.GlassFog.render(context.matrixStack(), context.camera(), context.consumers());
                    com.christmassurvival.client.thermal.WindowFrost.render(context.matrixStack(), context.camera(), context.consumers());
                }
            }
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T extends net.minecraft.world.entity.LivingEntity> net.minecraft.client.renderer.entity.layers.RenderLayer<T, ? extends net.minecraft.client.model.EntityModel<T>> castLayer(
            net.minecraft.client.renderer.entity.layers.RenderLayer<?, ?> layer) {
        return (net.minecraft.client.renderer.entity.layers.RenderLayer) layer;
    }
}
