package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import com.iamababymod.item.DiaperItem;
import com.iamababymod.item.DiaperPackItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Возня на пеленальном коврике: игрок перекатывается, дрыгает ногами и воюет с липучками, потом надевает чистый подгузник. */
public final class MatLogic {
    public static final int TICKS = 160;
    /** Когда расстёгиваются липучки, когда всё прячет облако присыпки и надет чистый, когда липучки застёгиваются и когда похлопать. */
    public static final int OPEN = 14, SWAP = 78, CLOSE = 122, PAT = 146;
    private static final int PHRASE = 26;

    private MatLogic() {}

    public static void start(ServerPlayer player, BlockPos pos, float yaw) {
        DiaperData d = DiaperLogic.data(player);
        if (d.matTicks > 0) {
            return;
        }
        if (d.worn && !d.used) {
            DiaperLogic.say(player, Phrases.random("mat_clean", player.getRandom()));
            return;
        }
        if (findDiaper(player, false).isEmpty()) {
            DiaperLogic.say(player, Phrases.random("mat_none", player.getRandom()));
            return;
        }
        d.matTicks = TICKS;
        d.matPos = pos;
        player.teleportTo(player.serverLevel(), pos.getX() + 0.5, pos.getY() + 0.13, pos.getZ() + 0.5, yaw, 10);
        player.setForcedPose(Pose.SLEEPING);
        send(player, TICKS);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && DiaperLogic.data(player).matTicks > 0) {
            tick(player, DiaperLogic.data(player));
        }
    }

    public static void tick(ServerPlayer player, DiaperData d) {
        // Ударили, утащили или нажали Shift — возня окончена ничем
        if (player.hurtTime > 0 || player.isShiftKeyDown() || player.isPassenger() || !player.isAlive()
                || player.distanceToSqr(d.matPos.getBottomCenter()) > 2.5 || !player.level().getBlockState(d.matPos).is(MyMod.CHANGING_MAT)) {
            stop(player, d);
            return;
        }
        int done = TICKS - --d.matTicks;
        if (done % PHRASE == 2 && d.matTicks > 20) {
            int number = Phrases.numberExcept("mat", d.matPhrase, player.getRandom());
            d.matPhrase = number;
            DiaperLogic.say(player, Phrases.get("mat", number));
        }
        if (done == OPEN || done == OPEN + 9 || done == CLOSE || done == CLOSE + 9) {
            DiaperLogic.play(player, MyMod.SOUND_VELCRO.get(), 0.7F, done < SWAP ? 1 : 1.25F);
        }
        if (done == PAT || done == PAT + 6) {
            DiaperLogic.play(player, MyMod.SOUND_POOF.get(), 0.7F, 1.1F);
        }
        if (done == SWAP && !swap(player)) {
            stop(player, d);
            return;
        }
        if (wriggles(done) && done % 11 == 0) {
            DiaperLogic.play(player, player.getRandom().nextBoolean() ? MyMod.SOUND_FUSS.get() : MyMod.SOUND_CRINKLE.get(), 0.7F, 0.9F + player.getRandom().nextFloat() * 0.3F);
            player.serverLevel().sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(MyMod.DIAPER.get())),
                    player.getX(), player.getY() + 0.4, player.getZ(), 5, 0.35, 0.2, 0.35, 0.08);
            player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.3, player.getZ(), 2, 0.4, 0.1, 0.4, 0.02);
        }
        if (d.matTicks > 0) {
            return;
        }
        stop(player, d);
        DiaperLogic.say(player, Phrases.random("mat_done", player.getRandom()));
        player.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1, player.getZ(), 14, 0.5, 0.6, 0.5, 0);
        Milestones.award(player, "mat", "done");
        com.iamababymod.entity.Story.set(player, "mat_done");
    }

    /** Когда игрок дрыгает ногами, а не лежит смирно. */
    public static boolean wriggles(int done) {
        return done > OPEN + 14 && done < SWAP - 8 || done > SWAP + 14 && done < CLOSE - 6;
    }

    /** Пуф! Пока не осело облако, чистый подгузник уже на месте. */
    private static boolean swap(ServerPlayer player) {
        ItemStack diaper = findDiaper(player, true);
        if (diaper.isEmpty() || !DiaperLogic.applyDiaper(player, player, diaper)) {
            return false;
        }
        DiaperLogic.play(player, MyMod.SOUND_PUFF.get(), 0.9F, 1);
        player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.5, player.getZ(), 45, 0.45, 0.2, 0.45, 0.03);
        return true;
    }

    private static void stop(ServerPlayer player, DiaperData d) {
        d.matTicks = 0;
        player.setForcedPose(null);
        send(player, 0);
    }

    /** Чистый подгузник: из рук, из рюкзака, потом из пачки. take — достать, иначе только посмотреть. */
    private static ItemStack findDiaper(ServerPlayer player, boolean take) {
        for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.getItem() instanceof DiaperItem) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof DiaperItem) {
                return stack;
            }
        }
        for (ItemStack pack : player.getInventory().items) {
            int count = pack.getItem() instanceof DiaperPackItem ? DiaperPackItem.count(pack) : 0;
            if (count > 0) {
                ItemStack diaper = DiaperDesign.like(new ItemStack(MyMod.DIAPER.get()), pack);
                if (take && !player.hasInfiniteMaterials()) {
                    if (count == 1) {
                        pack.shrink(1);
                    } else {
                        pack.set(MyMod.DIAPER_COUNT, count - 1);
                    }
                }
                return diaper;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void send(ServerPlayer player, int ticks) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new Payload(player.getId(), ticks));
    }

    /** Сервер -> все, кто видит игрока: возня началась (столько тиков) или закончилась (0). */
    public record Payload(int entityId, int ticks) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(MyMod.id("changing_mat"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Payload::entityId, ByteBufCodecs.VAR_INT, Payload::ticks, Payload::new);

        public void handle(IPayloadContext context) {
            if (context.player().level().getEntity(entityId) instanceof Player player) {
                player.getData(MyMod.DIAPER_DATA).matTicks = ticks;
                player.setForcedPose(ticks > 0 ? Pose.SLEEPING : null);
            }
        }

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }
}
