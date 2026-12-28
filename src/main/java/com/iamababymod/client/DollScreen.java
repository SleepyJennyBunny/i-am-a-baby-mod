package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.iamababymod.block.DollhouseBlock;
import com.iamababymod.block.DollhouseBlock.Act;
import com.iamababymod.block.DollhouseBlock.Doll;
import com.iamababymod.block.DollhouseBlock.Room;
import com.iamababymod.block.DollhouseBlock.Spot;
import com.iamababymod.block.Look;
import com.iamababymod.diaper.DreamToy;
import com.iamababymod.entity.NannyStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Играем в кукольный домик: слева полочка с куколками, посередине домик, справа чьё-то желание. Куколок таскают мышкой. */
public class DollScreen extends Screen {
    private static final int CELL_W = 25, CELL_H = 38, SPEECH = 4500, TOYS = 100;

    private final BlockPos pos;
    private float size, left, top;
    private int shelfX, shelfY, panelX, panelW;
    /** Кого держим, где был курсор и покачивание куклы в руке. */
    private int held = -1;
    /** На полочке сонные игрушки, а не куколки. Их номера в руке идут с TOYS. */
    private boolean toys;
    private double mouseX, mouseY;
    private float swing;
    private int heard, granted;
    private long heardAt, grantedAt;

    public DollScreen(BlockPos pos) {
        super(Component.translatable("block.iamababymod.dollhouse"));
        this.pos = pos;
        DollhouseBlock.Entity house = house();
        heard = house == null ? 0 : house.sayCount;
        granted = house == null ? 0 : house.wishes;
    }

    private DollhouseBlock.Entity house() {
        return net.minecraft.client.Minecraft.getInstance().level != null
                && net.minecraft.client.Minecraft.getInstance().level.getBlockEntity(pos) instanceof DollhouseBlock.Entity house ? house : null;
    }

