package com.iamababymod.entity;

import java.util.List;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.item.DiaperPackItem;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** Лавка няни: товар обновляется раз в игровой день, друзьям скидка. */
class NannyShop implements Merchant {
    private static final int STOCK = 6;

    private final NannyEntity nanny;
    private MerchantOffers offers = new MerchantOffers();
    private long stockDay = -1;
    @Nullable
    private Player customer;

    NannyShop(NannyEntity nanny) {
        this.nanny = nanny;
    }

    static int randomColor(RandomSource random) {
        return DyeColor.byId(random.nextInt(16)).getTextureDiffuseColor() & 0xFFFFFF;
    }

    void open(ServerPlayer player) {
        if (customer != null && customer != player) {
            return;
        }
        prepare(player);
        customer = player;
        openTradingScreen(player, nanny.getDisplayName(), 1);
    }

    /** Свежий товар и цены для этого покупателя. */
    void prepare(Player player) {
        restock();
        for (MerchantOffer offer : offers) {
            offer.resetSpecialPriceDiff();
            if (offer.getItemCostA().itemStack().is(Items.EMERALD)) {
                offer.addToSpecialPriceDiff(-nanny.discount(player)); // цена не опускается ниже 1
            }
        }
    }

    private void restock() {
        long day = nanny.level().getDayTime() / 24000;
        if (day == stockDay) {
            return;
        }
        stockDay = day;
        RandomSource random = nanny.getRandom();
        offers = new MerchantOffers();
        offers.add(new MerchantOffer(new ItemCost(Items.WHITE_WOOL, 12), new ItemStack(Items.EMERALD), STOCK, 0, 0));
        offers.add(new MerchantOffer(new ItemCost(Items.PAPER, 16), new ItemStack(Items.EMERALD), STOCK, 0, 0));
        sell(5, colored(new ItemStack(MyMod.DIAPER_PACK.get()), random));
        ItemStack full = colored(new ItemStack(MyMod.DIAPER_PACK.get()), random);
        full.set(MyMod.DIAPER_COUNT, DiaperPackItem.CAPACITY);
        sell(8, full);
        sell(3, colored(new ItemStack(MyMod.PACIFIER.get()), random));
        sell(6, hero(MyMod.DIAPER_PACK.get(), random));
        sell(6, hero(MyMod.DIAPER_PACK.get(), random));
        sell(4, hero(MyMod.PACIFIER.get(), random));
        sell(3, hero(MyMod.RATTLE.get(), random));
        sell(3, hero(MyMod.TEETHER.get(), random));
        sell(5, hero(MyMod.BODYSUIT.get(), random));
        sell(5, hero(MyMod.TUTU.get(), random));
        sell(4, hero(MyMod.TIGHTS.get(), random));
        sell(5, hero(MyMod.SUNDRESS.get(), random));
        sell(5, hero(MyMod.OVERALLS.get(), random));
        sell(3, hero(MyMod.WARM_HAT.get(), random));
        sell(3, hero(MyMod.RUBBER_BOOTS.get(), random));
        sell(2, hero(MyMod.BABY_BOTTLE.get(), random));
        sell(1, new ItemStack(MyMod.BABY_BOTTLE.get()));
        sell(1, new ItemStack(MyMod.CATALOG.get()));
        sell(2, new ItemStack(Items.COOKIE, 8));
        sell(6, new ItemStack(MyMod.TEDDY_ITEM.get()));
        sell(6, new ItemStack(MyMod.NIGHT_LIGHT_ITEM.get()));
        List<ItemStack> cribs = MyMod.CRIB_ITEMS.values().stream().map(crib -> new ItemStack(crib.get())).toList();
        sell(12, cribs.get(random.nextInt(cribs.size())));
        sell(5, new ItemStack(MyMod.MOBILE.get()));
        sell(4, new ItemStack(MyMod.CHANGING_MAT_ITEM.get()));
        sell(5, new ItemStack(MyMod.PLAYPEN_ITEM.get(), 4));
        sell(9, new ItemStack(MyMod.JUMPER_ITEM.get()));
        sell(7, new ItemStack(MyMod.HIGH_CHAIR_ITEM.get()));
        sell(9, new ItemStack(MyMod.SWING_ITEM.get()));
        sell(9, new ItemStack(MyMod.SLIDE_ITEM.get()));
        sell(4, new ItemStack(MyMod.SANDBOX_ITEM.get(), 4));
        sell(12, new ItemStack(MyMod.CAROUSEL_ITEM.get()));
        List<ItemStack> kites = MyMod.KITE_ITEMS.values().stream().map(kite -> new ItemStack(kite.get())).toList();
        sell(4, kites.get(random.nextInt(kites.size())));
        List<ItemStack> sleds = MyMod.SLED_ITEMS.values().stream().map(sled -> new ItemStack(sled.get())).toList();
        sell(6, sleds.get(random.nextInt(sleds.size())));
        sell(3, new ItemStack(MyMod.PILLOW.get()));
        sell(4, new ItemStack(MyMod.CUSHION_ITEM.get(), 8));
        sell(3, new ItemStack(MyMod.BLANKET_ITEM.get(), 6));
        List<ItemStack> swaddles = MyMod.SWADDLES.values().stream().map(swaddle -> new ItemStack(swaddle.get())).toList();
        sell(4, swaddles.get(random.nextInt(swaddles.size())));
        sell(8, new ItemStack(MyMod.DREAM_STAR.get()));
        sell(3, new ItemStack(MyMod.CRAYONS.get()));
        sell(2, new ItemStack(MyMod.STICKERS.get()));
        sell(10, new ItemStack(MyMod.DOLLHOUSE_ITEM.get()));
        sell(9, new ItemStack(MyMod.FRIDGE_ITEM.get()));
        sell(12, new ItemStack(MyMod.TV_ITEM.get()));
        List<ItemStack> home = MyMod.HOME_ITEMS.values().stream().map(thing -> new ItemStack(thing.get())).toList();
        sell(4, home.get(random.nextInt(home.size())));
        sell(6, new ItemStack(MyMod.BIRTHDAY_CAKE_ITEM.get()));
        sell(4, new ItemStack(MyMod.GIFT_BOX.get()));
        sell(1, new ItemStack(MyMod.SEMOLINA.get()));
        sell(2, new ItemStack(MyMod.BABY_POWDER.get()));
        sell(3, new ItemStack(MyMod.CHEEK_CREAM.get()));
        List<ItemStack> rockers = MyMod.ROCKER_ITEMS.values().stream().map(rocker -> new ItemStack(rocker.get())).toList();
        int first = random.nextInt(rockers.size()); // каждый день две разные
        sell(12, rockers.get(first));
        List<ItemStack> strollers = MyMod.STROLLER_ITEMS.values().stream().map(stroller -> new ItemStack(stroller.get())).toList();
        int one = random.nextInt(strollers.size());
        sell(14, strollers.get(one));
        sell(14, strollers.get((one + 1 + random.nextInt(strollers.size() - 1)) % strollers.size()));
        sell(12, rockers.get((first + 1 + random.nextInt(rockers.size() - 1)) % rockers.size()));
    }

