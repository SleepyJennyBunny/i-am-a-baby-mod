"""Готовит звуки мода. «Чвяк», «пуф» и «пшш» синтезируются здесь; мягкая ткань, напев, «кия!», клинки, погремушка и мобиль — записи, сделанные в ElevenLabs.
Нужны numpy и soundfile. Запуск из папки iamababymod: python tools/gen_sounds.py [папка с записями .mp3]
Вторым словом версия: 1.5 — записи oh, stop, bonk; 1.9 — wee, hide; 2.0 — bday; 2.9 — step, velcro, wrap; 3.1 — записи с Freesound (список в SOUNDS.md).
Без папки пересоздаются только «чвяк», «пуф» и «пшш», готовые .ogg остаются как есть."""
import pathlib, sys
import numpy as np, soundfile as sf
SR = 44100
OUT = pathlib.Path('src/main/resources/assets/iamababymod/sounds'); OUT.mkdir(parents=True, exist_ok=True)
rng = np.random.default_rng(7)

def save(name, x, peak=0.7, fade_in=0.004, fade_out=0.03):
    x = np.array(x, dtype=np.float64); a, b = int(fade_in * SR), int(fade_out * SR)
    x[:a] *= np.linspace(0, 1, a); x[-b:] *= np.linspace(1, 0, b); x *= peak / np.abs(x).max()
    with sf.SoundFile(OUT/f'{name}.ogg', 'w', SR, 1, format='OGG', subtype='VORBIS') as f:
        for i in range(0, len(x), 4096): f.write(x[i:i+4096])

def band(x, freqs):
    S = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(S * sum(g * np.exp(-((f - c) / w) ** 2) for c, w, g in freqs), len(x))

def load(folder, name):
    x, sr = sf.read(pathlib.Path(folder)/f'{name}.mp3'); assert sr == SR
    return x.mean(axis=1) if x.ndim > 1 else x  # моно, иначе звук в игре не слышно «с места»

def cut(x, start, end): return x[int(max(0, start) * SR):int(end * SR)]

def second_batch(src):
    """1.5.0: возгласы няни и бонк подушкой. Тон записей не меняем."""
    for take, (oh, hey, ah) in enumerate((((.05, .62), (1.05, 2.8), (3.15, 5.6)), ((.05, .6), (1.0, 2.65), (2.95, 5.3))), 1):
        x = load(src, f'oh-{take}')
        save(f'nanny_oh{take}', cut(x, *oh), .75, fade_out=.08); save(f'nanny_hey{take}', cut(x, *hey), .75, fade_out=.08); save(f'nanny_ah{take}', cut(x, *ah), .75, fade_out=.08)
    for take, (stop, cold, got) in enumerate((((0, 1.1), (1.4, 3.35), (3.7, 4.75)), ((0, 1.05), (1.4, 3.3), (3.6, 4.65))), 1):
        x = load(src, f'stop-{take}')
        save(f'nanny_stop{take}', cut(x, *stop), .75, fade_out=.08); save(f'nanny_stop{take + 2}', cut(x, *cold), .75, fade_out=.08); save(f'nanny_got{take}', cut(x, *got), .75, fade_out=.08)
    for i, (a, b) in enumerate(((.15, 1.3), (0, .9), (.55, 1.9), (.35, 1.5)), 1): save(f'bonk{i}', cut(load(src, f'bonk-{i}'), a, b), .7, fade_out=.25)

def third_batch(src):
    """1.9.0: «Уиии!», «Я иду искать!», «Нашла!», «Улыбочку!»."""
    k = 0
    for take, parts in ((1, ((.1, 1.25), (2.0, 3.15), (3.5, 4.6))), (2, ((.05, 1.35), (1.7, 2.85), (4.4, 5.6)))):
        for a, b in parts: k += 1; save(f'wee{k}', cut(load(src, f'wee-{take}'), a, b), .75, fade_out=.1)
    for take, (go, found, smile) in enumerate((((0, 1.35), (1.6, 2.65), (2.85, 3.95)), ((0, 1.4), (1.75, 2.75), (3.15, 4.15))), 1):
        x = load(src, f'hide-{take}')
        save(f'nanny_seek{take}', cut(x, *go), .75, fade_out=.08); save(f'nanny_found{take}', cut(x, *found), .75, fade_out=.08); save(f'nanny_smile{take}', cut(x, *smile), .75, fade_out=.08)

