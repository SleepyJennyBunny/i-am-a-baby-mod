package com.iamababymod.item;

import com.iamababymod.diaper.SwaddleLogic;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Пелёнка с капюшоном: ПКМ, и ты в коконе поверх одежды. Выбраться: быстро жать Shift (SwaddleLogic). */
public class SwaddleItem extends LoreItem {
    public enum Kind {
        ROSE, SKY, BUNNY, KITTY, BEAR, WHALE, DUCK, STARS;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public final Kind kind;

    public SwaddleItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.getCooldowns().addCooldown(this, 15);
        if (player instanceof ServerPlayer who) {
            SwaddleLogic.wrap(who, kind);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}