    private void sell(int emeralds, ItemStack goods) {
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), goods, STOCK, 0, 0));
    }

    private static ItemStack colored(ItemStack stack, RandomSource random) {
        return DiaperDesign.withColor(stack, randomColor(random));
    }

    static ItemStack hero(net.minecraft.world.item.Item item, RandomSource random) {
        return DiaperDesign.withLook(new ItemStack(item), -1, DiaperDesign.Pattern.HEROES.get(random.nextInt(DiaperDesign.Pattern.HEROES.size())));
    }

    /** Покупатель ушёл далеко — закрываем лавку. */
    void tick() {
        if (customer != null && (!customer.isAlive() || nanny.distanceToSqr(customer) > 64)) {
            close();
        }
    }

    void close() {
        Player player = customer;
        customer = null;
        if (player != null) {
            player.closeContainer();
        }
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        Player before = customer;
        customer = player;
        if (player == null && before != null) {
            nanny.shopClosed(before);
        }
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return customer;
    }

    @Override
    public MerchantOffers getOffers() {
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {}

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        nanny.feel(NannyEntity.Mood.HAPPY, 60);
        nanny.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.3F, 1.3F);
        if (customer instanceof ServerPlayer player) {
            Milestones.award(player, "nanny_shop", "done");
        }
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {}

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {}

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.EXPERIENCE_ORB_PICKUP;
    }

    @Override
    public boolean isClientSide() {
        return nanny.level().isClientSide;
    }
}
