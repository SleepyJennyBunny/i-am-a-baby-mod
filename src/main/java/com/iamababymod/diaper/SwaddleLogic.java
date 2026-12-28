package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import com.iamababymod.block.RockerBlock;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.SeatEntity;
import com.iamababymod.entity.Story;
import com.iamababymod.entity.StrollerEntity;
import com.iamababymod.item.SwaddleItem;
import com.iamababymod.item.SwaddleItem.Kind;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Пелёнка поверх одежды. Ручки внутри, поэтому в руки ничего не взять, а выбраться можно всегда и отовсюду: поворочаться,
 * быстро нажимая Shift. Удар или вода раскутывают сразу. Сам игрок закутывается просто; бантик вяжет няня или друг.
 * Предмет всё время лежит в рюкзаке, поэтому потерять его нельзя.
 */
public final class SwaddleLogic {
    /** Гусеничка ползёт втрое медленнее, зато прыжок летит вперёд. */
    public static final float CRAWL = 0.35F, HOP = 0.3F;
    public static final int HOPS = 10;
    /** Сколько раз поворочаться, чтобы выбраться. Если отдохнуть больше секунды, пелёнка понемногу садится обратно. */
    public static final int WRIGGLES = 8;
    private static final int REST = 20, SETTLE = 10;
    /** Друг держит кнопку: столько движений рук, ждём ответа, и сколько помнится согласие. */
    public static final int HANDS = 10;
    private static final int GAP = 9, ASK = 300, AGREED = 1200;

    private SwaddleLogic() {}

    public static boolean wrapped(Player player) {
        return player.getData(MyMod.DIAPER_DATA).swaddle > 0;
    }

    /** На ручках у няни, рулетиком. */
    public static boolean carried(Entity player) {
        return player.getVehicle() instanceof NannyEntity;
    }

    /** Лежит, а не сидит: в пелёнке туловище не поднять. */
    public static boolean lying(Player player) {
        return wrapped(player) && (carried(player) || player.getVehicle() instanceof StrollerEntity);
    }

    public static Kind kind(DiaperData d) {
        return Kind.values()[Math.clamp(d.swaddle - 1, 0, Kind.values().length - 1)];
    }

