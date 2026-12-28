package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.item.BraceletItem;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Поручения сестёр. У каждой одно дело и одна бусинка; слова лежат в tools/dialog.txt (узлы e_*).
 * Метки Story: e_облик — взялся, b_облик — бусинка получена, sisters — все девять, secret — тайна рассказана.
 */
public final class Errands {
    private static final String DONE = "mymod_errands", FED = "fed";
    private static final int FLOWERS = 3, SEARCHES = 12;

    private Errands() {}

    /** Сколько раз надо сделать дело; 0 — считать нечего: нужны вещи или ответы. */
    public static int need(NannyStyle style) {
        return switch (style) {
            case SUNNY -> 3;
            case SAKURA, GINGER -> 1;
            case SCHOLAR -> 7;
            case HONEY -> 5;
            default -> 0;
        };
    }

    private static CompoundTag kept(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        CompoundTag all = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (!all.contains(DONE, Tag.TAG_COMPOUND)) {
            all.put(DONE, new CompoundTag());
        }
        return all.getCompound(DONE);
    }

    public static boolean has(Player player, NannyStyle style) {
        return Story.has(player, "b_" + style.id());
    }

    /** Поручение взято, а бусинки ещё нет. */
    private static boolean busy(Player player, NannyStyle style) {
        return Story.has(player, "e_" + style.id()) && !has(player, style);
    }

    /** Какие бусинки собраны: бит — номер облика. */
    public static int beads(Player player) {
        int mask = 0;
        for (NannyStyle style : NannyStyle.values()) {
            mask |= has(player, style) ? 1 << style.ordinal() : 0;
        }
        return mask;
    }

    public static boolean ready(ServerPlayer player, NannyStyle style) {
        return switch (style) {
            case CLASSIC -> flowers(player).size() >= FLOWERS;
            case MAID -> count(player, MyMod.BUNNY_BUTTON.get()) > 0;
            case MOON -> count(player, MyMod.DREAM_STAR.get()) > 0;
            default -> need(style) > 0 && kept(player).getInt(style.id()) >= need(style);
        };
    }

    private static Set<Item> flowers(Player player) {
        Set<Item> kinds = new HashSet<>();
        player.getInventory().items.stream().filter(s -> s.is(ItemTags.SMALL_FLOWERS)).forEach(s -> kinds.add(s.getItem()));
        return kinds;
    }

    private static int count(Player player, Item item) {
        return player.getInventory().items.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** Отдать няне то, что она просила. */
    static void take(ServerPlayer player, NannyStyle style) {
        switch (style) {
            case CLASSIC -> flowers(player).stream().limit(FLOWERS).forEach(kind -> takeOne(player, kind));
            case MAID -> takeOne(player, MyMod.BUNNY_BUTTON.get());
            case MOON -> takeOne(player, MyMod.DREAM_STAR.get());
            default -> {}
        }
    }

    private static void takeOne(Player player, Item item) {
        player.getInventory().items.stream().filter(s -> s.is(item)).findFirst().ifPresent(s -> s.shrink(1));
    }

    /** Шаг к поручению. Чужие и уже сделанные дела не считаются. */
    public static void did(ServerPlayer player, NannyStyle style) {
        CompoundTag kept = kept(player);
        int now = kept.getInt(style.id()) + 1, need = need(style);
        if (!busy(player, style) || now > need) {
            return;
        }
        kept.putInt(style.id(), now);
        progress(player, now, need);
    }

    private static void progress(ServerPlayer player, int now, int need) {
        player.displayClientMessage((now < need ? Component.translatable("message.iamababymod.errand.step", now, need) : Component.translatable("message.iamababymod.errand.ready")).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        DiaperLogic.play(player, SoundEvents.NOTE_BLOCK_BELL.value(), 0.6F, now < need ? 0.9F + 0.1F * now : 1.6F);
        player.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.2, player.getZ(), 8, 0.5, 0.5, 0.5, 0);
    }

    /** Нанизать бусинку; первая приходит вместе с браслетом. */
    static void bead(ServerPlayer player, NannyStyle style) {
        if (has(player, style)) {
            return;
        }
        Story.set(player, "b_" + style.id());
        bracelet(player);
        Milestones.award(player, "bead", "done");
        DiaperLogic.play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.2F);
        DiaperLogic.play(player, SoundEvents.NOTE_BLOCK_BELL.value(), 1, BraceletItem.pitch(style.ordinal()));
        int nine = (1 << NannyStyle.KETER.ordinal()) - 1;
        if ((beads(player) & nine) == nine) {
            Story.set(player, "sisters");
            Milestones.award(player, "sisters", "done");
        }
        if (style == NannyStyle.KETER) {
            Milestones.award(player, "secret", "done");
        }
        player.sendSystemMessage(Component.translatable("message.iamababymod.bead", Component.translatable("bead.iamababymod." + style.id()), Integer.bitCount(beads(player)), NannyStyle.values().length).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    static boolean carries(Player player) {
        return count(player, MyMod.BRACELET.get()) + (player.getOffhandItem().is(MyMod.BRACELET) ? 1 : 0) > 0;
    }

    /** Обновить бусинки на браслете, а если его нет, дать новый. */
    static void bracelet(ServerPlayer player) {
        int mask = beads(player);
        if (mask == 0) {
            return;
        }
        if (!carries(player)) {
            DiaperLogic.give(player, BraceletItem.with(mask));
            return;
        }
        player.getInventory().hasAnyMatching(s -> {
            if (s.is(MyMod.BRACELET)) {
                s.set(MyMod.BEADS, mask);
            }
            return false;
        });
    }

    // ---- Дела ----

    @SubscribeEvent
    public static void onFeed(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof Animal animal) || !busy(player, NannyStyle.SUNNY)
                || !animal.isFood(event.getItemStack()) || !animal.isBaby() && (animal.getAge() != 0 || !animal.canFallInLove())) {
            return;
        }
        ListTag fed = kept(player).getList(FED, Tag.TAG_INT_ARRAY);
        Tag id = NbtUtils.createUUID(animal.getUUID());
        if (!fed.contains(id)) { // трёх разных
            fed.add(id);
            kept(player).put(FED, fed);
            did(player, NannyStyle.SUNNY);
        }
    }

