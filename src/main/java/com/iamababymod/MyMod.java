package com.iamababymod;

import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.BlockItem;
import com.iamababymod.block.ChangingMatBlock;
import com.iamababymod.block.CozyBlock;
import com.iamababymod.block.CribBlock;
import com.mojang.serialization.Codec;
import com.iamababymod.block.DiaperPackBlock;
import com.iamababymod.block.DiaperPackBlockEntity;
import com.iamababymod.diaper.DiaperData;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.DiaperSyncPayload;
import com.iamababymod.diaper.MatLogic;
import com.iamababymod.diaper.PacifierLogic;
import com.iamababymod.diaper.RescueLogic;
import com.iamababymod.diaper.RemovePacifierPayload;
import com.iamababymod.diaper.SleepLogic;
import com.iamababymod.diaper.SleepStatePayload;
import com.iamababymod.effect.ModEffect;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.DiaperDesign.Pattern;
import com.iamababymod.entity.NannyAnswerPayload;
import com.iamababymod.entity.NannyChat;
import com.iamababymod.entity.NannyDialogPayload;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.NannyHouses;
import com.iamababymod.entity.NannySpawner;
import com.iamababymod.item.BabyBottleItem;
import com.iamababymod.item.DiaperItem;
import com.iamababymod.item.DiaperPackItem;
import com.iamababymod.item.BottleItem;
import com.iamababymod.item.Catalog;
import com.iamababymod.item.CatalogItem;
import com.iamababymod.item.LookItem;
import com.iamababymod.item.MobileItem;
import com.iamababymod.item.LookRecipes;
import com.iamababymod.item.OutfitItem;
import com.iamababymod.item.TightsItem;
import com.iamababymod.item.TeddyItem;
import com.iamababymod.diaper.DrowsyLogic;
import com.iamababymod.diaper.TeddyLogic;
import net.minecraft.world.entity.EquipmentSlot;
import com.iamababymod.item.RattleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import com.iamababymod.item.PacifierItem;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@Mod(MyMod.MOD_ID)
public class MyMod {
    public static final String MOD_ID = "iamababymod";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MOD_ID);

    public static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);
    public static final Supplier<RecipeSerializer<LookRecipes.Decorate>> DECORATE =
            RECIPES.register("decorate", () -> new SimpleCraftingRecipeSerializer<>(LookRecipes.Decorate::new));
    public static final Supplier<RecipeSerializer<LookRecipes.DrawOn>> DRAW_ON =
            RECIPES.register("draw_on_diaper", () -> new SimpleCraftingRecipeSerializer<>(LookRecipes.DrawOn::new));
    public static final Supplier<RecipeSerializer<LookRecipes.FillBottles>> FILL_BOTTLES =
            RECIPES.register("fill_bottles", () -> new SimpleCraftingRecipeSerializer<>(LookRecipes.FillBottles::new));

    // Данные
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DIAPER_COUNT =
            COMPONENTS.registerComponentType("diaper_count", b -> b
                    .persistent(Codec.intRange(0, DiaperPackItem.CAPACITY))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));
    /** Персонаж на предмете. Без этого компонента рисунок зависит от краски. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Pattern>> DESIGN =
            COMPONENTS.registerComponentType("design", b -> b
                    .persistent(Pattern.CODEC)
                    .networkSynchronized(ByteBufCodecs.idMapper(Pattern.BY_ID, Pattern::ordinal)));
    /** Рисунок мелками на листочке. */
    /** Бусинки на браслете сестёр: бит на каждый облик няни. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BEADS =
            COMPONENTS.registerComponentType("beads", b -> b.persistent(com.mojang.serialization.Codec.INT).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.iamababymod.diaper.Drawing>> DRAWING =
            COMPONENTS.registerComponentType("drawing", b -> b.persistent(com.iamababymod.diaper.Drawing.CODEC).networkSynchronized(com.iamababymod.diaper.Drawing.STREAM_CODEC));
    /** Особый рисунок подгузника: см. DiaperArt. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> ART =
            COMPONENTS.registerComponentType("art", b -> b.persistent(com.iamababymod.diaper.DiaperArt.CODEC).networkSynchronized(ByteBufCodecs.STRING_UTF8));
    /** Без copyOnDeath: смерть сбрасывает подгузник и соску. */
    public static final Supplier<AttachmentType<DiaperData>> DIAPER_DATA =
            ATTACHMENTS.register("diaper", () -> AttachmentType.builder(() -> new DiaperData()).serialize(DiaperData.CODEC).build());

    // Эффекты
    public static final DeferredHolder<MobEffect, MobEffect> SOGGY = EFFECTS.register("soggy",
            () -> new ModEffect(MobEffectCategory.HARMFUL, 0x5B8FD9)
                    .addAttributeModifier(Attributes.MAX_HEALTH, id("soggy_health"), -4.0, AttributeModifier.Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("soggy_speed"), -0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> DROWSY = EFFECTS.register("drowsy",
            () -> new ModEffect(MobEffectCategory.NEUTRAL, 0xB9A5E8)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("drowsy_speed"), -0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, id("drowsy_mining"), -0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** Няня погладила: спокойно, тепло и чуть-чуть крепче. */
    public static final DeferredHolder<MobEffect, MobEffect> CUDDLED = EFFECTS.register("cuddled",
            () -> new ModEffect(MobEffectCategory.BENEFICIAL, 0xF7A8C4)
                    .addAttributeModifier(Attributes.ARMOR, id("cuddled_armor"), 2, AttributeModifier.Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, id("cuddled_steady"), 0.2, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> GIGGLES = EFFECTS.register("giggles",
            () -> new ModEffect(MobEffectCategory.NEUTRAL, 0xFFD966)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH, id("giggles_jump"), 0.06, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> ZOOMIES = EFFECTS.register("zoomies",
            () -> new ModEffect(MobEffectCategory.BENEFICIAL, 0x86C98A)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("zoomies_speed"), 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.STEP_HEIGHT, id("zoomies_step"), 0.5, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> HICCUPS = EFFECTS.register("hiccups", () -> new ModEffect(MobEffectCategory.NEUTRAL, 0x7DE0D2));
    public static final DeferredHolder<MobEffect, MobEffect> SAFE_ZONE = EFFECTS.register("safe_zone", () -> new ModEffect(MobEffectCategory.BENEFICIAL, 0xF2A154));
    /** Замёрз без колготок. */
    public static final DeferredHolder<MobEffect, MobEffect> CHILLY = EFFECTS.register("chilly",
            () -> new ModEffect(MobEffectCategory.HARMFUL, 0x9ED8F5)
                    .addAttributeModifier(Attributes.MAX_HEALTH, id("chilly_health"), -6.0, AttributeModifier.Operation.ADD_VALUE));

    /** Пнул няню дважды: стыдно, больно макушке и ноги не несут. */
    public static final DeferredHolder<MobEffect, MobEffect> SHAME = EFFECTS.register("shame",
            () -> new ModEffect(MobEffectCategory.HARMFUL, 0xE8637F)
                    .addAttributeModifier(Attributes.MAX_HEALTH, id("shame_health"), -6.0, AttributeModifier.Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE, id("shame_weakness"), -4.0, AttributeModifier.Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("shame_speed"), -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** В углу: стоим, думаем. */
    public static final DeferredHolder<MobEffect, MobEffect> THINKING = EFFECTS.register("thinking",
            () -> new ModEffect(MobEffectCategory.NEUTRAL, 0x8FA3C8)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("thinking_speed"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH, id("thinking_jump"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** Крем на щёчках: мороз нипочём. */
    public static final DeferredHolder<MobEffect, MobEffect> CREAMY = EFFECTS.register("creamy", () -> new ModEffect(MobEffectCategory.BENEFICIAL, 0xFFF1DC));

    // Звуки
    public static final Supplier<SoundEvent> SOUND_CRINKLE = sound("diaper_crinkle");
    public static final Supplier<SoundEvent> SOUND_STEP = sound("diaper_step");
    public static final Supplier<SoundEvent> SOUND_SQUISH = sound("diaper_squish");
    public static final Supplier<SoundEvent> SOUND_VELCRO = sound("velcro");
    public static final Supplier<SoundEvent> SOUND_WRAP = sound("swaddle_wrap");
    public static final Supplier<SoundEvent> SOUND_POOF = sound("diaper_poof");
    public static final Supplier<SoundEvent> SOUND_USED = sound("diaper_used");
    public static final Supplier<SoundEvent> SOUND_PACIFIER_IN = sound("pacifier_in");
    public static final Supplier<SoundEvent> SOUND_PACIFIER_OUT = sound("pacifier_out");
    public static final Supplier<SoundEvent> SOUND_SUCK = sound("pacifier_suck");
    public static final Supplier<SoundEvent> SOUND_TOSS = sound("toss_turn");
    public static final Supplier<SoundEvent> SOUND_LULLABY = sound("lullaby");
    public static final Supplier<SoundEvent> SOUND_TEDDY = sound("teddy_squeak");
    public static final Supplier<SoundEvent> SOUND_RATTLE = sound("rattle");
    public static final Supplier<SoundEvent> SOUND_TEETHER = sound("teether");
    public static final Supplier<SoundEvent> SOUND_TOOTH = sound("tooth");
    public static final Supplier<SoundEvent> SOUND_PURR = sound("sleepy_purr");

    /** Звук телевизора: сама дорожка берётся из видео (client/TvShow). */
    public static final Supplier<SoundEvent> SOUND_TV = sound("tv");
    public static final Supplier<SoundEvent> SOUND_HUM = sound("hum");
    public static final Supplier<SoundEvent> SOUND_KIAI = sound("kiai");
    public static final Supplier<SoundEvent> SOUND_SQUEAL = sound("nanny_squeal");
    public static final Supplier<SoundEvent> SOUND_SISTERS = sound("nanny_sisters");
    public static final Supplier<SoundEvent> SOUND_TOGETHER = sound("nanny_together");
    public static final Supplier<SoundEvent> SOUND_BLADES = sound("blades");
    public static final Supplier<SoundEvent> SOUND_RESCUE = sound("rescue");
    public static final Supplier<SoundEvent> SOUND_MOBILE = sound("mobile");
    public static final Supplier<SoundEvent> SOUND_FUSS = sound("fuss");
    public static final Supplier<SoundEvent> SOUND_OH = sound("nanny_oh");
    public static final Supplier<SoundEvent> SOUND_HEY = sound("nanny_hey");
    public static final Supplier<SoundEvent> SOUND_AH = sound("nanny_ah");
    public static final Supplier<SoundEvent> SOUND_STOP = sound("nanny_stop");
    public static final Supplier<SoundEvent> SOUND_GOT = sound("nanny_got");
    public static final Supplier<SoundEvent> SOUND_SEEK = sound("nanny_seek");
    public static final Supplier<SoundEvent> SOUND_FOUND = sound("nanny_found");
    public static final Supplier<SoundEvent> SOUND_SMILE = sound("nanny_smile");
    public static final Supplier<SoundEvent> SOUND_BDAY = sound("nanny_bday");
    public static final Supplier<SoundEvent> SOUND_CANDLES = sound("nanny_candles");
    public static final Supplier<SoundEvent> SOUND_FOR_ME = sound("nanny_forme");
    public static final Supplier<SoundEvent> SOUND_BONK = sound("bonk");

    public static final Supplier<SoundEvent> SOUND_BOING = sound("boing");
    public static final Supplier<SoundEvent> SOUND_BALLS = sound("pen_balls");
    public static final Supplier<SoundEvent> SOUND_WEE = sound("wee");
    public static final Supplier<SoundEvent> SOUND_TRAY = sound("tray_bang");
    public static final Supplier<SoundEvent> SOUND_PUFF = sound("powder_puff");

    /** Сиденье прыгунков и стульчика, живёт, пока на нём сидят. */
    public static final Supplier<EntityType<com.iamababymod.entity.SeatEntity>> SEAT = ENTITIES.register("seat",
            () -> EntityType.Builder.<com.iamababymod.entity.SeatEntity>of(com.iamababymod.entity.SeatEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).noSave().noSummon().clientTrackingRange(8).updateInterval(20)
                    .build(id("seat").toString()));

    /** Местечко в сундуке, листве или под одеялом, пока играют в прятки. */
    public static final Supplier<EntityType<com.iamababymod.entity.HideEntity>> HIDE = ENTITIES.register("hiding_spot",
            () -> EntityType.Builder.<com.iamababymod.entity.HideEntity>of(com.iamababymod.entity.HideEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).noSave().noSummon().clientTrackingRange(8).updateInterval(20)
                    .build(id("hiding_spot").toString()));

    /** Живой мишка: в мире не сохраняется, игрушка всё это время остаётся на месте. */
    public static final Supplier<EntityType<com.iamababymod.entity.TeddyEntity>> LIVING_TEDDY = ENTITIES.register("living_teddy",
            () -> EntityType.Builder.<com.iamababymod.entity.TeddyEntity>of(com.iamababymod.entity.TeddyEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.15F).eyeHeight(0.85F).fireImmune().noSave().noSummon().clientTrackingRange(10).build(id("living_teddy").toString()));

    /** Коляска: виды те же, что у качалки. */
    public static final Supplier<EntityType<com.iamababymod.entity.StrollerEntity>> STROLLER = ENTITIES.register("stroller",
            () -> EntityType.Builder.<com.iamababymod.entity.StrollerEntity>of(com.iamababymod.entity.StrollerEntity::new, MobCategory.MISC)
                    .sized(0.95F, 1.1F).fireImmune().clientTrackingRange(10).updateInterval(2)
                    .build(id("stroller").toString()));
    /** Санки: четыре расцветки, красятся краской. */
    public static final Supplier<EntityType<com.iamababymod.entity.SledEntity>> SLED = ENTITIES.register("sled",
            () -> EntityType.Builder.<com.iamababymod.entity.SledEntity>of(com.iamababymod.entity.SledEntity::new, MobCategory.MISC)
                    .sized(0.9F, 0.55F).fireImmune().clientTrackingRange(10).updateInterval(2).build(id("sled").toString()));
    /** Зверь карусели: живёт, пока стоит карусель. */
    public static final Supplier<EntityType<com.iamababymod.entity.CarouselSeat>> CAROUSEL_SEAT = ENTITIES.register("carousel_seat",
            () -> EntityType.Builder.<com.iamababymod.entity.CarouselSeat>of(com.iamababymod.entity.CarouselSeat::new, MobCategory.MISC)
                    .sized(0.85F, 1).fireImmune().noSave().noSummon().clientTrackingRange(8).updateInterval(20).build(id("carousel_seat").toString()));
    /** Воздушный змей, пока он в небе. */
    public static final Supplier<EntityType<com.iamababymod.entity.KiteEntity>> KITE = ENTITIES.register("kite",
            () -> EntityType.Builder.<com.iamababymod.entity.KiteEntity>of(com.iamababymod.entity.KiteEntity::new, MobCategory.MISC)
                    .sized(0.9F, 0.9F).fireImmune().noSave().noSummon().clientTrackingRange(10).updateInterval(2).build(id("kite").toString()));
    /** Летящая подушка и овечка из Страны снов. */
    public static final Supplier<EntityType<com.iamababymod.entity.PillowShot>> PILLOW_SHOT = ENTITIES.register("pillow_shot",
            () -> EntityType.Builder.<com.iamababymod.entity.PillowShot>of(com.iamababymod.entity.PillowShot::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(6).updateInterval(5).build(id("pillow_shot").toString()));
    public static final Supplier<EntityType<com.iamababymod.entity.DreamSheep>> DREAM_SHEEP = ENTITIES.register("dream_sheep",
            () -> EntityType.Builder.<com.iamababymod.entity.DreamSheep>of(com.iamababymod.entity.DreamSheep::new, MobCategory.MISC)
                    .sized(1.3F, 1.35F).fireImmune().clientTrackingRange(10).updateInterval(2).build(id("dream_sheep").toString()));
    /** Кто приходит к няне в бою с боссом: серафимы с мечами из света и длань с небес. */
    public static final Supplier<EntityType<com.iamababymod.entity.HeavenEntity>> SERAPH = ENTITIES.register("seraph",
            () -> EntityType.Builder.<com.iamababymod.entity.HeavenEntity>of(com.iamababymod.entity.HeavenEntity::new, MobCategory.MISC)
                    .sized(1, 2.4F).fireImmune().noSave().noSummon().clientTrackingRange(12).updateInterval(1).build(id("seraph").toString()));
    public static final Supplier<EntityType<com.iamababymod.entity.HeavenEntity>> HEAVEN_HAND = ENTITIES.register("heaven_hand",
            () -> EntityType.Builder.<com.iamababymod.entity.HeavenEntity>of(com.iamababymod.entity.HeavenEntity::new, MobCategory.MISC)
                    .sized(4, 4).fireImmune().noSave().noSummon().clientTrackingRange(16).updateInterval(1).build(id("heaven_hand").toString()));
    /** Те же братики и сестрички в обычном виде: заходят помахать, если спросить няню, кто это был. */
    public static final Supplier<EntityType<com.iamababymod.entity.SiblingEntity>> SIBLING = ENTITIES.register("sibling",
            () -> EntityType.Builder.<com.iamababymod.entity.SiblingEntity>of(com.iamababymod.entity.SiblingEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).eyeHeight(1.62F).fireImmune().noSave().noSummon().clientTrackingRange(10).build(id("sibling").toString()));
    /** Облачный кит и мишка из Страны снов: живут, пока идёт сон. */
    public static final Supplier<EntityType<com.iamababymod.entity.DreamWhale>> DREAM_WHALE = ENTITIES.register("dream_whale",
            () -> EntityType.Builder.<com.iamababymod.entity.DreamWhale>of(com.iamababymod.entity.DreamWhale::new, MobCategory.MISC)
                    .sized(3.4F, 2.5F).fireImmune().noSave().noSummon().clientTrackingRange(12).updateInterval(1).build(id("dream_whale").toString()));
    public static final Supplier<EntityType<com.iamababymod.entity.DreamTeddy>> DREAM_TEDDY = ENTITIES.register("dream_teddy",
            () -> EntityType.Builder.<com.iamababymod.entity.DreamTeddy>of(com.iamababymod.entity.DreamTeddy::new, MobCategory.MISC)
                    .sized(0.6F, 1.15F).eyeHeight(0.85F).fireImmune().noSave().noSummon().clientTrackingRange(10).build(id("dream_teddy").toString()));
    public static final java.util.Map<com.iamababymod.block.Look, DeferredItem<com.iamababymod.item.SledItem>> SLED_ITEMS = new java.util.EnumMap<>(com.iamababymod.block.Look.class);
    public static final java.util.Map<com.iamababymod.item.KiteItem.Kind, DeferredItem<com.iamababymod.item.KiteItem>> KITE_ITEMS = new java.util.EnumMap<>(com.iamababymod.item.KiteItem.Kind.class);

    static {
        for (com.iamababymod.block.Look look : com.iamababymod.block.Look.values()) {
            SLED_ITEMS.put(look, ITEMS.registerItem("sled_" + look.getSerializedName(), p -> new com.iamababymod.item.SledItem(look, p), new Item.Properties().stacksTo(1)));
        }
        for (com.iamababymod.item.KiteItem.Kind kind : com.iamababymod.item.KiteItem.Kind.values()) {
            KITE_ITEMS.put(kind, ITEMS.registerItem("kite_" + kind.key(), p -> new com.iamababymod.item.KiteItem(kind, p), new Item.Properties().stacksTo(1)));
        }
    }

    public static final java.util.Map<com.iamababymod.block.RockerBlock.Kind, DeferredItem<com.iamababymod.item.StrollerItem>> STROLLER_ITEMS = new java.util.EnumMap<>(com.iamababymod.block.RockerBlock.Kind.class);

    static {
        for (com.iamababymod.block.RockerBlock.Kind kind : com.iamababymod.block.RockerBlock.Kind.values()) {
            STROLLER_ITEMS.put(kind, ITEMS.registerItem("stroller_" + kind.key(), p -> new com.iamababymod.item.StrollerItem(kind, p), new Item.Properties().stacksTo(1)));
        }
    }

    // Няня
    public static final Supplier<EntityType<NannyEntity>> NANNY = ENTITIES.register("nanny",
            () -> EntityType.Builder.of(NannyEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(10)
                    .build(id("nanny").toString()));

    // Блок и предметы
    public static final DeferredBlock<DiaperPackBlock> PACK_BLOCK = BLOCKS.registerBlock("diaper_pack", DiaperPackBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.5F).sound(SoundType.WOOL).noOcclusion());
    public static final Supplier<BlockEntityType<DiaperPackBlockEntity>> PACK_BLOCK_ENTITY = BLOCK_ENTITIES.register("diaper_pack",
            () -> BlockEntityType.Builder.of(DiaperPackBlockEntity::new, PACK_BLOCK.get()).build(null));

    public static final DeferredBlock<CozyBlock.Teddy> TEDDY = BLOCKS.registerBlock("teddy_bear", CozyBlock.Teddy::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(0.3F).sound(SoundType.WOOL).noOcclusion());
    public static final DeferredBlock<CozyBlock.NightLight> NIGHT_LIGHT = BLOCKS.registerBlock("night_light", CozyBlock.NightLight::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.3F).sound(SoundType.WOOD).noOcclusion()
                    .lightLevel(state -> state.getValue(CozyBlock.NightLight.LIT) ? 9 : 0));
    public static final DeferredItem<TeddyItem> TEDDY_ITEM = ITEMS.registerItem("teddy_bear", p -> new TeddyItem(TEDDY.get(), p), new Item.Properties());
    public static final DeferredItem<BlockItem> NIGHT_LIGHT_ITEM = ITEMS.registerSimpleBlockItem(NIGHT_LIGHT);

    public static final java.util.Map<CribBlock.Kind, DeferredBlock<CribBlock>> CRIBS = new java.util.EnumMap<>(CribBlock.Kind.class);
    public static final java.util.Map<CribBlock.Kind, DeferredItem<BedItem>> CRIB_ITEMS = new java.util.EnumMap<>(CribBlock.Kind.class);

    static {
        for (CribBlock.Kind kind : CribBlock.Kind.values()) {
            DeferredBlock<CribBlock> block = BLOCKS.registerBlock(kind.id(), p -> new CribBlock(kind, p),
                    BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.4F).sound(SoundType.WOOD).noOcclusion().ignitedByLava());
            CRIBS.put(kind, block);
            CRIB_ITEMS.put(kind, ITEMS.registerItem(kind.id(), p -> new BedItem(block.get(), p), new Item.Properties().stacksTo(1)));
        }
    }

    public static final Supplier<BlockEntityType<CribBlock.Entity>> CRIB_ENTITY = BLOCK_ENTITIES.register("crib",
            () -> BlockEntityType.Builder.of(CribBlock.Entity::new, CRIBS.values().stream().map(DeferredBlock::get).toArray(CribBlock[]::new)).build(null));
    public static final DeferredItem<MobileItem> MOBILE = ITEMS.registerItem("mobile", MobileItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredBlock<ChangingMatBlock> CHANGING_MAT = BLOCKS.registerBlock("changing_mat", ChangingMatBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.3F).sound(SoundType.WOOL).noOcclusion());
    public static final DeferredItem<BlockItem> CHANGING_MAT_ITEM = ITEMS.registerSimpleBlockItem(CHANGING_MAT);

    // Детская: манеж, прыгунки, стульчик
    public static final DeferredBlock<com.iamababymod.block.PlaypenBlock> PLAYPEN = BLOCKS.registerBlock("playpen", com.iamababymod.block.PlaypenBlock::new, nursery());
    public static final DeferredBlock<com.iamababymod.block.JumperBlock> JUMPER = BLOCKS.registerBlock("jumper", com.iamababymod.block.JumperBlock::new, nursery());
    public static final DeferredBlock<com.iamababymod.block.HighChairBlock> HIGH_CHAIR = BLOCKS.registerBlock("high_chair", com.iamababymod.block.HighChairBlock::new, nursery());
    public static final DeferredItem<BlockItem> PLAYPEN_ITEM = ITEMS.registerSimpleBlockItem(PLAYPEN);
    public static final DeferredItem<BlockItem> JUMPER_ITEM = ITEMS.registerSimpleBlockItem(JUMPER);
    public static final DeferredItem<BlockItem> HIGH_CHAIR_ITEM = ITEMS.registerSimpleBlockItem(HIGH_CHAIR);
    public static final DeferredBlock<com.iamababymod.block.SwingBlock> SWING = BLOCKS.registerBlock("swing", com.iamababymod.block.SwingBlock::new, nursery());
    public static final DeferredBlock<com.iamababymod.block.SlideBlock> SLIDE = BLOCKS.registerBlock("slide", com.iamababymod.block.SlideBlock::new, nursery());
    public static final DeferredBlock<com.iamababymod.block.SandboxBlock> SANDBOX = BLOCKS.registerBlock("sandbox", com.iamababymod.block.SandboxBlock::new, nursery().sound(SoundType.SAND));
    public static final DeferredItem<BlockItem> SWING_ITEM = ITEMS.registerSimpleBlockItem(SWING);
    public static final DeferredItem<BlockItem> SLIDE_ITEM = ITEMS.registerSimpleBlockItem(SLIDE);
    public static final DeferredItem<BlockItem> SANDBOX_ITEM = ITEMS.registerSimpleBlockItem(SANDBOX);
    public static final DeferredBlock<com.iamababymod.block.CarouselBlock> CAROUSEL = BLOCKS.registerBlock("carousel", com.iamababymod.block.CarouselBlock::new, nursery());
    public static final DeferredItem<BlockItem> CAROUSEL_ITEM = ITEMS.registerSimpleBlockItem(CAROUSEL);
    // Погода: лужа (без предмета) и снеговик
    public static final DeferredBlock<com.iamababymod.block.PuddleBlock> PUDDLE = BLOCKS.registerBlock("puddle", com.iamababymod.block.PuddleBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WATER).instabreak().noCollission().noOcclusion().noLootTable().replaceable().randomTicks()
                    .sound(SoundType.WET_GRASS).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));
    public static final DeferredBlock<com.iamababymod.block.SnowmanBlock> SNOWMAN = BLOCKS.registerBlock("snowman", com.iamababymod.block.SnowmanBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.3F).sound(SoundType.SNOW).noOcclusion().noLootTable().randomTicks());
    public static final DeferredItem<BlockItem> SNOWMAN_ITEM = ITEMS.registerSimpleBlockItem(SNOWMAN);
    // Крепость и Страна снов
    public static final DeferredBlock<com.iamababymod.block.FortBlock> CUSHION = BLOCKS.registerBlock("cushion", com.iamababymod.block.FortBlock::new, soft().noOcclusion());
    public static final DeferredBlock<com.iamababymod.block.FortBlock.Blanket> BLANKET = BLOCKS.registerBlock("blanket", com.iamababymod.block.FortBlock.Blanket::new, soft().noOcclusion());
    public static final DeferredBlock<com.iamababymod.block.FortBlock.Cloud> DREAM_CLOUD = BLOCKS.registerBlock("dream_cloud", com.iamababymod.block.FortBlock.Cloud::new, soft());
    public static final DeferredBlock<com.iamababymod.block.StarChestBlock> STAR_CHEST = BLOCKS.registerBlock("star_chest", com.iamababymod.block.StarChestBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1, 3600000).sound(SoundType.AMETHYST).noOcclusion().noLootTable().lightLevel(state -> 10));
    public static final DeferredItem<BlockItem> CUSHION_ITEM = ITEMS.registerSimpleBlockItem(CUSHION);
    public static final DeferredItem<BlockItem> BLANKET_ITEM = ITEMS.registerSimpleBlockItem(BLANKET);
    public static final DeferredItem<BlockItem> DREAM_CLOUD_ITEM = ITEMS.registerSimpleBlockItem(DREAM_CLOUD);
    public static final DeferredItem<com.iamababymod.item.BraceletItem> BRACELET = ITEMS.registerItem("sisters_bracelet", com.iamababymod.item.BraceletItem::new, new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE));
    public static final DeferredItem<com.iamababymod.item.LoreItem> BUNNY_BUTTON = ITEMS.registerItem("bunny_button", com.iamababymod.item.LoreItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<com.iamababymod.item.DreamStarItem> DREAM_STAR = ITEMS.registerItem("dream_star", com.iamababymod.item.DreamStarItem::new, new Item.Properties().stacksTo(16));

    private static BlockBehaviour.Properties soft() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.25F).sound(SoundType.WOOL);
    }

    public static final java.util.Map<com.iamababymod.block.RockerBlock.Kind, DeferredBlock<com.iamababymod.block.RockerBlock>> ROCKERS = new java.util.EnumMap<>(com.iamababymod.block.RockerBlock.Kind.class);
    public static final java.util.Map<com.iamababymod.block.RockerBlock.Kind, DeferredItem<BlockItem>> ROCKER_ITEMS = new java.util.EnumMap<>(com.iamababymod.block.RockerBlock.Kind.class);

    static {
        for (com.iamababymod.block.RockerBlock.Kind kind : com.iamababymod.block.RockerBlock.Kind.values()) {
            DeferredBlock<com.iamababymod.block.RockerBlock> block = BLOCKS.registerBlock(kind.id(), p -> new com.iamababymod.block.RockerBlock(kind, p), nursery());
            ROCKERS.put(kind, block);
            ROCKER_ITEMS.put(kind, ITEMS.registerSimpleBlockItem(block));
        }
    }

    public static final Supplier<BlockEntityType<com.iamababymod.block.NurseryBlock.Entity>> NURSERY_ENTITY = BLOCK_ENTITIES.register("nursery",
            () -> BlockEntityType.Builder.of(com.iamababymod.block.NurseryBlock.Entity::new, java.util.stream.Stream.concat(java.util.stream.Stream.of(JUMPER.get(), HIGH_CHAIR.get(), SWING.get(), SLIDE.get(), CAROUSEL.get()),
                    ROCKERS.values().stream().map(DeferredBlock::get)).toArray(net.minecraft.world.level.block.Block[]::new)).build(null));
    // Праздник: мелки, рисунок, холодильник, торт, подарки
    public static final DeferredItem<com.iamababymod.item.CrayonsItem> CRAYONS = ITEMS.registerItem("crayons", com.iamababymod.item.CrayonsItem::new, new Item.Properties().durability(64));
    public static final DeferredItem<com.iamababymod.item.DrawingItem> DRAWING_ITEM = ITEMS.registerItem("drawing", com.iamababymod.item.DrawingItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredBlock<com.iamababymod.block.FridgeBlock> FRIDGE = BLOCKS.registerBlock("fridge", com.iamababymod.block.FridgeBlock::new, nursery().sound(SoundType.COPPER));
    public static final DeferredItem<BlockItem> FRIDGE_ITEM = ITEMS.registerSimpleBlockItem(FRIDGE);
    public static final Supplier<BlockEntityType<com.iamababymod.block.FridgeBlock.Entity>> FRIDGE_ENTITY = BLOCK_ENTITIES.register("fridge",
            () -> BlockEntityType.Builder.of(com.iamababymod.block.FridgeBlock.Entity::new, FRIDGE.get()).build(null));
    // Домашние вещи и телевизор
    public static final java.util.Map<com.iamababymod.block.HomeBlock.Kind, DeferredBlock<com.iamababymod.block.HomeBlock>> HOME = new java.util.EnumMap<>(com.iamababymod.block.HomeBlock.Kind.class);
    public static final java.util.Map<com.iamababymod.block.HomeBlock.Kind, DeferredItem<BlockItem>> HOME_ITEMS = new java.util.EnumMap<>(com.iamababymod.block.HomeBlock.Kind.class);

    static {
        for (com.iamababymod.block.HomeBlock.Kind kind : com.iamababymod.block.HomeBlock.Kind.values()) {
            DeferredBlock<com.iamababymod.block.HomeBlock> block = BLOCKS.registerBlock(kind.id, p -> new com.iamababymod.block.HomeBlock(p, kind),
                    nursery().lightLevel(state -> state.getValue(com.iamababymod.block.HomeBlock.RUN) ? kind.light : 0));
            HOME.put(kind, block);
            HOME_ITEMS.put(kind, ITEMS.registerSimpleBlockItem(block));
        }
    }

    public static final DeferredBlock<com.iamababymod.block.TvBlock> TV = BLOCKS.registerBlock("tv", com.iamababymod.block.TvBlock::new,
            nursery().sound(SoundType.COPPER).lightLevel(state -> state.getValue(com.iamababymod.block.TvBlock.LIT) ? 8 : 0));
    public static final DeferredItem<BlockItem> TV_ITEM = ITEMS.registerSimpleBlockItem(TV);
    public static final Supplier<BlockEntityType<com.iamababymod.block.TvBlock.Entity>> TV_ENTITY = BLOCK_ENTITIES.register("tv",
            () -> BlockEntityType.Builder.of(com.iamababymod.block.TvBlock.Entity::new, TV.get()).build(null));
    public static final DeferredBlock<com.iamababymod.block.DollhouseBlock> DOLLHOUSE = BLOCKS.registerBlock("dollhouse", com.iamababymod.block.DollhouseBlock::new,
            nursery().lightLevel(state -> state.getValue(com.iamababymod.block.DollhouseBlock.LAMPS) * 2));
    public static final DeferredItem<BlockItem> DOLLHOUSE_ITEM = ITEMS.registerSimpleBlockItem(DOLLHOUSE);
    public static final Supplier<BlockEntityType<com.iamababymod.block.DollhouseBlock.Entity>> DOLLHOUSE_ENTITY = BLOCK_ENTITIES.register("dollhouse",
            () -> BlockEntityType.Builder.of(com.iamababymod.block.DollhouseBlock.Entity::new, DOLLHOUSE.get()).build(null));
    public static final DeferredBlock<com.iamababymod.block.BirthdayCakeBlock> BIRTHDAY_CAKE = BLOCKS.registerBlock("birthday_cake", com.iamababymod.block.BirthdayCakeBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.5F).sound(SoundType.WOOL).noOcclusion()
                    .lightLevel(state -> state.getValue(com.iamababymod.block.BirthdayCakeBlock.LIT) ? 11 : 0));
    public static final DeferredItem<BlockItem> BIRTHDAY_CAKE_ITEM = ITEMS.registerSimpleBlockItem(BIRTHDAY_CAKE, new Item.Properties().stacksTo(1));
    public static final DeferredItem<com.iamababymod.item.GiftItem> GIFT_BOX = ITEMS.registerItem("gift_box", com.iamababymod.item.GiftItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<com.iamababymod.item.SockItem> SOCK = ITEMS.registerItem("universe_sock", com.iamababymod.item.SockItem::new,
            new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC));
    public static final DeferredItem<com.iamababymod.item.SemolinaItem> SEMOLINA = ITEMS.registerItem("semolina", com.iamababymod.item.SemolinaItem::new,
            new Item.Properties().stacksTo(16).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(7).saturationModifier(0.7F)
                    .usingConvertsTo(net.minecraft.world.item.Items.BOWL).build()));
    public static final DeferredItem<com.iamababymod.item.LoreItem> STICKERS = ITEMS.registerItem("stickers", com.iamababymod.item.LoreItem::new, new Item.Properties().durability(48));
    public static final DeferredItem<com.iamababymod.item.DiaryItem> DIARY = ITEMS.registerItem("diary", com.iamababymod.item.DiaryItem::new, new Item.Properties().stacksTo(1));
    /** Оладушки на завтрак. */
    public static final DeferredItem<Item> PANCAKES = ITEMS.registerSimpleItem("pancakes",
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationModifier(0.8F).build()));
    public static final DeferredItem<com.iamababymod.item.CareItem.Powder> BABY_POWDER = ITEMS.registerItem("baby_powder", com.iamababymod.item.CareItem.Powder::new, new Item.Properties().durability(24));
    public static final DeferredItem<com.iamababymod.item.CareItem.Cream> CHEEK_CREAM = ITEMS.registerItem("cheek_cream", com.iamababymod.item.CareItem.Cream::new, new Item.Properties().durability(12));

    private static BlockBehaviour.Properties nursery() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.5F).sound(SoundType.WOOD).noOcclusion();
    }

    public static final DeferredItem<DiaperItem> DIAPER = ITEMS.registerItem("diaper", DiaperItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<LookItem> USED_DIAPER = ITEMS.registerItem("used_diaper", LookItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<DiaperPackItem> DIAPER_PACK = ITEMS.registerItem("diaper_pack",
            p -> new DiaperPackItem(PACK_BLOCK.get(), p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<PacifierItem> PACIFIER = ITEMS.registerItem("pacifier", PacifierItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<BottleItem> EMPTY_BABY_BOTTLE = ITEMS.registerItem("empty_baby_bottle", BottleItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<BabyBottleItem> BABY_BOTTLE = ITEMS.registerItem("baby_bottle", BabyBottleItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<RattleItem> RATTLE = ITEMS.registerItem("rattle", RattleItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<com.iamababymod.item.TeetherItem> TEETHER = ITEMS.registerItem("teether", com.iamababymod.item.TeetherItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<OutfitItem> BODYSUIT = ITEMS.registerItem("bodysuit", p -> new OutfitItem(EquipmentSlot.CHEST, p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<OutfitItem> TUTU = ITEMS.registerItem("tutu", p -> new OutfitItem(EquipmentSlot.LEGS, p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<TightsItem> TIGHTS = ITEMS.registerItem("tights", TightsItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<OutfitItem> SUNDRESS = ITEMS.registerItem("sundress", p -> new OutfitItem(EquipmentSlot.CHEST, p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<OutfitItem> WARM_HAT = ITEMS.registerItem("warm_hat", p -> new OutfitItem(EquipmentSlot.HEAD, p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<OutfitItem> RUBBER_BOOTS = ITEMS.registerItem("rubber_boots", p -> new OutfitItem(EquipmentSlot.FEET, p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<OutfitItem> OVERALLS = ITEMS.registerItem("overalls", p -> new OutfitItem(EquipmentSlot.LEGS, p), new Item.Properties().stacksTo(1));
    public static final DeferredItem<com.iamababymod.item.PillowItem> PILLOW = ITEMS.registerItem("pillow", com.iamababymod.item.PillowItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<CatalogItem> CATALOG = ITEMS.registerItem("catalog", CatalogItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<com.iamababymod.item.AlbumItem> ALBUM = ITEMS.registerItem("album", com.iamababymod.item.AlbumItem::new, new Item.Properties().stacksTo(1));
    /** Телефон няни: только у неё в руке, у игрока не бывает. */
    public static final DeferredItem<Item> PHONE = ITEMS.registerSimpleItem("nanny_phone", new Item.Properties().stacksTo(1));
    public static final DeferredItem<DeferredSpawnEggItem> NANNY_EGG = ITEMS.registerItem("nanny_spawn_egg",
            p -> new DeferredSpawnEggItem(NANNY, 0x9AC8EE, 0xFFFFFF, p), new Item.Properties());

    public static final java.util.Map<com.iamababymod.item.SwaddleItem.Kind, DeferredItem<com.iamababymod.item.SwaddleItem>> SWADDLES = new java.util.EnumMap<>(com.iamababymod.item.SwaddleItem.Kind.class);

    static {
        for (com.iamababymod.item.SwaddleItem.Kind kind : com.iamababymod.item.SwaddleItem.Kind.values()) {
            SWADDLES.put(kind, ITEMS.registerItem("swaddle_" + kind.key(), p -> new com.iamababymod.item.SwaddleItem(kind, p), new Item.Properties().stacksTo(1)));
        }
    }

    public static final Supplier<CreativeModeTab> TAB = TABS.register("diapers", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.iamababymod.diapers"))
            .icon(() -> DiaperDesign.withLook(new ItemStack(DIAPER.get()), -1, Pattern.BUNNY))
            .displayItems((params, out) -> Catalog.all(out::accept)).build());

    public MyMod(IEventBus modBus, ModContainer container) {
        Legacy.config();
        Legacy.aliases(COMPONENTS, ATTACHMENTS, EFFECTS, SOUNDS, BLOCKS, BLOCK_ENTITIES, ENTITIES, ITEMS, TABS, RECIPES);
        COMPONENTS.register(modBus);
        ATTACHMENTS.register(modBus);
        EFFECTS.register(modBus);
        SOUNDS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
        RECIPES.register(modBus);

        modBus.addListener(MyMod::registerPayloads);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(NANNY.get(), NannyEntity.createAttributes().build());
            e.put(DREAM_SHEEP.get(), net.minecraft.world.entity.animal.Sheep.createAttributes().build());
            e.put(SIBLING.get(), net.minecraft.world.entity.Mob.createMobAttributes().build());
            e.put(LIVING_TEDDY.get(), com.iamababymod.entity.TeddyEntity.createAttributes().build());
            e.put(DREAM_TEDDY.get(), com.iamababymod.entity.TeddyEntity.createAttributes().build());
        });
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        modBus.addListener((net.neoforged.neoforge.event.ModMismatchEvent e) -> e.markResolved(Legacy.OLD));
        IEventBus game = NeoForge.EVENT_BUS;
        game.register(Legacy.class);
        game.register(com.iamababymod.diaper.Mood.class);
        game.register(DiaperLogic.class);
        game.register(PacifierLogic.class);
        game.register(SleepLogic.class);
        game.register(DrowsyLogic.class);
        game.register(com.iamababymod.diaper.BabyLogic.class);
        game.register(NannySpawner.class);
        game.register(NannyChat.class);
        game.register(NannyHouses.class);
        game.register(RescueLogic.class);
        game.register(MatLogic.class);
        game.register(com.iamababymod.diaper.SwaddleLogic.class);
        game.register(com.iamababymod.diaper.TightsLogic.class);
        game.register(com.iamababymod.diaper.ColdLogic.class);
        game.register(com.iamababymod.diaper.NurseryLogic.class);
        game.register(com.iamababymod.diaper.WeatherLogic.class);
        game.register(com.iamababymod.diaper.FortLogic.class);
        game.register(com.iamababymod.diaper.DreamLand.class);
        game.register(com.iamababymod.diaper.DreamToy.Events.class);
        game.register(com.iamababymod.entity.Errands.class);
        game.register(com.iamababymod.entity.NannyHide.class);
        game.register(com.iamababymod.entity.Party.class);
        game.register(com.iamababymod.diaper.TeddyBond.class);
        Guide.write();
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("27");
        registrar.playToClient(DiaperSyncPayload.TYPE, DiaperSyncPayload.STREAM_CODEC, DiaperSyncPayload::handle);
        registrar.playToClient(SleepStatePayload.TYPE, SleepStatePayload.STREAM_CODEC, SleepStatePayload::handle);
        registrar.playToClient(NannyDialogPayload.TYPE, NannyDialogPayload.STREAM_CODEC, NannyDialogPayload::handle);
        registrar.playToServer(NannyAnswerPayload.TYPE, NannyAnswerPayload.STREAM_CODEC, NannyAnswerPayload::handle);
        registrar.playToClient(DrowsyLogic.FallPayload.TYPE, DrowsyLogic.FallPayload.STREAM_CODEC, DrowsyLogic.FallPayload::handle);
        registrar.playToClient(MatLogic.Payload.TYPE, MatLogic.Payload.STREAM_CODEC, MatLogic.Payload::handle);
        registrar.playToClient(RescueLogic.Payload.TYPE, RescueLogic.Payload.STREAM_CODEC, RescueLogic.Payload::handle);
        registrar.playToServer(SleepLogic.StoryPayload.TYPE, SleepLogic.StoryPayload.STREAM_CODEC, SleepLogic.StoryPayload::handle);
        registrar.playToClient(com.iamababymod.diaper.DreamLand.Eyelids.TYPE, com.iamababymod.diaper.DreamLand.Eyelids.STREAM_CODEC, com.iamababymod.diaper.DreamLand.Eyelids::handle);
        registrar.playToServer(com.iamababymod.diaper.DreamLand.Wake.TYPE, com.iamababymod.diaper.DreamLand.Wake.STREAM_CODEC, com.iamababymod.diaper.DreamLand.Wake::handle);
        registrar.playToClient(com.iamababymod.diaper.DreamToy.Sync.TYPE, com.iamababymod.diaper.DreamToy.Sync.STREAM_CODEC, com.iamababymod.diaper.DreamToy.Sync::handle);
        registrar.playToServer(com.iamababymod.block.DollhouseBlock.Act.TYPE, com.iamababymod.block.DollhouseBlock.Act.STREAM_CODEC, com.iamababymod.block.DollhouseBlock.Act::handle);
        registrar.playToServer(TeddyLogic.Payload.TYPE, TeddyLogic.Payload.STREAM_CODEC, TeddyLogic.Payload::handle);
        registrar.playToServer(com.iamababymod.diaper.TightsLogic.Payload.TYPE, com.iamababymod.diaper.TightsLogic.Payload.STREAM_CODEC, com.iamababymod.diaper.TightsLogic.Payload::handle);
        registrar.playToClient(com.iamababymod.entity.BlushPayload.TYPE, com.iamababymod.entity.BlushPayload.STREAM_CODEC, com.iamababymod.entity.BlushPayload::handle);
        registrar.playToServer(com.iamababymod.entity.SeatEntity.Hop.TYPE, com.iamababymod.entity.SeatEntity.Hop.STREAM_CODEC, com.iamababymod.entity.SeatEntity.Hop::handle);
        registrar.playToServer(com.iamababymod.diaper.SwaddleLogic.Wriggle.TYPE, com.iamababymod.diaper.SwaddleLogic.Wriggle.STREAM_CODEC, com.iamababymod.diaper.SwaddleLogic.Wriggle::handle);
        registrar.playToServer(com.iamababymod.entity.StrollerEntity.Result.TYPE, com.iamababymod.entity.StrollerEntity.Result.STREAM_CODEC, com.iamababymod.entity.StrollerEntity.Result::handle);
        registrar.playToClient(com.iamababymod.diaper.Album.Open.TYPE, com.iamababymod.diaper.Album.Open.STREAM_CODEC, com.iamababymod.diaper.Album.Open::handle);
        registrar.playToClient(com.iamababymod.diaper.Diary.Open.TYPE, com.iamababymod.diaper.Diary.Open.STREAM_CODEC, com.iamababymod.diaper.Diary.Open::handle);
        registrar.playToClient(com.iamababymod.diaper.Mood.Sync.TYPE, com.iamababymod.diaper.Mood.Sync.STREAM_CODEC, com.iamababymod.diaper.Mood.Sync::handle);
        registrar.playToServer(com.iamababymod.diaper.Album.Turn.TYPE, com.iamababymod.diaper.Album.Turn.STREAM_CODEC, com.iamababymod.diaper.Album.Turn::handle);
        registrar.playToServer(com.iamababymod.block.TvBlock.Control.TYPE, com.iamababymod.block.TvBlock.Control.STREAM_CODEC, com.iamababymod.block.TvBlock.Control::handle);
        registrar.playToClient(com.iamababymod.block.TvBlock.Start.TYPE, com.iamababymod.block.TvBlock.Start.STREAM_CODEC, com.iamababymod.block.TvBlock.Start::handle);
        registrar.playToServer(com.iamababymod.diaper.Notebook.Strokes.TYPE, com.iamababymod.diaper.Notebook.Strokes.STREAM_CODEC, com.iamababymod.diaper.Notebook.Strokes::handle);
        registrar.playToServer(com.iamababymod.diaper.Notebook.Stick.TYPE, com.iamababymod.diaper.Notebook.Stick.STREAM_CODEC, com.iamababymod.diaper.Notebook.Stick::handle);
        registrar.playToServer(com.iamababymod.diaper.Drawing.Done.TYPE, com.iamababymod.diaper.Drawing.Done.STREAM_CODEC, com.iamababymod.diaper.Drawing.Done::handle);
        registrar.playToClient(com.iamababymod.diaper.Share.Ask.TYPE, com.iamababymod.diaper.Share.Ask.STREAM_CODEC, com.iamababymod.diaper.Share.Ask::handle);
        registrar.playToServer(com.iamababymod.entity.OtherMods.BossSaid.TYPE, com.iamababymod.entity.OtherMods.BossSaid.STREAM_CODEC, com.iamababymod.entity.OtherMods.BossSaid::handle);
        registrar.playToServer(RemovePacifierPayload.TYPE, RemovePacifierPayload.STREAM_CODEC, RemovePacifierPayload::handle);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private static Supplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }
}
