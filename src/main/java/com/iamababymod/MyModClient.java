package com.iamababymod;

import com.iamababymod.client.CatalogScreen;
import com.iamababymod.client.NannyScreen;
import com.iamababymod.client.OutfitLayer;
import com.iamababymod.client.SleepyClient;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import com.iamababymod.entity.NannyDialogPayload;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.item.Catalog;
import com.iamababymod.item.CatalogItem;
import com.iamababymod.item.DiaperPackItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import com.iamababymod.client.NannyModel;
import com.iamababymod.block.CribBlock;
import com.iamababymod.block.DiaperPackBlockEntity;
import com.iamababymod.client.DiaperLayer;
import com.iamababymod.client.MobileRenderer;
import com.iamababymod.client.NannyRenderer;
import com.iamababymod.client.PacifierLayer;
import com.iamababymod.diaper.DiaperData;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.PacifierLogic;
import com.iamababymod.diaper.RemovePacifierPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Только клиент: цвета, рисунки иконок, слои игрока, няня. */
@Mod(value = MyMod.MOD_ID, dist = Dist.CLIENT)
public class MyModClient {
    private static final int PACK_COLOR = 0x9AD3F5;

    public MyModClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        CatalogItem.opener = () -> Minecraft.getInstance().setScreen(new CatalogScreen());
        NannyDialogPayload.opener = NannyScreen::show;
        modBus.addListener((ModelEvent.RegisterAdditional e) -> {
            DiaperDesign.Pattern.HEROES.forEach(h -> e.register(PacifierLayer.worn(h)));
            for (CribBlock.Kind kind : CribBlock.Kind.values()) {
                e.register(MobileRenderer.model(kind));
            }
        });
        modBus.addListener(com.iamababymod.client.NurseryRenderer::registerModels);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.NurseryRenderer::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.NurseryRenderer::onGui);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.NurseryRenderer::onUse);
        modBus.addListener(com.iamababymod.client.FridgeRenderer::registerModels);
        com.iamababymod.block.TvBlock.remote = pos -> Minecraft.getInstance().setScreen(new com.iamababymod.client.TvScreen(pos));
        com.iamababymod.block.TvBlock.starter = com.iamababymod.client.TvClient::start;
        com.iamababymod.block.TvBlock.watcher = com.iamababymod.client.TvClient::watch;
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.TvClient::onTick);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.News::onTick);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.Voice::onPlay);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientChatReceivedEvent.System e) -> {
            if (com.iamababymod.entity.OtherMods.speech(e.getMessage()) && net.minecraft.client.Minecraft.getInstance().getConnection() != null) {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.iamababymod.entity.OtherMods.BossSaid());
            }
        });
        com.iamababymod.block.DollhouseBlock.opener = pos -> Minecraft.getInstance().setScreen(new com.iamababymod.client.DollScreen(pos));
        com.iamababymod.diaper.DreamToy.Sync.found = toy -> Minecraft.getInstance().getToasts().addToast(new com.iamababymod.client.ToyArt.Found(toy));
        com.iamababymod.item.CrayonsItem.opener = diaper -> Minecraft.getInstance().setScreen(new com.iamababymod.client.DrawScreen(null, diaper));
        com.iamababymod.item.DrawingItem.viewer = drawing -> Minecraft.getInstance().setScreen(new com.iamababymod.client.DrawScreen(drawing));
        com.iamababymod.diaper.Share.Ask.opener = com.iamababymod.client.ShareScreen::open;
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent e) ->
                e.register(com.iamababymod.item.DrawingItem.Picture.class, com.iamababymod.client.DrawingArt.Tooltip::new));
        // Прорезыватель держат у ротика, как рожок
        modBus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> e.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(net.minecraft.world.entity.LivingEntity who, net.minecraft.world.InteractionHand hand, net.minecraft.world.item.ItemStack stack) {
                return who.isUsingItem() && who.getUsedItemHand() == hand ? net.minecraft.client.model.HumanoidModel.ArmPose.TOOT_HORN : null;
            }
        }, MyMod.TEETHER.get()));
        modBus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> e.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            private com.iamababymod.client.DrawingArt.ItemRenderer renderer;

            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                renderer = renderer == null ? new com.iamababymod.client.DrawingArt.ItemRenderer() : renderer;
                return renderer;
            }
        }, MyMod.DRAWING_ITEM.get()));
        modBus.addListener(com.iamababymod.client.StrollerRenderer::registerModels);
        modBus.addListener(com.iamababymod.client.SledRenderer::registerModels);
        modBus.addListener(com.iamababymod.client.DreamSky::register);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.DreamSky::onTick);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.StrollerClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.StrollerClient::onSleep);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.StrollerClient::onGui);
        modBus.addListener(com.iamababymod.client.RockerRenderer::registerModels);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.RockerRenderer::onStage);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.NannyRenderer::onStage);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.HeavenRenderer::onStage);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.RockerRenderer::onPlayer);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.RockerRenderer::onPlayerDone);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.RockerRenderer::onNameTag);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.NurseryRenderer::onPlayer);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.NurseryRenderer::onPlayerDone);
        com.iamababymod.diaper.Diary.Open.opener = diary -> Minecraft.getInstance().setScreen(new com.iamababymod.client.DiaryScreen(diary));
        com.iamababymod.diaper.Mood.Sync.shown = com.iamababymod.client.MoodHud::show;
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.MoodHud::onGui);
        NeoForge.EVENT_BUS.addListener(com.iamababymod.client.MoodHud::onLeave);
        com.iamababymod.diaper.Album.Open.opener = album -> Minecraft.getInstance().setScreen(new com.iamababymod.client.AlbumScreen(album));
        NeoForge.EVENT_BUS.addListener(MyModClient::onTooltip);
        NeoForge.EVENT_BUS.addListener(MyModClient::onHud);
        com.iamababymod.client.ClothesClient.register(NeoForge.EVENT_BUS);
        modBus.addListener(MyModClient::onSetup);
        modBus.addListener(MyModClient::onItemColors);
        modBus.addListener(MyModClient::onBlockColors);
        modBus.addListener(MyModClient::onRenderers);
        modBus.addListener(MyModClient::onLayerDefinitions);
        modBus.addListener(MyModClient::onAddLayers);
        NeoForge.EVENT_BUS.addListener(MyModClient::onRightClickEmpty);
        SleepyClient.register(NeoForge.EVENT_BUS);
        com.iamababymod.client.Eyes.register(NeoForge.EVENT_BUS);
        com.iamababymod.client.SwaddleClient.register(NeoForge.EVENT_BUS);
        com.iamababymod.client.DiaperPhysics.register(NeoForge.EVENT_BUS);
        modBus.addListener(com.iamababymod.client.DiaperPhysics::onDecorations);
    }

    private static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Item item : new Item[] {MyMod.DIAPER.get(), MyMod.USED_DIAPER.get(), MyMod.PACIFIER.get(), MyMod.DIAPER_PACK.get(),
                    MyMod.RATTLE.get(), MyMod.TEETHER.get(), MyMod.BABY_BOTTLE.get(), MyMod.EMPTY_BABY_BOTTLE.get(),
                    MyMod.BODYSUIT.get(), MyMod.TUTU.get(), MyMod.TIGHTS.get(), MyMod.SUNDRESS.get(), MyMod.WARM_HAT.get(), MyMod.OVERALLS.get(), MyMod.RUBBER_BOOTS.get()}) {
                ItemProperties.register(item, MyMod.id("pattern"),
                        (stack, level, entity, seed) -> DiaperDesign.pattern(stack).modelValue());
            }
            for (Item item : new Item[] {MyMod.DIAPER.get(), MyMod.USED_DIAPER.get()}) {
                ItemProperties.register(item, MyMod.id("art"), (stack, level, entity, seed) -> com.iamababymod.diaper.DiaperArt.modelValue(stack));
            }
            ItemProperties.register(MyMod.TEDDY_ITEM.get(), MyMod.id("squeezed"), (stack, level, entity, seed) ->
                    entity instanceof Player player && player.getCooldowns().getCooldownPercent(stack.getItem(), 0) > 0.35F ? 1 : 0);
            ItemProperties.register(MyMod.BRACELET.get(), MyMod.id("beads"), (stack, level, entity, seed) ->
                    Integer.bitCount(com.iamababymod.item.BraceletItem.beads(stack)) / 10F);
            ItemProperties.register(MyMod.DIAPER_PACK.get(), MyMod.id("fill"),
                    (stack, level, entity, seed) -> DiaperPackItem.fill(DiaperPackItem.count(stack)));
        });
    }

    private static void onItemColors(RegisterColorHandlersEvent.Item event) {
        // Слой 1 — белая панель (или кнопочка соски), мордочка персонажа не красится, остальное в цвет предмета
        event.register((stack, layer) -> {
            DiaperDesign.Pattern hero = DiaperDesign.heroOf(stack);
            return layer == 1 || layer == 2 && (hero != null || !com.iamababymod.diaper.DiaperArt.of(stack).isEmpty()) ? -1 : DiaperDesign.tint(DiaperDesign.colorOf(stack), hero);
        }, MyMod.DIAPER.get(), MyMod.USED_DIAPER.get(), MyMod.PACIFIER.get(), MyMod.RATTLE.get(), MyMod.TEETHER.get(), MyMod.BODYSUIT.get(), MyMod.TUTU.get(), MyMod.TIGHTS.get(),
                MyMod.SUNDRESS.get(), MyMod.WARM_HAT.get(), MyMod.OVERALLS.get(), MyMod.RUBBER_BOOTS.get());
        event.register((stack, layer) -> layer == 0 ? packColor(DiaperDesign.colorOf(stack), DiaperDesign.heroOf(stack)) : -1, MyMod.DIAPER_PACK.get());
    }

    private static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> {
            if (tint != 0) {
                return -1;
            }
            return level != null && pos != null && level.getBlockEntity(pos) instanceof DiaperPackBlockEntity pack
                    ? packColor(pack.getColor(), pack.getHero()) : packColor(DiaperData.WHITE, null);
        }, MyMod.PACK_BLOCK.get());
    }

    private static int packColor(int color, DiaperDesign.Pattern hero) {
        return color == DiaperData.WHITE && hero == null ? 0xFF000000 | PACK_COLOR : DiaperDesign.tint(color, hero);
    }

    private static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MyMod.NANNY.get(), NannyRenderer::new);
        event.registerEntityRenderer(MyMod.SEAT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MyMod.HIDE.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(MyMod.STROLLER.get(), com.iamababymod.client.StrollerRenderer::new);
        event.registerEntityRenderer(MyMod.LIVING_TEDDY.get(), com.iamababymod.client.TeddyRenderer::new);
        event.registerEntityRenderer(MyMod.PILLOW_SHOT.get(), context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 1.6F, false));
        event.registerEntityRenderer(MyMod.DREAM_TEDDY.get(), com.iamababymod.client.TeddyRenderer::new);
        event.registerEntityRenderer(MyMod.SERAPH.get(), com.iamababymod.client.HeavenRenderer.Seraph::new);
        event.registerEntityRenderer(MyMod.HEAVEN_HAND.get(), com.iamababymod.client.HeavenRenderer.Hand::new);
        event.registerEntityRenderer(MyMod.SIBLING.get(), com.iamababymod.client.SiblingRenderer::new);
        event.registerEntityRenderer(MyMod.DREAM_WHALE.get(), com.iamababymod.client.WhaleRenderer::new);
        event.registerEntityRenderer(MyMod.DREAM_SHEEP.get(), com.iamababymod.client.DreamSky.SheepLook::new);
        event.registerEntityRenderer(MyMod.SLED.get(), com.iamababymod.client.SledRenderer::new);
        event.registerEntityRenderer(MyMod.KITE.get(), com.iamababymod.client.KiteRenderer::new);
        event.registerEntityRenderer(MyMod.CAROUSEL_SEAT.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerBlockEntityRenderer(MyMod.DOLLHOUSE_ENTITY.get(), com.iamababymod.client.DollArt.Renderer::new);
        event.registerBlockEntityRenderer(MyMod.TV_ENTITY.get(), com.iamababymod.client.TvClient.Renderer::new);
        event.registerBlockEntityRenderer(MyMod.FRIDGE_ENTITY.get(), com.iamababymod.client.FridgeRenderer::new);
        event.registerBlockEntityRenderer(MyMod.NURSERY_ENTITY.get(), com.iamababymod.client.NurseryRenderer::new);
        event.registerBlockEntityRenderer(MyMod.CRIB_ENTITY.get(), MobileRenderer::new);
    }

    private static void onLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(DiaperLayer.MODEL, () -> DiaperLayer.createLayer(0.35F));
        event.registerLayerDefinition(DiaperLayer.PUFFY, () -> DiaperLayer.createLayer(0.48F));
        DiaperLayer.registerExtras(event);
        event.registerLayerDefinition(OutfitLayer.SUIT, OutfitLayer::createSuit);
        event.registerLayerDefinition(OutfitLayer.TUTU, OutfitLayer::createTutu);
        event.registerLayerDefinition(OutfitLayer.TIGHTS, OutfitLayer::createTights);
        event.registerLayerDefinition(OutfitLayer.SUNDRESS, OutfitLayer::createSundress);
        event.registerLayerDefinition(OutfitLayer.OVERALLS, OutfitLayer::createOveralls);
        event.registerLayerDefinition(OutfitLayer.BOOTS, OutfitLayer::createBoots);
        event.registerLayerDefinition(OutfitLayer.HAT, OutfitLayer::createHat);
        event.registerLayerDefinition(com.iamababymod.client.TeddyRenderer.MODEL, com.iamababymod.client.TeddyRenderer::createLayer);
        com.iamababymod.client.HeavenRenderer.layers(event);
        event.registerLayerDefinition(com.iamababymod.client.WhaleRenderer.MODEL, com.iamababymod.client.WhaleRenderer::createLayer);
        event.registerLayerDefinition(NannyModel.MODEL, NannyModel::createLayer);
        event.registerLayerDefinition(PacifierLayer.MODEL, PacifierLayer::createLayer);
        event.registerLayerDefinition(com.iamababymod.client.SwaddleClient.MODEL, com.iamababymod.client.SwaddleClient::createLayer);
        event.registerLayerDefinition(PacifierLayer.CREAM, PacifierLayer::createCream);
    }

    private static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        com.iamababymod.client.SwaddleClient.onAddLayers(event);
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new DiaperLayer(renderer, event.getEntityModels()));
                renderer.addLayer(new OutfitLayer(renderer, event.getEntityModels()));
                renderer.addLayer(new PacifierLayer(renderer, event.getEntityModels()));
            }
        }
    }

    /** Shift + ПКМ пустой рукой в воздух: сервер об этом не знает, поэтому шлём пакет. */
    private static void onRightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && PacifierLogic.canTakeOut(event.getEntity())) {
            PacketDistributor.sendToServer(new RemovePacifierPayload());
        } else if (event.getHand() == InteractionHand.MAIN_HAND && com.iamababymod.diaper.TightsLogic.canTakeOff(event.getEntity())) {
            PacketDistributor.sendToServer(new com.iamababymod.diaper.TightsLogic.Payload(com.iamababymod.diaper.TightsLogic.Payload.AIR));
        }
    }

    /** Общая строка подсказки: по словам из неё поиск в творческом режиме находит все предметы мода. */
    private static void onTooltip(ItemTooltipEvent event) {
        if (BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).getNamespace().equals(MyMod.MOD_ID)) {
            Catalog.tooltip(event.getItemStack(), event.getToolTip()::add);
        }
    }

    /** Смотришь на няню — под прицелом подсказка, как с ней поговорить. */
    private static void onHud(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null && !mc.options.hideGui && !com.iamababymod.diaper.SwaddleLogic.carried(mc.player) && mc.crosshairPickEntity instanceof NannyEntity
                && !(mc.player.getVehicle() instanceof com.iamababymod.entity.StrollerEntity stroller && stroller.state() != com.iamababymod.entity.StrollerEntity.State.RIDE)) {
            event.getGuiGraphics().drawCenteredString(mc.font, Component.translatable("nanny.iamababymod.hint", mc.options.keyUse.getTranslatedKeyMessage(), mc.options.keyUse.getTranslatedKeyMessage()),
                    mc.getWindow().getGuiScaledWidth() / 2, mc.getWindow().getGuiScaledHeight() / 2 + 14, 0xFFD6E4);
        }
    }
}
