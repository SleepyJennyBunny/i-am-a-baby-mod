package com.iamababymod.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.logging.LogUtils;
import com.iamababymod.MyMod;
import com.iamababymod.block.TvBlock;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import javax.annotation.Nullable;
import javax.sound.sampled.AudioFormat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jcodec.api.FrameGrab;
import org.jcodec.api.PictureWithMetadata;
import org.jcodec.codecs.aac.AACDecoder;
import org.jcodec.common.Codec;
import org.jcodec.common.DemuxerTrack;
import org.jcodec.common.SeekableDemuxerTrack;
import org.jcodec.common.io.SeekableByteChannel;
import org.jcodec.common.model.AudioBuffer;
import org.jcodec.common.model.Packet;
import org.jcodec.common.model.Picture;
import org.jcodec.common.model.Rect;
import org.jcodec.containers.mp4.demuxer.MP4Demuxer;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/** Одно идущее видео: поток разбирает кадры заранее, картинка и звук догоняют часы телевизора. */
public class TvShow implements AutoCloseable {
    /** Кадр шире этого уменьшается: на экранчике в три блока разницы не видно. */
    private static final int WIDE = 960;
    /** Сколько кадров придержать, чтобы расставить их по времени: кодек выдаёт их не по порядку. */
    private static final int REORDER = 4;
    private static int number;

    private record Frame(double time, int width, int height, IntBuffer pixels) {}

    public final String video;
    private final ArrayBlockingQueue<Frame> ready = new ArrayBlockingQueue<>(10);
    private final ConcurrentLinkedQueue<IntBuffer> spare = new ConcurrentLinkedQueue<>();
    private final ResourceLocation texture = MyMod.id("tv_screen/" + number++);
    private Screen screen;
    private Voice voice;
    private boolean mute;
    private double heard;
    private long lastNano;
    private int retry;
    private volatile double clock;
    private volatile boolean closed, ended, failed;
    private volatile double lastTime;

    public TvShow(String video, double from) {
        this.video = video;
        clock = from;
        Thread thread = new Thread(() -> work(from), "Diaper Mod TV");
        thread.setDaemon(true);
        thread.setPriority(Thread.NORM_PRIORITY - 1);
        thread.start();
    }

    // ---- Поток разбора ----

