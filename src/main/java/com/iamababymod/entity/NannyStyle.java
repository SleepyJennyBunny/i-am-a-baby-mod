package com.iamababymod.entity;

import com.iamababymod.MyMod;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Внешность, сфира Древа Жизни и характер няни. Имена совпадают со STYLES в tools/gen_textures.py,
 * детали причёски — с частями NannyModel.
 */
public enum NannyStyle {
    /** Тиферет, красота. Мила и все няни из прошлых версий. */
    CLASSIC(Weapon.KATANA, 0xF48FB4, new int[] {55, 55, 65, 50}, new Manners(0.13F, 30, 3, 6, 1, 0, 3, 0.65), "bun", "bow"),
    /** Хесед, доброта. */
    SUNNY(Weapon.SPEAR, 0xFFB84D, new int[] {55, 70, 85, 25}, new Manners(0, 20, 9, 9, 1.3F, 45, 4, 0.6), "long", "straw_hat"),
    /** Гвура, строгость. */
    SAKURA(Weapon.KATANA, 0xE05A6E, new int[] {35, 35, 45, 95}, new Manners(0.24F, 36, 3, 5, 0.75F, 0, 5, 0.7), "ponytail", "flower"),
    /** Нецах, победа. */
    GINGER(Weapon.TWINS, 0xFF8A4C, new int[] {95, 85, 45, 70}, new Manners(0.13F, 30, 3, 6, 0.8F, 0, 3, 0.75), "braids", "kerchief"),
    /** Бина, понимание. */
    CHESTNUT(Weapon.SPEAR, 0xA98BE8, new int[] {30, 25, 65, 35}, new Manners(0.2F, 80, 3, 3, 1.1F, 10, 4, 0.55), "bob", "headband"),
    /** Ход, великолепие. */
    MAID(Weapon.SCYTHE, 0x6FC3F2, new int[] {60, 40, 60, 60}, new Manners(0.1F, 30, 4, 6, 1, 10, 3, 0.65), "twintails", "cap"),
    /** Хохма, мудрость. */
    SCHOLAR(Weapon.KATANA, 0x5F8DEB, new int[] {15, 50, 55, 80}, new Manners(0.16F, 30, 3, 6, 1.1F, 0, 1, 0.6), "bun", "beret"),
    /** Йесод, основа. */
    MOON(Weapon.SCYTHE, 0xB9C4F5, new int[] {25, 30, 75, 45}, new Manners(0.08F, 24, 5, 8, 1.6F, 15, 4, 0.5), "long", "flower"),
    /** Малхут, царство. */
    HONEY(Weapon.TWINS, 0x7CCF8A, new int[] {75, 75, 80, 55}, new Manners(0.08F, 30, 4, 7, 1.2F, 10, 3, 0.7), "puffs", "headband"),
    /** Кетер, венец. Тайная няня: сама не появляется, приходит к тому, кто стал другой няне родным. */
    KETER(Weapon.SCYTHE, 0xFFE27A, new int[] {35, 60, 90, 100}, new Manners(1, 1000, 1, 1, 1, 0, 1, 1), "long", "floor_hair");

    /** Характер по умолчанию: весёлость, разговорчивость, заботливость, пафос. */
    final int[] traits;
    public final Weapon weapon;
    /** Цвет её бусинки на браслете сестёр. */
    public final int bead;
    public final List<String> parts;
    public final Manners manners;

    /**
     * Как сестра играет. Прятки: шанс угадать место, на каком расстоянии (в квадрате) слышит хихиканье, сколько раз должна увидеть.
     * Подушки: уворачивается один раз из dodge, отдыхает в rest раз дольше, промахивается в miss случаях из ста, бросает один раз из toss. speed — шаг в прятках.
     * Особые привычки (подглядывает, поддаётся, засыпает) — в NannyHide и NannyPillow.
     */
    public record Manners(float guess, double hears, int sees, int dodge, float rest, int miss, int toss, double speed) {}

    /** Чем няня отгоняет плохишей; детали — в NannyModel. */
    public enum Weapon {
        KATANA, SCYTHE, SPEAR, TWINS;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    NannyStyle(Weapon weapon, int bead, int[] traits, Manners manners, String... parts) {
        this.weapon = weapon;
        this.bead = bead;
        this.traits = traits;
        this.manners = manners;
        this.parts = List.of(parts);
    }

    /** Любая няня, кроме тайной. */
    static NannyStyle random(RandomSource random) {
        return values()[random.nextInt(KETER.ordinal())];
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Что эта сестра готовит на завтрак. */
    ItemStack breakfast() {
        return switch (this) {
            case SUNNY, MOON -> new ItemStack(MyMod.PANCAKES.get(), 2);
            case SAKURA -> new ItemStack(Items.BREAD, 2);
            case GINGER -> new ItemStack(Items.COOKIE, 6);
            case CHESTNUT -> new ItemStack(Items.HONEY_BOTTLE);
            case MAID -> new ItemStack(Items.PUMPKIN_PIE);
            case SCHOLAR -> new ItemStack(Items.BAKED_POTATO, 2);
            case HONEY -> new ItemStack(Items.APPLE, 3);
            default -> new ItemStack(MyMod.SEMOLINA.get());
        };
    }

    /** Название сфиры: «Ход, великолепие». */
    public Component sefira() {
        return Component.translatable("nanny.iamababymod.sefira." + id());
    }

    Component battleCry() {
        return Component.translatable("nanny.iamababymod.arcana." + id());
    }
}
