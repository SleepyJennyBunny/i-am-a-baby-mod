package com.iamababymod.diaper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Правила сна про овечку, без картинок: их рисует client/Dreams. Все размеры в сотых долях высоты экрана. */
public final class SheepGame {
    public enum Event { HOP, AIR_HOP, STAR, BUMP, REST }

    public static final float HOME = 46, CLEAR = 8;
    public static final int TRAIL = 120, LIVES = 3, TUMBLE = 22, CHEER = 24;
    /** Числа те же, что в игре на сайте мода: меняешь здесь, меняй и там. Скорость растёт с каждым заборчиком и к семнадцатому доходит до TOP, но не выше: дальше проигрывают только от невнимательности. */
    public static final float SLOW = 1.25F, TOP = 3.15F, FASTER = 0.112F;
    /** Между заборчиками помещается даже самый долгий двойной прыжок (около 40 тактов): приземлилась и сразу можно снова. */
    public static final int GAP_TICKS = 42;
    private static final float GAP = 70;
    private static final float GRAVITY = 0.3F, JUMP = 3.35F;
    /** Сколько тактов помним нажатие, пришедшее чуть раньше приземления. */
    private static final int WISH = 6;
    /** Пауза перед новой попыткой: чтобы не начать её случайно, досчитывая прыжки. */
    public static final int BREATH = 15;

    public static class Thing {
        public float x;
        public final float y;
        public final boolean star;
        public boolean done, fallen;

        Thing(float x, float y, boolean star) {
            this.x = x;
            this.y = y;
            this.star = star;
        }
    }

    public final List<Thing> things = new ArrayList<>();
    /** Высота овечки в прошлые тики: по ней прыгают те, кто бежит следом. */
    public final float[] history = new float[TRAIL];
    public int score, best, stars, lives, tumble, landed, cheer, rest;
    public float y, oldY, vy, run, oldRun, speed;
    private final Consumer<Event> events;
    private int jumps, wish, fences;
    private boolean pressed;

    public SheepGame(Consumer<Event> events) {
        this.events = events;
        start();
    }

    private void start() {
        things.clear();
        java.util.Arrays.fill(history, 0);
        score = stars = jumps = wish = tumble = cheer = fences = rest = 0;
        lives = LIVES;
        landed = 99;
        y = oldY = vy = run = oldRun = 0;
        speed = SLOW;
        addFence(HOME + 105);
    }

    private void addFence(float x) {
        things.add(new Thing(x, 0, false));
        if (++fences > 2 && fences % 2 == 1) { // звёздочки висят дугой: по ним видно, как прыгать
            for (int i = -1; i <= 1; i++) {
                things.add(new Thing(x + i * 9, 25 - Math.abs(i) * 5, true));
            }
        }
    }

    /** Самое маленькое расстояние между заборчиками; запас на то, что до них овечка ещё разгонится. */
    public static float gap(float speed) {
        return Math.max(GAP, Math.min(TOP, speed + 3 * FASTER) * GAP_TICKS);
    }

    /** Жизни кончились, овечка прилегла. */
    public boolean resting() {
        return lives <= 0;
    }

    public boolean mayRestart() {
        return resting() && rest >= BREATH;
    }

    /** Светлая полоска, с которой пора прыгать: чем быстрее бежим, тем она длиннее. */
    public float stripNear() {
        return Math.max(8, speed * 3.3F);
    }

    public float stripFar() {
        return Math.max(24, speed * 14);
    }

    /** Заборчик уже близко: самое время прыгать. */
    public boolean jumpTime() {
        return !resting() && y == 0 && things.stream().anyMatch(t -> !t.star && !t.done && t.x > HOME + stripNear() && t.x < HOME + stripFar());
    }

    /** Прыжок, а в воздухе ещё один, поменьше. Нажатие у самой земли не пропадает: овечка оттолкнётся, как только коснётся её. */
    public void press() {
        pressed = true;
        if (resting()) {
            if (mayRestart()) {
                start();
            }
        } else if (jumps >= 2 || jumps == 1 && vy < 0 && y + 2 * vy <= 0) {
            wish = WISH;
        } else {
            hop();
        }
    }

    private void hop() {
        wish = 0;
        tumble = 0; // прыгать можно и посреди кувырка
        vy = jumps == 0 ? JUMP : JUMP * 0.75F;
        events.accept(++jumps == 1 ? Event.HOP : Event.AIR_HOP);
    }

    public void tick() {
        landed++;
        oldY = y;
        oldRun = run;
        cheer = Math.max(0, cheer - 1);
        tumble = Math.max(0, tumble - 1);
        if (y > 0 || vy > 0) {
            y = Math.max(0, y + vy);
            vy -= GRAVITY;
            if (y == 0) {
                vy = 0;
                jumps = 0;
                landed = 0;
                if (wish > 0 && !resting()) {
                    hop();
                }
            }
        }
        wish = Math.max(0, wish - 1);
        System.arraycopy(history, 0, history, 1, TRAIL - 1);
        history[0] = y;
        if (resting()) { // всё стоит, пока не позовут бежать ещё раз
            rest++;
            return;
        }
        run += speed;
        float last = 0;
        for (Thing thing : things) {
            float before = thing.x;
            thing.x -= speed;
            last = Math.max(last, thing.star ? 0 : thing.x);
            if (thing.star && !thing.done && Math.abs(thing.x - HOME) < 7 && Math.abs(thing.y - y) < 10) {
                thing.done = true;
                stars++;
                events.accept(Event.STAR);
            }
            if (!thing.star && !thing.done) {
                if (!pressed && score == 0 && thing.x < HOME + 17 && y == 0 && jumps == 0) {
                    hop(); // первый прыжок овечка показывает сама
                }
                if (before >= HOME && thing.x < HOME) {
                    thing.done = true;
                    if (y < CLEAR) { // задела: кувыркнулась, минус сердечко
                        thing.fallen = true;
                        lives--;
                        tumble = TUMBLE;
                        events.accept(resting() ? Event.REST : Event.BUMP);
                    } else {
                        score++;
                        best = Math.max(best, score);
                        cheer = CHEER;
                        speed = Math.min(TOP, speed + FASTER);
                    }
                }
            }
        }
        things.removeIf(thing -> thing.x < -30);
        if (last < HOME + 110) {
            addFence(last + gap(speed) + (float) Math.random() * 40);
        }
    }
}