    private void work(double from) {
        int made = 0;
        try (SeekableByteChannel in = TvLibrary.open(video)) {
            FrameGrab grab = FrameGrab.createFrameGrab(in);
            if (from > 0.5) {
                grab.seekToSecondSloppy(from);
            }
            PriorityQueue<Frame> order = new PriorityQueue<>(Comparator.comparingDouble(Frame::time));
            double shown = -1;
            PictureWithMetadata next;
            while (!closed && (next = grab.getNativeFrameWithMetadata()) != null) {
                double time = next.getTimestamp();
                lastTime = Math.max(lastTime, time + Math.max(0, next.getDuration()));
                boolean late = time < clock - 0.25;
                if (late && (time < from - 0.25 || time < shown + 0.5)) { // опоздал: рисовать незачем
                    continue;
                }
                shown = time;
                order.add(paint(next.getPicture(), time));
                made++;
                if (order.size() > REORDER || late) {
                    give(order.poll());
                }
            }
            while (!closed && !order.isEmpty()) {
                give(order.poll());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable e) { // чужие файлы бывают какие угодно
            if (!closed) {
                LogUtils.getLogger().warn("Телевизор не смог показать {}: {}", video, e.toString());
                failed = made == 0;
            }
        }
        failed |= made == 0 && lastTime == 0;
        ended = true;
    }

    private void give(Frame frame) throws InterruptedException {
        while (!closed && !ready.offer(frame, 100, TimeUnit.MILLISECONDS)) {
            // очередь полна: ждём, пока телевизор покажет
        }
    }

    /** YUV из кодека в обычные цвета (BT.709, как у почти всех нынешних видео). */
    private Frame paint(Picture picture, double time) {
        Rect crop = picture.getCrop();
        int w = crop == null ? picture.getWidth() : crop.getWidth(), h = crop == null ? picture.getHeight() : crop.getHeight();
        int x0 = crop == null ? 0 : crop.getX(), y0 = crop == null ? 0 : crop.getY();
        int step = Math.max(1, (w + WIDE - 1) / WIDE), wide = w / step, high = h / step;
        byte[] luma = picture.getPlaneData(0), blue = picture.getPlaneData(1), red = picture.getPlaneData(2);
        int stride = picture.getPlaneWidth(0), half = picture.getPlaneWidth(1);
        int sx = picture.getColor().compWidth[1], sy = picture.getColor().compHeight[1];
        int[] row = new int[wide];
        IntBuffer out = spare.poll();
        if (out == null || out.capacity() != wide * high) {
            out = BufferUtils.createIntBuffer(wide * high);
        }
        out.clear();
        for (int y = 0; y < high; y++) {
            int py = y0 + y * step, a = py * stride + x0, c = (py >> sy) * half;
            for (int x = 0; x < wide; x++) {
                int px = x * step, i = c + (x0 + px >> sx);
                int l = 1192 * (luma[a + px] + 112), u = blue[i], v = red[i]; // в JCodec байты сдвинуты на 128
                int r = l + 1836 * v >> 10, g = l - 218 * u - 546 * v >> 10, b = l + 2163 * u >> 10;
                row[x] = 0xFF000000 | clamp(b) << 16 | clamp(g) << 8 | clamp(r);
            }
            out.put(row);
        }
        out.flip();
        return new Frame(time, wide, high, out);
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : Math.min(v, 255);
    }

    // ---- Картинка ----

    private static class Screen extends AbstractTexture {
        final int width, height;

        Screen(int width, int height) {
            this.width = width;
            this.height = height;
            TextureUtil.prepareImage(getId(), width, height);
            setFilter(true, false);
        }

        void upload(IntBuffer pixels) {
            bind();
            GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
            GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
            GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
            GlStateManager._pixelStore(GL11.GL_UNPACK_ALIGNMENT, 4);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        }

        @Override
        public void load(ResourceManager manager) {}
    }

    /** Показать кадр для этого мгновения (в секундах). Вызывать только из отрисовки. */
    public void show(double time) {
        clock = time;
        Frame best = null;
        while (ready.peek() instanceof Frame frame && (frame.time() <= time || screen == null && best == null)) {
            if (best != null) {
                spare.offer(best.pixels());
            }
            best = ready.poll();
        }
        if (best == null || closed) {
            return;
        }
        if (screen == null || screen.width != best.width() || screen.height != best.height()) {
            screen = new Screen(best.width(), best.height());
            Minecraft.getInstance().getTextureManager().register(texture, screen); // прежний закроется сам
        }
        screen.upload(best.pixels());
        if (spare.size() < 12) {
            spare.offer(best.pixels());
        }
    }

    @Nullable
    public ResourceLocation texture() {
        return screen == null ? null : texture;
    }

    public float aspect() {
        return screen == null ? 16 / 9F : (float) screen.width / screen.height;
    }

    public boolean failed() {
        return failed;
    }

    public boolean over(double time) {
        return ended && !failed && time > lastTime;
    }

    // ---- Звук ----

    /** Раз в такт: звук начинается с нужной секунды и заново, если разошёлся с картинкой. */
    public void hear(TvBlock.Entity tv, double time) {
        Minecraft mc = Minecraft.getInstance();
        clock = time;
        long now = Util.getNanos();
        heard += Math.min(0.25, (now - lastNano) / 1e9);
        lastNano = now;
        if (tv.paused >= 0 || mute || failed) {
            hush();
            return;
        }
        if (voice != null && Math.abs(heard - time) > 0.6) {
            hush();
        }
        if (voice != null && !voice.dry && !mc.getSoundManager().isActive(voice) && ++retry > 40) { // громкость игры была на нуле
            hush();
        }
        if (voice == null && screen != null) {
            voice = new Voice(tv, time);
            heard = time;
            retry = 0;
            mc.getSoundManager().play(voice);
        }
    }

    /** Для показа: идёт ли звук и сколько его прочитано. */
    public String soundForTest() {
        return voice == null ? "тихо" : "играет " + Minecraft.getInstance().getSoundManager().isActive(voice) + ", кончился " + voice.dry + ", прочитано байт " + voice.fed + ", отзвучало " + Math.round(heard);
    }

    private void hush() {
        if (voice != null) {
            voice.end();
            Minecraft.getInstance().getSoundManager().stop(voice);
            voice = null;
        }
    }

    private class Voice extends AbstractTickableSoundInstance {
        private final TvBlock.Entity tv;
        private final double from;
        volatile boolean dry;
        volatile long fed;

        Voice(TvBlock.Entity tv, double from) {
            super(MyMod.SOUND_TV.get(), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
            this.tv = tv;
            this.from = from;
            Vec3 at = tv.getBlockPos().getCenter().add(0, 0.5, 0);
            x = at.x;
            y = at.y;
            z = at.z;
            volume = tv.volume / 10F;
        }

        void end() {
            stop();
        }

        @Override
        public void tick() {
            volume = tv.volume / 10F;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public CompletableFuture<AudioStream> getStream(SoundBufferLibrary buffers, Sound sound, boolean looping) {
            return CompletableFuture.supplyAsync(() -> {
                try {
                    return new Track(video, from, this);
                } catch (Throwable e) { // немое кино тоже кино
                    LogUtils.getLogger().info("У видео {} нет понятного звука: {}", video, e.toString());
                    mute = true;
                    throw new java.util.concurrent.CompletionException(e);
                }
            }, Util.ioPool());
        }
    }

    /** Дорожка AAC, сведённая в один канал: только такой звук слышно из одного места. */
    private static class Track implements AudioStream {
        private final SeekableByteChannel in;
        private final DemuxerTrack track;
        private final AACDecoder decoder;
        private final AudioFormat format;
        private final Voice voice;
        private ByteBuffer rest;

        Track(String video, double from, Voice voice) throws Exception {
            this.voice = voice;
            in = TvLibrary.open(video);
            try {
                MP4Demuxer demuxer = MP4Demuxer.createMP4Demuxer(in);
                track = demuxer.getAudioTracks().stream().filter(t -> t.getMeta().getCodec() == Codec.AAC).findFirst().orElseThrow(() -> new IOException("нет AAC"));
                decoder = new AACDecoder(track.getMeta().getCodecPrivate());
                if (from > 0.05 && track instanceof SeekableDemuxerTrack seek) {
                    seek.seek(from);
                }
                AudioBuffer first = null;
                for (int i = 0; i < 20 && first == null; i++) {
                    first = next();
                }
                if (first == null) {
                    throw new IOException("пустая дорожка");
                }
                format = new AudioFormat(first.getFormat().getSampleRate(), 16, 1, true, false);
                rest = mono(first);
            } catch (Throwable e) {
                in.close();
                throw e;
            }
        }

        /** null — этот кусочек не разобрался или дорожка кончилась (тогда voice.dry). */
        @Nullable
        private AudioBuffer next() throws IOException {
            Packet packet = track.nextFrame();
            if (packet == null) {
                voice.dry = true;
                return null;
            }
            try {
                return decoder.decodeFrame(packet.getData(), ByteBuffer.allocate(0));
            } catch (Exception e) {
                return null;
            }
        }

        private static ByteBuffer mono(AudioBuffer sound) {
            ByteBuffer data = sound.getData().order(ByteOrder.LITTLE_ENDIAN);
            int channels = Math.max(1, sound.getFormat().getChannels());
            ByteBuffer out = ByteBuffer.allocate(data.remaining() / channels + 2).order(ByteOrder.LITTLE_ENDIAN);
            while (data.remaining() >= channels * 2) {
                int sum = 0;
                for (int i = 0; i < channels; i++) {
                    sum += data.getShort();
                }
                out.putShort((short) (sum / channels));
            }
            return out.flip();
        }

        @Override
        public AudioFormat getFormat() {
            return format;
        }

        @Nullable
        @Override
        public ByteBuffer read(int size) throws IOException {
            ByteBuffer out = BufferUtils.createByteBuffer(size & ~1);
            while (out.hasRemaining()) {
                if (!rest.hasRemaining()) {
                    AudioBuffer more = next();
                    if (voice.dry) {
                        break;
                    }
                    if (more != null) {
                        rest = mono(more);
                    }
                    continue;
                }
                while (out.hasRemaining() && rest.hasRemaining()) {
                    out.put(rest.get());
                }
            }
            out.flip();
            voice.fed += out.remaining();
            return out.hasRemaining() ? out : null;
        }

        @Override
        public void close() throws IOException {
            in.close();
        }
    }

    @Override
    public void close() {
        closed = true;
        hush();
        ready.clear();
        if (screen != null) {
            Minecraft.getInstance().getTextureManager().release(texture);
            screen = null;
        }
    }
}
