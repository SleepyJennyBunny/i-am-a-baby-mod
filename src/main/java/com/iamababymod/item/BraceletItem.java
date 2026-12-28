package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.NannyStyle;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Браслет сестёр: по бусинке от каждой няни. ПКМ поёт собранные ноты, на месте недостающих тишина. Полный укладывает монстров. */
public class BraceletItem extends LoreItem {
    public static final int ALL = (1 << NannyStyle.values().length) - 1;
    private static final int NOTE = 8, REST = 30 * 20;
    /** Порядок бусинок в песенке (номера обликов) и высота ноты каждой. Кетер в конце. */
    private static final int[] SONG = {8, 0, 1, 3, 4, 2, 5, 6, 7, 9}, TONE = {10, 13, 15, 18, 17, 13, 10, 8, 6, 6};
    /** Кто сейчас слушает: набор бусинок и тик. */
    private static final Map<Player, int[]> PLAYING = new WeakHashMap<>();

    public BraceletItem(Properties properties) {
        super(properties);
    }

    public static ItemStack with(int beads) {
        ItemStack stack = new ItemStack(MyMod.BRACELET.get());
        stack.set(MyMod.BEADS, beads);
        return stack;
    }

    public static int beads(ItemStack stack) {
        return stack.getOrDefault(MyMod.BEADS, 0) & ALL;
    }

    /** Высота ноты бусинки, как у нотного блока. */
    public static float pitch(int style) {
        for (int i = 0; i < SONG.length; i++) {
            if (SONG[i] == style) {
                return (float) Math.pow(2, (TONE[i] - 12) / 12.0);
            }
        }
        return 1;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player who, InteractionHand hand) {
        ItemStack stack = who.getItemInHand(hand);
        if (who instanceof ServerPlayer player) {
            int beads = beads(stack);
            player.getCooldowns().addCooldown(this, beads == ALL ? REST : SONG.length * NOTE + 10);
            PLAYING.put(player, new int[] {beads, 0});
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static void tick(ServerPlayer player) {
        int[] now = PLAYING.get(player);
        if (now == null) {
            return;
        }
        int t = now[1]++;
        if (t % NOTE != 0) {
            return;
        }
        ServerLevel level = player.serverLevel();
        int at = t / NOTE;
        if (at >= SONG.length) {
            PLAYING.remove(player);
            if (now[0] == ALL) {
                lullaby(player);
            }
            return;
        }
        if ((now[0] >> SONG[at] & 1) != 0) {
            float pitch = pitch(SONG[at]);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8F, pitch);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.PLAYERS, 0.5F, pitch);
            double angle = Math.PI * 2 * at / SONG.length;
            level.sendParticles(ParticleTypes.NOTE, player.getX() + Math.cos(angle) * 0.9, player.getY() + 1.6, player.getZ() + Math.sin(angle) * 0.9, 0, at / 10.0, 0, 0, 1);
        }
    }

    /** Песенка прозвучала целиком: монстры засыпают на ходу, царапины проходят, няни подпевают. */
    private static void lullaby(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        player.addEffect(new MobEffectInstance(MyMod.SAFE_ZONE, 200, 0));
        for (Monster monster : level.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(16))) {
            monster.setTarget(null);
            monster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 5));
            level.sendParticles(ParticleTypes.NOTE, monster.getX(), monster.getEyeY() + 0.5, monster.getZ(), 3, 0.3, 0.2, 0.3, 1);
        }
        for (NannyEntity nanny : level.getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(16), n -> n.isAlive() && n.getAction() == NannyEntity.Action.NONE)) {
            nanny.act(NannyEntity.Action.SING, 100);
        }
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 50, 2, 1, 2, 0.02);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), MyMod.SOUND_LULLABY.get(), SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        int beads = beads(stack);
        for (NannyStyle style : NannyStyle.values()) {
            if ((beads >> style.ordinal() & 1) != 0) {
                tooltip.add(Component.literal("• ").append(Component.translatable("bead.iamababymod." + style.id())).withStyle(s -> s.withColor(style.bead)));
            }
        }
        if (beads != ALL) {
            tooltip.add(Component.translatable("tooltip.iamababymod.beads", Integer.bitCount(beads), NannyStyle.values().length).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