    @SubscribeEvent
    public static void onPlant(BlockEvent.EntityPlaceEvent event) {
        BlockState state = event.getPlacedBlock();
        if (event.getEntity() instanceof ServerPlayer player && (state.is(BlockTags.SAPLINGS) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.CROPS))) {
            did(player, NannyStyle.HONEY);
        }
    }

    /** Пуговка прячется в траве и листве; дольше двенадцати кустиков не прячется. */
    @SubscribeEvent
    public static void onRustle(BlockEvent.BreakEvent event) {
        BlockState state = event.getState();
        if (!(event.getPlayer() instanceof ServerPlayer player) || !busy(player, NannyStyle.MAID) || ready(player, NannyStyle.MAID)
                || !(state.is(BlockTags.LEAVES) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN))) {
            return;
        }
        CompoundTag kept = kept(player);
        int tries = kept.getInt("maid") + 1;
        kept.putInt("maid", tries);
        if (tries >= SEARCHES || player.getRandom().nextInt(8) == 0) {
            kept.putInt("maid", 0);
            BlockPos pos = event.getPos();
            ItemEntity found = new ItemEntity(player.level(), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, new ItemStack(MyMod.BUNNY_BUTTON.get()));
            found.setDeltaMovement(0, 0.25, 0);
            player.level().addFreshEntity(found);
            player.displayClientMessage(Component.translatable("message.iamababymod.errand.button").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            DiaperLogic.play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.6F);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BraceletItem.tick(player);
        if (player.tickCount % 20 == 7 && busy(player, NannyStyle.SCHOLAR) && !ready(player, NannyStyle.SCHOLAR) && player.getXRot() < -50 && starry(player)) {
            did(player, NannyStyle.SCHOLAR);
            var up = player.getEyePosition().add(player.getLookAngle().scale(6));
            player.serverLevel().sendParticles(ParticleTypes.END_ROD, up.x, up.y, up.z, 6, 0.4, 0.4, 0.4, 0.01);
        }
    }

    private static boolean starry(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        return level.isNight() && !level.isRaining() && level.canSeeSky(BlockPos.containing(player.getEyePosition()));
    }

    // ---- Гости ----

    /** Сестра, чьей бусинки ещё нет; null — собраны все. */
    @javax.annotation.Nullable
    static NannyStyle missing(ServerPlayer player) {
        var left = java.util.Arrays.stream(NannyStyle.values()).filter(s -> s != NannyStyle.KETER && !has(player, s)).toList();
        return left.isEmpty() ? null : left.get(player.getRandom().nextInt(left.size()));
    }
}