def fourth_batch(src):
    """2.0.0: «С днём рождения!», «Задувай свечки!», «Ой, это мне?»."""
    for take, (bday, candles, me) in enumerate((((0, 1.4), (1.62, 2.8), (3.2, 4.65)), ((.02, 1.45), (1.62, 2.8), (3.2, 4.65))), 1):
        x = load(src, f'bday-{take}')
        save(f'nanny_bday{take}', cut(x, *bday), .75, fade_out=.08); save(f'nanny_candles{take}', cut(x, *candles), .75, fade_out=.08); save(f'nanny_forme{take}', cut(x, *me), .75, fade_out=.08)

def calm(x, soft=4200, low=350):
    """Убирает ровный шум записи (тихие 20% кадров) и мягко срезает верх и гул, чтобы ткань не скрипела и не бухала."""
    n, hop = 1024, 256; win = np.hanning(n); x = np.pad(x, n)
    F = np.array([np.fft.rfft(x[i:i+n] * win) for i in range(0, len(x) - n, hop)]); m = np.abs(F)
    floor = np.percentile(m[m.sum(1) > 0], 20, axis=0); F *= np.clip((m - 1.6 * floor) / (m + 1e-12), .04, 1)
    f = np.fft.rfftfreq(n, 1 / SR); F *= 1 / (1 + (f / soft) ** 4) / (1 + (low / (f + 1)) ** 4); y = np.zeros(len(x))
    for k, s in enumerate(F): y[k*hop:k*hop+n] += np.fft.irfft(s, n) * win
    return y[n:-n]

def loudest(x, sec, count, lead=.3):
    """Самые громкие отдельные шорохи: куски по sec секунд, пик на доле lead."""
    w = SR // 50; e = np.array([(x[i:i+w] ** 2).sum() for i in range(0, len(x) - w, w)]); out = []
    while len(out) < count:
        k = int(e.argmax()); a = max(0, int(k * w - lead * sec * SR)); out.append(x[a:a+int(sec*SR)])
        r = int(sec * 50); e[max(0, k-r):k+r] = 0
    return out

def fifth_batch(src):
    """2.9.1: мягкая ткань вместо «изоленты»: шорох, шаги, застёжка, возня и укутывание. Записи сделаны в ElevenLabs."""
    for i, x in enumerate(loudest(calm(load(src, 'step-2'), 3000), .3, 4), 1): save(f'diaper_step{i}', x, .4, .03, .12)
    for i, x in enumerate(loudest(calm(load(src, 'step-3'), 3400), .6, 3, .2), 1): save(f'diaper_crinkle{i}', x, .5, .04, .25)
    parts = loudest(calm(load(src, 'velcro-4'), 3400, 700), .32, 1, .4) + loudest(calm(load(src, 'velcro-2'), 3400, 700), .34, 2, .4)
    for i, x in enumerate(parts, 1): save(f'velcro{i}', x, .32, .05, .14)
    for i, n in enumerate((2, 3, 4), 1): save(f'fuss{i}', loudest(calm(load(src, f'wrap-{n}'), 3200), .55, 1, .4)[0], .42, .06, .2)
    for i, n in enumerate((2, 3, 4), 1): save(f'swaddle_wrap{i}', cut(calm(load(src, f'wrap-{n}'), 3600), .5, 3.4), .5, .1, .3)

