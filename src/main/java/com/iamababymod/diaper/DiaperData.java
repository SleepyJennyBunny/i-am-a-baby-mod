package com.iamababymod.diaper;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.iamababymod.diaper.DiaperDesign.Pattern;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.world.item.ItemStack;

/** Состояние игрока (attachment iamababymod:diaper). */
public class DiaperData {
    public static final int WHITE = -1;

    public static final Codec<DiaperData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.optionalFieldOf("worn", false).forGetter(d -> d.worn),
            Codec.INT.optionalFieldOf("color", WHITE).forGetter(d -> d.color),
            Codec.BOOL.optionalFieldOf("used", false).forGetter(d -> d.used),
            Codec.INT.optionalFieldOf("ticksUntilUse", 0).forGetter(d -> d.ticksUntilUse),
            Codec.INT.optionalFieldOf("ticksSinceUsed", 0).forGetter(d -> d.ticksSinceUsed),
            Codec.BOOL.optionalFieldOf("pacifier", false).forGetter(d -> d.pacifier),
            Codec.INT.optionalFieldOf("pacifierColor", WHITE).forGetter(d -> d.pacifierColor),
            Pattern.CODEC.optionalFieldOf("design").forGetter(d -> Optional.ofNullable(d.hero)),
            Pattern.CODEC.optionalFieldOf("pacifierDesign").forGetter(d -> Optional.ofNullable(d.pacifierHero)),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("tights", ItemStack.EMPTY).forGetter(d -> d.tights),
            Codec.INT.optionalFieldOf("tightsLock", 0).forGetter(d -> d.tightsLock),
            Codec.INT.optionalFieldOf("chill", 0).forGetter(d -> d.chill),
            Codec.BOOL.optionalFieldOf("chilled", false).forGetter(d -> d.chilled),
            Codec.INT.optionalFieldOf("foodTaken", 0).forGetter(d -> d.foodTaken),
            DiaperArt.CODEC.optionalFieldOf("art", "").forGetter(d -> d.art),
            Codec.INT.optionalFieldOf("fill", 0).forGetter(d -> d.fill)
    ).apply(i, DiaperData::new));

    // Сохраняется
    public boolean worn;
    public int color = WHITE;
    public boolean used;
    public int ticksUntilUse;
    public int ticksSinceUsed;
    public boolean pacifier;
    public int pacifierColor = WHITE;
    /** Персонаж на подгузнике и на соске; null — обычный рисунок по цвету. */
    @Nullable
    public Pattern hero;
    @Nullable
    public Pattern pacifierHero;
    /** Колготки в своей ячейке и сколько тиков их ещё не снять (если надела няня). */
    public ItemStack tights = ItemStack.EMPTY;
    public int tightsLock;
    /** Насколько замёрз (до ColdLogic.FROZEN), замёрз ли совсем и сколько сытости забрал холод. */
    public int chill;
    public boolean chilled;
    public int foodTaken;

    /** Особый рисунок подгузника (DiaperArt) и насколько он намок: от 0 до FULL. */
    public String art = DiaperArt.NONE;
    public int fill;
    public static final int FULL = 4;

    /** Пелёнка: 0 или номер вида плюс один; прыжки подряд и когда завернулся (для клиента). Не сохраняется. */
    public int swaddle, swaddleHops, swaddleAt = -100;
    /** Бантик, сколько раз поворочался, сколько тиков отдыхает и когда ворочался (для клиента); letGo: ссадить, даже если зажат Shift. */
    public boolean swaddleBow, letGo;
    public int wriggles, wriggleRest, swaddleRide, wriggleAt = -100;

    /** Настроение: что уже отправлено клиенту и последнее дело, чтобы не считать его дважды. Не сохраняется. */
    public int moodSent = -1, funSent, lastDeedAt;
    public String lastDeed = "";

    /** Сколько тиков игрок в манеже; не сохраняется. */
    public int penTicks;

    // Состояние засыпания, не сохраняется
    public boolean wasInBed;
    public boolean asleep;
    public float calm;
    public int bedTicks;
    public int nextToss;
    public int sheep;
    public boolean nannyNear;
    public boolean teddyNear;
    public boolean lampNear;
    /** Лёг днём из-за сонливости. */
    public boolean napping;
    /** Сколько ещё лежать на земле, споткнувшись. */
    public int fallTicks;
    /** Сколько уютных вещей успокаивает спящего: от этого зависит, как сильно он ворочается. */
    public int cozy;
    /** Что снится: 0 — ничего, 1 — мультики, 2 — овечки, 3 — музыка. Сколько ещё тиков и на какую тему (0 — обычная кровать, дальше CribBlock.Kind). */
    public int dream;
    public int dreamTicks;
    public int theme;
    public boolean mobile;
    /** Стоит ли кроватка на любимом месте. */
    public boolean goodSpot;
    /** Последний сон для разговора с няней; -1 — ещё не спал. */
    public int lastDream = -1;
    /** Возвращение из Страны снов: через сколько тиков лечь обратно и куда. */
    public int backToBed;
    public net.minecraft.core.BlockPos bedPos = net.minecraft.core.BlockPos.ZERO;
    @Nullable
    public java.util.UUID backTo;
    public boolean backToRocker;
    /** Мишку обняли уже в кровати, няня уже поёт колыбельную, и когда ей напевать снова. */
    public boolean hugged;
    public boolean lullaby;
    public int nextHum;
    /** Пускают ли вообще в Страну снов: клиент показывает, чего для неё не хватает. */
    public boolean dreamsOpen;
    /** Глаза закрываются, а дальше Страна снов. */
    public boolean dreamland;
    /** Через сколько тиков после пробуждения няня скажет «доброе утро». */
    public int wakeDelay;
    /** Книжка перед сном: страница (0 — не читают) и когда перевернуть. */
    public int storyBook = -1;
    public int storyPage;
    public int nextPage;
    /** Возня на пеленальном коврике. */
    public int matTicks;
    public int matPhrase;
    public net.minecraft.core.BlockPos matPos = net.minecraft.core.BlockPos.ZERO;
    /** До какого тика в кровати на экране держится последняя фраза. */
    public int phraseUntil;

    public DiaperData() {}

    private DiaperData(boolean worn, int color, boolean used, int ticksUntilUse, int ticksSinceUsed, boolean pacifier, int pacifierColor,
            Optional<Pattern> hero, Optional<Pattern> pacifierHero, ItemStack tights, int tightsLock, int chill, boolean chilled, int foodTaken, String art, int fill) {
        this.worn = worn;
        this.color = color;
        this.used = used;
        this.ticksUntilUse = ticksUntilUse;
        this.ticksSinceUsed = ticksSinceUsed;
        this.pacifier = pacifier;
        this.pacifierColor = pacifierColor;
        this.hero = hero.orElse(null);
        this.pacifierHero = pacifierHero.orElse(null);
        this.tights = tights;
        this.tightsLock = tightsLock;
        this.chill = chill;
        this.chilled = chilled;
        this.foodTaken = foodTaken;
        this.art = art;
        this.fill = used ? Math.clamp(fill, 1, FULL) : 0;
    }

    public boolean isWet() {
        return worn && used;
    }

    public void clearDiaper() {
        worn = false;
        used = false;
        art = DiaperArt.NONE;
        fill = 0;
        color = WHITE;
        hero = null;
        ticksUntilUse = 0;
        ticksSinceUsed = 0;
    }
}
