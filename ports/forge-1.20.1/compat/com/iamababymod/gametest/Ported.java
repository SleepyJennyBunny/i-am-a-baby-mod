package com.iamababymod.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.DataResult;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** То, чем проверки пользуются в 1.21.1 и чего нет в 1.20.1. */
final class Ported {
    private Ported() {}

    static ServerPlayer join(ServerLevel level) {
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "rider"));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player);
        return player;
    }

    static CraftingContainer grid(int width, int height, List<ItemStack> items) {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        };
        CraftingContainer grid = new TransientCraftingContainer(menu, width, height);
        for (int i = 0; i < items.size(); i++) {
            grid.setItem(i, items.get(i));
        }
        return grid;
    }

    static AABB bounds(GameTestHelper h) {
        return new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(7, 7, 7)));
    }

    static <T> T value(DataResult<T> result) {
        return result.getOrThrow(false, error -> {});
    }

    static void useWithoutItem(BlockState state, Level level, Player player, BlockHitResult hit) {
        ItemStack held = player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        state.use(level, player, InteractionHand.MAIN_HAND, hit);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
    }

    /** Как в 1.21.1: никто не приходит сам, а то няня бросит дела и пойдёт рубить слизня. */
    static void peace(ServerLevel level) {
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        goodbye(level);
    }

    static void goodbye(ServerLevel level) {
        java.util.List<net.minecraft.world.entity.Entity> mobs = new java.util.ArrayList<>();
        level.getAllEntities().forEach(mobs::add);
        mobs.stream().filter(e -> e instanceof net.minecraft.world.entity.Mob).forEach(net.minecraft.world.entity.Entity::discard);
    }

    /** iamababymod:diaper[iamababymod:design="kitty"] -> iamababymod:diaper{"iamababymod:design":"kitty"}. */
    static String command(String line) {
        line = line.replaceAll("\\[dyed_color=(\\d+)]", "{display:{color:$1}}");
        return java.util.regex.Pattern.compile("\\[(iamababymod:\\w+)=([^\\],]+)]").matcher(line).replaceAll("{\"$1\":$2}");
    }
}