def sixth_batch(src):
    """3.1.0: настоящий шорох. Мягкая ткань (Freesound 850704, 850705) и тонкий нетканый материал (324181), всё CC0; у застёжки чуть-чуть липучки (640528)."""
    def fs(n):
        x, sr = sf.read(pathlib.Path(src)/f'{n}.mp3'); x = x.mean(axis=1) if x.ndim > 1 else x
        return x if sr == SR else np.interp(np.arange(0, len(x) * SR / sr) * sr / SR, np.arange(len(x)), calm_hz(x, sr))
    def calm_hz(x, sr):  # перед понижением частоты убираем самый верх
        F = np.fft.rfft(x); F[np.fft.rfftfreq(len(x), 1 / sr) > 18000] = 0; return np.fft.irfft(F, len(x))
    soft = [calm(fs(n), 7000, 400) for n in ('850705', '850704')]; film = calm(fs('324181'), 6500, 700); hook = calm(fs('640528'), 4500, 700)
    def tame(x, k=3.5):  # отдельные щелчки прижимаем: шуршит, а не трещит
        r = np.sqrt(np.convolve(x ** 2, np.ones(441) / 441, 'same')) + 1e-6; top = k * r.mean(); return np.tanh(x / top) * top
    def mix(sec, count, lead, crisp, skip=0):
        a = loudest(soft[0], sec, count + skip, lead)[skip:]; b = loudest(film, sec, count + skip, lead)[skip:]
        for x, y in zip(a, b):
            n = min(len(x), len(y)); x, y = tame(x[:n]), tame(y[:n]); yield x / np.sqrt((x ** 2).mean()) + crisp * y / np.sqrt((y ** 2).mean())
    for i, x in enumerate(mix(.34, 4, .35, .55), 1): save(f'diaper_step{i}', x, .5, .03, .14)
    for i, x in enumerate(mix(.85, 3, .35, .7), 1): save(f'diaper_crinkle{i}', x, .6, .05, .3)
    for i, x in enumerate(mix(.7, 3, .4, .6, 3), 1): save(f'fuss{i}', x, .55, .05, .25)
    for i, (x, y) in enumerate(zip(loudest(soft[1], .42, 3, .4), loudest(hook, .42, 3, .4)), 1):
        n = min(len(x), len(y)); x, y = tame(x[:n]), tame(y[:n]); save(f'velcro{i}', x / x.std() + .45 * y / y.std(), .42, .05, .16)

def seventh_batch(src):
    """3.7.0: «Сёстры!» и «Все вместе!». Тот же голос ElevenLabs, тон не меняем."""
    for i, (n, a, b) in enumerate(((1, 0, 1.15), (1, 1.4, 2.78), (2, 0, 1.17), (2, 1.42, 2.78)), 1): save(f'nanny_sisters{i}', cut(load(src, f'sisters-{n}'), a, b), .8, fade_out=.1)
    for i, (n, a, b) in enumerate(((1, 3.04, 4.3), (2, 3.06, 4.34)), 1): save(f'nanny_together{i}', cut(load(src, f'sisters-{n}'), a, b), .8, fade_out=.1)

def eighth_batch(src):
    """3.8.0: из четырёх «ИИИК!» остался один, со вдохом перед визгом: его выбрали на слух."""
    save('nanny_squeal1', cut(load(src, 'shriek-2'), 5.03, 5.92), .85, fade_out=.04)

def ninth_batch(src):
    """3.8.0: те же возгласы на английском, тем же голосом. Имена как у русских, папка en."""
    (OUT / 'en').mkdir(exist_ok=True)
    lines = {'nanny_oh': (('oh-1', .04, .56), ('oh-2', .02, .54)), 'nanny_hey': (('oh-1', .8, 2.24), ('oh-2', .88, 2.16)), 'nanny_ah': (('oh-1', 2.44, 4.64), ('oh-2', 2.4, 4.62)),
             'nanny_stop': (('stop-1', .02, 1.46), ('stop-2', 0, 1.44), ('stop-1', 1.74, 3.88), ('stop-2', 1.84, 4.08)), 'nanny_got': (('stop-1', 4.26, 6.24), ('stop-2', 4.46, 5.34)),
             'nanny_seek': (('hide-1', .04, 2.12), ('hide-2', .02, 2.16)), 'nanny_found': (('hide-1', 2.44, 3.4), ('hide-2', 2.46, 3.34)), 'nanny_smile': (('hide-1', 4.72, 5.52), ('hide-2', 4.62, 5.36)),
             'nanny_bday': (('bday-1', .08, 1.5), ('bday-2', .08, 1.5)), 'nanny_candles': (('bday-1', 1.82, 3.04), ('bday-2', 1.72, 2.94)), 'nanny_forme': (('bday-1', 3.68, 5.44), ('bday-2', 3.42, 5.1)),
             'nanny_sisters': (('sisters-1', 0, 1.06), ('sisters-2', 0, 1.06), ('sisters-1', 1.36, 2.78), ('sisters-2', 1.34, 2.66)), 'nanny_together': (('sisters-1', 3.12, 4.16), ('sisters-2', 3.02, 4.08))}
    for name, cuts in lines.items():
        for i, (take, a, b) in enumerate(cuts, 1): save(f'en/{name}{i}', cut(load(src, take), a, b), .85 if name in ('nanny_sisters', 'nanny_together', 'nanny_stop') else .7, fade_out=.06)

