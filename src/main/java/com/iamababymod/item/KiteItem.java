package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.KiteEntity;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Воздушный змей: ПКМ — запустить, ещё раз — смотать. Летает, пока катушка в руке. */
public class KiteItem extends Item {
    public enum Kind {
        BUNNY, WHALE, DINO, OCTOPUS;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private final Kind kind;

    public KiteItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public static boolean holds(Player player, Kind kind) {
        return player.getMainHandItem().getItem() instanceof KiteItem a && a.kind == kind || player.getOffhandItem().getItem() instanceof KiteItem b && b.kind == kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            KiteEntity flying = KiteEntity.of(player);
            if (flying != null) {
                flying.reel(player);
            } else if (level.isThundering()) {
                DiaperLogic.say(server, Phrases.random("kite_thunder", server.getRandom()));
            } else if (!level.canSeeSky(player.blockPosition().above())) {
                DiaperLogic.say(server, Phrases.random("kite_roof", server.getRandom()));
            } else {
                KiteEntity kite = new KiteEntity(MyMod.KITE.get(), level);
                kite.launch(server, kind);
                level.addFreshEntity(kite);
                level.playSound(null, player.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.7F, 0.8F);
                DiaperLogic.say(server, Phrases.random("kite_up", server.getRandom()));
            }
            player.getCooldowns().addCooldown(this, 15);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.iamababymod.kite.desc").withStyle(ChatFormatting.GRAY));
    }
}
