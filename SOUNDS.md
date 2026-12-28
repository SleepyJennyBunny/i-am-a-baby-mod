# Откуда звуки

Голоса (вместе со взвизгом, «Сёстры!» и «Все вместе!» из 3.7.0), напев, мобиль, погремушка, клинки и подушка записаны в ElevenLabs. «Чвяк», «пуф» и «пшш» синтезирует `tools/gen_sounds.py`.

Шорох подгузника (`diaper_step`, `diaper_crinkle`, `fuss`, `velcro`) собран из настоящих записей с Freesound. Все они отданы в общественное достояние (Creative Commons 0), автора можно не указывать, но спасибо им:

| Запись | Автор | Что взяли |
|---|---|---|
| [Soft Fabric Rustle](https://freesound.org/people/IENBA/sounds/850705/) | IENBA | мягкий шорох |
| [Soft Fabric Rustle 2](https://freesound.org/people/IENBA/sounds/850704/) | IENBA | шорох для застёжки |
| [tyvek.wav](https://freesound.org/people/dkaufman/sounds/324181/) | dkaufman | тонкий нетканый материал, из похожего шьют верх подгузников |
| [Cloth Noises With Hoop and Loop and Zipper](https://freesound.org/people/gokalp_gonen/sounds/640528/) | gokalp_gonen | капелька липучки |

Пересобрать: сложить записи в папку как `850705.mp3`, `850704.mp3`, `324181.mp3`, `640528.mp3` и запустить `python tools/gen_sounds.py папка 3.1`.

Английские возгласы няни (3.8.0) лежат в `sounds/en`, записаны в ElevenLabs тем же голосом: `python tools/gen_sounds.py папка 3.8`. Какой язык звучит, решает `client/Voice`. Список авторов для игроков на английском: `src/main/resources/CREDITS.md`.