if len(sys.argv) > 2 and sys.argv[2] == '3.8': ninth_batch(sys.argv[1])
elif len(sys.argv) > 2 and sys.argv[2] == '3.7.3': eighth_batch(sys.argv[1])
elif len(sys.argv) > 2 and sys.argv[2] == '3.7': seventh_batch(sys.argv[1])
elif len(sys.argv) > 2 and sys.argv[2] == '3.1': sixth_batch(sys.argv[1])
elif len(sys.argv) > 2 and sys.argv[2] == '2.9': fifth_batch(sys.argv[1])
elif len(sys.argv) > 2 and sys.argv[2] == '2.0': fourth_batch(sys.argv[1])
elif len(sys.argv) > 2 and sys.argv[2] == '1.5': second_batch(sys.argv[1])
elif len(sys.argv) > 2 and sys.argv[2] == '1.9': third_batch(sys.argv[1])
elif len(sys.argv) > 1:
    src = sys.argv[1]
    # Крики: в каждой записи по три, тон не меняем
    for take, parts in ((1, ((.05, 1.0), (1.25, 1.95), (2.25, 3.1))), (2, ((.05, 1.0), (1.3, 2.05), (2.35, 3.25)))):
        for i, (a, b) in enumerate(parts): save(f'kiai{(take - 1) * 3 + i + 1}', cut(load(src, f'kiya-{take}'), a, b), .75, fade_out=.08)
    for i in range(1, 5):
        save(f'hum{i}', cut(load(src, f'hum-{i}'), 0, 14.8), .5, .15, .8)
        save(f'mobile{i}', cut(load(src, f'mobile-{i}'), 0, 14.8), .45, .02, 1.2)
        save(f'blades{i}', load(src, f'blades-{i}'), .6)
        save(f'rescue{i}', load(src, f'rattle-{i}'), .7, fade_out=.3)
# 2.8.0: чвяк, «пуф» и тихое «пшш»
def noise(n): return rng.standard_normal(n)
def tone(sec, f0, f1, decay):
    n = int(sec * SR); u = np.linspace(0, 1, n)
    return np.sin(2 * np.pi * np.cumsum(f0 + (f1 - f0) * u) / SR) * np.exp(-decay * u)
for k in (1, 2, 3):
    x = tone(.22, 210 + 40 * k, 430 + 50 * k, 4); x += .35 * band(noise(len(x)), [(900, 500, 1)]) * np.exp(-np.linspace(0, 6, len(x)))
    save(f'diaper_squish{k}', x, .5, .02, .08)
for k in (1, 2, 3):
    x = tone(.3, 230 + 20 * k, 95, 5); air = band(noise(len(x)), [(500, 450, 1), (1500, 900, .3)])
    save(f'diaper_poof{k}', x * .8 + air / np.abs(air).max() * np.exp(-np.linspace(0, 5, len(x))) * .6, .65, .012, .12)
for k in (1, 2):
    n = int((.95 + .15 * k) * SR); u = np.linspace(0, 1, n)
    x = band(noise(n), [(700, 500, 1), (1600, 700, .35)]); x = x / np.abs(x).max() * (.75 + .25 * np.sin(2 * np.pi * 7 * u)) * np.sin(np.pi * u) ** .7
    for i in range(5 + k):  # буль
        b = tone(.09, 320 + rng.random() * 160, 560 + rng.random() * 200, 4) * .4; a = int((.1 + .75 * rng.random()) * (n - len(b))); x[a:a+len(b)] += b
    save(f'diaper_used{k}', x, .4, .05, .25)
print(sorted((p.name, p.stat().st_size) for p in OUT.glob('*.ogg')))
