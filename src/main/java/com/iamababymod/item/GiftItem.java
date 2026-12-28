package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.DiaperLogic;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

/** Подарок с бантиком: ПКМ — развернуть. Внутри то, что положила няня, а если пусто — сюрприз. */
public class GiftItem extends LoreItem {
    public GiftItem(Properties properties) {
        super(properties);
    }

    public static ItemStack from(Component whom, ItemStack... inside) {
        ItemStack box = new ItemStack(MyMod.GIFT_BOX.get());
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(inside)));
        box.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.iamababymod.gift_box.from", whom).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)))));
        return box;
    }

    public static ItemStack hero(Item item, RandomSource random) {
        var heroes = DiaperDesign.Pattern.HEROES;
        return DiaperDesign.withLook(new ItemStack(item), -1, heroes.get(random.nextInt(heroes.size())));
    }

    private static ItemStack surprise(RandomSource random) {
        return switch (random.nextInt(8)) {
            case 0 -> new ItemStack(MyMod.TEDDY_ITEM.get());
            case 1 -> new ItemStack(MyMod.CRAYONS.get());
            case 2 -> new ItemStack(Items.COOKIE, 8);
            case 3 -> new ItemStack(Items.EMERALD, 3);
            case 4 -> hero(MyMod.TIGHTS.get(), random);
            case 5 -> hero(MyMod.BODYSUIT.get(), random);
            case 6 -> new ItemStack(MyMod.NIGHT_LIGHT_ITEM.get());
            default -> hero(MyMod.RATTLE.get(), random);
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player who, InteractionHand hand) {
        ItemStack box = who.getItemInHand(hand);
        if (who instanceof ServerPlayer player) {
            List<ItemStack> inside = box.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().toList();
            if (inside.isEmpty()) {
                inside = List.of(surprise(player.getRandom()));
            }
            box.consume(1, player);
            inside.forEach(stack -> DiaperLogic.give(player, stack));
            player.displayClientMessage(Component.translatable("message.iamababymod.gift_open", inside.getFirst().getHoverName()), true);
            DiaperLogic.play(player, SoundEvents.BUNDLE_REMOVE_ONE, 1, 0.8F);
            DiaperLogic.play(player, SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.5F, 1.5F);
            player.serverLevel().sendParticles(ParticleTypes.CHERRY_LEAVES, player.getX(), player.getY() + 1.6, player.getZ(), 14, 0.4, 0.3, 0.4, 0);
        }
        return InteractionResultHolder.sidedSuccess(who.getItemInHand(hand), level.isClientSide);
    }
}