    public static boolean wrap(ServerPlayer player, Kind kind) {
        DiaperData d = DiaperLogic.data(player);
        if (d.matTicks > 0 || player.isInWater() || player.isFallFlying()) {
            DiaperLogic.say(player, Phrases.random("swaddle_not_now", player.getRandom()));
            return false;
        }
        d.swaddle = kind.ordinal() + 1;
        d.swaddleBow = false;
        d.swaddleHops = d.wriggles = 0;
        player.stopUsingItem();
        DiaperLogic.sync(player);
        DiaperLogic.play(player, MyMod.SOUND_WRAP.get(), 0.9F, 1);
        player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.8, player.getZ(), 12, 0.4, 0.5, 0.4, 0.02);
        DiaperLogic.say(player, Phrases.random("swaddle_on", player.getRandom()));
        Story.set(player, "swaddle");
        Milestones.award(player, "swaddle", "done");
        Milestones.award(player, "swaddles", kind.key());
        return true;
    }

    /** Последний штрих: бантик. Сам себе его не завяжешь, ручки внутри. */
    public static void bow(ServerPlayer player) {
        DiaperData d = DiaperLogic.data(player);
        if (d.swaddle == 0 || d.swaddleBow) {
            return;
        }
        d.swaddleBow = true;
        DiaperLogic.sync(player);
        DiaperLogic.play(player, MyMod.SOUND_POOF.get(), 0.5F, 1.4F);
        player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 2.1, player.getZ(), 4, 0.3, 0.1, 0.3, 0.02);
        DiaperLogic.say(player, Phrases.random("swaddle_bow", player.getRandom()));
        Story.set(player, "swaddle_bow");
    }

    public static void unwrap(ServerPlayer player, String phrase) {
        DiaperData d = DiaperLogic.data(player);
        if (d.swaddle == 0) {
            return;
        }
        d.swaddle = d.wriggles = 0;
        d.swaddleBow = false;
        DiaperLogic.sync(player);
        DiaperLogic.play(player, MyMod.SOUND_POOF.get(), 0.6F, 1.2F);
        if (carried(player)) { // без пелёнки сразу на ножки
            player.stopRiding();
        }
        DiaperLogic.say(player, Phrases.random(phrase, player.getRandom()));
    }

    /** Чем няня укутает: своей пелёнкой игрока, а если её нет, подарит. null — некуда положить подарок. */
    @Nullable
    public static Kind forNanny(NannyEntity nanny, ServerPlayer player) {
        SwaddleItem own = find(player, null);
        if (own == null) {
            own = MyMod.SWADDLES.get(Kind.values()[nanny.getStyle().ordinal() % Kind.values().length]).get();
            DiaperLogic.give(player, new ItemStack(own));
            if (find(player, null) == null) { // рюкзак полон, пелёнка лежит рядом
                return null;
            }
        }
        return own.kind;
    }

    private static SwaddleItem find(Player player, @Nullable Kind kind) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).getItem() instanceof SwaddleItem item && (kind == null || item.kind == kind)) {
                return item;
            }
        }
        return player.containerMenu.getCarried().getItem() instanceof SwaddleItem item && (kind == null || item.kind == kind) ? item : null;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && wrapped(player)) {
            tick(player);
        }
    }

    public static void tick(ServerPlayer player) {
        DiaperData d = DiaperLogic.data(player);
        d.swaddleRide = player.isPassenger() && !carried(player) ? d.swaddleRide + 1 : 0;
        if (d.swaddleRide == 12) { // поверх игровой подсказки «Shift, чтобы спешиться»
            DiaperLogic.say(player, Phrases.random("swaddle_lie", player.getRandom()));
        }
        if (d.matTicks > 0) {
            unwrap(player, "swaddle_off");
        } else if (player.hurtTime > 0 || player.isInWater() || player.isFallFlying() || !player.isAlive() || player.isSpectator()) {
            unwrap(player, "swaddle_burst");
        } else if (find(player, kind(d)) == null) { // пелёнку убрали или выбросили
            unwrap(player, "swaddle_off");
        } else if (d.wriggles > 0 && ++d.wriggleRest > REST && d.wriggleRest % SETTLE == 0) {
            d.wriggles--;
        }
    }

    // ---- Выпутаться ----

    /** Клиент -> сервер: разок поворочался. Нажатия считает клиент, потому что верхом игра сама отпускает Shift. */
    public record Wriggle() implements CustomPacketPayload {
        public static final Type<Wriggle> TYPE = new Type<>(MyMod.id("swaddle_wriggle"));
        public static final StreamCodec<ByteBuf, Wriggle> STREAM_CODEC = StreamCodec.unit(new Wriggle());

        public void handle(IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player) {
                wriggle(player);
            }
        }

        @Override
        public Type<Wriggle> type() {
            return TYPE;
        }
    }

    public static void wriggle(ServerPlayer player) {
        DiaperData d = DiaperLogic.data(player);
        if (d.swaddle == 0) {
            return;
        }
        d.wriggleRest = 0;
        if (++d.wriggles >= WRIGGLES) {
            unwrap(player, "swaddle_off");
            return;
        }
        DiaperLogic.sync(player); // остальные видят, как кокон ворочается
        DiaperLogic.play(player, MyMod.SOUND_FUSS.get(), 0.4F, 1 + d.wriggles * 0.04F);
        DiaperLogic.say(player, Component.translatable("message.iamababymod.wriggle", "■".repeat(d.wriggles) + "□".repeat(WRIGGLES - d.wriggles)));
    }

    /** Shift верхом обычно ссаживает сразу. В пелёнке сначала надо выпутаться. */
    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (event.isDismounting() && event.getEntityMounting() instanceof ServerPlayer player && wrapped(player) && player.isShiftKeyDown()
                && player.isAlive() && !DiaperLogic.data(player).letGo && event.getEntityBeingMounted() != null && !event.getEntityBeingMounted().isRemoved()) {
            event.setCanceled(true);
        }
    }

    /** Ссадить наверняка, даже если зажат Shift. */
    public static void letGo(ServerPlayer player) {
        DiaperData d = DiaperLogic.data(player);
        d.letGo = true;
        player.stopRiding();
        d.letGo = false;
    }

    /** Иначе игра сохранит няню вместе с вышедшим игроком и заберёт её из мира. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && carried(player)) {
            letGo(player);
        }
    }

    // ---- Ручки внутри ----

    private static boolean hidden(Player player, ICancellableEvent event) {
        if (wrapped(player) && !player.isSpectator()) {
            event.setCanceled(true);
            if (player instanceof ServerPlayer who) {
                DiaperLogic.say(who, Phrases.random("swaddle_hands", who.getRandom()));
            }
            return true;
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
        hidden(event.getEntity(), event);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDig(PlayerInteractEvent.LeftClickBlock event) {
        hidden(event.getEntity(), event);
    }

    /** Соску можно поймать и ртом. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!event.getItemStack().is(MyMod.PACIFIER) && hidden(event.getEntity(), event)) {
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    /** Плюхнуться в кровать или в качалку можно и без рук. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!wrapped(event.getEntity())) {
            return;
        }
        Block block = event.getLevel().getBlockState(event.getPos()).getBlock();
        if (block instanceof BedBlock || block instanceof RockerBlock) {
            event.setUseItem(TriState.FALSE);
        } else if (event.getItemStack().is(MyMod.PACIFIER)) {
            event.setUseBlock(TriState.FALSE);
        } else {
            hidden(event.getEntity(), event);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    private static boolean reachable(Entity target) {
        return target instanceof NannyEntity || target instanceof StrollerEntity || target instanceof SeatEntity || target instanceof Player;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTouchAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!reachable(event.getTarget()) && hidden(event.getEntity(), event)) {
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    // ---- Друг пеленает друга ----

    /** Просьба одного игрока к другому. Без согласия ничего не происходит. */
    private static final class Ask {
        final UUID from;
        long until, last;
        boolean agreed;
        int hands;

        Ask(UUID from, long until) {
            this.from = from;
            this.until = until;
        }
    }

    private static final Map<UUID, Ask> ASKS = new HashMap<>();

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTouch(PlayerInteractEvent.EntityInteract event) {
        Player who = event.getEntity();
        if (!(event.getTarget() instanceof Player friend)) {
            if (!reachable(event.getTarget()) && hidden(who, event)) {
                event.setCancellationResult(InteractionResult.FAIL);
            }
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND || who.isSpectator()) {
            return;
        }
        boolean agreed = who instanceof ServerPlayer w && friend instanceof ServerPlayer f && agree(w, f);
        boolean bow = wrapped(friend) && !friend.getData(MyMod.DIAPER_DATA).swaddleBow;
        if (agreed || wrapped(who)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
        } else if (bow || !wrapped(friend) && event.getItemStack().getItem() instanceof SwaddleItem) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
            if (who instanceof ServerPlayer w && friend instanceof ServerPlayer f) {
                bundle(w, f);
            }
        }
    }

    /** Кого попросили, тот щёлкает по просящему: можно. */
    public static boolean agree(ServerPlayer who, ServerPlayer from) {
        Ask ask = ASKS.get(who.getUUID());
        long now = who.level().getGameTime();
        if (ask == null || ask.agreed || now > ask.until || !ask.from.equals(from.getUUID())) {
            return false;
        }
        ask.agreed = true;
        ask.until = now + AGREED;
        DiaperLogic.say(who, Component.translatable("message.iamababymod.swaddle_yes", from.getDisplayName()));
        DiaperLogic.say(from, Component.translatable("message.iamababymod.swaddle_agreed", who.getDisplayName()));
        return true;
    }

    /** Одно движение рук. Пока кнопка зажата, игра шлёт их сама: сначала пелёнка, потом бантик. */
    public static void bundle(ServerPlayer who, ServerPlayer friend) {
        long now = who.level().getGameTime();
        Ask ask = ASKS.get(friend.getUUID());
        if (ask == null || now > ask.until || now < ask.until - AGREED || !ask.from.equals(who.getUUID())) {
            if (ask != null && !ask.from.equals(who.getUUID()) && now <= ask.until && now >= ask.until - AGREED) {
                DiaperLogic.say(who, Phrases.random("seat_taken", who.getRandom())); // уже ждёт ответа другому
                return;
            }
            ASKS.put(friend.getUUID(), new Ask(who.getUUID(), now + ASK));
            DiaperLogic.say(who, Component.translatable("message.iamababymod.swaddle_wait", friend.getDisplayName()));
            friend.sendSystemMessage(Component.translatable("message.iamababymod.swaddle_ask", who.getDisplayName()));
            return;
        }
        if (!ask.agreed) {
            return;
        }
        ask.hands = now - ask.last > GAP ? 1 : ask.hands + 1;
        ask.last = now;
        who.swing(ask.hands % 2 == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true); // ручки работают по очереди
        if (ask.hands % 5 == 1) {
            DiaperLogic.play(friend, MyMod.SOUND_FUSS.get(), 0.5F, 1.1F);
        }
        Component bar = Component.translatable(wrapped(friend) ? "message.iamababymod.swaddle_tying" : "message.iamababymod.swaddle_wrapping", "■".repeat(ask.hands) + "□".repeat(Math.max(0, HANDS - ask.hands)));
        DiaperLogic.say(who, bar);
        DiaperLogic.say(friend, bar);
        if (ask.hands < HANDS) {
            return;
        }
        ask.hands = 0;
        ask.until = now + AGREED;
        if (wrapped(friend)) {
            bow(friend);
            Story.set(who, "swaddled_friend");
            ASKS.remove(friend.getUUID());
        } else if (who.getMainHandItem().getItem() instanceof SwaddleItem item && wrap(friend, item.kind)) {
            DiaperLogic.give(friend, who.getMainHandItem().split(1)); // пелёнка уходит вместе с рулетиком
            if (find(friend, item.kind) == null) {
                unwrap(friend, "swaddle_off");
            } else {
                DiaperLogic.say(who, Component.translatable("message.iamababymod.swaddle_now_bow"));
            }
        }
    }

    // ---- На ручках ----

    /** Щека у стены не считается: няня держит крепко. */
    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypes.IN_WALL) && event.getEntity() instanceof Player player && carried(player)) {
            event.setCanceled(true);
        }
    }

    /** Прыг! Толчок вперёд считает клиент, звук и счёт сервер. */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof Player player) || !wrapped(player)) {
            return;
        }
        if (player.level().isClientSide) {
            if (player.isLocalPlayer() && player.zza != 0) {
                Vec3 push = Vec3.directionFromRotation(0, player.getYRot()).scale(HOP * Math.signum(player.zza));
                player.setDeltaMovement(player.getDeltaMovement().add(push));
            }
        } else if (player instanceof ServerPlayer who) {
            hop(who);
        }
    }

    public static void hop(ServerPlayer player) {
        DiaperData d = DiaperLogic.data(player);
        DiaperLogic.play(player, MyMod.SOUND_BOING.get(), 0.35F, 1.1F + Math.min(d.swaddleHops, 10) * 0.05F);
        if (++d.swaddleHops == HOPS) {
            DiaperLogic.say(player, Phrases.random("swaddle_ten", player.getRandom()));
            player.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1, player.getZ(), 16, 0.5, 0.6, 0.5, 0);
            for (NannyEntity nanny : player.level().getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(10), n -> !n.isAngryAt(player))) {
                nanny.feel(NannyEntity.Mood.HAPPY, 60);
            }
        }
    }
}