    @Override
    protected void init() {
        double gui = minecraft.getWindow().getGuiScale();
        double most = Math.min((height - 14) / (double) DollhouseBlock.HEIGHT, (width - 164) / (double) DollhouseBlock.WIDTH);
        size = (float) Math.max(Math.floor(most * gui) / gui, 0.9); // целое число точек экрана на точку картинки
        left = (width - DollhouseBlock.WIDTH * size) / 2;
        top = (height - DollhouseBlock.HEIGHT * size) / 2;
        shelfX = Math.max(3, (int) (left - CELL_W * 3) / 2);
        shelfY = Math.max(16, (height - CELL_H * 5) / 2 + 4);
        panelX = (int) (left + DollhouseBlock.WIDTH * size) + 6;
        panelW = Math.min(110, width - panelX - 4);
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(panelX, height - 26, panelW, 20).build());
    }

    private double toX(double x) {
        return (x - left) / size;
    }

    private double toY(double y) {
        return (y - top) / size;
    }

    /** Куколки на полочке: все, кого нет в домике. У каждой своё место. */
    private List<Integer> shelf(DollhouseBlock.Entity house) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < DollhouseBlock.DOLLS; i++) {
            if (i != NannyStyle.KETER.ordinal() || house.keter) {
                out.add(i);
            }
        }
        return out;
    }

    public void showToys(boolean on) {
        toys = on;
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1.2F));
    }

    private int toyAt(double x, double y) {
        int cx = Mth.floor((x - shelfX) / CELL_W), cy = Mth.floor((y - shelfY) / CELL_H);
        return cx < 0 || cx > 2 || cy < 0 || cy > 4 ? -1 : cy * 3 + cx;
    }

    private static boolean placed(DollhouseBlock.Entity house, int toy) {
        return house.decos.stream().anyMatch(d -> d.toy() == toy);
    }

    private void send(int kind, int a, int b, int c) {
        PacketDistributor.sendToServer(new Act(pos, kind, a, b, c));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        DollhouseBlock.Entity house = house();
        if (house == null || super.mouseClicked(x, y, button)) {
            return true;
        }
        mouseX = x;
        mouseY = y;
        double hx = toX(x), hy = toY(y);
        for (int i = house.dolls.size() - 1; i >= 0; i--) {
            Doll doll = house.dolls.get(i);
            boolean lying = doll.spot() == Spot.BED;
            int feet = doll.room().floor - (doll.spot() == Spot.SOFA ? 8 : doll.spot() == Spot.HORSE ? 14 : 0);
            if (Math.abs(hx - doll.x()) <= (lying ? 18 : 11) && hy <= feet && hy >= feet - (lying ? 27 : 36)) {
                held = doll.who();
                return true;
            }
        }
        for (Room room : Room.values()) {
            if (DollArt.overLamp(room, hx, hy)) {
                send(Act.LAMP, room.ordinal(), 0, 0);
                return true;
            }
        }
        for (int i = house.decos.size() - 1; i >= 0; i--) {
            DollhouseBlock.Deco deco = house.decos.get(i);
            if (Math.abs(hx - deco.x()) <= 9 && hy <= deco.y() && hy >= deco.y() - ToyArt.SIZE) {
                held = TOYS + deco.toy();
                return true;
            }
        }
        if (x >= shelfX - 3 && x < shelfX + CELL_W * 3 + 3 && y >= shelfY - 13 && y < shelfY) {
            showToys(x >= shelfX + CELL_W * 1.5);
            return true;
        }
        if (toys) {
            int i = toyAt(x, y);
            if (i >= 0 && DreamToy.values()[i].in(DreamToy.mine) && !placed(house, i)) {
                held = TOYS + i;
            }
            return true;
        }
        List<Integer> shelf = shelf(house);
        for (int i = 0; i < shelf.size(); i++) {
            int cx = shelfX + i % 3 * CELL_W, cy = shelfY + i / 3 * CELL_H;
            if (x >= cx && x < cx + CELL_W && y >= cy && y < cy + CELL_H && house.doll(shelf.get(i)) == null) {
                held = shelf.get(i);
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        swing = Mth.clamp(swing + (float) dx * 2.5F, -35, 35);
        mouseX = x;
        mouseY = y;
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        DollhouseBlock.Entity house = house();
        if (held >= TOYS && house != null) {
            Room room = Room.at(toX(x), toY(y));
            int toy = held - TOYS;
            if (room == null) {
                send(Act.UNTOY, toy, 0, 0);
            } else if (!placed(house, toy) && house.decos.size() >= DollhouseBlock.DECOS) {
                minecraft.player.displayClientMessage(Component.translatable("message.iamababymod.dollhouse_toys_full"), true);
            } else {
                send(Act.TOY, toy, Mth.clamp((int) toX(x), 0, DollhouseBlock.WIDTH), Mth.clamp((int) toY(y) + ToyArt.SIZE / 2, 0, DollhouseBlock.HEIGHT) << 3 | room.ordinal());
            }
        } else if (held >= 0 && house != null) {
            Room room = Room.at(toX(x), toY(y));
            if (room != null) {
                if (house.doll(held) == null && house.dolls.size() >= DollhouseBlock.MOST) {
                    minecraft.player.displayClientMessage(Component.translatable("message.iamababymod.dollhouse_full"), true);
                } else {
                    send(Act.PLACE, held, Mth.clamp((int) toX(x), 0, DollhouseBlock.WIDTH), room.ordinal());
                }
            } else if (house.doll(held) != null) {
                send(Act.REMOVE, held, 0, 0);
            }
        }
        held = -1;
        return super.mouseReleased(x, y, button);
    }

    /** Для показа: взять куклу и подержать над точкой домика. */
    public void holdForTest(int who, float x, float y) {
        held = who;
        mouseX = left + x * size;
        mouseY = top + y * size;
    }

    public void act(int kind, int a, int b, int c) {
        send(kind, a, b, c);
    }

    @Override
    public void tick() {
        swing *= 0.8F;
        DollhouseBlock.Entity house = house();
        if (house == null || minecraft.player.distanceToSqr(pos.getCenter()) > 64) {
            onClose();
            return;
        }
        if (house.sayCount != heard) {
            heard = house.sayCount;
            heardAt = Util.getMillis();
        }
        if (house.wishes != granted) {
            granted = house.wishes;
            grantedAt = Util.getMillis();
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        renderTransparentBackground(g);
        DollhouseBlock.Entity house = house();
        if (house == null) {
            return;
        }
        // полочка
        int w = CELL_W * 3;
        g.fill(shelfX - 3, shelfY - 13, shelfX + w + 3, shelfY + CELL_H * 5 + 3, 0xFFB9557F);
        g.fill(shelfX - 2, shelfY - 12, shelfX + w + 2, shelfY + CELL_H * 5 + 2, 0xFFFFE9F1);
        for (int i = 0; i < 5; i++) {
            g.fill(shelfX - 2, shelfY + (i + 1) * CELL_H - 1, shelfX + w + 2, shelfY + (i + 1) * CELL_H + 1, 0xFFE8B48A);
        }
        g.fill(toys ? shelfX - 2 : shelfX + w / 2, shelfY - 12, toys ? shelfX + w / 2 : shelfX + w + 2, shelfY - 1, 0xFFE9B7CD);
        small(g, Component.translatable("gui.iamababymod.dollhouse.shelf"), shelfX + w / 4F, shelfY - 9, 0.75F, toys ? 0xFFA8708A : 0xFF8A3A60);
        small(g, Component.translatable("gui.iamababymod.dollhouse.toys"), shelfX + w * 3 / 4F, shelfY - 9, 0.75F, toys ? 0xFF8A3A60 : 0xFFA8708A);
    }

    private void small(GuiGraphics g, Component text, float x, float y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, text, -font.width(text) / 2, 0, color, false);
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        DollhouseBlock.Entity house = house();
        if (house == null) {
            return;
        }
        g.flush();
        float time = Util.getMillis() % 10000000 / 50F;
        PoseStack pose = g.pose();
        List<Integer> shelf = shelf(house);
        int tip = -1;
        Component toyTip = toys ? toyShelf(g, house, mx, my) : null;
        for (int i = 0; i < shelf.size() && !toys; i++) {
            int who = shelf.get(i), cx = shelfX + i % 3 * CELL_W, cy = shelfY + i / 3 * CELL_H;
            boolean over = mx >= cx && mx < cx + CELL_W && my >= cy && my < cy + CELL_H;
            if (house.doll(who) == null && who != held) {
                pose.pushPose();
                pose.translate(cx + CELL_W / 2F, cy + CELL_H - 1 - (over && held < 0 ? 2 : 0), 1);
                DollArt.doll(DollArt.SCREEN, pose, who, over ? 1 : 0, 0, minecraft.player.getUUID());
                pose.popPose();
                tip = over && held < 0 ? who : tip;
            }
        }
        // домик
        String look = house.getBlockState().getBlock() instanceof DollhouseBlock ? house.getBlockState().getValue(Look.PROPERTY).getSerializedName() : "pink";
        pose.pushPose();
        pose.translate(left, top, 0);
        pose.scale(size, size, 1);
        DollArt.whole(DollArt.SCREEN, pose, DollArt.layer("back_" + look));
        DollArt.whole(DollArt.SCREEN, pose, DollArt.layer("things"));
        for (DollhouseBlock.Deco deco : house.decos) {
            if (TOYS + deco.toy() != held) {
                ToyArt.inHouse(DollArt.SCREEN, pose, deco, time);
            }
        }
        for (Doll doll : house.dolls) {
            if (doll.who() != held) {
                DollArt.inHouse(DollArt.SCREEN, pose, doll, time, house.you);
            }
        }
        DollArt.whole(DollArt.SCREEN, pose, DollArt.layer("over"));
        for (Room room : Room.values()) {
            if ((house.lamps >> room.ordinal() & 1) == 0) {
                dark(g, room);
            }
        }
        g.flush();
        for (DollhouseBlock.Deco deco : house.decos) { // лампочка погасла, а эти светятся
            if (TOYS + deco.toy() != held && DreamToy.values()[deco.toy()].glows && (house.lamps >> deco.room().ordinal() & 1) == 0) {
                ToyArt.inHouse(DollArt.SCREEN, pose, deco, time);
            }
        }
        DollArt.whole(DollArt.SCREEN, pose, DollArt.layer("frame_" + look));
        for (Doll doll : house.dolls) {
            if (doll.who() != held) {
                extras(g, doll, time);
            }
        }
        // куда поставим
        Room under = held < 0 || held >= TOYS ? null : Room.at(toX(mouseX), toY(mouseY));
        if (under != null) {
            for (Spot spot : Spot.values()) {
                if (spot.room == under) {
                    float glow = 0.5F + Mth.sin(time * 0.3F) * 0.3F;
                    g.fill(spot.x - 8, under.floor - 2, spot.x + 8, under.floor, (int) (glow * 255) << 24 | 0xFFE27A);
                }
            }
        }
        bubbles(g, house, time);
        pose.popPose();
        g.flush();
        wish(g, house, time);
        if (held >= TOYS) {
            pose.pushPose();
            pose.translate(mouseX, mouseY + ToyArt.SIZE / 2F * size, 350);
            pose.scale(size * 1.1F, size * 1.1F, 1);
            pose.mulPose(Axis.ZP.rotationDegrees(swing * 0.5F));
            ToyArt.toy(DollArt.SCREEN, pose, DreamToy.values()[held - TOYS]);
            pose.popPose();
        } else if (held >= 0) {
            pose.pushPose();
            pose.translate(mouseX, mouseY + 14 * size, 350);
            pose.scale(size * 1.1F, size * 1.1F, 1);
            pose.translate(0, -30, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(swing));
            pose.translate(0, 30, 0);
            Doll old = house.doll(held);
            DollArt.doll(DollArt.SCREEN, pose, held, 1, old == null ? 0 : old.hat(), house.doll(held) == null ? minecraft.player.getUUID() : house.you);
            pose.popPose();
        } else if (toyTip != null) {
            g.renderTooltip(font, font.split(toyTip, 170), mx, my);
        } else if (tip >= 0) {
            g.renderTooltip(font, Component.translatable(DollhouseBlock.name(tip)), mx, my);
        } else {
            for (Room room : Room.values()) {
                if (DollArt.overLamp(room, toX(mx), toY(my))) {
                    g.renderTooltip(font, Component.translatable("gui.iamababymod.dollhouse.lamp"), mx, my);
                }
            }
        }
    }

    /** Коллекция из Страны снов: найденное можно брать, остальное пока тени. Возвращает подсказку под курсором. */
    private Component toyShelf(GuiGraphics g, DollhouseBlock.Entity house, int mx, int my) {
        Component tip = null;
        for (DreamToy toy : DreamToy.values()) {
            int i = toy.ordinal(), cx = shelfX + i % 3 * CELL_W, cy = shelfY + i / 3 * CELL_H;
            boolean own = toy.in(DreamToy.mine), over = held < 0 && toyAt(mx, my) == i;
            if (!placed(house, i) && held != TOYS + i) {
                g.pose().pushPose();
                g.pose().translate(cx + CELL_W / 2F, cy + CELL_H - (toy.hangs ? 10 : 1) - (over && own ? 2 : 0), 1);
                if (!own) {
                    com.mojang.blaze3d.systems.RenderSystem.setShaderColor(0.55F, 0.35F, 0.5F, 0.35F);
                    com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                }
                ToyArt.toy(own ? DollArt.SCREEN : DollArt.SHADOW, g.pose(), toy);
                com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1, 1, 1, 1);
                g.pose().popPose();
            }
            if (over) {
                tip = own ? toy.title() : Component.translatable("gui.iamababymod.dream_toy.hidden", Component.translatable("gui.iamababymod.dream_from." + toy.theme.key()));
            }
        }
        return tip;
    }

    /** Свет выключен: в комнате вечер. */
    private static void dark(GuiGraphics g, Room room) {
        if (room == Room.ATTIC) {
            for (int y = 16; y < 78; y++) {
                g.fill(Math.max(12, 80 - y + 1), y, Math.min(148, 80 + y - 1), y + 1, 0x90201848);
            }
        } else {
            int x = room.from < 80 ? 12 : 82, y = room.floor - 56;
            g.fill(x, y, x + 66, y + 56, 0x90201848);
        }
    }

    /** Ноты, пар, звёздочки и «z-z» над занятой куклой. */
    private void extras(GuiGraphics g, Doll doll, float time) {
        if (doll.spot() == null) {
            return;
        }
        String sign = switch (doll.spot()) {
            case BED -> "z";
            case PIANO, DANCE -> "\u266A";
            case TELESCOPE, CHEST, MIRROR -> "\u2726";
            case TABLE -> "\u2665";
            case STOVE -> "~";
            default -> "";
        };
        int color = switch (doll.spot()) {
            case BED -> 0x6A7BD0;
            case PIANO, DANCE -> 0xD9688F;
            case TABLE -> 0xF0568A;
            case STOVE -> 0x9A9AB0;
            default -> 0xE0A020;
        };
        for (int i = 0; i < 2 && !sign.isEmpty(); i++) {
            float t = (time * 0.03F + i * 0.5F + doll.who() * 0.2F) % 1;
            int alpha = (int) (Mth.sin(t * Mth.PI) * 255);
            if (alpha > 8) {
                g.pose().pushPose();
                g.pose().translate(doll.x() + (doll.spot() == Spot.BED ? -14 : 9) + Mth.sin(t * 6 + i) * 3, doll.room().floor - (doll.spot() == Spot.BED ? 22 : 30) - t * 16, 5);
                g.pose().scale(0.7F, 0.7F, 1);
                g.drawString(font, sign, 0, 0, alpha << 24 | color, false);
                g.pose().popPose();
            }
        }
    }

    private static float headY(Doll doll) {
        return doll.room().floor - (doll.spot() == Spot.BED ? 28 : doll.spot() == Spot.HORSE ? 50 : doll.spot() == Spot.SOFA ? 44 : 38);
    }

    private void bubbles(GuiGraphics g, DollhouseBlock.Entity house, float time) {
        Doll wants = house.wishWho < 0 || house.wishWho == held ? null : house.doll(house.wishWho);
        long age = Util.getMillis() - heardAt;
        Doll talks = age < SPEECH && !house.say.isEmpty() ? house.doll(house.sayWho) : null;
        PoseStack pose = g.pose();
        if (wants != null && wants != talks) {
            pose.pushPose();
            pose.translate(Mth.clamp(wants.x() + 10, 16, 144), headY(wants) - 8 + Mth.sin(time * 0.12F), 20);
            g.fill(-8, -9, 8, 7, 0xFFD88BAA);
            g.fill(-9, -8, 9, 6, 0xFFD88BAA);
            g.fill(-8, -8, 8, 6, 0xFFFFFFFF);
            g.fill(-7, 7, -4, 9, 0xFFFFFFFF);
            pose.scale(0.75F, 0.75F, 1);
            g.renderItem(new ItemStack(Spot.values()[house.wishSpot].icon()), -8, -9);
            pose.popPose();
        }
        if (talks != null) {
            List<FormattedCharSequence> lines = font.split(Component.translatable(house.say), 120);
            int w = lines.stream().mapToInt(font::width).max().orElse(0), h = lines.size() * 9;
            float scale = 0.62F, half = w * scale / 2 + 4;
            pose.pushPose();
            pose.translate(Mth.clamp(talks.x(), half - 6, DollhouseBlock.WIDTH + 6 - half), Math.max(headY(talks) - 5, h * scale + 4), 250);
            pose.scale(scale, scale, 1);
            int x0 = -w / 2 - 5, x1 = w / 2 + 5;
            g.fill(x0, -h - 5, x1, 3, 0xFFB9557F);
            g.fill(x0 + 1, -h - 4, x1 - 1, 2, 0xFFFFFFFF);
            for (int i = 0; i < lines.size(); i++) {
                g.drawString(font, lines.get(i), -font.width(lines.get(i)) / 2, -h - 1 + i * 9, 0xFF5A3A56, false);
            }
            pose.popPose();
        }
    }

    /** Табличка справа: кто чего хочет и сколько желаний уже исполнено. */
    private void wish(GuiGraphics g, DollhouseBlock.Entity house, float time) {
        int x = panelX, y = shelfY - 12, w = panelW;
        List<FormattedCharSequence> lines = font.split(house.wishWho < 0 ? Component.translatable("gui.iamababymod.dollhouse.start")
                : Component.translatable(house.wishWho == DollhouseBlock.YOU ? "gui.iamababymod.dollhouse.wish.you" : "gui.iamababymod.dollhouse.wish", Component.translatable(DollhouseBlock.name(house.wishWho)),
                Component.translatable("gui.iamababymod.dollhouse.spot." + Spot.values()[house.wishSpot].key())), (int) ((w - 10) / 0.8F));
        int text = lines.size() * 8, h = text + (house.wishWho < 0 ? 12 : 70);
        g.fill(x, y, x + w, y + h, 0xFFB9557F);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFFFF7FB);
        int at = y + 6;
        if (house.wishWho >= 0) {
            g.flush();
            g.pose().pushPose();
            g.pose().translate(x + w / 2F - 14, at + 38, 1);
            DollArt.doll(DollArt.SCREEN, g.pose(), house.wishWho, 1, 0, house.you);
            g.pose().popPose();
            g.renderItem(new ItemStack(Spot.values()[house.wishSpot].icon()), x + w / 2 + 3, at + 12);
            at += 43;
        }
        for (FormattedCharSequence line : lines) {
            g.pose().pushPose();
            g.pose().translate(x + w / 2F, at, 0);
            g.pose().scale(0.8F, 0.8F, 1);
            g.drawString(font, line, -font.width(line) / 2, 0, 0xFF5A3A56, false);
            g.pose().popPose();
            at += 8;
        }
        if (house.wishWho >= 0) {
            boolean fresh = Util.getMillis() - grantedAt < 900;
            for (int i = 0; i < DollhouseBlock.WISHES; i++) {
                boolean full = i < house.wishes;
                float pop = fresh && i == house.wishes - 1 ? 1.5F : 1.1F;
                g.pose().pushPose();
                g.pose().translate(x + w / 2F + (i - 2) * 13, at + 8, 1);
                g.pose().scale(pop, pop, 1);
                g.drawString(font, "\u2665", -3, -4, full ? 0xFFF0568A : 0xFFE3CBD6, false);
                g.pose().popPose();
            }
        }
    }

    @Override
    public void removed() {
        send(Act.CLOSE, 0, 0, 0);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
