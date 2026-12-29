package com.iamababymod.compat;

import com.mojang.serialization.Codec;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperData;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Состояние игрока. В 1.21 это attachment, в 1.20.1 — capability. */
public final class Attach {
    private static final Capability<Holder> DATA = CapabilityManager.get(new CapabilityToken<>() {});

    private Attach() {}

    public static DiaperData get(Player player) {
        return player.getCapability(DATA).orElseGet(() -> {
            player.reviveCaps(); // умерший игрок: данные ещё нужны, пока создаётся новый
            return player.getCapability(DATA).orElseGet(Holder::new);
        }).data;
    }

    @SubscribeEvent
    public static void onAttach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(MyMod.id("diaper"), new Holder());
        }
    }

    /** Возвращение из Края создаёт игрока заново, но это не смерть: всё остаётся на месте. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            Tag old = Holder.write(get(event.getOriginal()));
            event.getEntity().getCapability(DATA).ifPresent(now -> now.deserializeNBT(old));
        }
    }

    public static final class Holder implements ICapabilitySerializable<Tag> {
        private static final Codec<DiaperData> CODEC = DiaperData.CODEC;
        private DiaperData data = new DiaperData();
        private final LazyOptional<Holder> self = LazyOptional.of(() -> this);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
            return DATA.orEmpty(cap, self);
        }

        static Tag write(DiaperData data) {
            return CODEC.encodeStart(NbtOps.INSTANCE, data).result().orElseGet(CompoundTag::new);
        }

        @Override
        public Tag serializeNBT() {
            return write(data);
        }

        @Override
        public void deserializeNBT(Tag tag) {
            data = CODEC.parse(NbtOps.INSTANCE, tag).result().orElseGet(DiaperData::new);
        }
    }
}
