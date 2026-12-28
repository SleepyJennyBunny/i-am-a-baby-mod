package com.iamababymod.entity;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Взрослый житель при первой загрузке один раз «бросает кубик»: шанс появления няни задаётся в настройках. */
public final class NannySpawner {
    private static final String ROLLED = "mymod_nanny_rolled";
    private static final double SPACING = 48;
    /** Сущности нельзя добавлять прямо во время загрузки чанка, поэтому жители ждут в очереди. */
    private static final List<Villager> WAITING = new ArrayList<>();

    private NannySpawner() {}

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && event.getEntity() instanceof Villager villager && !villager.isBaby()) {
            WAITING.add(villager);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (WAITING.isEmpty() || event.getServer().getTickCount() % 20 != 0) {
            return;
        }
        Iterator<Villager> it = WAITING.iterator();
        while (it.hasNext()) {
            Villager villager = it.next();
            if (villager.isRemoved()) {
                it.remove();
            } else if (((ServerLevel) villager.level()).isPositionEntityTicking(villager.blockPosition())) {
                it.remove();
                if (!NannyHouses.check(villager) && !villager.getPersistentData().getBoolean(ROLLED)) {
                    roll(villager);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WAITING.clear();
    }

    private static void roll(Villager villager) {
        villager.getPersistentData().putBoolean(ROLLED, true);
        if (villager.getRandom().nextInt(100) < Config.NANNY_CHANCE.get()) {
            spawnNear(villager);
        }
    }

    /** Возвращает false, если рядом уже есть няня. */
    public static boolean spawnNear(Villager villager) {
        ServerLevel level = (ServerLevel) villager.level();
        if (!level.getEntitiesOfClass(NannyEntity.class, villager.getBoundingBox().inflate(SPACING)).isEmpty()) {
            return false;
        }
        BlockPos pos = villager.blockPosition();
        NannyEntity nanny = MyMod.NANNY.get().create(level);
        if (nanny == null) {
            return false;
        }
        nanny.moveTo(villager.getX(), villager.getY(), villager.getZ(), villager.getYRot(), 0);
        nanny.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        return level.addFreshEntity(nanny);
    }
}
