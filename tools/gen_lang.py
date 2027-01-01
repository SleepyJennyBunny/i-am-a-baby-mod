"""Тексты: русский | английский. Запуск из папки iamababymod: python tools/gen_lang.py"""
import json, pathlib, re, sys
sys.stdout.reconfigure(encoding='utf-8')
PLAIN = '''
news.iamababymod.update = Мила: Ага, новая вышла! Мод %s уже на сайте, а у тебя пока %s | Mila: Aha, a new one is out! Mod %s is on the website, and yours is still %s
news.iamababymod.link = Посмотреть | Take a look
entity.iamababymod.seraph = Серафим | Seraph
entity.iamababymod.heaven_hand = Длань с небес | Hand from Heaven
entity.iamababymod.sibling = Братик или сестричка няни | Nanny's Sibling
sibling.iamababymod.0 = Миша | Misha
sibling.iamababymod.1 = Саша | Sasha
sibling.iamababymod.2 = Аня | Anya
sibling.iamababymod.3 = Гаврюша | Gavryusha
sibling.iamababymod.4 = Рафа | Rafa
sibling.iamababymod.0.hi = Привет, малыш! Это ты тот смельчак из-за спинки? | Hi, little one! Are you the brave one from behind the nanny's back?
sibling.iamababymod.1.hi = Приветик! Соска супер, где брал? | Hiii! Great pacifier, where did you get it?
sibling.iamababymod.2.hi = Ой, какой маленький! Можно я его затискаю? | Oh, so tiny! May I have a squish?
sibling.iamababymod.3.hi = Благая весть: на ужин блинчики! | Good tidings: pancakes for supper!
sibling.iamababymod.4.hi = Коленки целы? Если что, я по коленкам | Knees all right? If not, knees are my job
item.iamababymod.crayons = Мелки | Crayons
item.iamababymod.crayons.desc = ПКМ с бумагой в кармане: порисовать. Рисунок подари няне | Right-click with paper in your pocket to draw. Give the picture to a nanny
item.iamababymod.drawing = Рисунок | Drawing
item.iamababymod.drawing.desc = ПКМ: рассмотреть. ПКМ по няне: подарить. ПКМ по холодильнику: повесить | Right-click to look. Right-click a nanny to give it. Right-click a fridge to hang it
item.iamababymod.drawing.author = Художник: %s | Artist: %s
block.iamababymod.fridge = Холодильник с ушками | Fridge with Ears
block.iamababymod.fridge.desc = ПКМ: открыть, внутри 27 ячеек. ПКМ с рисунком: повесить на дверцу. Shift+ПКМ пустой рукой: снять. Краска красит | Right-click to open, 27 slots inside. Right-click with a drawing to hang it. Sneak-right-click with an empty hand to take it off. Dye recolors
block.iamababymod.birthday_cake = Праздничный торт | Birthday Cake
block.iamababymod.birthday_cake.desc = ПКМ: задуть свечки и загадать желание. Потом семь кусочков. Огниво зажигает свечки снова | Right-click to blow out the candles and make a wish. Then seven slices. Flint and steel lights it again
item.iamababymod.gift_box = Подарок | Present
item.iamababymod.gift_box.desc = ПКМ: развернуть. Не тряси, хотя мы знаем, что ты уже потряс | Right-click to unwrap. No shaking, though we know you already did
item.iamababymod.gift_box.from = Дарит: %s | From: %s
item.iamababymod.universe_sock = Левый носок Вселенной | The Universe's Left Sock
item.iamababymod.universe_sock.desc = ПКМ: случится что-нибудь маленькое и необъяснимое. Правый до сих пор ищут | Right-click and something small and inexplicable happens. The right one is still missing
entity.iamababymod.living_teddy = Мишка | Teddy
catalog.iamababymod.how.crayons = Красный, синий, жёлтый и зелёный красители с пчелиными сотами. Или лавка няни | Red, blue, yellow and green dye with honeycomb. Or the nanny's shop
catalog.iamababymod.how.drawing = Мелки и лист бумаги. Остальное придумаешь сам | Crayons and a sheet of paper. The rest is up to you
catalog.iamababymod.how.fridge = Верстак: 6 железа, шерсть, бочка и снежок. Есть в домике няни и в лавке | Crafting table: 6 iron, wool, a barrel and a snowball. Also in the nanny's house and shop
catalog.iamababymod.how.birthday_cake = Торт, сахар, сладкие ягоды и свеча. На день рождения няни принесут сами | Cake, sugar, sweet berries and a candle. On your birthday the nannies bring one
catalog.iamababymod.how.gift_box = Верстак: 7 бумаги, нить и шерсть. Внутри сюрприз | Crafting table: 7 paper, string and wool. There is a surprise inside
catalog.iamababymod.how.universe_sock = Подарит Кетер на день рождения | Keter's birthday present
joke.iamababymod.crayons = На вкус все одинаковые. Не спрашивай | They all taste the same. Don't ask
joke.iamababymod.drawing = Стоит миллион. Продать нельзя | Worth a million. Not for sale
joke.iamababymod.fridge = Главное в нём снаружи | The best part is on the outside
joke.iamababymod.birthday_cake = Калории в день рождения не считаются. Мы уточняли | Calories don't count on birthdays. We checked
joke.iamababymod.gift_box = Внутри точно не носки. Ну, почти точно | Definitely not socks. Well, almost definitely
joke.iamababymod.universe_sock = Стирать отдельно от галактик | Wash separately from galaxies
gui.iamababymod.draw.size = Толщина: %s | Thickness: %s
gui.iamababymod.draw.tool.pencil = Карандашик: тоненький, а толстым штрихует | Pencil: thin, and shades when it's wide
gui.iamababymod.draw.tool.crayon = Мелок: с крошками | Crayon: a little crumbly
gui.iamababymod.draw.tool.marker = Фломастер: ровный и яркий. Колпачок потом закрой | Marker: smooth and bright. Cap back on, please
gui.iamababymod.draw.tool.paint = Краски: прозрачные, как лужица | Watercolors: see-through, like a puddle
gui.iamababymod.draw.tool.eraser = Ластик. Правая кнопка тоже стирает | Eraser. The right button rubs out too
gui.iamababymod.draw.fill = Залить | Fill
gui.iamababymod.draw.fill_on = Заливаю! | Filling!
gui.iamababymod.draw.fill.tip = Закрасить всю область одним щелчком | Color a whole area with one click
gui.iamababymod.draw.undo = Ой, назад | Oops, undo
gui.iamababymod.draw.clear = Чистый лист | Blank page
gui.iamababymod.draw.done = Готово! | Done!
gui.iamababymod.share = Покажем другим деткам? | Shall we show the other kids?
gui.iamababymod.share.where = Рисунок полетит на сайт imababyofficial.space. Если понравится, повесим его на холодильник вместе с твоим именем, и увидят все, кто зайдёт. Письмецо прочитаем только мы | The drawing will fly to imababyofficial.space. If we like it, it goes on the fridge with your name, for every visitor to see. Only we read the letter
gui.iamababymod.share.what = Ещё сайт узнает язык игры и твой IP-адрес и запомнит до полугода, а за гадости дольше | The site also gets your game language and your IP address and keeps them for up to half a year, longer if someone sends nasty things
gui.iamababymod.share.care = Фамилию, адрес и школу не пиши. Если тебе меньше 16, сначала спроси взрослых | Don't write your last name, address or school. If you're under 16, ask a grown-up first
gui.iamababymod.share.name = Твой ник или как к тебе обращаться? | Your nickname, or what should we call you?
gui.iamababymod.share.letter = Письмецо няне. Можно не писать, рисунок и так всё скажет | A letter for the nanny. You can skip it, the drawing says it all
gui.iamababymod.share.send = Отправить | Send
gui.iamababymod.share.no = Не надо | Don't send
gui.iamababymod.share.close = Закрыть | Close
gui.iamababymod.share.sending = Няня бежит на почту… | Nanny is running to the post office…
gui.iamababymod.share.ok = Долетело! Спасибо, художник! | It got there! Thank you, artist!
gui.iamababymod.share.ban = С этого адреса рисунки пока не принимают | Drawings from this address aren't accepted for now
gui.iamababymod.share.limit = Десять за день! Сумка полная, приходи завтра | Ten in a day! The bag is full, come back tomorrow
gui.iamababymod.share.full = Сегодня рисунков очень много. Приходи завтра! | So many drawings today. Come back tomorrow!
gui.iamababymod.share.fail = Конвертик застрял. Попробуй ещё раз чуть позже | The envelope got stuck. Try again a little later
message.iamababymod.drawing_done = Готово! Подари рисунок няне, она знает, куда его повесить | Done! Give the drawing to a nanny, she knows where to hang it
message.iamababymod.no_paper = Нужна бумага. На стенах не рисуем! | You need paper. No drawing on walls!
message.iamababymod.gift_open = Шурх-шурх-шурх… Там %s! | Rustle, rustle… It's %s!
message.iamababymod.wish = Фу-у-ух! Желание загадано. Никому не говори, а то не сбудется | Whoosh! Wish made. Don't tell anyone or it won't come true
message.iamababymod.birthday = С днём рождения! Праздник номер %s | Happy birthday! Party number %s
message.iamababymod.teddy_note = «Ушёл охранять. Вернусь утром. Мишка» | "Gone guarding. Back in the morning. Teddy"
message.iamababymod.sock.0 = Вселенная ненадолго тебя отпустила | The Universe let go of you for a moment
message.iamababymod.sock.1 = Все вокруг икнули. Одновременно | Everyone around hiccuped. At the same time
message.iamababymod.sock.2 = Пошло печенье. Местами с крошками | Cookies are falling. Crumbs in places
message.iamababymod.sock.3 = Звёзды зашли посмотреть, кто звал | The stars dropped in to see who called
message.iamababymod.sock.4 = Где-то далеко пошутили. До тебя дошло только сейчас | Someone far away told a joke. It only just reached you
message.iamababymod.sock.5 = Носок подмигнул. Кажется, повезёт | The sock winked. You might get lucky
nanny.iamababymod.bday.classic = Это тебе! Он мягкий, и печеньки тоже мягкие. Я проверила одну. Ладно, три | This is for you! It's soft and so are the cookies. I checked one. All right, three
nanny.iamababymod.bday.sunny = Держи солнышко! Настоящее не влезло в коробку, я пробовала! | Have some sunshine! The real one didn't fit in the box, I tried!
nanny.iamababymod.bday.sakura = Подушка. Для сна. И немножко для боя. Но в основном для сна! | A pillow. For sleeping. And a little for fighting. But mostly for sleeping!
nanny.iamababymod.bday.ginger = Там то, что гремит, и то, что бабахает! Лучший подарок, скажи? | Something that rattles and something that goes bang! Best present ever, right?
nanny.iamababymod.bday.chestnut = Мелки… Нарисуешь мне что-нибудь? Можно маленькое. Я люблю маленькое | Crayons… Will you draw me something? A small thing is fine. I like small things
nanny.iamababymod.bday.maid = Всё выглажено, сложено и перевязано. Бантик я перевязывала девять раз | Ironed, folded and tied. I retied the bow nine times
nanny.iamababymod.bday.scholar = Подзорная труба и немного опыта в бутылочках. Встряхивать не рекомендуется | A spyglass and some bottled experience. Shaking is not recommended
nanny.iamababymod.bday.moon = Огонёк от темноты и мобиль для снов. Чтобы ночь тоже тебя поздравила | A light against the dark and a mobile for your dreams. So the night can wish you well too
nanny.iamababymod.bday.honey = Мёд! А ещё изумруды. Мёд вкуснее, я сравнивала | Honey! And emeralds. Honey tastes better, I compared
nanny.iamababymod.bday.keter1 = Ты уже слышал все поздравления, котёнок. Кроме этого | You have heard every greeting already, kitten. Except this one
nanny.iamababymod.bday.keter2 = Держи. Это левый носок Вселенной. Правый она где-то обронила в самом начале | Here. This is the Universe's left sock. She dropped the right one somewhere, right at the start
nanny.iamababymod.bday.keter3 = С днём рождения. Весь этот долгий путь от первой искры и до торта был не зря | Happy birthday. The whole long road from the first spark to this cake was worth it
advancements.iamababymod.drawing = Юное дарование | Young Talent
advancements.iamababymod.drawing.desc = Нарисуй что-нибудь мелками | Draw something with crayons
advancements.iamababymod.drawing_gift = Выставка на холодильнике | Fridge Gallery
advancements.iamababymod.drawing_gift.desc = Подари няне рисунок | Give a drawing to a nanny
advancements.iamababymod.birthday = С днём рождения! | Happy Birthday!
advancements.iamababymod.birthday.desc = Задуй свечки на своём празднике | Blow out the candles at your own party
advancements.iamababymod.sock = Где правый? | Where's the Right One?
advancements.iamababymod.sock.desc = Попроси левый носок Вселенной о чуде | Ask the Universe's left sock for a wonder
advancements.iamababymod.teddy_alive = Настоящий друг | A Real Friend
advancements.iamababymod.teddy_alive.desc = Дружи с мишкой так долго, чтобы он ожил | Be friends with your teddy for so long that he comes to life
subtitles.iamababymod.nanny_bday = Няня поздравляет | Nanny says happy birthday
subtitles.iamababymod.nanny_candles = Няня зовёт задувать свечки | Nanny calls you to the candles
subtitles.iamababymod.nanny_forme = Няня растрогана | Nanny is touched
album.iamababymod.drawing = Мой рисунок | My Drawing
album.iamababymod.drawing.text = Няня сказала, что это шедевр. Она держала его вверх ногами, но всё равно шедевр | Nanny said it's a masterpiece. She held it upside down, but still a masterpiece
album.iamababymod.birthday = День рождения! | Birthday!
album.iamababymod.birthday.text = Торт был огромный. Был. Кто-то на снимке уже с кремом на носу | The cake was huge. Was. Somebody in the picture already has cream on their nose
album.iamababymod.teddy_alive = Мишка ожил | Teddy Came to Life
album.iamababymod.teddy_alive.text = Стоял на посту всю ночь. Утром опять игрушка. Но мы-то знаем | On guard all night. A toy again by morning. But we know
album.iamababymod.birthday_in = До дня рождения, дней: %s | Days until your birthday: %s
album.iamababymod.birthday_now = Сегодня твой день рождения! | Today is your birthday!
block.iamababymod.swing = Качели | Swing
block.iamababymod.swing.desc = ПКМ: сесть. Жми прыжок, когда качели сзади. Няня рядом раскачает сама. Краска красит | Right-click to sit. Press jump when the swing is at the back. A nanny nearby will push you. Dye recolors
block.iamababymod.slide = Горка | Slide
block.iamababymod.slide.desc = ПКМ: забраться и съехать. Спереди нужно два свободных блока. Краска красит | Right-click to climb up and slide down. Needs two free blocks in front. Dye recolors
block.iamababymod.sandbox = Песочница | Sandbox
block.iamababymod.sandbox.desc = Ставь рядом: соседние срастаются. ПКМ: куличик. Пятый щелчок: бух! | Place side by side: they join up. Right-click for a sand cake. The fifth click goes boom!
item.iamababymod.album = Альбом воспоминаний | Memory Album
item.iamababymod.album.desc = ПКМ: полистать. Снимки появляются сами, когда что-то случается впервые | Right-click to leaf through. Pictures appear by themselves when something happens for the first time
item.iamababymod.nanny_phone = Телефон няни | Nanny's Phone
item.iamababymod.nanny_phone.desc = Откуда он у тебя? Верни няне | Where did you get this? Give it back to the nanny
entity.iamababymod.hiding_spot = Местечко для пряток | Hiding Spot
catalog.iamababymod.how.swing = Верстак: 3 доски, 2 нити, шерсть и 2 железа. Или лавка няни | Crafting table: 3 planks, 2 string, wool and 2 iron. Or the nanny's shop
catalog.iamababymod.how.slide = Верстак: 3 доски, 2 шерсти и железо, лесенкой. Или лавка няни | Crafting table: 3 planks, 2 wool and iron, in steps. Or the nanny's shop
catalog.iamababymod.how.sandbox = Верстак: 4 доски и 2 песка, выходит 4. Или лавка няни | Crafting table: 4 planks and 2 sand make 4. Or the nanny's shop
catalog.iamababymod.how.album = Первый подарит няня после первого снимка. Верстак: книга, шерсть и цветок | A nanny gives you the first one after your first picture. Crafting table: book, wool and a flower
joke.iamababymod.swing = До облаков осталось чуть-чуть | Only a little way to the clouds
joke.iamababymod.slide = Вверх медленно, вниз «уиии» | Up slowly, down "wheee"
joke.iamababymod.sandbox = Есть куличики не советуем. Мы пробовали | We do not advise eating the cakes. We tried
joke.iamababymod.album = Весит как облако, а внутри всё | Light as a cloud, with everything inside
advancements.iamababymod.hide = Невидимка | The Invisible One
advancements.iamababymod.hide.desc = Спрячься так, чтобы няня не нашла | Hide so well that the nanny can't find you
advancements.iamababymod.swing = До самых облаков | Up to the Clouds
advancements.iamababymod.swing.desc = Раскачайся 12 раз подряд | Swing 12 times in a row
advancements.iamababymod.slide = Вжух! | Whoosh!
advancements.iamababymod.slide.desc = Съезжай с горки | Slide down the slide
advancements.iamababymod.sand = Пекарь песочный | Sand Baker
advancements.iamababymod.sand.desc = Слепи четыре куличика в одной песочнице | Make four sand cakes in one sandbox
advancements.iamababymod.album = Есть что вспомнить | Something to Remember
advancements.iamababymod.album.desc = Собери 10 снимков в альбоме | Collect 10 pictures in the album
subtitles.iamababymod.wee = Кто-то кричит «уиии!» | Someone shouts "wheee!"
message.iamababymod.hide_hint = Прячься! Щёлкни правой кнопкой по сундуку, бочке, кровати или листве. Вылезти: Shift | Hide! Right-click a chest, barrel, bed or leaves. Climb out with Shift
message.iamababymod.hide_count = Няня считает: %s | The nanny counts: %s
message.iamababymod.hide_left = Тсс… Осталось %s | Shh… %s left
message.iamababymod.album_new = Новый снимок в альбоме! | A new picture in the album!
block.iamababymod.carousel = Карусель | Carousel
block.iamababymod.carousel.desc = Нужно место 3 на 3. ПКМ по зверю: сесть. Прыжок: быстрее, ПКМ: музыка. Краска красит | Needs a 3 by 3 spot. Right-click an animal to sit. Jump: faster, right-click: music. Dye recolors it
catalog.iamababymod.how.carousel = Верстак: 2 шерсти, золото, 2 нити, железный блок, 2 доски и нотный блок. Или лавка няни | Crafting table: 2 wool, gold, 2 string, an iron block, 2 planks and a note block. Or the nanny's shop
joke.iamababymod.carousel = Никто никого не догонит, и всем весело | Nobody ever catches anybody, and everyone has fun
block.iamababymod.puddle = Лужа | Puddle
block.iamababymod.snowman = Снежный ком | Big Snowball
block.iamababymod.snowman.desc = Три кома друг на друга, потом уголёк, морковка и шерсть на шарф. Готового можно обнять | Stack three, then add coal, a carrot and wool for a scarf. A finished one can be hugged
catalog.iamababymod.how.snowman = Верстак: 4 снежных блока, выходит 3 кома | Crafting table: 4 snow blocks make 3 big snowballs
joke.iamababymod.snowman = Не ешь его. И жёлтый тоже не ешь | Do not eat it. Not the yellow one either
item.iamababymod.rubber_boots = Резиновые сапожки | Rubber Boots
item.iamababymod.rubber_boots.desc = Надеваются вместо ботинок. В лужах сухо, а три прыжка подряд дают скорость | Worn in the feet slot. Puddles stay outside, and three jumps in a row give you speed
catalog.iamababymod.how.rubber_boots = Верстак: 2 шерсти и 2 слизи, ламинарии или соты. Или няня подарит в дождь | Crafting table: 2 wool and 2 slime, dried kelp or honeycomb. Or a gift from a nanny in the rain
joke.iamababymod.rubber_boots = Левый скучает без правого | The left one misses the right one
entity.iamababymod.sled = Санки | Sled
entity.iamababymod.kite = Воздушный змей | Kite
entity.iamababymod.carousel_seat = Карусель | Carousel
item.iamababymod.sled.desc = ПКМ по земле: поставить. Садись и жми вперёд, с горки разгонятся сами. По ровному снегу повезёт няня. Удар: забрать | Right-click the ground to place. Sit and press forward, hills do the rest. On flat snow a nanny pulls you. Hit to pick up
item.iamababymod.kite.desc = ПКМ под открытым небом: запустить. Ещё раз: смотать. Держи катушку в руке | Right-click under the open sky to launch. Again to reel in. Keep the spool in your hand
message.iamababymod.carousel_hint = %s: быстрее | %s: faster
advancements.iamababymod.puddle = Семь луж в одной | Seven Puddles in One
advancements.iamababymod.puddle.desc = Прыгни в лужу семь раз подряд в резиновых сапожках | Jump in a puddle seven times in a row in rubber boots
advancements.iamababymod.snowman = Не тай, пожалуйста | Please Don't Melt
advancements.iamababymod.snowman.desc = Слепи снеговика целиком: три кома, уголёк, морковка и шарф | Finish a snowman: three balls, coal, a carrot and a scarf
advancements.iamababymod.sled = С горки ух! | Down the Hill, Whoosh!
advancements.iamababymod.sled.desc = Скатись на санках с горы в восемь блоков | Sled down a hill eight blocks high
advancements.iamababymod.carousel = Десять кругов счастья | Ten Rounds of Happiness
advancements.iamababymod.carousel.desc = Прокатись на карусели десять кругов, не слезая | Ride the carousel for ten rounds without getting off
advancements.iamababymod.kite = Держи крепче | Hold On Tight
advancements.iamababymod.kite.desc = Продержи змея в небе целую минуту | Keep a kite in the sky for a whole minute
album.iamababymod.carousel = Карусель | The Carousel
album.iamababymod.carousel.text = Ехали-ехали и приехали туда же. Лучшая поездка | We rode and rode and arrived where we started. Best trip ever
album.iamababymod.kite = Змей в небе | A Kite in the Sky
album.iamababymod.kite.text = Он тянул вверх, а я держал. Ничья | It pulled up and I held on. We call it a draw
album.iamababymod.puddle = Хлюп | Splash
album.iamababymod.puddle.text = Лужа была большая. Теперь она вся на няне | It was a big puddle. Now most of it is on the nanny
album.iamababymod.snowman = Снеговик | The Snowman
album.iamababymod.snowman.text = Нос наш, морковный. Улыбка его собственная | The nose is ours, a carrot. The smile is all his own
album.iamababymod.sled = Санки | The Sled
album.iamababymod.sled.text = Снег в ушах, снег в носу, хочу ещё | Snow in my ears, snow up my nose, again please
iamababymod.configuration.nannyRoutine = Распорядок дня у нянь | Nannies follow a daily routine
iamababymod.configuration.moodIcon = Значок настроения | Mood icon
iamababymod.configuration.shareDrawings = Няня предлагает показать рисунок на сайте | Nanny offers to show drawings on the website
iamababymod.configuration.moodBonus = Бонусы хорошего настроения | Good mood bonuses
iamababymod.configuration.birthdayEveryDays = Раз в сколько игровых дней день рождения (0: никогда) | Birthday every this many game days (0: never)
iamababymod.configuration.livingTeddy = Мишка оживает по ночам | The teddy comes alive at night
iamababymod.configuration.puddles = Лужи под дождём | Puddles in the rain
iamababymod.configuration.dreamland = Страна снов | Dreamland
iamababymod.configuration.dreamlandReadyChance = Как часто пускают в Страну снов, когда всё готово, % | Dreamland chance when everything is ready, %
iamababymod.configuration.dreamlandSeconds = Сколько секунд длится сон в Стране снов | Dreamland length, seconds
block.iamababymod.cushion = Большая подушка | Big Cushion
block.iamababymod.cushion.desc = Стена для крепости. Падать не больно. Краска красит. Крепость: 10 подушек вокруг и 4 пледа сверху | A wall for a fort. Soft to fall on. Dye recolors it. A fort needs 10 cushions around you and 4 blankets above
catalog.iamababymod.how.cushion = Верстак: 5 шерсти и 4 пера, выходит 6 подушек. Или лавка няни, или победа в бою | Crafting table: 5 wool and 4 feathers make 6 cushions. Or the nanny's shop, or winning a pillow fight
joke.iamababymod.cushion = Крепкая оборона, мягкие последствия | Firm defense, soft consequences
block.iamababymod.blanket = Плед | Blanket
block.iamababymod.blanket.desc = Крыша для крепости: держится сам, соседние срастаются, по краям бахрома | A roof for a fort: stays up by itself, joins its neighbors and has a fringe
catalog.iamababymod.how.blanket = Верстак: 3 шерсти и 3 нити, выходит 6 пледов. Или лавка няни | Crafting table: 3 wool and 3 string make 6 blankets. Or the nanny's shop
joke.iamababymod.blanket = Невидим для всех, кто под ним | Whoever is under it is invisible
block.iamababymod.dream_cloud = Облачко из сна | Dream Cloud
block.iamababymod.dream_cloud.desc = Пружинит, как на перине. Можно принести домой | Springy as a feather bed. You can bring it home
catalog.iamababymod.how.dream_cloud = Из сундучков в Стране снов | From the chests in Dreamland
joke.iamababymod.dream_cloud = Дождь закончился, осталось самое мягкое | The rain is all gone, only the soft part is left
block.iamababymod.star_chest = Сундучок со сном | Dream Chest
item.iamababymod.sisters_bracelet = Браслет сестёр | Sisters' Bracelet
item.iamababymod.sisters_bracelet.desc = ПКМ: спеть песенку. На месте недостающих бусинок тишина. Все десять убаюкают монстров | Right-click to sing the song. Missing beads leave silence. All ten lull monsters to sleep
catalog.iamababymod.how.sisters_bracelet = Помоги няне с её поручением, и она даст первую бусинку | Help a nanny with her errand and she'll give you the first bead
joke.iamababymod.sisters_bracelet = Девять поют, одна молчит. Как в любой большой семье | Nine sing, one keeps quiet. Like any big family
item.iamababymod.bunny_button = Пуговка с зайчиком | Bunny Button
item.iamababymod.bunny_button.desc = Ускакала с фартука одной великолепной няни | Hopped off the apron of a certain splendid nanny
catalog.iamababymod.how.bunny_button = Шурши травой и листвой, когда няня попросит поискать | Rustle through grass and leaves once a nanny asks you to look
joke.iamababymod.bunny_button = Держит великолепие. На двух дырочках | Holds up the splendor. With two little holes
tooltip.iamababymod.beads = Бусинок: %s из %s | Beads: %s of %s
message.iamababymod.errand.step = Поручение: %s из %s | Errand: %s of %s
message.iamababymod.errand.ready = Готово! Няня ждёт рассказа | Done! Your nanny is waiting to hear about it
message.iamababymod.errand.button = Блеснуло! Пуговка с зайчиком! | Something glinted! The bunny button!
message.iamababymod.bead = На браслете новая бусинка: %s (%s из %s) | A new bead on your bracelet: %s (%s of %s)
bead.iamababymod.classic = красота | beauty
bead.iamababymod.sunny = доброта | kindness
bead.iamababymod.sakura = строгость | severity
bead.iamababymod.ginger = победа | victory
bead.iamababymod.chestnut = понимание | understanding
bead.iamababymod.maid = великолепие | splendor
bead.iamababymod.scholar = мудрость | wisdom
bead.iamababymod.moon = основа | foundation
bead.iamababymod.honey = царство | kingdom
bead.iamababymod.keter = тишина | silence
advancements.iamababymod.bead = Чем тебе помочь? | How Can I Help?
advancements.iamababymod.bead.desc = Выполни поручение няни и получи бусинку | Do an errand for a nanny and get a bead
advancements.iamababymod.sisters = Девять нот | Nine Notes
advancements.iamababymod.sisters.desc = Собери бусинки всех девяти сестёр | Collect the beads of all nine sisters
advancements.iamababymod.secret = Тишина в конце | The Silence at the End
advancements.iamababymod.secret.desc = Узнай тайну, которую знает только Кетер | Learn the secret only Keter knows
album.iamababymod.sisters = Девять бусинок | Nine Beads
album.iamababymod.sisters.text = Поют хором. Фальшивит только папа | Singing in chorus. Only Dad is off-key
album.iamababymod.secret = Тайна | The Secret
album.iamababymod.secret.text = Никому не показывать. Ну, только на ночь | Don't show anyone. Well, only at bedtime
item.iamababymod.dream_star = Звёздочка из сна | Dream Star
item.iamababymod.dream_star.desc = ПКМ: спрятать под подушку. Когда будут подгузник, соска, мишка и колыбельная няни, в Страну снов пустят наверняка | Right-click to tuck it under your pillow. With a diaper, a pacifier, your teddy and a nanny's lullaby, Dreamland is a sure thing
catalog.iamababymod.how.dream_star = Открой все пять сундучков за один сон. Или лавка няни | Open all five chests in one dream. Or the nanny's shop
joke.iamababymod.dream_star = Спит. Не шуметь | Asleep. Quiet, please
entity.iamababymod.pillow_shot = Летящая подушка | Flying Pillow
entity.iamababymod.dream_sheep = Облачная овечка | Cloud Sheep
message.iamababymod.pillow_ready = Бой подушками! %s… | Pillow fight! %s…
message.iamababymod.pillow_go = Вперёд! | Go!
message.iamababymod.pillow_hint = До пяти попаданий. Удар или ПКМ. Присядь, когда она замахнётся! | First to five hits. Swing or right-click. Crouch when she winds up!
message.iamababymod.pillow_score = Ты %s : %s %s | You %s : %s %s
message.iamababymod.dreamland = Страна снов | Dreamland
message.iamababymod.dream_missing = Для Страны снов не хватает: %s | Missing for Dreamland: %s
message.iamababymod.dream_need.0 = подгузник | a diaper
message.iamababymod.dream_need.1 = соска | a pacifier
message.iamababymod.dream_need.2 = мишка | a teddy
message.iamababymod.dream_need.3 = колыбельная няни | a nanny's lullaby
message.iamababymod.dream_hint.0 = Нужен надетый подгузник | You need a diaper on
message.iamababymod.dream_hint.1 = Нужна соска | You need a pacifier
message.iamababymod.dream_hint.2 = Обними мишку | Hug your teddy
message.iamababymod.dream_hint.3 = Пусть няня споёт колыбельную | Have a nanny sing a lullaby
message.iamababymod.dream_hint.soon = Няня сейчас запоёт… | The nanny is about to sing…
message.iamababymod.dream_hint.ready = Всё готово. Закрывай глазки | All set. Close your eyes
message.iamababymod.asleep_tomorrow = Просто сладкий сон. В следующий раз точно в Страну снов! | Just a sweet sleep. Next time it's Dreamland for sure!
block.iamababymod.dollhouse = Кукольный домик | Dollhouse
block.iamababymod.dollhouse.desc = ПКМ: играть. Куколок таскай мышкой, лампочки щёлкают. Исполни пять желаний. Краска красит | Right-click to play. Drag the dolls, click the lamps, grant five wishes. Dye recolors it
catalog.iamababymod.how.dollhouse = Верстак: 4 доски, 2 шерсти, 2 стеклянные панели и бумага. Или лавка няни | Crafting table: 4 planks, 2 wool, 2 glass panes and paper. Or the nanny's shop
joke.iamababymod.dollhouse = Ипотеку выплатила лошадка | The mortgage was paid by the rocking horse
gui.iamababymod.dollhouse.shelf = Полочка | Shelf
gui.iamababymod.dollhouse.lamp = Щёлк! | Click!
gui.iamababymod.dollhouse.start = Бери куколку с полочки и неси в домик | Take a doll from the shelf and bring her to the house
gui.iamababymod.dollhouse.wish = %s хочет %s | %s wants to %s
gui.iamababymod.dollhouse.wish.you = А ты хочешь %2$s | And you want to %2$s
gui.iamababymod.dollhouse.spot.bed = прилечь | lie down
gui.iamababymod.dollhouse.spot.mirror = нарядиться у зеркала | dress up at the mirror
gui.iamababymod.dollhouse.spot.piano = поиграть на пианино | play the piano
gui.iamababymod.dollhouse.spot.horse = покататься на лошадке | ride the rocking horse
gui.iamababymod.dollhouse.spot.stove = что-нибудь сварить | cook something
gui.iamababymod.dollhouse.spot.table = чаю с тортиком | have tea and cake
gui.iamababymod.dollhouse.spot.sofa = почитать на диване | read on the sofa
gui.iamababymod.dollhouse.spot.dance = потанцевать | dance
gui.iamababymod.dollhouse.spot.telescope = посмотреть на звёзды | look at the stars
gui.iamababymod.dollhouse.spot.chest = заглянуть в сундук | peek into the chest
message.iamababymod.dollhouse_full = В домике уже восемь гостей. Больше не помещается! | Eight guests already. No room for more!
doll.iamababymod.classic = Кукла с бантиком | Bow Doll
doll.iamababymod.sunny = Кукла в шляпке | Straw Hat Doll
doll.iamababymod.sakura = Кукла с цветочком | Flower Doll
doll.iamababymod.ginger = Кукла с косичками | Braids Doll
doll.iamababymod.chestnut = Кукла в очках | Glasses Doll
doll.iamababymod.maid = Кукла с хвостиками | Pigtails Doll
doll.iamababymod.scholar = Кукла в берете | Beret Doll
doll.iamababymod.moon = Лунная кукла | Moon Doll
doll.iamababymod.honey = Медовая кукла | Honey Doll
doll.iamababymod.keter = Кукла, которой не было в наборе | The Doll That Wasn't in the Set
doll.iamababymod.teddy = Мишка | Teddy
doll.iamababymod.bunny = Зайка | Bunny
doll.iamababymod.kitty = Котёнок | Kitty
doll.iamababymod.sheep = Овечка | Sheep
doll.iamababymod.you = Ты | You
advancements.iamababymod.dollhouse = Жилищный вопрос | Tiny Housing
advancements.iamababymod.dollhouse.desc = Исполни пять желаний в кукольном домике | Grant five wishes in the dollhouse
album.iamababymod.dollhouse = Кукольный домик | The Dollhouse
album.iamababymod.dollhouse.text = Нас тут двое больших и восемь маленьких | Two big ones here and eight little ones
message.iamababymod.dreamland_hint = Ищи сундучки. Q: проснуться | Find the chests. Q: wake up
message.iamababymod.dreamland_left = До утра %s с · Сундучки: %s из %s | Morning in %s s · Chests: %s of %s
message.iamababymod.dreamland_melts = Сон тает… %s · Сундучки: %s из %s | The dream is melting… %s · Chests: %s of %s
message.iamababymod.dreamland_chest = Сундучков открыто: %s из %s | Chests opened: %s of %s
message.iamababymod.dreamland.stars = Звёздная ночь | Starry Night
message.iamababymod.dreamland.forest = Сладкий лес | Sweet Forest
message.iamababymod.dreamland.sea = Море под одеялом | Sea Under the Blanket
message.iamababymod.dreamland.space = Луна | The Moon
message.iamababymod.whale_stop = Остановка «%s». Shift: сойти | Stop: %s. Shift to get off
island.iamababymod.grove = Роща из сладкой ваты | Cotton candy Grove
island.iamababymod.castle = Подушечный замок | Pillow Castle
island.iamababymod.lake = Озеро под радугой | Rainbow Lake
island.iamababymod.meadow = Овечья лужайка | Sheep Meadow
island.iamababymod.moon = Люлька-месяц | Crescent Cradle
island.iamababymod.pearl = Ракушка | The Seashell
island.iamababymod.reef = Подводный сад | Underwater Garden
island.iamababymod.boat = Бумажный кораблик | Paper Boat
island.iamababymod.craters = Лунные кратеры | Moon Craters
island.iamababymod.rocket = Игрушечная ракета | Toy Rocket
island.iamababymod.cheese = Сырная гора | Cheese Mountain
island.iamababymod.lanterns = Фонарная аллея | Lantern Lane
island.iamababymod.star = Спящая звезда | Sleepy Star
island.iamababymod.mushrooms = Грибы-великаны | Giant Mushrooms
island.iamababymod.stump = Дом в пеньке | The Stump House
island.iamababymod.berries = Клубничная поляна | Strawberry Glade
entity.iamababymod.dream_whale = Облачный кит | Cloud Whale
entity.iamababymod.dream_teddy = Мишка | Teddy
gui.iamababymod.dream_toy = Игрушка из сна! | A toy from a dream!
gui.iamababymod.dream_toy.hidden = Ещё не нашлась. Прячется в сундучках: %s | Not found yet. Hides in the chests of: %s
gui.iamababymod.dream_from.clouds = облачный сон, обычная кровать | the cloud dream, an ordinary bed
gui.iamababymod.dream_from.stars = звёздная ночь, лунная кроватка | the starry night, the moon crib
gui.iamababymod.dream_from.forest = сладкий лес, лесная кроватка | the sweet forest, the forest crib
gui.iamababymod.dream_from.sea = море, морская кроватка | the sea, the sea crib
gui.iamababymod.dream_from.space = Луна, кроватка-ракета | the Moon, the rocket crib
gui.iamababymod.dollhouse.toys = Из снов | Dreams
message.iamababymod.dream_toy = Игрушка из сна: %s! Собрано %s из %s. Ждёт на полочке кукольного домика | A toy from a dream: %s! Collected %s of %s. It's waiting on the dollhouse shelf
message.iamababymod.dollhouse_toys_full = Десять игрушек уже стоят. Куколкам негде ходить! | Ten toys are out already. The dolls have nowhere to walk!
toy.iamababymod.sheep = Овечка в колпачке | Sheep in a Nightcap
toy.iamababymod.cloud = Тучка-ночник | Cloud Night Light
toy.iamababymod.rainbow = Радуга на ниточках | Rainbow on Strings
toy.iamababymod.owl = Сова-полуночница | Night Owl
toy.iamababymod.moon = Спящий месяц | Sleeping Moon
toy.iamababymod.garland = Гирлянда из звёзд | Star Garland
toy.iamababymod.mushroom = Грибок-светлячок | Glowing Mushroom
toy.iamababymod.strawberry = Клубничный пуфик | Strawberry Pouf
toy.iamababymod.hedgehog = Ёжик с яблоком | Hedgehog with an Apple
toy.iamababymod.shell = Ракушка с жемчужиной | Shell with a Pearl
toy.iamababymod.boat = Бумажный кораблик | Paper Boat
toy.iamababymod.fish = Рыбки на ниточках | Fish on Strings
toy.iamababymod.rocket = Ракета «До завтрака» | Rocket "Back by Breakfast"
toy.iamababymod.cheese = Лунный сыр с жильцом | Moon Cheese with a Tenant
toy.iamababymod.planet = Планета с колечком | Planet with a Ring
advancements.iamababymod.dream_whale = Следующая остановка: облако | Next Stop: Cloud
advancements.iamababymod.dream_whale.desc = Прокатись на облачном ките | Ride the cloud whale
advancements.iamababymod.dream_toys = Всё, что приснилось | Everything I Dreamed Of
advancements.iamababymod.dream_toys.desc = Собери все пятнадцать игрушек из снов | Collect all fifteen toys from dreams
album.iamababymod.dream_whale = Облачный кит | The Cloud Whale
album.iamababymod.dream_whale.text = Он мягкий. И немножко щекотный | He's soft. And a little ticklish
album.iamababymod.dream_sea = Море под одеялом | Sea Under the Blanket
album.iamababymod.dream_sea.text = Проснулись сухими. Рыбки передавали привет | We woke up dry. The fish say hello
album.iamababymod.dream_moon = Мы на Луне | We're on the Moon
album.iamababymod.dream_moon.text = Она сырная. Мы проверили зубами | It is made of cheese. We checked with our teeth
album.iamababymod.dream_toy = Игрушка из сна | A Toy from a Dream
album.iamababymod.dream_toy.text = Засыпали с пустыми руками, честно | We fell asleep empty-handed, honest
advancements.iamababymod.fort = Пароль? | Password?
advancements.iamababymod.fort.desc = Построй крепость из подушек и залезь внутрь под плед | Build a pillow fort and get inside under the blanket
advancements.iamababymod.pillow = Пух и перья | Fluff and Feathers
advancements.iamababymod.pillow.desc = Победи няню в бою подушками | Beat a nanny in a pillow fight
advancements.iamababymod.dreamland = По ту сторону подушки | The Other Side of the Pillow
advancements.iamababymod.dreamland.desc = Открой сундучок в Стране снов | Open a chest in Dreamland
advancements.iamababymod.dream_all = Выспался на все сто | Slept Like a Star
advancements.iamababymod.dream_all.desc = Открой все пять сундучков за один сон | Open all five chests in one dream
album.iamababymod.fort = Крепость | The Fort
album.iamababymod.fort.text = Вход только для своих и для тех, кто с печеньем | Friends only. And anyone with cookies
album.iamababymod.pillow = Бой подушками | The Pillow Fight
album.iamababymod.pillow.text = Перья нашли даже в чайнике | We found feathers even in the teapot
album.iamababymod.dreamland = Страна снов | Dreamland
album.iamababymod.dreamland.text = Снимок сделан с закрытыми глазами | Taken with eyes closed
item.iamababymod.sled_pink = Розовые санки | Pink Sled
catalog.iamababymod.how.sled_pink = Верстак: 2 розовой шерсти, 3 доски и 2 железа. Или лавка няни | Crafting table: 2 pink wool, 3 planks and 2 iron ingots. Or the nanny's shop
joke.iamababymod.sled_pink = Самые быстрые. Потому что розовые | The fastest. Because pink
item.iamababymod.sled_blue = Голубые санки | Blue Sled
catalog.iamababymod.how.sled_blue = Верстак: 2 голубой шерсти, 3 доски и 2 железа. Или лавка няни | Crafting table: 2 light blue wool, 3 planks and 2 iron ingots. Or the nanny's shop
joke.iamababymod.sled_blue = Тормозят обо всё мягкое | They brake against anything soft
item.iamababymod.sled_mint = Мятные санки | Mint Sled
catalog.iamababymod.how.sled_mint = Верстак: 2 лаймовой шерсти, 3 доски и 2 железа. Или лавка няни | Crafting table: 2 lime wool, 3 planks and 2 iron ingots. Or the nanny's shop
joke.iamababymod.sled_mint = Пахнут зимой и леденцом | They smell of winter and candy
item.iamababymod.sled_lilac = Сиреневые санки | Lilac Sled
catalog.iamababymod.how.sled_lilac = Верстак: 2 фиолетовой шерсти, 3 доски и 2 железа. Или лавка няни | Crafting table: 2 purple wool, 3 planks and 2 iron ingots. Or the nanny's shop
joke.iamababymod.sled_lilac = Едут туда, где горячее какао | They always head for hot cocoa
item.iamababymod.kite_bunny = Змей «Зайка» | Bunny Kite
catalog.iamababymod.how.kite_bunny = Верстак: 4 бумаги, розовый краситель, палка и нить. Или лавка няни | Crafting table: 4 paper, pink dye, a stick and string. Or the nanny's shop
joke.iamababymod.kite_bunny = Прыгает выше всех зайцев | Hops higher than any hare
item.iamababymod.kite_whale = Змей «Китёнок» | Whale Kite
catalog.iamababymod.how.kite_whale = Верстак: 4 бумаги, голубой краситель, палка и нить. Или лавка няни | Crafting table: 4 paper, light blue dye, a stick and string. Or the nanny's shop
joke.iamababymod.kite_whale = Небо для него просто верхнее море | To him the sky is just the upper sea
item.iamababymod.kite_dino = Змей «Динозаврик» | Dino Kite
catalog.iamababymod.how.kite_dino = Верстак: 4 бумаги, лаймовый краситель, палка и нить. Или лавка няни | Crafting table: 4 paper, lime dye, a stick and string. Or the nanny's shop
joke.iamababymod.kite_dino = Всю жизнь хотел быть птеродактилем | Always wanted to be a pterodactyl
item.iamababymod.kite_octopus = Змей «Осьминожка» | Octopus Kite
catalog.iamababymod.how.kite_octopus = Верстак: 4 бумаги, фиолетовый краситель, палка и нить. Или лавка няни | Crafting table: 4 paper, purple dye, a stick and string. Or the nanny's shop
joke.iamababymod.kite_octopus = Держится за ветер всеми восемью | Holds on to the wind with all eight
message.iamababymod.swing_combo = Уиии! %s | Wheee! %s
nanny.iamababymod.button.hide = Прятки! | Hide-and-seek!
nanny.iamababymod.button.album = Полистаем альбом | Look at the album
album.iamababymod.empty = Пока пусто. Но это ненадолго: иди, поиграй! | Empty for now. Not for long, though: go and play! 
album.iamababymod.intro = Тут всё, что случилось впервые. Листай осторожно, страницы щекотные | Everything that happened for the first time. Turn carefully, the pages are ticklish
album.iamababymod.count = Снимков: %s из %s | Pictures: %s of %s
album.iamababymod.more = Тут ещё есть пустые странички. Интересно, что на них будет? | There are still empty pages here. I wonder what will be on them?
album.iamababymod.full = Все странички заняты! Ни одного пустого уголка. Вот это детство! | Every page is filled! Not one empty corner. What a childhood!
album.iamababymod.old = Давным-давно, ещё до альбома | Long ago, before the album
album.iamababymod.day = День %s | Day %s
album.iamababymod.by = Снимала: %s | Photo by: %s
album.iamababymod.met = Мы познакомились | We Met
album.iamababymod.met.text = Первый раз стоим рядом. Кто-то стесняется. Подсказка: не няня | Standing side by side for the first time. Someone is shy. Hint: not the nanny
album.iamababymod.read = Первая сказка | First Story
album.iamababymod.read.text = Слушал до последней странички. Ну, почти. Конец пришлось дорассказать подушке | Listened to the very last page. Well, almost. The pillow had to hear the ending
album.iamababymod.crib = Ночь в кроватке | A Night in the Crib
album.iamababymod.crib.text = Мишка сторожил слева, одеяло справа. Враг не прошёл | Teddy guarded the left, the blanket guarded the right. No enemy got through
album.iamababymod.pen = Мой манеж | My Playpen
album.iamababymod.pen.text = Своё маленькое королевство. Границы мягкие, король тоже | A little kingdom of one's own. Soft borders, soft king
album.iamababymod.stroll = Первая прогулка | First Stroll
album.iamababymod.stroll.text = Колёсики крутились, облака ехали следом. Одно отстало | The wheels turned and the clouds rolled after us. One fell behind
album.iamababymod.stroll_won = Не уснул! | Stayed Awake!
album.iamababymod.stroll_won.text = Колыбельная проиграла со счётом один ноль. Она очень старалась | The lullaby lost one to nil. It did try very hard
album.iamababymod.hide_found = Нашёлся! | Found!
album.iamababymod.hide_found.text = Пятка торчала. Или хихиканье. В общем, что-то торчало | A heel was sticking out. Or a giggle. Something was, anyway
album.iamababymod.hide_won = Невидимка | The Invisible One
album.iamababymod.hide_won.text = На снимке пусто? Правильно. Вот так хорошо спрятался. Шучу, вот он! | Nobody in the picture? Exactly. That's how good the hiding was. Just kidding, there you are!
album.iamababymod.swing = Качели | The Swing
album.iamababymod.swing.text = Выше! Ещё выше! Ой, облако. Извините | Higher! Even higher! Oops, a cloud. Pardon us
album.iamababymod.slide = С горки | Down the Slide
album.iamababymod.slide.text = Вверх шёл минуту, вниз летел секунду. Справедливости нет, зато весело | A minute to climb, a second to fly. Not fair, but fun
album.iamababymod.sand = Куличики | Sand Cakes
album.iamababymod.sand.text = Четыре штуки, свежие, хрустящие. Очень хрустящие | Four of them, fresh and crunchy. Very crunchy
album.iamababymod.jumper_star = Кенгурёнок | Little Kangaroo
album.iamababymod.jumper_star.text = Двадцать пять прыжков подряд. Снимок вышел с двадцать шестого раза | Twenty-five bounces in a row. The photo took twenty-six tries
album.iamababymod.tights_ran = Большой побег | The Great Escape
album.iamababymod.tights_ran.text = Бежал от колготок так, что снег таял. Почти убежал | Ran from the tights so fast the snow melted. Almost got away
album.iamababymod.tights = Тёплые ножки | Warm Legs
album.iamababymod.tights.text = Лицо недовольное, зато ножки счастливые. Это видно | An unhappy face and very happy legs. You can tell
album.iamababymod.saved = Спасение | The Rescue
album.iamababymod.saved.text = Было страшно, а потом стало можно на ручки. Больше так не пугай! | It was scary, and then it was hug time. Never frighten me like that again!
album.iamababymod.keter_met = Тётя Кетер | Auntie Keter
album.iamababymod.keter_met.text = Она сказала, что на снимках не получается. Получилась. Кажется, сама удивилась | She said she never shows up in photos. She did. I think it surprised her too
album.iamababymod.boss = Против великана | Against a Giant
album.iamababymod.boss.text = Он был огромный. Но нас было двое, и у нас было печенье | It was huge. But there were two of us, and we had cookies
block.iamababymod.playpen = Манеж | Playpen
block.iamababymod.playpen.desc = Ставь рядом: соседние срастаются. ПКМ по бортику: перелезть. Шерсть даёт шарики, краска красит | Place side by side: they join up. Right-click a side to climb over. Wool adds balls, dye recolors
block.iamababymod.jumper = Прыгунки | Baby Bouncer
block.iamababymod.jumper.desc = ПКМ: сесть. Жми прыжок в такт приземлению. Краска красит | Right-click to sit. Press jump as you land. Dye recolors
block.iamababymod.high_chair = Стульчик со столиком | High Chair
block.iamababymod.high_chair.desc = Положи еду на столик, сядь и ешь сам: ПКМ — «ам». За столом сытнее | Put food on the tray, sit down and help yourself: right-click to munch. Meals are more filling here
item.iamababymod.semolina = Манка с комочками | Lumpy Semolina
item.iamababymod.semolina.desc = Комочек попадётся один раз из трёх. Одолеешь — получишь золотые сердечки | One bowl in three has a lump. Defeat it for golden hearts
block.iamababymod.tv = Плазма с ушками | Plasma TV with Ears
block.iamababymod.tv.desc = Место: 3 на 2 блока. ПКМ: пульт. Shift+ПКМ: включить или пауза. Свои видео клади в папку iamababymod_tv | Takes 3 by 2 blocks. Right-click for the remote. Sneak-right-click to start or pause. Put your own videos into the iamababymod_tv folder
block.iamababymod.stove = Плита с кастрюлькой | Stove with a Pot
block.iamababymod.stove.desc = ПКМ: зажечь или погасить. На ней няня варит завтрак | Right-click to light it or put it out. The nanny cooks breakfast on it
block.iamababymod.sink = Раковина с пеной | Bubbly Sink
block.iamababymod.sink.desc = ПКМ: открыть кран. Наливает ведро и бутылочку | Right-click to turn the tap. Fills buckets and bottles
block.iamababymod.washer = Стиралка с ушками | Washing Machine with Ears
block.iamababymod.washer.desc = ПКМ: постирать. Сама достирает и позвонит в колокольчик | Right-click to wash. It finishes on its own and rings a bell
block.iamababymod.ironing_board = Гладильная доска | Ironing Board
block.iamababymod.ironing_board.desc = ПКМ: пшикнуть паром. Утюг не горячий, он добрый | Right-click for a puff of steam. The iron isn't hot, it's kind
block.iamababymod.floor_lamp = Торшер с шнурочком | Floor Lamp with a Cord
block.iamababymod.floor_lamp.desc = ПКМ: дёрнуть за шнурочек | Right-click to pull the cord
block.iamababymod.cabinet = Тумба с сердечками | Heart Cabinet
block.iamababymod.cabinet.desc = Три в ряд, и сверху как раз встанет плазма | Three in a row fit the plasma TV just right
catalog.iamababymod.how.tv = Верстак: 4 доски, железо, 2 стеклянные панели, редстоун и нотный блок. Есть в домике няни и в лавке | Crafting table: 4 planks, iron, 2 glass panes, redstone and a note block. Also in the nanny's house and shop
catalog.iamababymod.how.stove = Верстак: 6 железа, печка, розовая или белая краска. Есть в домике няни | Crafting table: 6 iron, a furnace, pink or white dye. Also in the nanny's house
catalog.iamababymod.how.sink = Верстак: 5 досок, ведро, железо, голубая или белая краска. Есть в домике няни | Crafting table: 5 planks, a bucket, iron, light blue or white dye. Also in the nanny's house
catalog.iamababymod.how.washer = Верстак: 6 железа, стеклянная панель, ведро, розовая или белая краска. Есть в домике няни | Crafting table: 6 iron, a glass pane, a bucket, pink or white dye. Also in the nanny's house
catalog.iamababymod.how.ironing_board = Верстак: 2 шерсти, железо и 2 палочки. Есть в домике няни | Crafting table: 2 wool, iron and 2 sticks. Also in the nanny's house
catalog.iamababymod.how.floor_lamp = Верстак: 5 шерсти, светопыль и палочка. Есть в домике няни | Crafting table: 5 wool, glowstone dust and a stick. Also in the nanny's house
catalog.iamababymod.how.cabinet = Верстак: 4 доски, сундук, розовая или белая краска. Есть в домике няни | Crafting table: 4 planks, a chest, pink or white dye. Also in the nanny's house
joke.iamababymod.tv = Папа ищет пульт. Пульт в холодильнике | Dad is looking for the remote. The remote is in the fridge
joke.iamababymod.stove = Каша убегает, но недалеко | It only boils over when you look away
joke.iamababymod.sink = Пена тоже хочет на ручки | The foam wants to be held too
joke.iamababymod.washer = Съела носок. Говорит, не она | Ate a sock. Says it wasn't her
joke.iamababymod.ironing_board = Кот уверен, что это его кровать | The cat is sure this is his bed
joke.iamababymod.floor_lamp = Щёлк. Щёлк. Щёлк. Ну хватит | Click. Click. Click. All right, enough
joke.iamababymod.cabinet = Внутри папин клад из фантиков | Dad's secret candy wrapper stash is inside
subtitles.iamababymod.tv = Играет телевизор | TV plays
advancements.iamababymod.tv = Мультики! | Cartoons!
advancements.iamababymod.tv.desc = Включи телевизор | Turn on the TV
tv.iamababymod.llama_drama = Лама и дорога | Llama Drama
tv.iamababymod.llama_drama.by = Caminandes: Llama Drama. Пабло Васкес, Blender. Лицензия CC BY 3.0 | Caminandes: Llama Drama. Pablo Vazquez, Blender. Licensed CC BY 3.0
tv.iamababymod.gran_dillama = Лама и забор | Gran Dillama
tv.iamababymod.gran_dillama.by = Caminandes: Gran Dillama. Пабло Васкес, Blender Institute. Лицензия CC BY 3.0 | Caminandes: Gran Dillama. Pablo Vazquez, Blender Institute. Licensed CC BY 3.0
tv.iamababymod.llamigos = Лама и пингвин | Llamigos
tv.iamababymod.llamigos.by = Caminandes: Llamigos. Пабло Васкес, Blender Institute. Лицензия CC BY | Caminandes: Llamigos. Pablo Vazquez, Blender Institute. Licensed CC BY
tv.iamababymod.wing_it = Полетели! | WING IT!
tv.iamababymod.wing_it.by = WING IT! Blender Studio. Лицензия CC BY 4.0 | Blender Studio. Licensed CC BY 4.0
tv.iamababymod.glass_half = Наполовину полный | Glass Half
tv.iamababymod.glass_half.by = Glass Half. Беорн Леонард, Blender Institute. Лицензия CC BY | Beorn Leonard, Blender Institute. Licensed CC BY
tv.iamababymod.prev = Предыдущий | Previous
tv.iamababymod.next = Следующий | Next
tv.iamababymod.pause = Пауза и дальше | Pause and resume
tv.iamababymod.stop = Выключить | Turn off
tv.iamababymod.mode.all = Все по кругу | All in turn
tv.iamababymod.mode.shuffle = Вперемешку | Shuffle
tv.iamababymod.mode.repeat = Один и тот же! | The same one!
tv.iamababymod.mode.once = Один, и хватит | Just one
tv.iamababymod.nanny.on = Няня: включает | Nanny: may start
tv.iamababymod.nanny.off = Няня: не включает | Nanny: may not
tv.iamababymod.nanny.tip = Можно ли няне раз в день самой включать тебе мультик | Whether the nanny may start a cartoon for you once a day
tv.iamababymod.folder = Моя папка | My folder
tv.iamababymod.folder.tip = Сюда кладут свои видео: mp4 или mov, лучше не выше 480p. Чтобы друг тоже видел, положи ему такой же файл | Your own videos go here: mp4 or mov, 480p or lower is best. For a friend to see them, give them the same file
tv.iamababymod.drop = Брось своё видео прямо сюда | Drop your own video right here
tv.iamababymod.added = Добавлено видео: %s | Videos added: %s
tv.iamababymod.not_video = Нужен файл mp4 или mov | An mp4 or mov file, please
tv.iamababymod.bad = Не открывается. Подойдёт mp4 с видео H.264 и звуком AAC. Щёлкни, чтобы попробовать ещё раз | Can't open it. It needs to be an mp4 with H.264 video and AAC sound. Click to try again
tv.iamababymod.heavy = Крупное видео, может идти рывками. Лучше сделать 480p | A large video, it may stutter. 480p works better
tv.iamababymod.off = Выключен | Off
tv.iamababymod.now = Сейчас идёт | Now playing
tv.iamababymod.paused = На паузе | Paused
tv.iamababymod.volume = Громкость | Volume
item.iamababymod.stickers = Пачка наклеек | Pack of Stickers
item.iamababymod.stickers.desc = Открой дневник и нажми на наклейку слева. Содранная возвращается в пачку | Open the diary and click the sticker on the left. Peeled ones go back into the pack
catalog.iamababymod.how.stickers = Два листа бумаги, пчелиные соты, розовая и голубая краска. Или лавка няни | Two sheets of paper, honeycomb, pink and light blue dye. Or the nanny's shop
joke.iamababymod.stickers = Одна уже приклеилась к папе. Он не знает | One is already stuck to Dad. He doesn't know
message.iamababymod.stickers_out = Пачка кончилась! Можно содрать старые и попросить новую | The pack is empty! You can peel old ones off and ask for a new pack
advancements.iamababymod.notebook = Важный документ | An Important Document
advancements.iamababymod.notebook.desc = Разрисуй свой дневник дел | Scribble all over your Diary of Deeds
diary.iamababymod.mine = Моя страничка %s | My Page %s
diary.iamababymod.tool.draw = Рисовать прямо в дневнике | Draw right in the diary
diary.iamababymod.tool.stick = Клеить наклейки | Put stickers on
diary.iamababymod.tool.pencil = Карандашик, тоненький. Толстым штрихует | Pencil, nice and thin. Shades when it's wide
diary.iamababymod.tool.crayon = Мелок, с крошками | Crayon, a little crumbly
diary.iamababymod.tool.marker = Фломастер, ровный и яркий | Marker, smooth and bright
diary.iamababymod.tool.eraser = Ластик. Берёт только новые штрихи | Eraser. Only works on new strokes
diary.iamababymod.tool.undo = Ой, назад | Oops, undo
diary.iamababymod.tool.done = Готово! После этого уже не стереть, даже ластиком | Done! After that nothing will rub it out, not even the eraser
diary.iamababymod.tool.peel = Содрать: щёлкни по наклейке. Колёсико крутит новую | Peel: click a sticker. The wheel turns a new one
diary.iamababymod.no_crayons = Цветные мелки лежат не в кармане. Пока есть карандаш на верёвочке | Your crayons aren't in your pocket. There's still the pencil on a string
diary.iamababymod.no_stickers = Нужна пачка наклеек: верстак или лавка няни | You need a pack of stickers: crafting table or the nanny's shop
item.iamababymod.diary = Дневник дел | Diary of Deeds
item.iamababymod.diary.desc = ПКМ: что уже пробовал, что ещё нет, и какое сегодня настроение | Right-click: what you've tried, what you haven't, and today's mood
catalog.iamababymod.how.diary = Подарит няня, когда заскучаешь. Верстак: книга, бумага и голубая краска | A nanny gives it to you when you get bored. Crafting table: book, paper and light blue dye
joke.iamababymod.diary = Замочка нет. Мама обещала не читать | There's no lock. Mom promised not to read it
advancements.iamababymod.diary = Дел по горло | Busy, Busy
advancements.iamababymod.diary.desc = Открой дневник, когда в нём уже 10 дел | Open the diary with 10 deeds in it
advancements.iamababymod.diary_full = Всё-всё попробовал | Tried Absolutely Everything
advancements.iamababymod.diary_full.desc = Собери наклейки за все пять глав дневника | Get the stickers for all five chapters of the diary
message.iamababymod.sticker = Глава заполнена! Вот наклейка, а под ней звёздочка из сна | Chapter complete! Here's a sticker, with a dream star under it
diary.iamababymod.chapter.games = Игры | Games
diary.iamababymod.chapter.outside = На улице | Outside
diary.iamababymod.chapter.nursery = Детская | Nursery
diary.iamababymod.chapter.nanny = С няней | With a Nanny
diary.iamababymod.chapter.dreams = Сны | Dreams
diary.iamababymod.now = Как дела? | How Are You?
diary.iamababymod.fun = Веселье | Fun
diary.iamababymod.rest = Бодрость | Energy
diary.iamababymod.count = Сделано дел: %s из %s. Щёлкай по закладкам сверху | Deeds done: %s of %s. Click the tabs above
diary.iamababymod.full = Все дела сделаны! Теперь можно всё сначала | All the deeds are done! Now start all over again
diary.iamababymod.never = Ещё не пробовал | Not tried yet
diary.iamababymod.once = Было дело | Done once upon a time
diary.iamababymod.today = Сегодня! | Today!
diary.iamababymod.yesterday = Вчера | Yesterday
diary.iamababymod.ago = Дней назад: %s | Days ago: %s
mood.iamababymod.calm = Спокойствие | Calm
mood.iamababymod.calm.desc = Всё хорошо. Можно полежать на травке | All is well. Time to lie on the grass
mood.iamababymod.rested = Бодрость | Rested
mood.iamababymod.rested.desc = Ножки бегут сами: шаг чуть быстрее | Your feet run by themselves: you walk a bit faster
mood.iamababymod.played = Веселье | Joy
mood.iamababymod.played.desc = Наигрался от души! Два лишних сердечка | Played to your heart's content! Two extra hearts
mood.iamababymod.bored = Скука | Boredom
mood.iamababymod.bored.desc = Полистай дневник, там ещё столько всего | Leaf through the diary, there's so much in it
mood.iamababymod.sleepy = Сонливость | Sleepiness
mood.iamababymod.sleepy.desc = Подушка уже скучает. Выспишься, и побежишь быстрее | The pillow misses you. Sleep well and you'll run faster
mood.iamababymod.hungry = Голод | Hunger
mood.iamababymod.hungry.desc = В животике поёт кит. Срочно что-нибудь съесть | A whale is singing in your tummy. Eat something quick
diary.iamababymod.hide = Поиграть в прятки | Play hide-and-seek
diary.iamababymod.hide.hint = Подойди к знакомой няне и нажми «Прятки». Прячься в сундук, бочку, кровать или листву | Walk up to a nanny you know and press "Hide-and-seek". Hide in a chest, barrel, bed or leaves
diary.iamababymod.pillow = Подраться подушками | Have a pillow fight
diary.iamababymod.pillow.hint = Стукни подушкой няню, с которой вы дружите. Она не обидится, она ждала | Bonk a nanny who is your friend with a pillow. She won't mind, she was waiting
diary.iamababymod.fort = Построить крепость | Build a fort
diary.iamababymod.fort.hint = Собери домик из подушек и одеяла, залезь внутрь и посиди | Build a house of cushions and a blanket, climb in and stay a while
diary.iamababymod.drawing = Нарисовать рисунок | Draw a picture
diary.iamababymod.drawing.hint = Возьми мелки и бумагу. Няня повесит рисунок на холодильник | Take crayons and paper. The nanny will hang your picture on the fridge
diary.iamababymod.dollhouse = Исполнить желания кукол | Grant the dolls' wishes
diary.iamababymod.dollhouse.hint = Открой кукольный домик и сделай пять дел из облачков | Open the dollhouse and do five things from the thought bubbles
diary.iamababymod.dolls_together = Поиграть в куклы с няней | Play dolls with a nanny
diary.iamababymod.dolls_together.hint = Открой домик, когда няня-подружка рядом. Она подсядет сама | Open the dollhouse with a nanny friend nearby. She'll join by herself
diary.iamababymod.jumper_star = Допрыгать до звёздочки | Bounce to the star
diary.iamababymod.jumper_star.hint = Прыгунки, двадцать пять прыжков в ритм. Не части! | The jumper, twenty-five bounces to the beat. Don't rush!
diary.iamababymod.stroll_won = Не уснуть под колыбельную | Stay awake through the lullaby
diary.iamababymod.stroll_won.hint = Покатайся с няней в коляске и продержись, когда она запоёт | Ride in the stroller with a nanny and hold on when she starts singing
diary.iamababymod.tights_ran = Удрать от колготок | Run from the tights
diary.iamababymod.tights_ran.hint = Когда холодно и няня идёт с колготками, беги! Она любит догонялки | When it's cold and the nanny comes with tights, run! She loves a chase
diary.iamababymod.swing = Покачаться на качелях | Swing on the swing
diary.iamababymod.swing.hint = Садись и жми прыжок в такт. С няней выше | Sit down and press jump in time. It's higher with a nanny
diary.iamababymod.slide = Съехать с горки | Go down the slide
diary.iamababymod.slide.hint = Залезь наверх и садись. Дальше само | Climb up and sit. The rest happens by itself
diary.iamababymod.sand = Испечь куличики | Bake sand cakes
diary.iamababymod.sand.hint = Четыре куличика в одной песочнице. Пятый щелчок всё разрушит | Four sand cakes in one sandbox. A fifth click knocks it all down
diary.iamababymod.carousel = Покататься на карусели | Ride the carousel
diary.iamababymod.carousel.hint = Щёлкни по зверю и держись. Прыжок крутит быстрее | Click an animal and hold on. Jump spins it faster
diary.iamababymod.kite = Запустить змея | Fly a kite
diary.iamababymod.kite.hint = Нужны змей и небо без крыши. На бегу он летит выше | You need a kite and an open sky. It flies higher when you run
diary.iamababymod.puddle = Прыгнуть в лужу | Jump in a puddle
diary.iamababymod.puddle.hint = После дождя, в резиновых сапожках. Со всей силы | After rain, in rubber boots. As hard as you can
diary.iamababymod.snowman = Слепить снеговика | Build a snowman
diary.iamababymod.snowman.hint = Там, где снег. И не забудь морковку | Where there's snow. And don't forget the carrot
diary.iamababymod.sled = Прокатиться на санках | Go sledding
diary.iamababymod.sled.hint = Найди снежную горку и садись. Держи шапку | Find a snowy hill and sit down. Hold on to your hat
diary.iamababymod.stroll = Прогуляться в коляске | Go for a stroller ride
diary.iamababymod.stroll.hint = Садись в коляску рядом с няней, она возьмётся за ручку | Sit in the stroller near a nanny and she'll take the handle
diary.iamababymod.walk = Погулять с няней | Take a walk with a nanny
diary.iamababymod.walk.hint = Днём няни гуляют сами. Иди рядышком, пока она любуется | Nannies go for walks by day. Stay close while she enjoys the view
diary.iamababymod.pen = Посидеть в манеже | Settle in the playpen
diary.iamababymod.pen.hint = Огороди уголок манежем и посиди внутри. Мячики приветствуются | Fence off a corner with the playpen and sit inside. Balls are welcome
diary.iamababymod.jumper = Попрыгать в прыгунках | Bounce in the jumper
diary.iamababymod.jumper.hint = Подвесь прыгунки, садись и жми прыжок | Hang up the jumper, sit in it and press jump
diary.iamababymod.chair = Поесть в стульчике | Eat in the high chair
diary.iamababymod.chair.hint = Положи еду на поднос, садись и щёлкай | Put food on the tray, sit down and click
diary.iamababymod.rocker = Покачаться в качалке | Rock in the rocker
diary.iamababymod.rocker.hint = Садись и слушай мелодию. Скорость меняется | Sit down and listen to the tune. The speed can be changed
diary.iamababymod.crib = Поспать в кроватке | Sleep in a crib
diary.iamababymod.crib.hint = Подойдёт лунная, лесная, морская или ракета | The moon, forest, sea or rocket one will do
diary.iamababymod.powder = Пуфнуть присыпкой | Puff the powder
diary.iamababymod.powder.hint = Щёлкни присыпкой, и монстры потеряют тебя в облаке | Use the powder and monsters will lose you in the cloud
diary.iamababymod.cream = Намазать щёчки кремом | Cream your cheeks
diary.iamababymod.cream.hint = Перед морозом самое то. Нос можно тоже | Just the thing before a frost. The nose counts too
diary.iamababymod.semolina = Съесть манку | Eat semolina
diary.iamababymod.semolina.hint = С комочком или без, как повезёт. Няня считает это подвигом | With a lump or without, that's luck. The nanny calls it heroic
diary.iamababymod.breakfast = Позавтракать у няни | Have a nanny's breakfast
diary.iamababymod.breakfast.hint = Будь утром рядом со знакомой няней. Она сама тебя найдёт | Be near a nanny you know in the morning. She'll find you herself
diary.iamababymod.read = Послушать сказку | Listen to a story
diary.iamababymod.read.hint = Ложись, когда няня рядом, и она откроет книжку | Go to bed with a nanny nearby and she'll open a book
diary.iamababymod.sung = Послушать колыбельную | Listen to a lullaby
diary.iamababymod.sung.hint = Няня поёт у кровати тем, кто ложится вовремя | The nanny sings by the bed for those who turn in on time
diary.iamababymod.patted = Получить руку на макушку | Get a pat on the head
diary.iamababymod.patted.hint = Если ушибся, постой рядом с няней | If you got hurt, stand by a nanny
diary.iamababymod.rattled = Послушать погремушку | Listen to the rattle
diary.iamababymod.rattled.hint = Сиди спокойно рядом с няней, она не удержится | Sit quietly near a nanny, she won't be able to resist
diary.iamababymod.birthday = Отпраздновать день рождения | Celebrate your birthday
diary.iamababymod.birthday.hint = Когда он, написано на обложке альбома | The album cover says when it is
diary.iamababymod.sisters = Собрать девять бусинок | Collect nine beads
diary.iamababymod.sisters.hint = Спроси у каждой сестры, чем ей помочь | Ask every sister how you can help
diary.iamababymod.keter_met = Познакомиться с десятой | Meet the tenth one
diary.iamababymod.keter_met.hint = О ней говорят шёпотом. Стань няне совсем родным | They only whisper about her. Become family to a nanny
diary.iamababymod.dreamland = Попасть в Страну снов | Reach Dreamland
diary.iamababymod.dreamland.hint = Подгузник, соска, мишка и нянина колыбельная. Всё сразу | Diaper, pacifier, teddy and a nanny's lullaby. All at once
diary.iamababymod.dream_whale = Прокатиться на ките | Ride the whale
diary.iamababymod.dream_whale.hint = Он ждёт у края острова в Стране снов | He waits at the island's edge in Dreamland
diary.iamababymod.dream_sea = Увидеть морской сон | Have a sea dream
diary.iamababymod.dream_sea.hint = Усни по всем правилам в морской кроватке | Fall asleep by the rules in the sea crib
diary.iamababymod.dream_moon = Побывать на Луне | Visit the Moon
diary.iamababymod.dream_moon.hint = Усни по всем правилам в кроватке-ракете | Fall asleep by the rules in the rocket crib
diary.iamababymod.dream_toy = Найти сонную игрушку | Find a dream toy
diary.iamababymod.dream_toy.hint = Они в сундучках Страны снов, в каждом сне свои | They're in Dreamland's chests, different in every dream
diary.iamababymod.dream_decor = Украсить домик игрушкой из сна | Decorate with a dream toy
diary.iamababymod.dream_decor.hint = Открой кукольный домик, вкладка «Из снов» | Open the dollhouse, the "From dreams" tab
diary.iamababymod.teddy_alive = Увидеть живого мишку | See teddy come alive
diary.iamababymod.teddy_alive.hint = Дружи с одним мишкой долго-долго и бери его спать | Be friends with one teddy for a long, long time and take him to bed
art.iamababymod.crayon = свой рисунок | own drawing
art.iamababymod.cloud = Облачный | Cloudy
art.iamababymod.rainbow = Радужный | Rainbow
joke.iamababymod.art.crayon = Единственный экземпляр. Музей просил, не отдали | One of a kind. A museum asked, the answer was no
joke.iamababymod.art.cloud = Весит меньше, чем ничего | Weighs less than nothing
joke.iamababymod.art.rainbow = Дождик внутри, радуга снаружи | Rain on the inside, rainbow on the outside
catalog.iamababymod.art.crayon = Подгузник и рисунок мелками на верстаке, рисунок останется у тебя. Или мелки в одной руке, подгузник в другой, и ПКМ | A diaper and a crayon drawing on the crafting table, you keep the drawing. Or crayons in one hand, a diaper in the other, and right-click
catalog.iamababymod.art.cloud = Редкая находка из сундучков Страны снов | A rare find in Dreamland's chests
catalog.iamababymod.art.rainbow = Редкая находка из сундучков Страны снов | A rare find in Dreamland's chests
gui.iamababymod.draw.diaper = Рисуем на подгузнике | Drawing on the diaper
message.iamababymod.rare_cloud = Ого! В сундучке лежали облачные подгузники. Их шила сама тучка! | Wow! There were cloudy diapers in the chest. A little cloud sewed them herself!
message.iamababymod.rare_rainbow = Ого! В сундучке лежали радужные подгузники. Осторожно, пачкают счастьем! | Wow! There were rainbow diapers in the chest. Careful, they leave happiness stains!
subtitles.iamababymod.diaper_step = Шурх-шурх | Rustle, rustle
subtitles.iamababymod.diaper_squish = Чвяк | Squish
subtitles.iamababymod.velcro = Застёжка тихонько шуршит | A fastener opens softly
subtitles.iamababymod.swaddle_wrap = Укутывание | Bundling up
subtitles.iamababymod.diaper_poof = Пуф! | Poof!
advancements.iamababymod.art = Юный модельер | Young Designer
advancements.iamababymod.art.desc = Нарисуй что-нибудь на подгузнике мелками | Draw something on a diaper with crayons
advancements.iamababymod.dream_diaper = Сшито из снов | Sewn from Dreams
advancements.iamababymod.dream_diaper.desc = Найди облачный или радужный подгузник в Стране снов | Find a cloudy or rainbow diaper in Dreamland
diary.iamababymod.draw_diaper = Раскрасить подгузник | Decorate a diaper
diary.iamababymod.draw_diaper.hint = Мелки в одну руку, подгузник в другую, и ПКМ | Crayons in one hand, a diaper in the other, and right-click
diary.iamababymod.mat_done = Победить липучки | Beat the tapes
diary.iamababymod.mat_done.hint = Щёлкни по коврику с чистым подгузником в рюкзаке. Рядом с няней веселее, она строит рожицы | Click the changing mat with a clean diaper in your backpack. It's more fun near a nanny, she makes faces
diary.iamababymod.dream_diaper = Найти подгузник из снов | Find a dream diaper
diary.iamababymod.dream_diaper.hint = Облачный и радужный прячутся в сундучках Страны снов | The cloudy and the rainbow one hide in Dreamland's chests
item.iamababymod.swaddle_rose = Пелёнка «Розочка» | Rosy Swaddle
item.iamababymod.swaddle_rose.desc = ПКМ: закутаться поверх одежды, ручки внутри. Вперёд: ползти гусеничкой, пробел: прыгать. Быстро жми Shift: выпутаться. ПКМ по другу: спеленать, если согласен. Бантик вяжет няня или друг. В ней тепло и крепче спится | Right-click to bundle up over your clothes, hands inside. Forward to crawl like a caterpillar, jump to hop. Tap sneak fast to wriggle out. Right-click a friend to bundle them up if they agree. A nanny or a friend ties the bow. Warm, and you sleep better in it
catalog.iamababymod.how.swaddle_rose = Верстак: 5 шерсти любого цвета и розовый краситель. Или лавка няни | Crafting table: 5 wool of any color and pink dye. Or the nanny's shop
joke.iamababymod.swaddle_rose = Помнёшь, а она всё равно улыбается | Crumple it, it still smiles
item.iamababymod.swaddle_sky = Пелёнка «Облачко» | Cloudy Swaddle
item.iamababymod.swaddle_sky.desc = ПКМ: закутаться поверх одежды, ручки внутри. Вперёд: ползти гусеничкой, пробел: прыгать. Быстро жми Shift: выпутаться. ПКМ по другу: спеленать, если согласен. Бантик вяжет няня или друг. В ней тепло и крепче спится | Right-click to bundle up over your clothes, hands inside. Forward to crawl like a caterpillar, jump to hop. Tap sneak fast to wriggle out. Right-click a friend to bundle them up if they agree. A nanny or a friend ties the bow. Warm, and you sleep better in it
catalog.iamababymod.how.swaddle_sky = Верстак: 5 шерсти любого цвета и голубой краситель. Или лавка няни | Crafting table: 5 wool of any color and light blue dye. Or the nanny's shop
joke.iamababymod.swaddle_sky = Прогноз на вечер: мягко, без осадков | Tonight's forecast: soft, no showers
item.iamababymod.swaddle_bunny = Пелёнка «Зайка» | Bunny Swaddle
item.iamababymod.swaddle_bunny.desc = ПКМ: закутаться поверх одежды, ручки внутри. Вперёд: ползти гусеничкой, пробел: прыгать. Быстро жми Shift: выпутаться. ПКМ по другу: спеленать, если согласен. Бантик вяжет няня или друг. В ней тепло и крепче спится | Right-click to bundle up over your clothes, hands inside. Forward to crawl like a caterpillar, jump to hop. Tap sneak fast to wriggle out. Right-click a friend to bundle them up if they agree. A nanny or a friend ties the bow. Warm, and you sleep better in it
catalog.iamababymod.how.swaddle_bunny = Верстак: 5 шерсти любого цвета и морковка. Или лавка няни | Crafting table: 5 wool of any color and a carrot. Or the nanny's shop
joke.iamababymod.swaddle_bunny = Ушки входят в комплект. Морковка съедена на примерке | Ears included. The carrot was eaten at the fitting
item.iamababymod.swaddle_kitty = Пелёнка «Котёнок» | Kitty Swaddle
item.iamababymod.swaddle_kitty.desc = ПКМ: закутаться поверх одежды, ручки внутри. Вперёд: ползти гусеничкой, пробел: прыгать. Быстро жми Shift: выпутаться. ПКМ по другу: спеленать, если согласен. Бантик вяжет няня или друг. В ней тепло и крепче спится | Right-click to bundle up over your clothes, hands inside. Forward to crawl like a caterpillar, jump to hop. Tap sneak fast to wriggle out. Right-click a friend to bundle them up if they agree. A nanny or a friend ties the bow. Warm, and you sleep better in it
catalog.iamababymod.how.swaddle_kitty = Верстак: 5 шерсти любого цвета и треска. Или лавка няни | Crafting table: 5 wool of any color and cod. Or the nanny's shop
joke.iamababymod.swaddle_kitty = Сама находит солнечное пятно | Finds a sunny spot on its own
item.iamababymod.swaddle_bear = Пелёнка «Мишка» | Teddy Swaddle
item.iamababymod.swaddle_bear.desc = ПКМ: закутаться поверх одежды, ручки внутри. Вперёд: ползти гусеничкой, пробел: прыгать. Быстро жми Shift: выпутаться. ПКМ по другу: спеленать, если согласен. Бантик вяжет няня или друг. В ней тепло и крепче спится | Right-click to bundle up over your clothes, hands inside. Forward to crawl like a caterpillar, jump to hop. Tap sneak fast to wriggle out. Right-click a friend to bundle them up if they agree. A nanny or a friend ties the bow. Warm, and you sleep better in it
catalog.iamababymod.how.swaddle_bear = Верстак: 5 шерсти любого цвета и медовые соты. Или лавка няни | Crafting table: 5 wool of any color and honeycomb. Or the nanny's shop
joke.iamababymod.swaddle_bear = Разрешает спать до весны | Permission to sleep until spring
item.iamababymod.swaddle_whale = Пелёнка «Китёнок» | Little Whale Swaddle
item.iamababymod.swaddle_whale.desc = ПКМ: закутаться поверх одежды, ручки внутри. Вперёд: ползти гусеничкой, пробел: прыгать. Быстро жми Shift: выпутаться. ПКМ по другу: спеленать, если согласен. Бантик вяжет няня или друг. В ней тепло и крепче спится | Right-click to bundle up over your clothes, hands inside. Forward to crawl like a caterpillar, jump to hop. Tap sneak fast to wriggle out. Right-click a friend to bundle them up if they agree. A nanny or a friend ties the bow. Warm, and you sleep better in it
catalog.iamababymod.how.swaddle_whale = Верстак: 5 шерсти любого цвета и ламинария. Или лавка няни | Crafting table: 5 wool of any color and kelp. Or the nanny's shop
joke.iamababymod.swaddle_whale = Плавать в ней нельзя, но хвостик есть | No swimming in it, but there is a tail
item.iamababymod.swaddle_duck = Пелёнка «Утёнок» | Duckling Swaddle
item.iamababymod.swaddle_duck.desc = ПКМ: закутаться поверх одежды, ручки внутри. Вперёд: ползти гусеничкой, пробел: прыгать. Быстро жми Shift: выпутаться. ПКМ по другу: спеленать, если согласен. Бантик вяжет няня или друг. В ней тепло и крепче спится | Right-click to bundle up over your clothes, hands inside. Forward to crawl like a caterpillar, jump to hop. Tap sneak fast to wriggle out. Right-click a friend to bundle them up if they agree. A nanny or a friend ties the bow. Warm, and you sleep better in it
catalog.iamababymod.how.swaddle_duck = Верстак: 5 шерсти любого цвета и яйцо. Или лавка няни | Crafting table: 5 wool of any color and an egg. Or the nanny's shop
joke.iamababymod.swaddle_duck = Кря. Больше ей добавить нечего | Quack. It has nothing more to add
item.iamababymod.swaddle_stars = Пелёнка «Звёздочки» | Starry Swaddle
item.iamababymod.swaddle_stars.desc = ПКМ: закутаться поверх одежды, ручки внутри. Вперёд: ползти гусеничкой, пробел: прыгать. Быстро жми Shift: выпутаться. ПКМ по другу: спеленать, если согласен. Бантик вяжет няня или друг. В ней тепло и крепче спится | Right-click to bundle up over your clothes, hands inside. Forward to crawl like a caterpillar, jump to hop. Tap sneak fast to wriggle out. Right-click a friend to bundle them up if they agree. A nanny or a friend ties the bow. Warm, and you sleep better in it
catalog.iamababymod.how.swaddle_stars = Верстак: 5 шерсти любого цвета и светопыль. Или лавка няни | Crafting table: 5 wool of any color and glowstone dust. Or the nanny's shop
joke.iamababymod.swaddle_stars = Помпон вместо ночника не считается | The pompom does not count as a night light
advancements.iamababymod.swaddle = Уютный рулетик | Cozy Roll-up
advancements.iamababymod.swaddle.desc = Закутайся в пелёнку | Bundle up in a swaddle
advancements.iamababymod.swaddles = Гардероб гусеницы | Caterpillar's Wardrobe
advancements.iamababymod.swaddles.desc = Примерь все восемь пелёнок | Try on all eight swaddles
diary.iamababymod.swaddle = Закутаться в пелёнку | Bundle up in a swaddle
diary.iamababymod.swaddle.hint = Возьми пелёнку и нажми ПКМ. Или попроси няню, с которой вы приятели | Hold a swaddle and right-click. Or ask a nanny who is your pal
message.iamababymod.wriggle = Ворочаемся: %s | Wriggling: %s
message.iamababymod.swaddle_ask = %s хочет спеленать тебя рулетиком. Можно? Щёлкни по этому игроку правой кнопкой. Нельзя: просто не отвечай | %s wants to bundle you up. Is that all right? Right-click that player. If not, just do nothing
message.iamababymod.swaddle_wait = Спросили. Ждём, что скажет %s | Asked. Waiting for %s to answer
message.iamababymod.swaddle_yes = Договорились! Стой смирно, пеленает %s | Deal! Hold still, %s is bundling you up
message.iamababymod.swaddle_agreed = Можно! Держи ПКМ, рулетиком будет %s | You may! Hold right-click, the roll-up will be %s
message.iamababymod.swaddle_wrapping = Пеленаем: %s | Bundling: %s
message.iamababymod.swaddle_tying = Вяжем бантик: %s | Tying the bow: %s
message.iamababymod.swaddle_now_bow = Теперь бантик! Держи ПКМ | Now the bow! Hold right-click
message.iamababymod.carry_wake = %s: проснуться | %s: wake up
diary.iamababymod.carried = Покататься на ручках | Ride in a nanny's arms
diary.iamababymod.carried.hint = Попроси няню-приятеля укутать тебя: дальше она сама возьмёт на ручки | Ask a nanny who is your pal to bundle you up: she'll pick you up herself
diary.iamababymod.swaddle_nanny = Стать рулетиком у няни | Become a nanny's roll-up
diary.iamababymod.swaddle_nanny.hint = Попроси няню-приятеля: «Укутаешь меня в пелёнку?» | Ask a nanny who is your pal: "Will you bundle me up in a swaddle?"
item.iamababymod.pancakes = Оладушки | Pancakes
item.iamababymod.pancakes.desc = Стопочка с вареньем. Верхний всегда самый вкусный | A little stack with jam. The top one is always the best
catalog.iamababymod.how.pancakes = Верстак: яйцо, ведро молока, пшеница и сахар. Или завтрак у няни | Crafting table: egg, milk bucket, wheat and sugar. Or breakfast at a nanny's
joke.iamababymod.pancakes = Первый комом. Его съела няня | The first one always fails. Nanny ate it
nanny.iamababymod.breakfast.classic = Доброе утро! Кашка готова. Ложечку за маму, ложечку за корову | Good morning! Porridge is ready. Here comes the airplane! The cow is the copilot
nanny.iamababymod.breakfast.sunny = Оладушки! Одну положила сверху, она лишняя. Ну, как лишняя. Твоя | Pancakes! I put an extra one on top. Well, not extra. Yours
nanny.iamababymod.breakfast.sakura = Завтрак. Ровно вовремя. Хлеб нарезан по линейке, корочки не выбрасывать | Breakfast. Exactly on time. The bread was cut with a ruler, no throwing away the crusts
nanny.iamababymod.breakfast.ginger = Печенье на завтрак! Чемпионы так и едят. Сестре не говори! | Cookies for breakfast! That's how champions eat. Don't tell my sister!
nanny.iamababymod.breakfast.chestnut = Мёд. Мне показалось, тебе сегодня хочется чего-то тихого | Honey. I had a feeling you wanted something quiet today
nanny.iamababymod.breakfast.maid = Завтрак подан! Пирог, салфетка лебедем. Лебедь, правда, вышел гусем | Breakfast is served! Pie, and a napkin folded into a swan. Well, more of a goose
nanny.iamababymod.breakfast.scholar = Картофель. Температура идеальная, я ждала четыре минуты и дула | Potatoes. The temperature is ideal, I waited four minutes and blew on them
nanny.iamababymod.breakfast.moon = Доброе… ааах… утро. Оладушки лунные, круглые. Одну я, кажется, надкусила | Good… yaaawn… morning. Moon pancakes, nice and round. I may have bitten one
nanny.iamababymod.breakfast.honey = Яблочки! Прямо с ветки. С той, на которой я застряла | Apples! Straight off the branch. The one I got stuck on
nanny.iamababymod.breakfast.keter = Завтрак. Он уже был готов завтра | Breakfast. It was already ready tomorrow
item.iamababymod.baby_powder = Присыпка | Baby Powder
item.iamababymod.baby_powder.desc = ПКМ: пуф! Монстры теряют тебя в облаке. Апчхи | Right-click: poof! Monsters lose you in the cloud. Achoo
item.iamababymod.cheek_cream = Крем для щёчек | Cheek Cream
item.iamababymod.cheek_cream.desc = ПКМ: мазнуть щёки. Три минуты не мёрзнешь | Right-click to dab your cheeks. No chill for three minutes
effect.iamababymod.creamy = Щёчки в креме | Creamy Cheeks
message.iamababymod.jumper_combo = Прыг! %s | Boing! %s
catalog.iamababymod.how.playpen = Верстак: 3 шерсти, 2 палки и доска, выходит 4. Или лавка няни | Crafting table: 3 wool, 2 sticks and a plank make 4. Or the nanny's shop
catalog.iamababymod.how.jumper = Верстак: 4 железа, 2 слизи, шерсть и 2 доски. Или лавка няни | Crafting table: 4 iron, 2 slimeballs, wool and 2 planks. Or the nanny's shop
catalog.iamababymod.how.high_chair = Верстак: 3 доски, шерсть и 2 палки. Или лавка няни | Crafting table: 3 planks, wool and 2 sticks. Or the nanny's shop
catalog.iamababymod.how.semolina = Верстак: миска, ведро молока, пшеница и сахар | Crafting table: bowl, milk bucket, wheat and sugar
catalog.iamababymod.how.baby_powder = Верстак: 2 костной муки, бумага и цветок | Crafting table: 2 bone meal, paper and a flower
catalog.iamababymod.how.cheek_cream = Верстак: соты, сахар, пузырёк и цветок | Crafting table: honeycomb, sugar, glass bottle and a flower
joke.iamababymod.playpen = Побег возможен. Но зачем? | Escape is possible. But why?
joke.iamababymod.jumper = Гравитация тут просто гостья | Gravity is only a guest here
joke.iamababymod.high_chair = Трон. Просто с подносом | A throne. With a tray
joke.iamababymod.semolina = Комочки считаются за витамины | The lumps count as vitamins
joke.iamababymod.baby_powder = Крипер чихнул и передумал | The creeper sneezed and changed its mind
joke.iamababymod.cheek_cream = Снеговик тоже просил | The snowman asked for some too
advancements.iamababymod.pen = Вольная территория | Free Territory
advancements.iamababymod.pen.desc = Устройся в манеже | Settle down in a playpen
advancements.iamababymod.jumper = Кенгурёнок | Little Kangaroo
advancements.iamababymod.jumper.desc = Попади в такт 25 прыжков подряд | Hit 25 bounces in a row
advancements.iamababymod.chair = Ложечка за себя | Here Comes the Airplane
advancements.iamababymod.chair.desc = Сам съешь всё, что на столике | Eat everything on the tray by yourself
subtitles.iamababymod.boing = Прыгунки: прыг! | Bouncer boings
subtitles.iamababymod.pen_balls = Шарики перекатываются | Balls roll about
subtitles.iamababymod.tray_bang = Ладошки по столику | Tray thumps
subtitles.iamababymod.powder_puff = Присыпка: пуф! | Powder poofs
block.iamababymod.rocker_midnight = Качалка «Полночь» | Midnight Rocker
block.iamababymod.rocker_midnight.desc = ПКМ: лечь. Кнопки на панельке: скорость и мелодия. Краска меняет вид | Right-click to lie down. Panel buttons: speed and tune. Dye changes the style
catalog.iamababymod.how.rocker_midnight = Верстак: чёрная шерсть, нити, 2 золота и нотный блок. Или лавка няни | Crafting table: black wool, string, 2 gold ingots and a note block. Or the nanny's shop
joke.iamababymod.rocker_midnight = Для тех, кто спит элегантно | For those who nap in style
block.iamababymod.rocker_bunny = Качалка «Зайка» | Bunny Rocker
block.iamababymod.rocker_bunny.desc = ПКМ: лечь. Кнопки на панельке: скорость и мелодия. Краска меняет вид | Right-click to lie down. Panel buttons: speed and tune. Dye changes the style
catalog.iamababymod.how.rocker_bunny = Верстак: розовая шерсть, нити, 2 железа и нотный блок. Или лавка няни | Crafting table: pink wool, string, 2 iron ingots and a note block. Or the nanny's shop
joke.iamababymod.rocker_bunny = Ушки ловят попутный ветер | The ears catch the breeze
block.iamababymod.rocker_bear = Качалка «Мишутка» | Teddy Rocker
block.iamababymod.rocker_bear.desc = ПКМ: лечь. Кнопки на панельке: скорость и мелодия. Краска меняет вид | Right-click to lie down. Panel buttons: speed and tune. Dye changes the style
catalog.iamababymod.how.rocker_bear = Верстак: голубая шерсть, нити, 2 железа и нотный блок. Или лавка няни | Crafting table: light blue wool, string, 2 iron ingots and a note block. Or the nanny's shop
joke.iamababymod.rocker_bear = Мёд не прилагается. Мы искали | Honey not included. We looked
block.iamababymod.rocker_dino = Качалка «Динозаврик» | Dino Rocker
block.iamababymod.rocker_dino.desc = ПКМ: лечь. Кнопки на панельке: скорость и мелодия. Краска меняет вид | Right-click to lie down. Panel buttons: speed and tune. Dye changes the style
catalog.iamababymod.how.rocker_dino = Верстак: лаймовая шерсть, нити, 2 железа и нотный блок. Или лавка няни | Crafting table: lime wool, string, 2 iron ingots and a note block. Or the nanny's shop
joke.iamababymod.rocker_dino = Рычит только на поворотах | Only roars on the turns
block.iamababymod.rocker_kitty = Качалка «Кисонька» | Kitty Rocker
block.iamababymod.rocker_kitty.desc = ПКМ: лечь. Кнопки на панельке: скорость и мелодия. Краска меняет вид | Right-click to lie down. Panel buttons: speed and tune. Dye changes the style
catalog.iamababymod.how.rocker_kitty = Верстак: фиолетовая шерсть, нити, 2 железа и нотный блок. Или лавка няни | Crafting table: purple wool, string, 2 iron ingots and a note block. Or the nanny's shop
joke.iamababymod.rocker_kitty = Хвост не дёргать, она всё помнит | Do not pull the tail, she remembers
block.iamababymod.rocker_cloud = Качалка «Облачко» | Cloud Rocker
block.iamababymod.rocker_cloud.desc = ПКМ: лечь. Кнопки на панельке: скорость и мелодия. Краска меняет вид | Right-click to lie down. Panel buttons: speed and tune. Dye changes the style
catalog.iamababymod.how.rocker_cloud = Верстак: белая шерсть, нити, 2 железа и нотный блок. Или лавка няни | Crafting table: white wool, string, 2 iron ingots and a note block. Or the nanny's shop
joke.iamababymod.rocker_cloud = Осадков не ожидается | No rain expected
message.iamababymod.rocker_speed = Качаем: %s | Rocking: %s
message.iamababymod.rocker_speed.0 = стоп | off
message.iamababymod.rocker_speed.1 = тихонько | gently
message.iamababymod.rocker_speed.2 = бодренько | cheerfully
message.iamababymod.rocker_speed.3 = ракета | rocket
message.iamababymod.rocker_tune = Мелодия: %s | Tune: %s
message.iamababymod.rocker_tune.0 = тишина | silence
message.iamababymod.rocker_tune.1 = «Мишкин вальс» | "Teddy's Waltz"
message.iamababymod.rocker_tune.2 = «Звёздный шажок» | "Star Steps"
message.iamababymod.rocker_tune.3 = «Дождик за окошком» | "Rain on the Window"
message.iamababymod.rocker_hint_speed = %s: скорость %s | %s: speed %s
message.iamababymod.rocker_hint_tune = %s: %s | %s: %s
advancements.iamababymod.rocker = Укачало | Rocked to Bliss
advancements.iamababymod.rocker.desc = Полежи в работающей качалке | Lie in a rocker while it sways
advancements.iamababymod.rockers = Тест-драйв | Test Drive
advancements.iamababymod.rockers.desc = Покачайся во всех шести качалках | Try all six rockers
item.iamababymod.stroller_midnight = Коляска «Полночь» | Midnight Stroller
item.iamababymod.stroller_midnight.desc = ПКМ по земле: разложить. Сядь, и няня, с которой у вас два сердечка, повезёт. Shift+ПКМ: катить самому. Краска меняет вид | Right-click the ground to unfold. Sit down and a nanny with two hearts will push you. Sneak+right-click to push it yourself. Dye changes the style
catalog.iamababymod.how.stroller_midnight = Верстак: 3 чёрной шерсти, нить, 2 золота и 2 железа. Или лавка няни | Crafting table: 3 black wool, string, 2 gold and 2 iron ingots. Or the nanny's shop
joke.iamababymod.stroller_midnight = Элегантна даже на кочках | Elegant even over bumps
item.iamababymod.stroller_bunny = Коляска «Зайка» | Bunny Stroller
item.iamababymod.stroller_bunny.desc = ПКМ по земле: разложить. Сядь, и няня, с которой у вас два сердечка, повезёт. Shift+ПКМ: катить самому. Краска меняет вид | Right-click the ground to unfold. Sit down and a nanny with two hearts will push you. Sneak+right-click to push it yourself. Dye changes the style
catalog.iamababymod.how.stroller_bunny = Верстак: 3 розовой шерсти, нить, 4 железа. Или лавка няни | Crafting table: 3 pink wool, string, 4 iron ingots. Or the nanny's shop
joke.iamababymod.stroller_bunny = Ушки слышат дождь заранее | The ears hear rain coming
item.iamababymod.stroller_bear = Коляска «Мишутка» | Teddy Stroller
item.iamababymod.stroller_bear.desc = ПКМ по земле: разложить. Сядь, и няня, с которой у вас два сердечка, повезёт. Shift+ПКМ: катить самому. Краска меняет вид | Right-click the ground to unfold. Sit down and a nanny with two hearts will push you. Sneak+right-click to push it yourself. Dye changes the style
catalog.iamababymod.how.stroller_bear = Верстак: 3 голубой шерсти, нить, 4 железа. Или лавка няни | Crafting table: 3 light blue wool, string, 4 iron ingots. Or the nanny's shop
joke.iamababymod.stroller_bear = Скрипит только от радости | Only squeaks with joy
item.iamababymod.stroller_dino = Коляска «Динозаврик» | Dino Stroller
item.iamababymod.stroller_dino.desc = ПКМ по земле: разложить. Сядь, и няня, с которой у вас два сердечка, повезёт. Shift+ПКМ: катить самому. Краска меняет вид | Right-click the ground to unfold. Sit down and a nanny with two hearts will push you. Sneak+right-click to push it yourself. Dye changes the style
catalog.iamababymod.how.stroller_dino = Верстак: 3 лаймовой шерсти, нить, 4 железа. Или лавка няни | Crafting table: 3 lime wool, string, 4 iron ingots. Or the nanny's shop
joke.iamababymod.stroller_dino = Вымерли все, кроме этой | All extinct except this one
item.iamababymod.stroller_kitty = Коляска «Кисонька» | Kitty Stroller
item.iamababymod.stroller_kitty.desc = ПКМ по земле: разложить. Сядь, и няня, с которой у вас два сердечка, повезёт. Shift+ПКМ: катить самому. Краска меняет вид | Right-click the ground to unfold. Sit down and a nanny with two hearts will push you. Sneak+right-click to push it yourself. Dye changes the style
catalog.iamababymod.how.stroller_kitty = Верстак: 3 фиолетовой шерсти, нить, 4 железа. Или лавка няни | Crafting table: 3 purple wool, string, 4 iron ingots. Or the nanny's shop
joke.iamababymod.stroller_kitty = Мурчит на поворотах | Purrs around the corners
item.iamababymod.stroller_cloud = Коляска «Облачко» | Cloud Stroller
item.iamababymod.stroller_cloud.desc = ПКМ по земле: разложить. Сядь, и няня, с которой у вас два сердечка, повезёт. Shift+ПКМ: катить самому. Краска меняет вид | Right-click the ground to unfold. Sit down and a nanny with two hearts will push you. Sneak+right-click to push it yourself. Dye changes the style
catalog.iamababymod.how.stroller_cloud = Верстак: 3 белой шерсти, нить, 4 железа. Или лавка няни | Crafting table: 3 white wool, string, 4 iron ingots. Or the nanny's shop
joke.iamababymod.stroller_cloud = Единственное облако с колёсами | The only cloud on wheels
entity.iamababymod.stroller = Коляска | Stroller
message.iamababymod.stroller_hint_hood = %s: капюшон | %s: hood
message.iamababymod.stroller_hint_turn = %s: повернуться | %s: turn around
message.iamababymod.stroller_wake = %s: проснуться | %s: wake up
message.iamababymod.stay_awake = Не засни! | Stay awake!
message.iamababymod.stay_awake_score = Прогнал: %s | Shooed away: %s
message.iamababymod.stay_awake_hint = Щёлкай по сонным мультяшкам, пока не доплыли до середины | Click the sleepy critters before they drift to the middle
message.iamababymod.stay_awake_star = Звёздочка бодрит. Esc: просто поедем дальше | The star perks you up. Esc: just ride on
advancements.iamababymod.stroll = Карета подана | Your Carriage Awaits
advancements.iamababymod.stroll.desc = Прокатись в коляске с няней или с другом | Ride in a stroller with a nanny or a friend
advancements.iamababymod.strollers = Автопарк | The Whole Fleet
advancements.iamababymod.strollers.desc = Прокатись во всех шести колясках | Ride in all six strollers
advancements.iamababymod.stroll_awake = Ни в одном глазу | Wide Awake
advancements.iamababymod.stroll_awake.desc = Не засни под колыбельную в коляске | Stay awake through the lullaby in the stroller
entity.iamababymod.seat = Сиденье | Seat
dream.iamababymod.0.0 = «Котёнок в коробке» | "The Kitten in the Box"
dream.iamababymod.0.1 = «Парад мишек» | "The Teddy Parade"
dream.iamababymod.0.2 = «Звёздочка, которая боялась темноты» | "The Star Who Was Afraid of the Dark"
dream.iamababymod.1.0 = «Корова и луна» | "The Cow and the Moon"
dream.iamababymod.1.1 = «Звёздный снегопад» | "Starfall"
dream.iamababymod.1.2 = «Луна-качели» | "The Moon Swing"
dream.iamababymod.2.0 = «Ёжик и яблоко» | "The Hedgehog and the Apple"
dream.iamababymod.2.1 = «Сова и светлячки» | "The Owl and the Fireflies"
dream.iamababymod.2.2 = «Бельчонок и жёлуди» | "The Squirrel and the Acorns"
dream.iamababymod.3.0 = «Кит с фонтанчиком» | "The Whale and His Fountain"
dream.iamababymod.3.1 = «Оркестр осьминога» | "The Octopus Orchestra"
dream.iamababymod.3.2 = «Танец крабика» | "The Crab Dance"
dream.iamababymod.4.0 = «Ракета летит домой» | "The Rocket Flies Home"
dream.iamababymod.4.1 = «Космонавт и звёздочка» | "The Astronaut and the Star"
dream.iamababymod.4.2 = «Корова и летающая тарелка» | "The Cow and the Flying Saucer"
message.iamababymod.sheep_now = Прыг! | Jump!
message.iamababymod.sheep_oops = Бе-е! Ничего, бежим дальше | Baa! Never mind, keep running
message.iamababymod.sheep_rest = Овечка прилегла отдохнуть. Лучший забег: %s | The sheep is taking a little rest. Best run: %s
message.iamababymod.sheep_again = Пробел или щелчок: бежим ещё раз | Space or click: run again
message.iamababymod.sheep_stars = Звёздочек: %s | Stars: %s
nanny.iamababymod.button.go = Идём дальше! | Let's keep going!
nanny.iamababymod.weapon.katana = катана | katana
nanny.iamababymod.weapon.scythe = коса | scythe
nanny.iamababymod.weapon.spear = копьё | spear
nanny.iamababymod.weapon.twins = парные клинки | twin blades
item.iamababymod.tights = Колготки | Tights
item.iamababymod.tights.desc = ПКМ надевает в отдельную ячейку, Shift + ПКМ пустой рукой снимает. Греют на холоде | Right-click to wear in their own slot, Shift + right-click with an empty hand to take off. Keep you warm
item.iamababymod.sundress = Сарафанчик | Sundress
item.iamababymod.sundress.desc = Надевается вместо нагрудника. Можно покрасить | Worn in the chest slot. Can be dyed
item.iamababymod.overalls = Джинсовый комбинезон | Denim Overalls
item.iamababymod.overalls.desc = Надевается вместо поножей. Краска меняет кармашки и отвороты | Worn in the legs slot. Dye changes the pockets and cuffs
item.iamababymod.warm_hat = Шапка с помпоном | Pompom Hat
item.iamababymod.warm_hat.desc = Надевается вместо шлема. На холоде мёрзнешь вдвое медленнее | Worn in the head slot. You chill half as fast in the cold
item.iamababymod.pillow = Подушка | Pillow
item.iamababymod.pillow.desc = Для подушечных боёв: не ранит, зато отбрасывает. ПКМ: бросить. Стукни знакомую няню, и начнётся бой | For pillow fights: no damage, plenty of knockback. Right-click to throw. Bonk a nanny you know to start a fight
catalog.iamababymod.how.sundress = Верстак: 5 шерсти и ромашка. Или лавка няни | Crafting table: 5 wool and an oxeye daisy. Or the nanny's shop
catalog.iamababymod.how.overalls = Верстак: 5 синей шерсти и 2 нити. Или лавка няни | Crafting table: 5 blue wool and 2 string. Or the nanny's shop
catalog.iamababymod.how.warm_hat = Верстак: 5 шерсти и перо. Или лавка няни | Crafting table: 5 wool and a feather. Or the nanny's shop
catalog.iamababymod.how.pillow = Верстак: 2 шерсти и 4 пера | Crafting table: 2 wool and 4 feathers
joke.iamababymod.tights = Кусаются только первые пять минут | They only itch for the first five minutes
joke.iamababymod.sundress = Крутится сам, если есть куда | Twirls by itself, given the room
joke.iamababymod.overalls = Карманов пять. Печенек влезает шесть | Five pockets. Fits six cookies
joke.iamababymod.warm_hat = «Надень шапку» — а она уже | "Put your hat on" — done already
joke.iamababymod.pillow = Мягкая сила | Soft power
message.iamababymod.tights_locked = Няня завязала бантиком. Не снять ещё %s | The nanny tied them with a bow. Can't take them off for %s
message.iamababymod.tights_off = Колготки сняты. Ножки проветриваются | Tights off. Feet are getting some air
message.iamababymod.tights_slot = Колготки | Tights
message.iamababymod.wake_key = Q — проснуться | Q — wake up
message.iamababymod.thinking = Стоим, думаем над поведением… %s | Standing here, thinking about our behavior… %s
nanny.iamababymod.omnipresence = Сфира %s: ВЕЗДЕСУЩНОСТЬ! | Sefirah %s: OMNIPRESENCE!
nanny.iamababymod.omnipresence_secret = Тайная техника нянь: ВЕЗДЕСУЩНОСТЬ! | Secret nanny technique: OMNIPRESENCE!
dream.iamababymod.fan.go = Давай-давай! | Go, go!
dream.iamababymod.fan.love = Я в тебя верю! | I believe in you!
dream.iamababymod.fan.hooray = УРА! | HOORAY!
dream.iamababymod.fan.again = Ещё разок? | One more?
dream.iamababymod.fan.ten = Чемпион! | Champion!
effect.iamababymod.chilly = Зуб на зуб не попадает | Chattering Teeth
effect.iamababymod.shame = Шишка стыда | Bump of Shame
effect.iamababymod.thinking = Думаю над поведением | Thinking About My Behavior
advancements.iamababymod.tights = Давай ножку! | Give Me Your Foot!
advancements.iamababymod.tights.desc = Няня надела на тебя колготки | A nanny put tights on you
advancements.iamababymod.omnipresence = Быстрее коня | Faster Than a Horse
advancements.iamababymod.omnipresence.desc = Удирай от колготок так быстро, чтобы няне пришлось применить вездесущность | Flee from tights so fast that the nanny has to use omnipresence
iamababymod.configuration.nannyTights = Няня надевает колготки на холоде | Nannies put tights on you in the cold
iamababymod.configuration.coldWeather = Холод без колготок | Cold without tights
iamababymod.configuration.coldHunger = Сколько сытости забирает холод | Hunger lost to the cold
catalog.iamababymod.how.tights = Верстак: 6 шерсти. Или попроси у няни | Crafting table: 6 wool. Or ask the nanny
effect.iamababymod.cuddled = Под крылышком | Under Her Wing
effect.iamababymod.giggles = Хихикалка | The Giggles
effect.iamababymod.zoomies = Бесилки | Zoomies
effect.iamababymod.hiccups = Икота | Hiccups
effect.iamababymod.safe_zone = Я в домике! | Safe Zone!
advancements.iamababymod.safe_zone = Чур, я в домике! | I'm in the Safe Zone!
advancements.iamababymod.safe_zone.desc = Спрячься от монстров, присев с мишкой в руках | Hide from monsters by crouching with a teddy in your hands
advancements.iamababymod.hand = За ручку | Hand in Hand
advancements.iamababymod.hand.desc = Няня отвела тебя в кроватку | A nanny led you to bed
iamababymod.configuration.nannyBedtime = Няня зовёт в кроватку | Nannies call you to bed
iamababymod.configuration.babyPowers = Детские способности | Childlike abilities
itemGroup.iamababymod.diapers = Подгузники | Diapers
item.iamababymod.diaper = Подгузник | Diaper
item.iamababymod.diaper.desc = ПКМ — надеть или поменять, или положи в свою ячейку в инвентаре. Можно покрасить | Right-click to put on or change, or use its own inventory slot. Can be dyed
item.iamababymod.diaper.full = Полноценный: держит долго | Full diaper: holds for long
item.iamababymod.diaper.pants = Трусики: лёгкие, но держат меньше | Pull-ups: light, but hold less
item.iamababymod.used_diaper = Использованный подгузник | Used Diaper
item.iamababymod.used_diaper.desc = Своё отслужил. Годится в компостер | Has done its duty. Good for the composter
item.iamababymod.pacifier = Соска | Pacifier
item.iamababymod.pacifier.desc = ПКМ — взять в рот, Shift + ПКМ пустой рукой — вынуть | Right-click to use, Shift + right-click with an empty hand to take out
item.iamababymod.empty_baby_bottle = Пустая бутылочка | Empty Baby Bottle
item.iamababymod.empty_baby_bottle.desc = Наполняется молоком на верстаке или у няни | Fill it with milk by crafting, or ask the nanny
item.iamababymod.baby_bottle = Бутылочка с молоком | Baby Bottle of Milk
item.iamababymod.baby_bottle.desc = Утоляет голод и навевает сон | Eases hunger and makes you drowsy
item.iamababymod.nanny_spawn_egg = Яйцо призыва няни | Nanny Spawn Egg
block.iamababymod.diaper_pack = Пачка подгузников | Diaper Pack
block.iamababymod.teddy_bear = Плюшевый мишка | Teddy Bear
block.iamababymod.teddy_bear.desc = ПКМ — пожмакать: защита на 15 секунд. Shift + ПКМ — посадить. В кровати помогает уснуть | Right-click to squeeze: 15 seconds of protection. Shift + right-click to place. Helps you fall asleep in bed
block.iamababymod.night_light = Ночник-облачко | Cloud Night Light
block.iamababymod.night_light.desc = ПКМ — включить или выключить. С ним спится спокойнее | Right-click to switch on or off. Makes nights calmer
advancements.iamababymod.root = Мягкое начало | A Soft Start
advancements.iamababymod.root.desc = Получи первый подгузник | Get your first diaper
advancements.iamababymod.pack = Запас не помешает | Always Stock Up
advancements.iamababymod.pack.desc = Получи пачку подгузников | Get a diaper pack
advancements.iamababymod.collector = Все краски радуги | Every Color of the Rainbow
advancements.iamababymod.collector.desc = Надень подгузники с облачками, сердечками, звёздочками, горошком, утятами, мишками, клевером и лунами | Wear diapers with clouds, hearts, stars, dots, ducks, bears, clovers and moons
advancements.iamababymod.teether = Кусь! | Nom!
advancements.iamababymod.teether.desc = Получи прорезыватель | Get a teether
advancements.iamababymod.tooth = Первый зубик | First Tooth
advancements.iamababymod.tooth.desc = Жуй прорезыватель, пока не вылезет зубик | Chew a teether until a tooth comes in
advancements.iamababymod.teeth_all = Улыбка на двадцать | A Smile of Twenty
advancements.iamababymod.teeth_all.desc = Вырасти все двадцать молочных зубов | Grow all twenty baby teeth
advancements.iamababymod.pacifier = Чмок! | Mwah!
advancements.iamababymod.pacifier.desc = Получи соску | Get a pacifier
advancements.iamababymod.teddy = Обнимашки | Hug Time
advancements.iamababymod.teddy.desc = Пожмакай плюшевого мишку | Squeeze a teddy bear
advancements.iamababymod.cozy_night = Уютная ночь | A Cozy Night
advancements.iamababymod.cozy_night.desc = Усни рядом с мишкой и включённым ночником | Fall asleep next to a teddy bear and a lit night light
advancements.iamababymod.nanny = Приятно познакомиться | Nice to Meet You
advancements.iamababymod.nanny.desc = Поговори с няней | Talk to a nanny
advancements.iamababymod.nanny_shop = Покупатель дня | Customer of the Day
advancements.iamababymod.nanny_shop.desc = Купи или продай что-нибудь в лавке няни | Buy or sell something at the nanny's shop
advancements.iamababymod.nanny_best = Лучшие друзья | Best Friends
advancements.iamababymod.nanny_best.desc = Стань лучшим другом няни | Become a nanny's best friend
tooltip.iamababymod.pack_count = Подгузников: %s/%s | Diapers: %s/%s
tooltip.iamababymod.pack_hint = ПКМ в воздух — достать один | Right-click in the air to take one
entity.iamababymod.nanny = Няня | Nanny
effect.iamababymod.soggy = Мокро | Soggy
effect.iamababymod.drowsy = Сонливость | Drowsy
iamababymod.configuration.title = Настройки I am a Baby Mod | I am a Baby Mod Settings
iamababymod.configuration.wetEveryMinMinutes = Намокает на деление не чаще, чем раз в столько минут | Minimum minutes per wetness mark
iamababymod.configuration.wetIcon = Значок подгузника с полоской | Diaper icon with the wetness strip
iamababymod.configuration.diaperPhysics = Подгузник пухнет и пружинит, походка вперевалку | The diaper puffs and bounces, waddling walk
iamababymod.configuration.diaperSounds = Подгузник шуршит и пуфает | The diaper rustles and poofs
iamababymod.configuration.wetEveryMaxMinutes = Намокает на деление не реже, чем раз в столько минут | Maximum minutes per wetness mark
iamababymod.configuration.soggyDelayMinutes = Минут до дебафа «Мокро» в трусиках, в полноценном вдвое дольше | Minutes until Soggy in pull-ups, twice as long in a full diaper
iamababymod.configuration.nannyChancePercent = Шанс появления няни, % | Nanny spawn chance, %
iamababymod.configuration.nannyQuestionsPerTalk = Вопросов за один разговор с няней | Questions per talk with a nanny
iamababymod.configuration.lullabyRadius = Радиус колыбельной, блоков | Lullaby radius, blocks
iamababymod.configuration.nannyChores = Няня занимается хозяйством | Nanny does chores
iamababymod.configuration.fallAsleepSeconds = Секунд на засыпание | Seconds to fall asleep
subtitles.iamababymod.teddy_squeak = Мишка пищит | Teddy bear squeaks
subtitles.iamababymod.diaper_crinkle = Подгузник шуршит | Diaper crinkles
subtitles.iamababymod.diaper_used = Тихое журчание | Quiet trickle
subtitles.iamababymod.pacifier_in = Соска: чмок | Pacifier pops in
subtitles.iamababymod.pacifier_out = Соска: чпок | Pacifier pops out
subtitles.iamababymod.pacifier_suck = Соска чмокает | Pacifier squeaks
subtitles.iamababymod.toss_turn = Кто-то ворочается | Someone tosses and turns
subtitles.iamababymod.lullaby = Звучит колокольчик | Bell chimes
subtitles.iamababymod.sleepy_purr = Сонное сопение | Sleepy purring
message.iamababymod.still_clean = Подгузник ещё чистый | The diaper is still clean
message.iamababymod.changed_by = %s поменял тебе подгузник | %s changed your diaper
message.iamababymod.tooth_first = Дзынь! Первый зубик! Маленький, но уже кусается | Ding! The first tooth! Tiny, but it already bites
message.iamababymod.tooth = Дзынь! Новый зубик! Уже %s из %s | Ding! A new tooth! That makes %s of %s
message.iamababymod.tooth_last = Дзынь! Все двадцать зубиков на месте! Берегись, печенье | Ding! All twenty teeth are in! Cookies, beware
message.iamababymod.pacifier_out = Соска вынута | Pacifier taken out
message.iamababymod.pacifier_popped = Соска выскочила — сначала покушаем! | The pacifier popped out: food first!
message.iamababymod.pack_full = В пачке больше нет места | The pack is full
message.iamababymod.pack_other_color = В пачке подгузники другого цвета | The pack holds diapers of another color
message.iamababymod.sheep = Овечка номер %s… | Sheep number %s…
message.iamababymod.falling_asleep = Засыпаешь… %s | Falling asleep… %s
message.iamababymod.asleep = Zzz… | Zzz…
message.iamababymod.nanny_sings = %s тихонько напевает колыбельную | %s softly hums a lullaby
message.iamababymod.nanny_level = %s теперь считает тебя так: %s | %s now thinks of you as: %s
command.iamababymod.need_clean = Нужен надетый чистый подгузник | You need to be wearing a clean diaper
command.iamababymod.not_worn = Подгузник не надет | No diaper is worn
command.iamababymod.use = Подгузник сейчас станет использованным | The diaper is about to be used
command.iamababymod.soggy = Дебаф «Мокро» включён | Soggy debuff is on
command.iamababymod.remove = Подгузник снят | Diaper removed
command.iamababymod.status_clean = Подгузник чистый, до использования %s мин. | The diaper is clean, %s min until use
command.iamababymod.status_used = Подгузник использован %s мин. назад, до дебафа %s мин. | The diaper was used %s min ago, %s min until the debuff
nanny.iamababymod.say = <%s> %s | <%s> %s
nanny.iamababymod.level.stranger = незнакомец | a stranger
nanny.iamababymod.level.acquaintance = знакомый | an acquaintance
nanny.iamababymod.level.friend = друг | a friend
nanny.iamababymod.level.best = лучший друг | a best friend
nanny.iamababymod.button.ask = Спроси меня о чём-нибудь | Ask me something
nanny.iamababymod.button.about = Расскажи о себе | Tell me about yourself
nanny.iamababymod.button.shop = Что есть в лавке? | What's in the shop?
nanny.iamababymod.button.bye = Пока! | Bye!
nanny.iamababymod.name.1 = Няня Марта | Nanny Martha
nanny.iamababymod.name.2 = Няня Вера | Nanny Vera
nanny.iamababymod.name.3 = Няня Агата | Nanny Agatha
nanny.iamababymod.name.4 = Няня Лиза | Nanny Liza
nanny.iamababymod.name.5 = Няня Нина | Nanny Nina
nanny.iamababymod.name.6 = Няня Соня | Nanny Sonya
nanny.iamababymod.name.7 = Няня Ева | Nanny Eva
nanny.iamababymod.name.8 = Няня Мила | Nanny Mila
item.iamababymod.named = %s «%s» | %s "%s"
item.iamababymod.rattle = Погремушка | Rattle
item.iamababymod.rattle.desc = ПКМ — погреметь | Right-click to shake
item.iamababymod.teether = Прорезыватель | Teether
item.iamababymod.teether.desc = Держи ПКМ и жуй. Три раза пожуёшь, и вылезет молочный зубик, один в день | Hold right-click to chew. Three good chews and a baby tooth comes in, one a day
item.iamababymod.catalog = Каталог мода | Mod Catalog
item.iamababymod.catalog.desc = ПКМ — посмотреть все предметы мода и как их получить | Right-click to see every item of the mod and how to get it
item.iamababymod.bodysuit = Бодик | Bodysuit
item.iamababymod.bodysuit.desc = Надевается вместо нагрудника. Можно покрасить | Worn in the chest slot. Can be dyed
item.iamababymod.tutu = Балетная пачка | Ballet Tutu
item.iamababymod.tutu.desc = Надевается вместо поножей. Можно покрасить | Worn in the legs slot. Can be dyed
cut.iamababymod.tape = на липучках | with tapes
cut.iamababymod.pants = трусики | pull-ups
cut.iamababymod.frill = с оборками | with frills
cut.iamababymod.night = ночной, самый пухлый | overnight, extra puffy
tooltip.iamababymod.color = Цвет: %s | Color: %s
tooltip.iamababymod.cut = Фасон: %s | Style: %s
tooltip.iamababymod.mod = Подгузники и няня: предмет мода | Diapers and Nanny: mod item
catalog.iamababymod.diapers = Подгузники | Diapers
catalog.iamababymod.packs = Пачки | Packs
catalog.iamababymod.pacifiers = Соски | Pacifiers
catalog.iamababymod.bottles = Бутылочки | Bottles
catalog.iamababymod.clothes = Одежда | Clothes
catalog.iamababymod.cozy = Уют | Cozy things
catalog.iamababymod.hero = Персонаж: соедини на верстаке с предметом «%s» | Character: combine with %s at a crafting table
catalog.iamababymod.dye = Цвет: соедини на верстаке с предметом «%s» | Color: combine with %s at a crafting table
catalog.iamababymod.creative = Нажми, чтобы взять | Click to take one
catalog.iamababymod.how.diaper = Верстак, пачка или лавка няни | Crafting table, a pack or the nanny's shop
catalog.iamababymod.how.used_diaper = Получается сам, когда подгузник пора менять | Appears by itself when a diaper needs changing
catalog.iamababymod.how.diaper_pack = Верстак или лавка няни | Crafting table or the nanny's shop
catalog.iamababymod.how.pacifier = Верстак или лавка няни | Crafting table or the nanny's shop
catalog.iamababymod.how.baby_bottle = Верстак, няня или её лавка | Crafting table, the nanny or her shop
catalog.iamababymod.how.empty_baby_bottle = Верстак. Или выпей молоко | Crafting table. Or drink the milk
catalog.iamababymod.how.bodysuit = Верстак: 5 шерсти и нить. Или лавка няни | Crafting table: 5 wool and a string. Or the nanny's shop
catalog.iamababymod.how.tutu = Верстак: 3 нити, 3 шерсти, 3 бумаги. Или лавка няни | Crafting table: 3 string, 3 wool, 3 paper. Or the nanny's shop
catalog.iamababymod.how.rattle = Верстак: шерсть, семена, палка. Или лавка няни | Crafting table: wool, seeds, stick. Or the nanny's shop
catalog.iamababymod.how.teether = Верстак: 4 пчелиных соты крестиком и нить посередине. Или лавка няни | Crafting table: 4 honeycombs in a cross with a string in the middle. Or the nanny's shop
catalog.iamababymod.how.teddy_bear = Верстак: шерсть, нить, кожа. Лучшему другу дарит няня | Crafting table: wool, string, leather. The nanny gives one to her best friend
catalog.iamababymod.how.night_light = Верстак или лавка няни | Crafting table or the nanny's shop
catalog.iamababymod.how.catalog = Верстак: книга и шерсть. Или лавка няни | Crafting table: a book and wool. Or the nanny's shop
catalog.iamababymod.how.nanny_spawn_egg = Только в творческом режиме | Creative mode only
joke.iamababymod.diaper = Броня для самых смелых мест | Armor for the bravest places
joke.iamababymod.used_diaper = Не нюхать! Серьёзно. Не надо | Don't sniff! Seriously. Don't
joke.iamababymod.diaper_pack = Много не бывает. Проверено мамами | There's no such thing as too many. Tested by moms
joke.iamababymod.pacifier = Кнопка «без звука» | The mute button
joke.iamababymod.baby_bottle = Взболтать, но не смешивать | Shaken, not stirred
joke.iamababymod.empty_baby_bottle = Кто всё выпил? Не я! | Who drank it all? Not me!
joke.iamababymod.bodysuit = Застёгивается с третьей попытки | Buttons up on the third try
joke.iamababymod.tutu = Крипер увидел фуэте и передумал взрываться | A creeper saw the pirouette and decided not to explode
joke.iamababymod.teether = Единственная вещь в доме, которую грызть можно | The one thing in the house you are allowed to bite
joke.iamababymod.rattle = Оружие массового умиления | A weapon of mass adorableness
joke.iamababymod.teddy_bear = Всё слышал. Никому не скажет | Heard everything. Will tell no one
joke.iamababymod.night_light = Монстры под кроватью просили не выключать | The monsters under the bed asked to leave it on
joke.iamababymod.catalog = Хочу всё. И можно без пакета | I want everything. No bag, please
joke.iamababymod.nanny_spawn_egg = Осторожно: внутри катана и сказки | Careful: contains a katana and bedtime stories
joke.iamababymod.design.clouds = Мягкость: девять облачков из девяти | Softness: nine clouds out of nine
joke.iamababymod.design.hearts = Любит тебя с обеих сторон | Loves you on both sides
joke.iamababymod.design.stars = Звезда этой деревни | The star of this village
joke.iamababymod.design.dots = Горошек пересчитан. Дважды | The dots were counted. Twice
joke.iamababymod.design.ducks = Кря — значит качество | Quack means quality
joke.iamababymod.design.bears = Мишки спят, не шуршать! | Bears asleep, no crinkling!
joke.iamababymod.design.leaves = Приносит удачу и чуть-чуть щекочет | Brings luck and tickles a little
joke.iamababymod.design.moons = Для тех, кто «ещё пять минуточек» | For those who say "five more minutes"
design.iamababymod.bunny = Зайка Пуфи | Bunny Puffy
joke.iamababymod.design.bunny = Морковку не предлагать: съест и попросит ещё | Do not offer carrots: will eat them and ask for more
design.iamababymod.kitty = Котёнок Персик | Peach the Kitten
joke.iamababymod.design.kitty = Спит двадцать часов и всё равно не выспался | Sleeps twenty hours and is still tired
design.iamababymod.panda = Панда Бобо | Bobo the Panda
joke.iamababymod.design.panda = Чёрно-белый взгляд на мир, розовый на обед | Sees the world in black and white, and lunch in pink
design.iamababymod.penguin = Пингвинёнок Пип | Pip the Penguin
joke.iamababymod.design.penguin = Ходит вперевалочку, и это стиль | Waddles, and calls it style
design.iamababymod.whale = Китёнок Буль | Bubbles the Whale
joke.iamababymod.design.whale = Впитывает целый океан. Ну, почти | Absorbs a whole ocean. Well, almost
design.iamababymod.unicorn = Единорожка Луна | Luna the Unicorn
joke.iamababymod.design.unicorn = Блёстки не отстирываются. Никогда | The glitter never washes out. Never
design.iamababymod.dino = Динозаврик Рю | Ryu the Dino
joke.iamababymod.design.dino = Р-р-р! Это значит «обними» | Rawr! It means "hug me"
design.iamababymod.astro = Мишка-космонавт Орби | Orby the Astrobear
joke.iamababymod.design.astro = Маленький шаг для мишки | One small step for a bear
design.iamababymod.strawberry = Клубничка Фру | Fru the Strawberry
joke.iamababymod.design.strawberry = Пахнет летом, на вкус не проверять | Smells like summer, please do not taste
design.iamababymod.octopus = Осьминожка Лили | Lily the Octopus
joke.iamababymod.design.octopus = Восемь ручек, и все хотят обниматься | Eight arms, and all of them want hugs
design.iamababymod.clouds = облачка | clouds
design.iamababymod.hearts = сердечки | hearts
design.iamababymod.stars = звёздочки | stars
design.iamababymod.dots = горошек | dots
design.iamababymod.ducks = утята | ducks
design.iamababymod.bears = мишки | bears
design.iamababymod.leaves = клевер | clovers
design.iamababymod.moons = луны | moons
advancements.iamababymod.friends = Вся компания в сборе | The Whole Gang
advancements.iamababymod.friends.desc = Надень подгузники со всеми десятью персонажами | Wear diapers with all ten characters
advancements.iamababymod.rattle = Тук-тук-тук! | Shake It!
advancements.iamababymod.rattle.desc = Получи погремушку | Get a rattle
advancements.iamababymod.dressed = Лебединое озеро | Swan Lake
advancements.iamababymod.dressed.desc = Надень бодик и балетную пачку вместе | Wear a bodysuit and a ballet tutu together
advancements.iamababymod.nanny_pat = Под крылышком | Under Her Wing
advancements.iamababymod.nanny_pat.desc = Пусть няня погладит тебя по голове | Get a head pat from the nanny
advancements.iamababymod.nanny_guard = Крёстная фея с катаной | Fairy Godmother with a Katana
advancements.iamababymod.nanny_guard.desc = Посмотри, как няня разбирается с врагами | Watch the nanny deal with your enemies
subtitles.iamababymod.teether = Кто-то жуёт прорезыватель | Someone chews a teether
subtitles.iamababymod.tooth = Дзынь! Зубик | Ding! A tooth
subtitles.iamababymod.rattle = Погремушка гремит | Rattle shakes
message.iamababymod.squeeze = Пожмакать мишку | Squeeze the teddy bear
nanny.iamababymod.title.secret = %s | %s
nanny.iamababymod.button.shop.hint = Лавка: пачки, соски, кроватки и печенье | Shop: packs, pacifiers, cribs and cookies
nanny.iamababymod.button.temper.hint = Характер няни | The nanny's temperament
nanny.iamababymod.button.next = И что дальше? | And then what?
nanny.iamababymod.button.book_stop = Дочитаем потом | Let's finish it later
message.iamababymod.bed_story = Сказку, пожалуйста! | A story, please!
message.iamababymod.wake_hint = Пробел или щелчок: прыг через заборчик. В воздухе можно ещё раз | Space or click: hop over the fence. You can hop again in mid-air
message.iamababymod.sheep_score = Овечек: %s | Sheep: %s
message.iamababymod.sheep_result = Во сне перепрыгнуло овечек: %s | Sheep that jumped in your dream: %s
block.iamababymod.crib_moon = Лунная кроватка | Moon Crib
block.iamababymod.crib_forest = Лесная кроватка | Forest Crib
block.iamababymod.crib_sea = Морская кроватка | Sea Crib
block.iamababymod.crib_rocket = Кроватка-ракета | Rocket Crib
block.iamababymod.changing_mat = Пеленальный коврик | Changing Mat
item.iamababymod.mobile = Мобиль для кроватки | Crib Mobile
block.iamababymod.crib_moon.desc = Любит открытое небо. После сна: ночное зрение | Likes the open sky. After sleep: Night Vision
block.iamababymod.crib_forest.desc = Любит листву рядом. После сна: восстановление | Likes leaves nearby. After sleep: Regeneration
block.iamababymod.crib_sea.desc = Любит воду рядом. После сна: подводное дыхание | Likes water nearby. After sleep: Water Breathing
block.iamababymod.crib_rocket.desc = Любит высоту от 90. После сна: плавное падение | Likes height 90 and up. After sleep: Slow Falling
block.iamababymod.changing_mat.desc = ПКМ: сменить подгузник. С вознёй! | Right-click: change your diaper. With a struggle!
item.iamababymod.mobile.desc = Повесь на кроватку: играет мелодию, а сны ярче | Hang it on a crib: it plays a tune and brightens dreams
joke.iamababymod.crib_moon = Луна проверена на мягкость. Трижды | The moon was tested for softness. Three times
joke.iamababymod.crib_forest = Белки внутри не живут. Кажется | No squirrels live inside. We think
joke.iamababymod.crib_sea = Качает и без волн | Rocks even without waves
joke.iamababymod.crib_rocket = Десять, девять, восемь… хр-р | Ten, nine, eight… zzz
joke.iamababymod.changing_mat = Один вошёл, один вышел, три липучки пропали | One goes in, one comes out, three tapes go missing
joke.iamababymod.mobile = Крутится сам. Спрашивали как, молчит | Spins by itself. We asked how, it won't say
catalog.iamababymod.how.crib_moon = Верстак: доски, синяя шерсть и светопыль | Crafting: planks, blue wool and glowstone dust
catalog.iamababymod.how.crib_forest = Верстак: доски, зелёная шерсть и саженец | Crafting: planks, green wool and a sapling
catalog.iamababymod.how.crib_sea = Верстак: доски, голубая шерсть и ракушка наутилуса или ламинария | Crafting: planks, light blue wool and a nautilus shell or kelp
catalog.iamababymod.how.crib_rocket = Верстак: доски, красная шерсть и порох | Crafting: planks, red wool and gunpowder
catalog.iamababymod.how.changing_mat = Верстак: три шерсти и три бумаги | Crafting: three wool and three paper
catalog.iamababymod.how.mobile = Верстак: палка, нить, перо и нотный блок или колокольчик | Crafting: a stick, string, a feather and a note block or bell
subtitles.iamababymod.hum = Няня напевает | Nanny hums
subtitles.iamababymod.nanny_squeal = Няня взвизгивает | Nanny squeals
subtitles.iamababymod.nanny_sisters = Няня зовёт сестёр | Nanny calls her sisters
subtitles.iamababymod.nanny_together = Сёстры кричат «Все вместе!» | Sisters shout "All together!"
subtitles.iamababymod.kiai = Няня кричит «Кия!» | Nanny shouts "Kiya!"
subtitles.iamababymod.nanny_oh = Няня ойкает | Nanny says "Oh!"
subtitles.iamababymod.nanny_hey = Няня: «Эй, осторожнее!» | Nanny: "Hey, careful!"
subtitles.iamababymod.nanny_ah = Няня возмущается | Nanny is outraged
subtitles.iamababymod.nanny_stop = Няня: «А ну стой!» | Nanny: "Stop right there!"
subtitles.iamababymod.nanny_seek = Няня: «Я иду искать!» | Nanny: "Ready or not, here I come!"
subtitles.iamababymod.nanny_found = Няня: «Нашла!» | Nanny: "Found you!"
subtitles.iamababymod.nanny_smile = Няня: «Улыбочку!» | Nanny: "Smile!"
subtitles.iamababymod.nanny_got = Няня: «Попался!» | Nanny: "Gotcha!"
subtitles.iamababymod.bonk = Бонк! | Bonk!
subtitles.iamababymod.blades = Танец клинков | Dance of blades
subtitles.iamababymod.rescue = Погремушка спасает | The rattle saves
subtitles.iamababymod.mobile = Мобиль играет | Crib mobile plays
subtitles.iamababymod.fuss = Мягкая возня | Soft wriggling
advancements.iamababymod.rescue = Не в мою смену! | Not on My Shift!
advancements.iamababymod.rescue.desc = Няня спасла тебя от верной гибели | A nanny saved you from certain death
advancements.iamababymod.crib = Сладких снов | Sweet Dreams
advancements.iamababymod.crib.desc = Усни в настоящей кроватке | Fall asleep in a real crib
advancements.iamababymod.mat = Мастер липучек | Master of Tapes
advancements.iamababymod.mat.desc = Переоденься на пеленальном коврике. С первой попытки не бывает | Get changed on a changing mat. Nobody does it on the first try
advancements.iamababymod.nanny_war = Сёстры! | Sisters!
advancements.iamababymod.nanny_war.desc = Посмотри, как все няни вместе укладывают самого страшного | Watch all the nannies put the scariest one to bed together
advancements.iamababymod.boss = Младшая аркана | Minor Arcana
advancements.iamababymod.boss.desc = Посмотри, как няня укладывает спать босса | Watch the nanny put a boss to bed
iamababymod.configuration.nannyKin = Свои слова для словарика няниной родни | Your own words for the nanny family dictionary
iamababymod.configuration.nannySealHealth = Со скольких здоровья на босса падает длань с небес | Boss health that calls down the hand from heaven
iamababymod.configuration.nannyBosses = Няня вступается и против боссов | Nanny also deals with bosses
iamababymod.configuration.nannyRescue = Няня спасает от смерти рядом с собой | Nanny saves you from death nearby
iamababymod.configuration.nannyRescueRadius = Радиус спасения, блоков | Rescue radius, blocks
iamababymod.configuration.nannyHouses = Домики нянь в новых деревнях | Nanny houses in new villages
iamababymod.configuration.dreams = Сны: мультики, овечки, музыка | Dreams: cartoons, sheep, music
iamababymod.configuration.dreamSeconds = Сколько секунд длится сон | Dream length, seconds
nanny.iamababymod.hint = [%s] поговорить   [Shift + %s] лавка | [%s] talk   [Shift + %s] shop
nanny.iamababymod.input = Напиши что-нибудь… | Type something…
nanny.iamababymod.send = Сказать | Say
nanny.iamababymod.send.hint = Спрашивай своими словами. Если няня не поймёт, она так и скажет | Ask in your own words. If the nanny does not understand, she will say so
nanny.iamababymod.you = Ты: %s | You: %s
nanny.iamababymod.level.pal = приятель | a pal
nanny.iamababymod.level.close = близкий друг | a close friend
nanny.iamababymod.level.family = как родной человек | like family
nanny.iamababymod.button.skip = Не хочу отвечать | I'd rather not answer
nanny.iamababymod.button.back = Назад | Back
nanny.iamababymod.button.how = Как дела? | How are you?
nanny.iamababymod.button.joke = Расскажи шутку | Tell me a joke
nanny.iamababymod.button.tip = Дай совет | Give me some advice
nanny.iamababymod.button.refill = Налей молока | Fill my bottle
nanny.iamababymod.button.follow = Пойдём со мной | Come with me
nanny.iamababymod.button.stay = Подожди здесь | Wait here
nanny.iamababymod.button.gift = Это тебе | This is for you
nanny.iamababymod.button.sorry = Прости меня | I'm sorry
nanny.iamababymod.button.more = Ещё… | More…
nanny.iamababymod.button.pat = Погладь по голове | Pat my head
nanny.iamababymod.button.temper = Какой тебе быть? | What should you be like?
nanny.iamababymod.button.temper_done = Вот такой! | Just like this!
nanny.iamababymod.trait.playful = Весёлость: %s | Playful: %s
nanny.iamababymod.trait.playful.hint = Чаще шутит, хихикает и кружится | Jokes, giggles and twirls more often
nanny.iamababymod.trait.talkative = Болтливость: %s | Talkative: %s
nanny.iamababymod.trait.talkative.hint = Дольше готова отвечать на вопросы | Will answer more questions in one talk
nanny.iamababymod.trait.caring = Заботливость: %s | Caring: %s
nanny.iamababymod.trait.caring.hint = Чаще гладит по голове и раньше угощает хлебом | Pats your head more often and offers bread sooner
nanny.iamababymod.trait.bold = Пафос: %s | Drama: %s
nanny.iamababymod.trait.bold.hint = Чаще объявляет свою сфиру перед боем | Announces her sefira before a fight more often
iamababymod.configuration.nannyGuard = Няня защищает с катаной | Nanny defends with a katana
iamababymod.configuration.nannyGuardRadius = За сколько блоков няня видит врагов | Enemy detection range, blocks
iamababymod.configuration.nannyKatanaDamage = Урон катаны | Katana damage
iamababymod.configuration.nannyPlayful = Все няни: веселее или серьёзнее | All nannies: more or less playful
iamababymod.configuration.nannyTalkative = Все няни: болтливее или тише | All nannies: more or less talkative
iamababymod.configuration.nannyCaring = Все няни: заботливее или строже | All nannies: more or less caring
iamababymod.configuration.nannyBold = Все няни: больше или меньше пафоса | All nannies: more or less dramatic
iamababymod.configuration.drowsyEyes = Глаза закрываются от сонливости | Eyes close when drowsy
iamababymod.configuration.drowsyStumble = Сонный игрок спотыкается | Drowsy player stumbles
nanny.iamababymod.sefira.classic = Тиферет, красота | Tiferet, Beauty
nanny.iamababymod.arcana.classic = Сфира шестая, Тиферет! Красота спасёт мир, а я помогу катаной! | Sixth sefira, Tiferet! Beauty will save the world, and my katana will help!
nanny.iamababymod.sefira.sunny = Хесед, доброта | Chesed, Kindness
nanny.iamababymod.arcana.sunny = Сфира четвёртая, Хесед! Моя доброта безгранична. Вам её сейчас станет очень много! | Fourth sefira, Chesed! My kindness is boundless. You are about to get a lot of it!
nanny.iamababymod.sefira.sakura = Гвура, строгость | Gevurah, Severity
nanny.iamababymod.arcana.sakura = Сфира пятая, Гвура! Один взмах, один приговор! | Fifth sefira, Gevurah! One stroke, one verdict!
nanny.iamababymod.sefira.ginger = Нецах, победа | Netzach, Victory
nanny.iamababymod.arcana.ginger = Сфира седьмая, Нецах! Победа уже моя, вы просто ещё не в курсе! | Seventh sefira, Netzach! Victory is already mine, you just have not heard yet!
nanny.iamababymod.sefira.chestnut = Бина, понимание | Binah, Understanding
nanny.iamababymod.arcana.chestnut = Сфира третья, Бина. Я поняла вас. И мне не понравилось | Third sefira, Binah. I have understood you. I did not like it
nanny.iamababymod.sefira.maid = Ход, великолепие | Hod, Splendor
nanny.iamababymod.arcana.maid = Сфира восьмая, Ход! Узрите великолепие и вытирайте ноги! | Eighth sefira, Hod! Behold the splendor, and wipe your feet!
nanny.iamababymod.sefira.scholar = Хохма, мудрость | Chokhmah, Wisdom
nanny.iamababymod.arcana.scholar = Сфира вторая, Хохма! Мудрость гласит: бегите. Поздно! | Second sefira, Chokhmah! Wisdom says: run. Too late!
nanny.iamababymod.sefira.moon = Йесод, основа | Yesod, Foundation
nanny.iamababymod.arcana.moon = Сфира девятая, Йесод… Лунный свет, уложи их спать | Ninth sefira, Yesod… Moonlight, put them to bed
nanny.iamababymod.sefira.honey = Малхут, царство | Malkhut, Kingdom
nanny.iamababymod.arcana.honey = Сфира десятая, Малхут! В моём царстве малышей не обижают! | Tenth sefira, Malkhut! No one hurts little ones in my kingdom!
nanny.iamababymod.name.9 = Няня Аня | Nanny Anya
nanny.iamababymod.name.10 = Няня Варя | Nanny Varya
nanny.iamababymod.name.11 = Няня Даша | Nanny Dasha
nanny.iamababymod.name.12 = Няня Ася | Nanny Asya
nanny.iamababymod.name.13 = Няня Злата | Nanny Zlata
nanny.iamababymod.name.14 = Няня Ира | Nanny Ira
nanny.iamababymod.name.15 = Няня Катя | Nanny Katya
nanny.iamababymod.name.16 = Няня Лада | Nanny Lada
nanny.iamababymod.name.17 = Няня Лея | Nanny Leah
nanny.iamababymod.name.18 = Няня Маша | Nanny Masha
nanny.iamababymod.name.19 = Няня Майя | Nanny Maya
nanny.iamababymod.name.20 = Няня Ника | Nanny Nika
nanny.iamababymod.name.21 = Няня Оля | Nanny Olya
nanny.iamababymod.name.22 = Няня Полина | Nanny Polina
nanny.iamababymod.name.23 = Няня Рита | Nanny Rita
nanny.iamababymod.name.24 = Няня Саша | Nanny Sasha
nanny.iamababymod.name.25 = Няня Таня | Nanny Tanya
nanny.iamababymod.name.26 = Няня Ульяна | Nanny Ulyana
nanny.iamababymod.name.27 = Няня Фаина | Nanny Faina
nanny.iamababymod.name.28 = Няня Юля | Nanny Yulia
nanny.iamababymod.name.29 = Няня Яна | Nanny Yana
nanny.iamababymod.name.30 = Няня Алиса | Nanny Alice
nanny.iamababymod.name.31 = Няня Белла | Nanny Bella
nanny.iamababymod.name.32 = Няня Василиса | Nanny Vasilisa
nanny.iamababymod.name.33 = Няня Глаша | Nanny Glasha
nanny.iamababymod.name.34 = Няня Диана | Nanny Diana
nanny.iamababymod.name.35 = Няня Зоя | Nanny Zoya
nanny.iamababymod.name.36 = Няня Инга | Nanny Inga
nanny.iamababymod.name.37 = Няня Кира | Nanny Kira
nanny.iamababymod.name.38 = Няня Люба | Nanny Lyuba
nanny.iamababymod.name.39 = Няня Надя | Nanny Nadya
nanny.iamababymod.name.40 = Няня Тая | Nanny Taya
nanny.iamababymod.title = %s: %s | %s: %s
nanny.iamababymod.name.nastya = Няня Настя | Nanny Nastya
nanny.iamababymod.name.keter = Няня Кетер | Nanny Keter
nanny.iamababymod.sefira.keter = Кетер, венец | Keter, Crown
nanny.iamababymod.arcana.keter = Сфира первая, Кетер! Венец всего сущего! И нет, это не класс содержания! | First sefira, Keter! The crown of all that is! And no, it is not a containment class!
advancements.iamababymod.keter = Венец Древа | The Crown of the Tree
advancements.iamababymod.keter.desc = Стань няне родным и попроси её позвать старшую сестру | Become family to a nanny and ask her to call her eldest sister
'''
PHRASES = '''
# nanny_bday_eve
Что? Я? Ничего не прячу! За спиной у меня… спина | What? Me? I'm not hiding anything! Behind my back there's… my back
Завтра? А что завтра? Обычный день. Совсем обычный. Хи-хи | Tomorrow? What about tomorrow? An ordinary day. Quite ordinary. Hee-hee
# nanny_bday_tight
Тут тесновато для праздника! Пойдём туда, где просторнее? Просто так, без причины | It's a bit tight here for a party! Shall we go somewhere roomier? No reason, just because
# nanny_bday
Сюрпри-и-из! С днём рождения, %s! Девочки, сюда-а-а! | Surpri-i-ise! Happy birthday, %s! Girls, over he-e-ere!
%s, а у кого сегодня праздник? У тебя! С днём рождения! | %s, whose special day is it? Yours! Happy birthday!
# nanny_bday_song
Все тут? Ну, три-четыре! | Everyone here? A-one, a-two, a-one-two-three!
Девочки, поём! Кто забыл слова, тот мычит! | Girls, let's sing! If you forget the words, hum!
# nanny_bday_candles
Загадывай желание и дуй на свечки! | Make a wish and blow out the candles!
Дуй, дуй! А то воск накапает на самое вкусное! | Blow, blow! Or the wax will drip on the tasty part!
# nanny_bday_wish
С днём рождения! Ты сегодня самый главный! | Happy birthday! Today you're the most important one!
Расти большой! Хотя нет, не торопись | Grow up big! Actually, no, take your time
Я съем только один кусочек. И ещё один, чтобы первому не было скучно | I'll have just one slice. And another so the first won't be lonely
Мы готовились целый год! Ну, вчера вечером | We've been preparing all year! Well, since last night
# keter_bday_wish
Веселись, котёнок. Время я придержу | Have fun, kitten. I'll hold time back a little
Я пришла не ради торта. Но торт тоже был в расчётах | I did not come for the cake. The cake was in the calculations, though
# nanny_bday_bye
Вот это был праздник! Девочки, по домам! Торт доедай, он твой | What a party! Girls, off home! Finish the cake, it's yours
Всё-всё, гости устали, а крошки я потом уберу. С днём рождения ещё разок! | All right, the guests are tired and I'll see to the crumbs later. Happy birthday once more!
# nanny_art_tiny
Ой, это мне? Маленькое, зато какое! Тут столько места для воображения | Oh, is this for me? Small but so good! It leaves so much room for imagination
Как аккуратно! И листочек сэкономлен. На холодильник! | How neat! And you saved the paper. To the fridge!
# nanny_art_rainbow
Ой, это мне? Тут ВСЕ цвета! Даже такие, которых я не знаю! | Oh, is this for me? ALL the colors are here! Even ones I don't know!
Какой разноцветный! Мелкам теперь надо отдохнуть | So colorful! The crayons need a rest now
# nanny_art_dark
Ой, это мне? Это ночь? Уютная! Наверное, там кто-то спит | Oh, is this for me? Is it night? How cozy! Somebody must be asleep in there
# nanny_art_brown
Ой, это мне? Это мишка! Или шоколадка. И то и другое прекрасно | Oh, is this for me? It's a teddy! Or chocolate. Both are wonderful
# nanny_art_pink
Ой, это мне? Розовое! Ты знал, ты знал! | Oh, is this for me? Pink! You knew, you knew!
# nanny_art_sun
Ой, это мне? Какое солнышко! Аж тепло стало | Oh, is this for me? What a sunshine! I feel warmer already
# nanny_art_green
Ой, это мне? Лужайка! Или динозаврик, который притворился лужайкой | Oh, is this for me? A meadow! Or a little dinosaur pretending to be a meadow
# nanny_art_lilac
Ой, это мне? Сиреневое, как вечер. Очень нежно | Oh, is this for me? Lilac, like the evening. So gentle
# nanny_art_blue
Ой, это мне? Море! Или небо. Или море в небе. Гениально! | Oh, is this for me? The sea! Or the sky. Or the sea in the sky. Genius!
# keter_art
Хм. Композиция смелая, перспектива отсутствует, истина на месте. Беру | Hm. Bold composition, no perspective, truth in its place. I'll take it
Я видела, как рисовали первые звёзды. У них линия была менее уверенной | I saw the first stars being drawn. The line was less confident
# nanny_art_hung
Вот! Теперь всем видно, какой у меня художник! | There! Now everyone can see what an artist I have!
Готово! Ровно? Почти ровно. Так даже лучше | Done! Is it straight? Almost. Even better this way
# nanny_art_fridge
Вот! И холодильник у меня теперь есть. Специально для твоих рисунков | There! And now I have a fridge. Just for your drawings
# teddy_wink
Показалось, или мишка только что подмигнул? | Did teddy just wink, or did you imagine it?
# teddy_warm
Мишка сегодня совсем тёплый. Посади его ночью у кроватки или возьми с собой спать. Вдруг что | Teddy feels all warm today. Seat him by your bed tonight or take him to sleep with you. You never know
# teddy_first
Кто-то поправил тебе одеяло маленькой плюшевой лапой. Мишка?! | Someone straightened your blanket with a little plush paw. Teddy?!
# teddy_guard
Мишка надел ночной колпак. Пост принят | Teddy put on his nightcap. Watch begins
Топ-топ-топ. Мишка пошёл проверять, кто там под кроватью | Pit-a-pat. Teddy went to check who's under the bed
# teddy_says
Спи. Я тут | Sleep. I'm here
Под кроватью чисто. Один носок. Я с ним поговорил | All clear under the bed. One sock. I had a word with it
Подушка заряжена | The pillow is loaded
Только няне не говори. Она думает, что это она такая хорошая охрана | Don't tell nanny. She thinks she is the good guard
Обнимать можно. На посту разрешается | Hugs are allowed. Even on duty
# nanny_hide_start
Прятки? Ой, моя любимая! Закрываю глазки. Считаю до двадцати! | Hide-and-seek? Ooh, my favorite! Closing my eyes. Counting to twenty!
Ура, играем! Я не подглядываю. Честно-честно. Раз… | Yay, let's play! I'm not peeking. Really, truly. One…
Беги, прячься! А я вот сюда, лицом в ладошки. Почти не видно | Run and hide! And I'll be here, face in my hands. I can hardly see
# nanny_hide_go
Двадцать! Я иду искать! Кто не спрятался, я не виновата! | Twenty! Ready or not, here I come!
Всё, иду! Где же наш малыш? Где-где-где? | Here I come! Where is our little one? Where, where, where?
# nanny_hide_giggle
Кто это у нас тут хихикает? | Now who is that giggling over here?
Ой, сундуки нынче хихикают. Или мне кажется? | Oh, things giggle these days. Or am I imagining it?
Тут пахнет печеньем и хитростью… | It smells of cookies and mischief here…
# nanny_hide_empty
Тут нет… А тут? И тут нет! | Not here… And here? Not here either!
Ку-ку! Ой. Это просто пыль. Здравствуй, пыль | Peekaboo! Oh. It's just dust. Hello, dust
Хм. Я была уверена. Почти | Hmm. I was sure. Almost
Может, ты стал совсем маленьким и сел в карман? Нет, в кармане печенье | Maybe you've become tiny and sat in my pocket? No, that's a cookie
Так, под листиком смотрела, за облаком смотрела… | So, I checked under the leaf, I checked behind the cloud…
# nanny_hide_found
Ага-а-а! Нашла! Вот он, мой хорошенький! | Aha! Found you! There's my sweetie!
Ку-ку! Попался! Пяточка торчала, хи-хи | Peekaboo! Got you! Your heel was showing, hee-hee
Нашлась моя пропажа! Щекотать буду вечером, сейчас некогда | There's my missing treasure! I'll tickle you tonight, no time now
# nanny_hide_won
Сдаюсь, сдаюсь! Выходи! Где ты был?! Держи печеньки, невидимка | I give up, I give up! Come out! Where were you?! Have some cookies, you invisible thing
Всё, минута вышла! Ты победил. Я три раза мимо прошла, да? | That's it, time's up! You win. I walked past three times, didn't I?
# nanny_hide_off
Ой, прятки подождут. Доиграем потом! | Oh, hide-and-seek will have to wait. We'll finish later!
# hide_in
Тсс. Сидишь тихо, как мышка | Shh. You sit as quiet as a mouse
Спрятался! Главное, не хихикать | Hidden! The main thing is not to giggle
Темно, уютно и немножко щекотно | Dark, cozy and a little ticklish
# nanny_mat
Воюешь с липучками? Я посижу рядом и посмешу. Смотри: бе-е-е! | Fighting the tapes? I'll sit by and make you laugh. Look: bleeeh!
Справляйся-справляйся! А я пока ку-ку! | You've got this! Meanwhile: peekaboo!
Внимание, рожица номер семь! Её ещё никто не пережил без смеха | Attention, funny face number seven! Nobody has survived it without laughing
# nanny_mat_done
Та-дам! Липучки сдались! А у меня щёки устали | Ta-da! The tapes surrendered! And my cheeks are tired
Ура, победа! Ты смеялся, я видела! | Hooray, victory! You laughed, I saw it!
Справился сам! А рожица номер семь теперь твоя, дарю | You did it yourself! And funny face number seven is yours now
# nanny_rattle
Тук-тук-тук! Кто тут у нас? А что это гремит? | Shake-shake-shake! Who's here? And what's that rattling?
Смотри-смотри! Дзинь! Вот она, вот… а теперь тут! | Look, look! Jingle! Here it is, here… and now it's here!
Гремелка-шумелка пришла в гости! Лови глазками | The rattly-tattly has come to visit! Follow it with your eyes
Чш-чш-чш! Улыбнулся! Я видела, улыбнулся! | Shh-shh-shake! A smile! I saw it, a smile!
# nanny_photo
Ой, стой-стой! Это надо сфотографировать! Улыбочку! | Oh, wait, wait! This needs a picture! Smile!
Где мой телефон… Вот! Скажи «сы-ы-ыр»! | Where's my phone… Here! Say "cheeeese"!
Не шевелись, какой момент! Раз, два… | Don't move a muscle! All right, you may blink
# nanny_album_gift
Ой, какой ты тут! Держи альбомчик, теперь все снимки будут там | Oh, just look at you! Here's a little album, all the pictures will go in there now
# nanny_album_open
Ой, давай! Садись поближе, я книжку подержу | Ooh, yes! Come closer, I'll hold the book
Альбомчик! Сейчас, сейчас, вот тут открою… | The album! Just a moment, let me open it here…
# nanny_album_end
Вот какой ты у нас. И это ведь только начало! | That's you all over. And it's only the beginning!
Я чуть не расплакалась. Это пылинка. Две пылинки | I nearly cried. It's a speck of dust. Two specks
# puddle_wet
Хлюп! Носочки промокли | Splash! Soggy socks
Лужа оказалась глубже, чем выглядела. Носки в курсе | The puddle was deeper than it looked. Your socks found out
Чвяк, чвяк. Нужны резиновые сапожки | Squelch, squelch. Time for rubber boots
# puddle_boots
Плюх! А ногам сухо | Splosh! And dry feet
Лужа попала. Сапожки победили | A direct hit. The boots won
Брызги до ушей! | Splashes up to your ears!
# puddle_seven
Семь прыжков! Лужа сдаётся | Seven jumps! The puddle surrenders
# snowman_needs
Почти готов. Не хватает уголька, морковки или шарфика | Almost done. It still needs coal, a carrot or a scarf
Он пока стесняется: ещё не весь нарядился | He's a bit shy: not fully dressed yet
# snowman_done
Готов! Стоит, улыбается, никуда не спешит | Done! He stands there smiling, in no hurry at all
Слепил! Кажется, он подмигнул | You built him! You could swear he winked
# snowman_hug
Обнял снеговика. Холодно снаружи, тепло внутри | You hugged the snowman. Cold outside, warm inside
Он тоже обнял бы, да руки веточками | He'd hug back, but his arms are twigs
Нос теперь немножко в снегу. Твой | There's a bit of snow on a nose now. Yours
# sled_sit
Уселся! Толкайся вперёд, а дальше горка сама | All set! Push forward and let the hill do the rest
Держись крепче. Поехали! | Hold tight. Here we go!
# sled_grass
По травке санки едут неохотно. Им бы снежку | The sled isn't keen on grass. It would like some snow
# sled_hill
Ууух! Вот это горка! Ещё раз? | Whoosh! What a hill! Again?
# carousel_start
Поехали! Прыжок: быстрее, правая кнопка: музыка | Off we go! Jump: faster, right-click: music
Зверь осёдлан. Он не против | Animal saddled. It doesn't mind
# carousel_slow
Тихий ход. Можно разглядывать облака | Slow ride. Good for looking at clouds
# carousel_middle
Быстрее! Ушки по ветру | Faster! Ears in the wind
# carousel_fast
Самый быстрый круг! Держись за гриву! | Top speed! Hold on to the mane!
# carousel_ten
Десять кругов! А мир всё ещё крутится | Ten rounds! And the world is still spinning
# carousel_room
Карусели тесно. Нужно место три на три и три блока вверх | The carousel needs room: three by three and three blocks up
# kite_up
Полетел! Держи катушку | Up it goes! Hold the spool
Ветер взял его за хвостик и понёс | The wind took it by the tail and off it went
# kite_roof
Потолок змею не друг. Выйди под небо | A ceiling is no friend to a kite. Step outside
# kite_thunder
Гроза! Змея лучше спрятать дома | A thunderstorm! Best keep the kite at home
# kite_float
Змей придержал тебя за верёвочку | The kite held you up by the string
# kite_minute
Целая минута в небе! Он уже познакомился с облаком | A whole minute in the sky! It has already befriended a cloud
# nanny_boots
Ой, носочки! Держи сапожки, у меня с собой запасные. Теперь прыгай сколько хочешь! | Oh, your socks! Take these boots, I carry a spare pair. Now jump all you like!
Стой-стой! Босые носки и лужа? Вот сапожки. Всё, лужа твоя! | Wait, wait! Socks and a puddle? Here, boots. There, now the puddle is yours!
# nanny_splash
Ха-ха! До фартука достал! Давай ещё! | Ha-ha! You got my apron! Again!
Плюх! Лужа десять из десяти! | Splosh! Ten out of ten for that puddle!
Ой, мне в туфлю! Ладно, было весело | Oh, right in my shoe! Fine, that was fun
# nanny_wet
Хлюпаешь! Где сапожки? | You're squelching! Where are your boots?
Слышу, идут носки. Мокрые | I hear socks coming. Wet ones
# nanny_snowman
Какой красавец! Чур, я зову его Семён | What a handsome fellow! I'm calling him Simon
Ой, он на дядю-кузнеца похож! Только добрее | Oh, he looks like the blacksmith! Only kinder
# nanny_sled_come
Застряли санки? Давай верёвочку, повезу! | Sled stuck? Give me the rope, I'll pull!
Но-о, лошадка! Лошадка, если что, я | Giddy-up, horsey! The horsey is me, by the way
# nanny_sled_chat
Ты там не легчал? Нет? Ладно, везу | You're not getting any lighter back there, are you? No? Fine, pulling
Снег скрипит, санки едут, жизнь удалась | Snow creaks, the sled slides, life is good
# nanny_sled_bye
Фух! Лошадка просит какао | Phew! The horsey would like some cocoa
# nanny_sled_hill
Уух! Я аж зажмурилась! Ты цел? Тогда ещё! | Whoa! I had to close my eyes! Are you all right? Then again!
# nanny_carousel
Маши мне на каждом круге! | Wave to me every time round!
Привет! …И снова привет! …О, опять ты! | Hello! …Hello again! …Oh, you again!
# nanny_kite
Выше! Ещё выше! Только сам не улети! | Higher! Even higher! Just don't fly off yourself!
Смотри, облако подвинулось. Вежливое | Look, a cloud moved over. How polite
# fort_first
Крепость готова! Внутри тепло, а монстрам вход воспрещён | The fort is ready! It's warm inside, and no monsters allowed
# fort_in
Ты в домике. Точнее, в крепости | You're in your little house. Well, your fort
Под пледом мир сразу добрее | The world is kinder under a blanket
Пароль верный. Проходи | Correct password. Come in
# pillow_duck
Пригнулся! Подушка просвистела над макушкой | You ducked! The pillow whooshed right over your head
Мимо! Только причёску обдуло | Missed! Just a breeze through your hair
# nanny_sister_me
Зачем далеко звать? У меня самой к тебе дело есть! Спроси, чем помочь | Why call anyone? I have something for you myself! Ask how you can help
Одна сестра уже здесь. Это я! И мне как раз нужна помощь | One sister is already here. Me! And I happen to need help
# nanny_sister_here
Так %s уже тут! Подойди к ней, она стесняется просить | But %s is already here! Go to her, she's shy about asking
Двух гостей сразу чайник не выдержит. Сначала помоги: %s ждёт | The teapot can't take two guests at once. Help this one first: %s is waiting
# nanny_sister_tight
Тут ей и встать негде! Выйдем на простор | There's nowhere for her to stand! Let's go somewhere roomier
Тесновато. Она с чемоданом. Давай отойдём | It's a bit cramped. She's bringing a suitcase. Let's step away
# nanny_sister_hi
Звали? Я бежала! То есть шла. Быстро и с достоинством | You called? I ran! I mean, I walked. Quickly and with dignity
Привет! Мне про тебя столько рассказывали. Почти всё хорошее | Hello! I've heard so much about you. Nearly all of it good
Я на минуточку! Ладно, на две. Ой, а у вас уютно | Just for a minute! All right, two. Oh, it's cozy here
# dream_star
Звёздочка спряталась под подушку. Теперь скорее спать | The star is tucked under your pillow. Now off to sleep
# dream_star_already
Под подушкой уже светит одна. Двум будет тесно | One is already glowing under there. Two would be a squeeze
# nanny_rocker_song
Качайся-качайся, а я тихонечко спою | Rock away, and I'll sing ever so softly
Мишка на месте? Соска на месте? Тогда закрывай глазки | Teddy? Here. Pacifier? Here. Then close your eyes
# nanny_doll_come
Ой, домик! Чур, эта кукла моя! Она на меня похожа | Oh, the dollhouse! Dibs on this doll! She looks like me
Можно к вам в гости? Тук-тук! Это я не тебе, это я им | May I come in? Knock-knock! Not you, I'm asking them
# nanny_doll_bye
Куколкам пора отдыхать. И лошадке. Особенно лошадке | Time for the dolls to rest. And the horse. Especially the horse
Приходи ещё! Мы им шторы поменяем | Come again! We'll change their curtains
# doll_gift
Куколки сложились и купили тебе подарок! | The dolls chipped in and bought you a present!
Пять желаний! Под ковриком в домике лежал подарок | Five wishes! There was a present under the dollhouse rug
# doll_again
Пять желаний! Куколки счастливы, а подарок будет завтра | Five wishes! The dolls are happy, and there will be a present tomorrow
# doll_bed
Одеялко с сердечками. Всё, меня нет | A blanket with hearts. That's it, I'm gone
Я на минуточку… хр-р | Just for a minute… zzz
Кто съел мой сон? А, вот он | Who ate my dream? Oh, here it is
# doll_mirror
Мне идёт? Мне идёт! | Does it suit me? It suits me!
Зеркало, скажи… Молчит. Воспитанное | Mirror, mirror… Silent. How polite
Ещё одну шапочку, и готово | One more hat and I'm done
# doll_piano
Блям! Это была соната | Plonk! That was a sonata
Соседи хлопают. По стенке | The neighbors are clapping. On the wall
Я играю на слух. Слух убежал | I play by ear. The ear stepped out for a snack
# doll_horse
Но-о! В магазин и обратно! | Giddy-up! To the shop and back!
Мы уже в Африке? А сейчас? | Are we in Africa yet? How about now?
Она меня сама попросила | It was the horse's idea
# doll_stove
Суп из пуговиц почти готов | The button soup is nearly ready
Щепотка соли, щепотка блёсток | A pinch of salt, a pinch of glitter
Не подгорело, а загорело | It isn't burnt, it's tanned
# doll_table
Тортик! Я только понюхать. Ам! | Cake! I'll just have a sniff. Yum!
Кому чай? Чашка одна, зато дружная | Tea, anyone? There's one cup, but it's a friendly one
Это был мой кусочек. И этот. И тот | That was my slice. So was this. And that
# doll_sofa
Тут написано про нас. И нарисовано | This book is about us. With pictures
Диван занят. Я занята. Все заняты | The sofa is busy. I'm busy. Everyone is busy
Читаю с середины, чтобы не волноваться | I start in the middle so I don't worry
# doll_dance
Раз-два-три, ой, это была ваза | One-two-three, oops, that was a vase
Мои бумажные ножки! Они танцуют! | My paper feet! They're dancing!
Громче! Мышкам не слышно! | Louder! The mice can't hear!
# doll_telescope
Вижу большой глаз! А, это ты | I can see a giant eye! Oh, it's you
Одна звёздочка мне помахала | A little star waved at me
На Луне тоже горит свет | There's a light on in the Moon too
# doll_chest
Тут сокровища! И один носок | Treasure in here! And one sock
Карта, компас, печенье. Печенья уже нет | A map, a compass, a cookie. The cookie is gone
Кто тут? А, это моё отражение в ложке | Who's there? Oh, my reflection in a spoon
# dreamland_end
Сон досмотрен. Можно ещё чуть-чуть поспать | The dream is over. You can sleep just a little more
Облака растаяли, а под щекой снова подушка | The clouds have melted, and there's a pillow under your cheek again
# dreamland_wake
Проснулся! Сон подождёт до следующего раза | Awake! The dream will wait until next time
Глазки открылись, и облака остались там | Eyes open, and the clouds stayed behind
# dreamland_fall
Во сне не падают, а только вздрагивают | You don't fall in dreams, you just give a little jump
Облачко подхватило и вернуло обратно | A little cloud caught you and brought you back
# dreamland_sheep
Бе-е-боинг! | Baa-boing!
Овечка не против. Она для этого и облачная | The sheep doesn't mind. That's what being a cloud is for
Раз овечка, два овечка… считать некогда! | One sheep, two sheep… no time to count!
# mood_bored
Кто это тут так вздыхает? Есть идея: «%s»! | Who's sighing over here? I have an idea: "%s"!
Скучаешь? А вот это сегодня ещё не пробовали: «%s» | Bored? Here's something we could try: "%s"
Нос повис! Поднимаем. Предлагаю вот что: «%s» | Your nose is drooping! Up it goes. How about this: "%s"
# mood_sleepy
Зеваешь так, что я сама зеваю. Ааах. Пора на подушку | You're yawning so much I'm yawning too. Yaaawn. Time for the pillow
Глазки уже наполовину спят. Уложим вторую половину? | Your eyes are half asleep already. Shall we tuck in the other half?
# mood_hungry
Это гром или твой живот? Живот. Скорее кушать! | Was that thunder or your tummy? Tummy. Quick, eat something!
Кто-то у нас голодный! Загляни ко мне в лавку, там есть вкусное | Somebody's hungry! Have a look in my shop, there are yummy things
# mood_played
Щёки красные, глаза блестят! Вот это день! | Red cheeks, shining eyes! What a day!
Ты сейчас как лампочка, только смеёшься | You're like a little lamp right now, only giggling
# mood_rested
Кто это у нас такой выспавшийся? Прямо подпрыгивает! | Who slept so well? You're practically bouncing!
Доброе утро, ракета! Далеко не улетай | Good morning, rocket! Don't fly too far
# diary_gift
Держи дневничок! Там всё, что можно попробовать. И место для наклеек | Here's a diary! It has everything you can try. And room for stickers
Это тебе. Записывать не надо, он сам всё помнит | This is for you. No need to write, it remembers everything
# routine_breakfast
Завтрак несу! Никто никуда не убегает! | Breakfast is coming! Nobody run off!
Кто у нас ещё не завтракал? Стой, я тебя вижу! | Who hasn't had breakfast yet? Stop right there, I see you!
# routine_walk
Я гулять! Пойдёшь рядышком, покажу хорошее место | I'm off for a walk! Come along and I'll show you a nice spot
Погода просится на прогулку. Догоняй! | This weather is asking for a walk. Catch up!
# routine_together
Хорошо погуляли! И никто ни в кого не наступил | What a nice walk! And nobody stepped in anything
Вот такая у нас с тобой прогулка. Коротенькая, зато наша | That was our walk. A short one, but ours
# chore_tv
Пылинки долой! А теперь мультики. Садись поудобнее | Off with the dust! And now, cartoons. Get comfy
Я тебе мультик включила. Только не вплотную, глазкам далеко видно | I put a cartoon on for you. Not too close, or you'll get square eyes
Иди сюда, лама опять что-то натворила! | Come here, the llama is up to something again!
# chore_stove
Помешиваем, помешиваем… Не подглядывай, это сюрприз | Stir, stir, stir… No peeking, it's a surprise
Пахнет вкусно? Это я ещё сахар не положила | Smells good? I haven't even added the sugar yet
# chore_sink
Тарелочка, тарелочка, а где твой хвостик из каши? | Little plate, little plate, who got porridge behind your ears?
Смотри, какая пена! Борода! Я теперь Дед Мороз | Look at this foam! A beard! I'm Santa now
# chore_washer
Крутись, вертись, пижамка! Ой, тут чей-то носок. Один | Round and round, little pajamas! Oh, somebody's sock. Just one
Постоим посмотрим? Там лучше, чем в театре | Shall we stand and watch? It's better than the theater
# chore_ironing_board
Пш-ш-ш! Это не дракон, это утюг. Но он очень похож | Pssshhh! It's not a dragon, it's the iron. Very similar though
Уголок к уголочку. Одеялко будет тёплое-тёплое | Corner to corner. The blankie will be so, so warm
# chore_floor_lamp
Темнеет. Щёлк! Вот и наше маленькое солнышко | It's getting dark. Click! Here's our own little sun
# chore_cabinet
Протрём сердечки. Они от этого улыбаются | Let's dust the hearts. It makes them smile
# washer_sock
Стирка готова! Было два носочка, вышел один. Загадка | Laundry's done! Two socks went in, one came out. A mystery
Готово! Машинка очень старалась и просит погладить её по ушку | All done! The machine tried very hard and would like its ear stroked
# routine_dusk
Солнышко пошло спать. Ещё чуточку поиграем, и мы тоже | The sun is off to bed. A bit more play and so are we
Темнеет. Собирай игрушки, мишка уже зевает | It's getting dark. Gather your toys, teddy is already yawning
# habit_hide_classic
Так. Если бы я была маленькая и смешная, где бы я сидела? | Right. If I were small and funny, where would I sit?
# habit_hide_sunny
Ой, солнышко в глаза! Ничего не вижу. Совсем-совсем ничего | Oh, the sun is in my eyes! I can't see a thing. Not a thing
Наверное, в печке. Нет? Ну, я ещё долго искать буду, не спеши | Must be in the oven. No? Well, I'll be looking for ages, take your time
# habit_hide_sakura
Проверяю по порядку. Шорохи, хихиканье и торчащие пятки заносятся в протокол | Checking in order. Rustles, giggles and sticking-out heels go on record
# habit_hide_ginger
Четырнадцать, пятнад… Я НЕ подглядываю! У меня просто глаз сам открылся! | Fourteen, fift… I'm NOT peeking! My eye just opened by itself!
# habit_hide_chestnut
Тсс. Я просто послушаю. Ты дышишь очень уютно | Shh. I'll just listen. You breathe very cozily
# habit_hide_maid
Почтеннейшая публика! Сейчас я загляну сюда… и сюда… та-дам! Никого | Ladies and gentlemen! Now I shall look here… and here… ta-da! Nobody
# habit_hide_scholar
Вероятность, что ты в ближайшем сундуке, сорок процентов. Что ты смеёшься надо мной, сто | The chance you're in the nearest chest is forty percent. The chance you're laughing at me is a hundred
# habit_hide_moon
Девять… десять… хррр… | Nine… ten… zzz…
# habit_hide_honey
Ищу-ищу… Ой, жучок! Привет, жучок. Ты не видел малыша? | Seeking, seeking… Oh, a beetle! Hello, beetle. Have you seen a little one?
# habit_pillow_classic
Попала! Прости! Нет, не прости! Ещё! | Got you! Sorry! No, not sorry! Again!
# habit_pillow_sunny
Мимо! Ах, какая я неловкая. Твоя очередь, солнышко | Missed! Oh, how clumsy of me. Your turn, sunshine
# habit_pillow_sakura
Замах! Честно предупреждаю. Присесть ещё можно | Swinging! Fair warning. You may still duck
# habit_pillow_ginger
Это считается за два! Я сестра, мне виднее! | That one counts as two! I'm the sister, I know better!
# habit_pillow_ginger_sorry
Ладно-ладно, то очко я приписала. Забирай обратно, жулик честный! | Fine, fine, I made that point up. Take it back, you honest rascal!
# habit_pillow_chestnut
А я знала, что ты сюда. Ты перед ударом язычок высовываешь | I knew you'd go there. You stick your tongue out before you swing
# habit_pillow_maid
И-и-и поклон! Спасибо, спасибо! Цветы можно позже | A-a-and a bow! Thank you, thank you! Flowers later, please
# habit_pillow_scholar
Парабола! Я говорила, что она пригодится! | A parabola! I said it would come in handy!
# habit_pillow_moon
Ой. Я обняла подушку и чуть не… ааах… уснула | Oh. I hugged the pillow and almost… yaaawn… fell asleep
# habit_pillow_honey
Ахаха! Щекотно! Подожди, я не могу, у меня перо в носу! | Ahaha! That tickles! Wait, I can't, there's a feather up my nose!
# whale_ride
Кит качнул хвостом. Держись за облачко! | The whale swished his tail. Hold on to the fluff!
Кит тихонько запел. Кажется, он рад тебе | The whale started humming. I think he's happy to see you
Он тёплый и пахнет ванилью | He's warm and smells of vanilla
# dream_toys_all
Все пятнадцать! Полочка светится сама. И три звёздочки в придачу | All fifteen! The shelf is glowing by itself. And three stars on top
# dreamland_all
Все пять сундучков! А в последнем спала звёздочка | All five chests! And a little star was sleeping in the last one
# nanny_fort
Ого, крепость! А пароль какой? «Печенье»? Пустите! | Wow, a fort! What's the password? "Cookie"? Let me in!
Какие стены! Я только спросить: взрослым с какао можно? | What walls! I just wanted to ask: are grown-ups with cocoa allowed?
# nanny_pillow_start
Ах так? Подушкой? Меня? Ну держись! | Oh, is that so? A pillow? At me? Brace yourself!
Вызов принят! Уговор: до пяти, и потом перья собираем вместе | Challenge accepted! The deal: first to five, then we pick up the feathers together
# nanny_pillow_stranger
Ой! Мы ещё даже не познакомились, а уже перья | Oh! We've hardly met, and there are feathers already
Давай сначала подружимся, потом подерёмся. Подушками | Let's be friends first and fight later. With pillows
# nanny_pillow_dodge
Мимо! Я гибкая! | Missed! I'm bendy!
Уклонилась! Видел? Видел?! | Dodged it! Did you see? Did you?!
# nanny_pillow_ouch
Ай! Перо в носу! Апчхи! | Ow! A feather up my nose! Achoo!
Ха-ха! Прямо в чепчик! | Ha-ha! Right in the cap!
Ух! Меткий какой! | Oof! What an aim!
# nanny_pillow_hit
Бонк! Это за манную кашу! | Bonk! That's for the semolina!
Попалась птичка! То есть попался | Got you, little bird!
# nanny_pillow_won
Сдаюсь, сдаюсь! Победитель строит крепость, вот тебе подушки! | I give up, I give up! The winner builds the fort, here are some cushions!
Всё, я разбита! Мягко, но полностью. Держи трофей! | I'm defeated! Softly but completely. Take your trophy!
# nanny_pillow_lost
Победа фартука! А тебе печенье, за храбрость | Victory for the apron! And a cookie for you, for bravery
Пять! Не дуйся, вот печенье. Завтра реванш? | Five! No sulking, here's a cookie. Rematch tomorrow?
# nanny_pillow_off
Перемирие! Перья ещё не осели, а мы уже устали | Truce! The feathers haven't settled and we're tired already
# keter_pillow
Котёнок, однажды я уронила подушку. Получилось небо. Давай не будем рисковать | Kitten, I dropped a pillow once. It became the sky. Let's not risk it
Меня нельзя застать врасплох. Но подушка удачная, оставь себе | I can't be caught off guard. A fine pillow, though. Keep it
# keter_cheer
Продолжай, котёнок. Вселенная для этого и строилась | Carry on, kitten. This is what the universe was built for
Радость не сохраняется по закону. Её всякий раз становится больше | Joy obeys no conservation law. There is more of it every time
# nanny_swing_come
Качели! Держись крепче, сейчас раскачаю! | The swing! Hold tight, I'll give you a push!
Чур, я толкаю! Уииии! | Let me push! Wheeee!
# nanny_swing_bye
Уф! Накачались. Я тоже хочу, но я на работе | Phew! That was a good swing. I want a go too, but I'm working
# swing_start
Держись за верёвочки! Прыжок жми, когда качели сзади | Hold on to the ropes! Press jump when the swing is at the back
# swing_sky
Выше деревьев! Почти до облаков! | Higher than the trees! Almost to the clouds!
# slide_down
Вжу-у-ух! Ещё раз! | Whooosh! Again!
Приехали! Попа тёплая, волосы дыбом | We've arrived! Warm bottom, hair on end
# slide_blocked
Внизу кто-то загородил спуск. Нужно два свободных блока спереди и место над головой | Something is blocking the way down. You need two free blocks in front and room overhead
# sand_cake
Куличик готов! Шлёп по донышку, и стоит | One sand cake, ready! A pat on the bottom and there it stands
Башенка! С флажком. Внутри живёт муравей | A tower! With a flag. An ant lives inside
# sand_four
Четыре куличика! Пекарня открыта, заходите | Four sand cakes! The bakery is open, come in
# sand_boom
Бух! Было четыре куличика, стала пустыня | Boom! Four sand cakes one minute, a desert the next
# put_on
Шурх-шурх. Сидит отлично! | Crinkle, crinkle. A perfect fit!
Мягко и удобно! | Soft and comfy!
Готово, можно в путь! | All set, off we go!
Как облачко! | Like a little cloud!
Липучки застёгнуты, приключения ждут! | Tapes fastened, adventure awaits!
# changed
Свежий и сухой, совсем другое дело! | Fresh and dry, much better!
Как заново на свет! | Good as new!
Чисто, сухо, уютно! | Clean, dry and cozy!
Ух, так гораздо лучше! | Phew, that's a lot better!
# used
Ой… Полоска потускнела! | Oops… The stripe has faded!
Кажется, пора менять подгузник | Looks like it's time for a change
Упс, кто-то увлёкся приключениями | Oops, someone got carried away adventuring
Стало как-то тепло… | It suddenly feels warm…
Подгузник сделал своё дело | The diaper did its job
Хм, а минуту назад было сухо | Hm, it was dry a minute ago
# wet_more
Пш-ш… Полоска опять сменила цвет | Psst… The stripe changed color again
Ещё чуть-чуть. Подгузник стал пухлее | A little more. The diaper got puffier
Ой, опять! Это всё компотик | Oops, again! Blame the juice
Кажется, походка стала вперевалочку | The walk seems to be turning into a waddle
Хлюп. Никто не слышал? Никто не слышал | Squelch. Nobody heard? Nobody heard
# art_done
Готово! Теперь это модный показ | Done! Now it's a fashion show
Шедевр! Осталось его надеть | A masterpiece! Now to put it on
Мелки гордятся. Подгузник краснеет | The crayons are proud. The diaper is blushing
# swaddle_on
Рулетик готов! Пробел: прыг, вперёд: ползком, быстро жми Shift: выпутаться | Roll-up ready! Jump to hop, forward to crawl, tap sneak fast to wriggle out
Раз, два, и ты кокон! Захочешь обратно, быстро жми Shift | One, two, and you're a cocoon! Tap sneak fast if you want out
Тепло, мягко, и ручки спрятались. Пробел: прыг! | Warm, soft, and your hands are hiding. Jump to hop!
# swaddle_bow
Бантик! Теперь подарок готов | A bow! Now the present is ready
И бантик сверху. Красота | And a bow on top. Beautiful
# swaddle_hands
Ручки внутри! Быстро жми Shift, чтобы выпутаться | Your hands are inside! Tap sneak fast to wriggle out
Чем бы взять? Ручки-то спелёнуты. Быстро жми Shift | Take it with what? Your hands are bundled up. Tap sneak fast
# swaddle_lie
Лежим, как куколка! Быстро жми Shift: выпутаться | Lying down like a little cocoon! Tap sneak fast to wriggle out
Рулетик уложен. Небо сверху, матрасик снизу. Быстро жми Shift: выпутаться | Roll-up in place. Sky above, mattress below. Tap sneak fast to wriggle out
# swaddle_off
Та-дам! Из кокона вышла бабочка. Ну, почти | Ta-da! A butterfly came out of the cocoon. Well, almost
Выпутался! Ручки нашлись | Untangled! The hands have been found
Фух, на волю! | Phew, free!
# swaddle_burst
Пелёнка сама распахнулась! | The swaddle flew open by itself!
Пуф! И ты уже на свободе | Poof! And you're free already
# carry_hint
На ручках! ПКМ: сказать няне, быстро жми Shift: выпутаться | In her arms! Right-click: talk to the nanny, tap sneak fast: wriggle out
# nanny_carry_out
Ой, куколка вылупилась! Бабочка, ты куда? | Oh, the cocoon has hatched! Butterfly, where are you off to?
Вот это силища у моего рулетика! | My roll-up is so strong!
# nanny_carry_adjust
Уголок выбился. Поправим… вот так | A corner came loose. Let me fix it… there
Ножкам не дует? Подоткну | No draft on your feet? Let me tuck you in
Бантик на бок съехал. Ай-ай-ай, бантик | The bow slipped sideways. Naughty bow
# nanny_carry_walk
Пойдём посмотрим, что там за углом | Let's go and see what's round the corner
Смотри вверх: это небо. Его сегодня много | Look up: that's the sky. There's a lot of it today
Видишь меня снизу? Нос не слишком большой? | Can you see me from down there? My nose isn't too big, is it?
# nanny_carry_work
Одной рукой держу, другой дела делаю. Опыт! | One hand holds you, the other does the chores. Experience!
Следи, чтобы я ничего не забыла | You make sure I don't forget anything
Помощник, не вертись! Хотя вертись, это смешно | Helper, stop wriggling! Actually, do wriggle, it's funny
# nanny_carry_pacifier
А вот и соска. Ам! | And here's the pacifier. Nom!
Открой ротик… Ам! Вот теперь полный порядок | Open wide… Nom! Now everything is in order
# nanny_carry_rock
Кто это у нас ещё не спит? Сейчас покачаю | Who's still awake here? Let me rock you a little
Тш-ш-ш… Качаем рулетик, качаем… | Shhh… Rocking the roll-up, rocking…
# nanny_carry_woke
С добрым утречком! А я тебя и не роняла. Ни разу | Good morning! And I didn't drop you. Not even once
Проснулась куколка! Поношу ещё | The little cocoon is awake! I'll carry you some more
# nanny_carry_laid
Вот так, на мягонькое. Соска на месте, бантик на месте | There, somewhere soft. Pacifier in place, bow in place
Положила, как хрустальную вазу. Отдыхай, рулетик | I've put you down like a crystal vase. Rest, my roll-up
# nanny_carry_down
Приземлились! Стой ровненько, рулетик | We've landed! Stand up straight, roll-up
Ставлю на ножки. Они там внутри, я проверяла | Down on your feet. They're in there, I've counted
# nanny_carry_busy
Тш-ш, у меня ручки заняты: там рулетик! | Shh, my hands are full: I've got a roll-up here!
# swaddle_not_now
Не сейчас! Сначала туда, где сухо и ровно | Not now! Find somewhere dry and flat first
# swaddle_ten
Десять прыжков! Гусеничка, ты точно не зайчик? | Ten hops! Caterpillar, are you sure you're not a bunny?
Прыг номер десять! Кузнечики записывают | Hop number ten! The grasshoppers are taking notes
# reminder
Пора бы переодеться | Time to change soon
Подгузник потяжелел, не забудь про чистый | The diaper is getting heavy, remember a clean one
Полоска уже давно не жёлтая | The stripe hasn't been yellow for a while
Где-то была пачка чистых… | There was a pack of clean ones somewhere…
# soggy
Мокро и неуютно! | Soggy and uncomfortable!
Бр-р, хлюпает на каждом шагу! | Brr, it squelches with every step!
Всё, терпеть больше нельзя, нужен чистый! | That's it, a clean one is needed!
Так далеко не убежишь… | You won't run far like this…
# pacifier_in
Чмок! | Mwah!
Чмок-чмок… Спокойно | Suck, suck… So calm
Мир стал чуточку добрее | The world feels a bit kinder
Мм, уютно! | Mm, cozy!
Никакие криперы не страшны | No creeper is scary now
# teddy
Обнимашки! | Hugs!
Мишка мягкий, как облако | The bear is soft as a cloud
Кажется, мишка улыбнулся | The bear seems to have smiled
Мишка никому не расскажет твои секреты | The bear will keep all your secrets
С таким другом не страшен даже рёв вардена | With a friend like this, even a warden's roar isn't scary
Пи-ип! | Squeak!
# drink
Тёплое молочко… Глазки слипаются | Warm milk… Eyes are getting heavy
Ммм, вкусно! И немного сонно | Mmm, tasty! And a little sleepy
Буль-буль… Зевок! | Glug, glug… Yawn!
До последней капельки! | To the very last drop!
# bed
Подушка мягкая, а сон не идёт… | The pillow is soft, but sleep won't come…
Устраиваешься поудобнее | Getting comfortable
Глаза закрыты. Почти. | Eyes closed. Almost.
Был длинный день… | It was a long day…
# bed_pacifier
Чмок-чмок… Как спокойно | Suck, suck… So peaceful
С соской засыпается легче | Falling asleep is easier with a pacifier
Одеяло, соска, тишина | Blanket, pacifier, silence
Глаза закрываются сами | Eyes are closing by themselves
# bed_wet
Мокро… Так не уснуть | Soggy… Hard to sleep like this
Надо было переодеться перед сном | Should have changed before bed
Хлюп. Неуютно… | Squelch. Uncomfortable…
Простыня холодная и липкая | The sheet is cold and clammy
# toss
Перевернёшься на другой бок… | Turning over to the other side…
Подушка слишком тёплая | The pillow is too warm
Одеяло опять сбилось | The blanket slipped again
А дверь точно закрыта? | Is the door really closed?
Где-то стонет зомби… | A zombie groans somewhere…
# toss_wet
Мокро! Никак не улечься | Soggy! Can't get comfortable
Хлюп… Другой бок не лучше | Squelch… The other side is no better
Сон убегает от сырости | Soggy and sleepy don't mix
Может, встать и переодеться? | Maybe get up and change?
# dream
Приснилось облако, на котором можно скакать, как на слизи | You dreamed of a cloud as bouncy as slime
Приснился крипер, который дарил цветы | You dreamed of a creeper handing out flowers
Приснился дом из печенья. Жаль, что только приснился | You dreamed of a house made of cookies. If only it were real
Приснилось, что дракон Края боится щекотки | You dreamed that the Ender Dragon is ticklish
Приснились овечки. Все сразу. И все просили их не считать | You dreamed of sheep. All of them. They asked not to be counted
Приснилось плавание с аксолотлями в молочной реке | You dreamed of swimming with axolotls in a river of milk
Приснилась деревня, где у каждого жителя был свой кот | You dreamed of a village where every villager had a cat
Приснилось, что ты летаешь без элитр | You dreamed of flying without an elytra
# nanny_first
Здравствуй! Я %s, я няня в этой деревушке | Hello! I'm %s, I'm the nanny in this little village
Фух, догнала! Здравствуй, я %s, я няня в этой деревушке. А тебя как звать, быстроножка? | Phew, caught you! Hello, I'm %s, I'm the nanny in this little village. And who are you, speedy?
Здравствуй-здравствуй! Я %s, няня в этой деревушке. Ну-ка, дай на тебя посмотреть! | Hello, hello! I'm %s, the nanny in this little village. Now, let me have a look at you!
# nanny_week
Ну наконец-то, я уже начала волноваться! | Finally, I was starting to worry!
# nanny_day
Давно не виделись! | Long time no see!
Давно не виделись! Рассказывай, где пропадаешь | Long time no see! Tell me where you've been
О, какие люди! Давно не заглядывали | Oh, look who's here! It's been a while
# nanny_hello
Привет! Хороший сегодня день | Hello! Nice day today
Здравствуй! Как дорога? | Hello! How was the road?
О, привет-привет! | Oh, hi there!
Рада видеть! | Glad to see you!
Доброго денёчка! | Good day to you!
# nanny_hello_friend
Друг мой, заходи! | My friend, come in!
Привет, дружок! Я как раз о тебе вспоминала | Hello, friend! I was just thinking of you
О, хорошие люди пожаловали! Как дела? | Oh, good company! How are you?
# nanny_hello_best
А вот и мой лучший друг! | Here's my best friend!
С тобой в деревне сразу веселее! | The village is always more fun with you around!
Ура, лучший друг пришёл! Садись, рассказывай | Hooray, my best friend is here! Sit down, tell me everything
# nanny_bottle
Держи бутылочку молока в дорогу! | Here's a bottle of milk for the road!
Сегодня молоко особенно вкусное, угощайся! | The milk is especially good today, help yourself!
Это тебе, свежее молочко. Завтра будет ещё | This is for you, fresh milk. There'll be more tomorrow
# nanny_weather_day
Солнышко какое! Самое время погулять | Such sunshine! Perfect time for a walk
В такую погоду пчёлы особенно трудятся | Bees work extra hard in this weather
Тепло и ясно. Бельё за час высохнет! | Warm and clear. The laundry will dry in an hour!
# nanny_weather_night
Уже темно. Держись поближе к фонарям | It's dark already. Stay close to the lanterns
Смотри, какие сегодня звёзды! | Look at the stars tonight!
Поздно уже, скоро спать | It's late, almost bedtime
# nanny_weather_rain
Люблю, как дождь стучит по крыше | I love the sound of rain on the roof
Дождик! Огород сам польётся | Rain! The garden waters itself
Не промокни! Хотя рыбалка сейчас отличная | Don't get wet! Though fishing is great right now
# nanny_weather_thunder
Ух, как гремит! Не стой под деревьями | Whoa, that thunder! Don't stand under trees
Гроза! Лучше переждать под крышей | A storm! Better wait it out under a roof
# nanny_gift
У меня для тебя кое-что есть. Просто так, по дружбе! | I have something for you. No reason, just because we're friends!
Держи подарочек! Увидела и сразу о тебе подумала | Here's a little gift! I saw it and thought of you
С друзьями надо делиться. Это тебе! | Friends share things. This is for you!
# nanny_shop
Смотри, какие сегодня цвета привезли! | Look at the colors that came in today!
Выбирай, всё мягкое и новое | Take your pick, everything is soft and new
Шерсть и бумагу тоже беру, не стесняйся | I take wool and paper too, don't be shy
# nanny_snack
На голодный желудок далеко не уйдёшь. Держи хлеб! | You won't get far on an empty stomach. Have some bread!
Живот урчит на всю деревню! Угощайся | The whole village can hear that stomach! Help yourself
Свежий хлеб, сегодня пекла. Бери! | Fresh bread, baked today. Take it!
# nanny_creeper
Ой! Крипер рядом, берегись! | Oh! There's a creeper nearby, watch out!
Слышишь шипение? Отойди скорее! | Do you hear hissing? Step away, quick!
Там что-то зелёное, и это не кактус! | There's something green over there, and it's not a cactus!
# nanny_refill
Готово, полная до краёв! | Done, full to the brim!
Раз, два — и снова с молоком! | One, two, and it's full of milk again!
Держи, ещё тёплое | Here you go, still warm
# nanny_flower
Какая прелесть! Пойдём погуляем вместе! | How lovely! Let's take a walk together!
Мне? Спасибо! Составлю тебе компанию | For me? Thank you! I'll keep you company
Мой любимый! Ну, куда идём? | My favorite! So, where are we going?
# nanny_forgive
Ладно, мир! Больше так не делай. А цветок чудесный | All right, peace! Don't do it again. The flower is lovely
Извинения приняты. Пойдём прогуляемся | Apology accepted. Let's go for a walk
# nanny_treat
Ммм, моё любимое! Спасибо! | Mmm, my favorite! Thank you!
Какая вкуснота! Сами пекли? | How delicious! Homemade?
Ой, как мило! С молоком будет объедение | Oh, how sweet! It'll be a treat with milk
# nanny_hurt
Ай! Больно же! | Ow! That hurts!
Эй! Так с друзьями не поступают! | Hey! That's no way to treat friends!
Ой! Не буду сегодня с тобой разговаривать | Ouch! I'm not talking to you today
# nanny_offended
Я обижена. Приходи завтра | I'm upset. Come back tomorrow
Хм! Сегодня не разговариваем | Hmph! No talking today
Мне до сих пор больно… Может, цветок поможет? | It still hurts… Maybe a flower would help?
# nanny_bye
Пока-пока! | Bye-bye!
До встречи! | See you!
Счастливого пути! | Safe travels!
# nanny_bye_friend
До встречи, друг! Береги себя | See you, friend! Take care
Буду ждать в гости! Дорога пусть будет лёгкой | I'll be waiting for your visit! Have an easy road
Уже скучаю! Возвращайся скорее | I miss you already! Come back soon
# teddy_bed
Мишка под боком, одеяло до носа | Teddy at your side, blanket up to your nose
Пожмакаешь мишку, и веки тяжелеют | One squeeze, and your eyelids grow heavy
Мишка тоже зевнул | The teddy yawned too
Пи-ип… Сонно и спокойно | Squeak… Sleepy and calm
# stumble
Ой! Ножки заплетаются | Oops! Feet are getting tangled
Чуть не клюнуло носом… | Almost nodded off…
Зе-е-евок… Куда шли-то? | Yaaawn… Where were we going?
Земля сегодня какая-то кривая | The ground is a bit crooked today
# fall
Бух! Мягко, но спать лучше в кровати | Thump! Soft, but a bed is better for sleeping
Плюх! Только на секундочку прилечь… Нет, встаём! | Plop! Just lying down for a second… No, up we get!
Шлёп! Травка мягкая, но это не подушка | Flop! The grass is soft, but it's no pillow
# nanny_temper_playful
Весёлой? Хи-хи, это я умею лучше всего! | Playful? Hee-hee, that's what I do best!
Тогда держись: шутки пошли! | Then brace yourself: here come the jokes!
# nanny_temper_talkative
Поболтать? Да хоть до самого утра! | Chat? Until the morning, if you like!
Ой, как хорошо! Мне столько надо рассказать | Oh, wonderful! I have so much to tell
# nanny_temper_caring
Договорились. Буду следить, чтобы никто не ходил голодным | Deal. I'll make sure nobody goes hungry
Тогда шапку надень. Шучу! Почти | Then put your hat on. Kidding! Mostly
# nanny_temper_bold
Хм! Наконец-то кто-то оценил мой стиль | Hmph! Finally someone appreciates my style
Да будет пафос! Фартук, ты слышал? | Let there be drama! Apron, did you hear?
# nanny_guard_near
Постой-ка, мне нужно кое с чем разобраться | Hold on, I need to take care of something
Минуточку. Тут кто-то забыл о вежливости | One moment. Someone here forgot their manners
Отойди на шажок. Сейчас будет красиво | Take a step back. This will be pretty
# nanny_guard_friend
Солнышко, постой смирно минуточку, сейчас разберусь | Sunshine, stand still for a minute, I'll handle this
Солнышко, постой! Мне нужно кое с чем разобраться | Sunshine, wait! I need to take care of something
Моих друзей не трогают. Закрой глазки, я быстро | Nobody touches my friends. Close your eyes, I'll be quick
# nanny_guard_far
Так… Надо разобраться с плохишами | Right… Time to deal with the bad guys
Никто не смотрит? Тогда можно и покрасоваться | Nobody watching? Then I can show off a little
Ветер стих. Значит, пора | The wind has died down. So it is time
Опять нарушают тихий час! | Breaking quiet time again!
# nanny_guard_shy
Простите, я буквально на секундочку | Excuse me, this will only take a second
Ох, только бельё развесила… | Oh, I had just hung up the laundry…
# nanny_guard_done
Не обращай внимания | Pay it no mind
Всё, можно идти дальше. Ты ничего не видел | Done, you can move along. You saw nothing
Просто пыль смахнула | Just dusting
# nanny_tease
Не обращай внимания! Я всё-таки крёстная. И чуть-чуть ангел | Pay it no mind! I am a godmother, after all. And a tiny bit of an angel
Что нужно ангелу? Немножко доброты, немножко милоты и быть круче тебя, малыш | What does an angel need? A little kindness, a little cuteness, and to be cooler than you, kiddo
Да-да-да, я круче тебя. Не стесняйся, это не лечится | Yes, yes, yes, I'm cooler than you. Don't be shy, there's no cure
Хм! Я просто немножко управляю реальностью и материей. Для крутости | Hmph! I just bend reality and matter a little. For style
После всех пелёнок, сосок и стирки девушка может позволить себе что-то крутое? | After all those diapers, pacifiers and laundry, may a girl treat herself to something cool?
Н-не подумай, что я ради тебя старалась! Просто мимо проходила. Вооружённая | D-don't think I did it for you! I was just passing by. Armed
Крёстная защищает всех вокруг. А тебя особенно… То есть, хм, забудь! | A godmother protects everyone around. And especially you… I mean, hmph, forget it!
# nanny_else
Конечно! Что тебе хочется? | Of course! What would you like?
Слушаю внимательно | I'm all ears
Ну-ка, что ещё? | Well now, what else?
# nanny_t_ok
Вот и славно! | Lovely!
Договорились | It's a deal
Угу! | Mm-hm!
# nanny_t_gift
Ой, это мне? Спасибо! | Oh, for me? Thank you!
Как приятно! Сохраню на память | How kind! I'll keep it
# nanny_t_milk
Дай мне пустую бутылочку, и я налью молока | Give me an empty bottle and I'll fill it with milk
Молоко есть, а бутылочки у тебя не вижу | I have milk, but I don't see a bottle
# nanny_t_follow_no
Мы ещё мало знакомы. Давай сначала поболтаем? | We hardly know each other yet. Shall we chat first?
Пока не могу, дела. Подружимся — пойду хоть в Незер! | Not now, I'm busy. Once we're friends, I'll even go to the Nether!
# nanny_t_stay
Хорошо, побуду здесь | All right, I'll stay here
Ладно, жду тебя | Okay, I'll wait for you
# nanny_t_how
Отлично! Пирог не сгорел, а это уже победа | Great! The pie didn't burn, and that's a win
Хорошо! А с тобой ещё лучше | Good! And even better with you here
Немножко устала, но улыбаюсь. А у тебя? | A little tired, but smiling. And you?
# nanny_t_sorry
Да я и не сержусь! | I'm not even angry!
Всё хорошо, правда | It's all right, really
# nanny_t_sorry_angry
Хм… Почти простила. С цветком было бы быстрее | Hmm… Almost forgiven. A flower would speed things up
Слова — это хорошо, а цветок лучше | Words are good, but a flower is better
# nanny_t_unknown
Прости, солнышко, я не поняла вопроса. Скажешь по-другому? | Sorry, sunshine, I didn't understand the question. Could you put it differently?
Хм… Честно? Не поняла. Попробуй другими словами | Hmm… Honestly? I didn't get that. Try other words
Ой, вот этого я не знаю. И врать не буду! | Oh, that I don't know. And I won't make things up!
Повтори, пожалуйста, попроще. У меня два диплома, а этого не проходили | Say it more simply, please. I have two degrees, and we never covered that
# keter_unknown
Я не поняла тебя, дитя. Скажи иначе | I did not understand you, child. Say it another way
Этого вопроса я не поняла. Даже вечность не всему учит | I did not understand that question. Even eternity does not teach everything
# nanny_t_secret
О-о, это разговор для близких друзей. Подружимся покрепче, расскажу! | Ooh, that's a talk for close friends. Once we know each other better, I'll tell you!
Хм, рановато! Давай сначала познакомимся получше | Hmm, too early! Let's get to know each other first
# nanny_t_follow
Идём! Буду рядом, пока не скажешь подождать | Let's go! I'll stay with you until you tell me to wait
Веди! Я не отстану, хоть на край света | Lead the way! I'll keep up, even to the end of the world
С удовольствием прогуляюсь! Надоем, скажи «подожди здесь» | I'd love a walk! If you get tired of me, just say "wait here"
# nanny_cry
Кия! Ой, это я для бодрости | Kiya! Oh, that's just to cheer myself up
Иииия! Простите, вырвалось | Hiyaaa! Pardon me, it slipped out
Хааа! Кто не спрятался, я не виновата | Haaa! Ready or not, here I come
# nanny_boss_dragon
Ах, дракон! Младшая аркана. Прекрасное создание, но немного испорченное. Зайка, стой позади и, пожалуйста, не испачкай памперс! Я немного занята, но очень расстроюсь, если ты будешь долго в мокром… | Ah, a dragon! A minor arcana. A beautiful creature, just a little spoiled. Bunny, stay behind me, and please keep that diaper clean! I'm a bit busy, but I'll be very upset if you stay in a wet one for long…
Какие крылышки! Какие манеры… Зайка, за спину. Крёстная поговорит с большой ящеркой | What wings! What manners… Bunny, behind me. Godmother will have a word with the big lizard
# nanny_boss_warden
Тсс. Это Варден. Он не злой, его разбудили. Стой тихо, зайка, сейчас уложу обратно | Shh. That's a Warden. He isn't mean, someone woke him. Stand still, bunny, I'll put him back to bed
Кто тут топал в тихий час? Ах, это вы, сударь. Зайка, встань позади | Who's been stomping during quiet time? Ah, it's you, sir. Bunny, stand behind me
# nanny_boss_wither
Три головы и ни в одной нет воспитания! Зайка, за меня. И шапку надень, сквозит | Three heads, and no manners in any of them! Bunny, behind me. And put your hat on, there's a draft
Иссушитель. Младшая аркана, старшие замашки. Постой позади, солнышко, я быстро | A Wither. A minor arcana with major airs. Stay behind me, sunshine, I'll be quick
# nanny_boss_guardian
Страж моря! Глаз один, а смотрит так, будто я ему должна. Зайка, держись позади | A guardian of the sea! One eye, and it stares as if I owe it money. Bunny, stay behind me
Ой, какая колючая рыбка. Стой за мной, солнышко, и не мочи ножки | Oh, what a prickly fish. Stay behind me, sunshine, and keep your feet dry
# nanny_boss_mobzilla
Мобзилаа!? Хммм… какая силааа… Коть, за спинку | Mobzillaaa!? Hmmm… such powerrr… Kitten, behind my back
Мобзилла! Большая девочка, а ножками топает, как в ясельках. Коть, за спинку, держись за бантик | Mobzilla! Such a big girl, and she stomps like a toddler. Kitten, behind me, hold on to my bow
# nanny_boss_brother
Привет, братик! Ого, рожки-то как подросли. А к маленьким приставать мы не договаривались. Зайка, за спинку | Hi, little brother! My, how those horns have grown. But picking on little ones was never part of the deal. Bunny, behind me
Братик… Опять хлопаешь дверью Преисподней? Сейчас поговорим по-семейному. Коть, за спинку | Brother… Slamming the gates of the Underworld again? Time for a family talk. Kitten, behind me
Привет, братик %s! На семейный ужин не пришёл, а сюда пришёл. Солнышко, постой за мной | Hi, brother %s! You skipped the family dinner but came here. Sunshine, stay behind me
# nanny_boss_sister
Привет, сестричка! Шикарный маникюр. Когти убрала, это мой малыш. Зайка, за спинку | Hi, sister! Gorgeous manicure. Claws off, this one is my baby. Bunny, behind me
Сестричка, ты бы хоть кофточку накинула, холодно же! И давай без фокусов при ребёнке. Коть, за спинку | Sister, put a cardigan on, it's freezing! And no tricks in front of the child. Kitten, behind me
# nanny_boss_angel
Привет, братик! Крылышки начистил, а манеры забыл на облаке? Зайка, за спинку. Мы тут по-семейному | Hi, little brother! Wings all polished, and the manners left up on a cloud? Bunny, behind me. This is a family matter
Братик, с неба, а дерёшься, как в песочнице. Перья сложи. Солнышко, постой за мной | Brother, straight from the sky and fighting like it's a sandbox. Fold those feathers. Sunshine, stay behind me
# nanny_boss_angel_sister
Привет, сестричка! Нимб поправь, набекрень. А малыша не трогай, он мой. Зайка, за спинку | Hi, sister! Fix your halo, it's crooked. And don't touch the little one, that's my baby. Bunny, behind me
Сестричка, мы же одно облако делили! А ты на маленьких с мечом. Коть, за спинку, сейчас помиримся | Sister, we used to share one cloud! And here you are, with a sword against little ones. Kitten, behind me, we'll make up in a moment
# nanny_boss_arcana_brother
О, старшая аркана! Привет, братик %s. Колода по тебе скучает, а ты тут маленьких пугаешь. Зайка, за спинку | Oh, a major arcana! Hi, brother %s. The deck misses you, and you are here scaring little ones. Bunny, behind me
Братик, старшая аркана, а ведёшь себя как младшая. Коть, постой за мной, сейчас я его перетасую | Brother, a major arcana, and you behave like a minor one. Kitten, stay behind me while I reshuffle him
# nanny_boss_arcana_sister
О, старшая аркана! Привет, сестричка %s. Ты сегодня какая-то перевёрнутая. Зайка, за спинку | Oh, a major arcana! Hi, sister %s. You seem a bit reversed today. Bunny, behind me
Сестричка, старшая аркана, а капризничаешь, будто не выспалась. Коть, постой за мной, сейчас уложу | Sister, a major arcana, and fussing like you missed your nap. Kitten, stay behind me while I tuck her in
# nanny_boss_fallen
Привет, братик… Крылышки помял, на звонки не отвечаешь, папа волнуется. А теперь ещё и к маленьким пристаёшь? Зайка, за спинку | Hi, brother… Wings all crumpled, not answering calls, Dad is worried. And now you're picking on little ones? Bunny, behind me
Братик %s! Упал, коленку ушиб и на всех теперь дуешься? Иди сюда, поговорим. Коть, постой за мной | Brother %s! You fell, scraped your knee, and now you sulk at everyone? Come here, let's talk. Kitten, stay behind me
# nanny_boss_fallen_sister
Привет, сестричка… Пёрышки растрепались, и домой не заходишь. А малыша не трогай. Зайка, за спинку | Hi, sister… Your feathers are all ruffled and you never drop by. But leave the little one alone. Bunny, behind me
Сестричка %s! Чёрный тебе идёт, а вот хулиганить нет. Коть, постой за мной | Sister %s! Black suits you, but bullying doesn't. Kitten, stay behind me
# nanny_bye_brother
Всё, братик, возвращайся в угол. И подумай там о своём поведении | That's it, brother, back to your corner. And think about how you behaved
В угол, братик. Да, в тот самый, где Люци. Подвинется | To the corner, brother. Yes, the one with Luci. He'll scoot over
# nanny_bye_sister
Возвращайся в угол, сестричка. Кофточку возьми, там дует | Back to your corner, sister. Take a cardigan, it's drafty there
Всё, сестричка, в угол. Носиком к стеночке, хвостик не поджимать | That's it, sister, to the corner. Nose to the wall, and no tucking that tail
# nanny_bye_angel
Возвращайся на работку, братик. И обеденный перерыв не прогуливай | Back to work, brother. And don't skip your lunch break
Всё, братик, на работку! Папе привет, крылышки почисти | Off to work, brother! Say hi to Dad, and brush those wings
# nanny_bye_angel_sister
Возвращайся на работку, сестричка! В выходные жду на чай | Back to work, sister! I'm expecting you for tea at the weekend
Лети на работку, сестричка. Нимб поправила? Вот теперь красавица | Off to work you fly, sister. Halo straight? There, now you're lovely
# nanny_bye_fallen
Иди домой, братик. Сначала в угол, потом к папе, он давно простил | Go home, brother. The corner first, then Dad, he forgave you long ago
Полежи, братик, отдохни. Коленку я подула. До угла сам дойдёшь? | Lie down, brother, have a rest. I blew on your knee. Can you make it to the corner yourself?
# nanny_bye_fallen_sister
Иди домой, сестричка. Постоишь в углу минутку, и будем пить какао | Go home, sister. One minute in the corner, and then we'll have cocoa
Всё, сестричка, не дуйся. В угол, а потом пёрышки расчешем | There, sister, don't sulk. The corner first, then we'll comb those feathers
# nanny_bye_arcana_brother
Возвращайся в колоду, братик. И не подглядывай, кто выпадет следующим | Back into the deck, brother. And no peeking at who comes next
# nanny_bye_arcana_sister
Возвращайся в колоду, сестричка. Картинкой вверх, пожалуйста | Back into the deck, sister. Face up, please
# nanny_bye_weeping
Ну вот, больше не плачем. Коть, можешь моргать | There, no more crying. Kitten, you may blink now
# mods_kin_brother
Ой, привет, братик! Ты сегодня тихий, молодец. Коть, не бойся, это родня, он рогатый, но воспитанный | Oh, hi, brother! So quiet today, well done. Kitten, don't be scared, he's family. Horned, but well-mannered
# mods_kin_sister
Привет, сестричка! Малыша не щекотать, он только поел. Коть, помаши, это моя родня | Hi, sister! No tickling the little one, they've just eaten. Kitten, wave, she's family
# mods_kin_angel
Привет, братик! У тебя обед или ты опять прогуливаешь? Коть, помаши, это мой братик с неба | Hi, brother! Is it your lunch break or are you skipping work again? Kitten, wave, that's my brother from the sky
# mods_kin_angel_sister
Сестричка, привет! Какие крылышки, новые? Коть, помаши, это моя сестричка | Sister, hi! What lovely wings, are they new? Kitten, wave, that's my sister
# mods_kin_fallen
Привет, братик… Папа спрашивал, как ты. Заходи, у нас каша осталась | Hi, brother… Dad has been asking about you. Do come in, we have some porridge left
# mods_kin_fallen_sister
Привет, сестричка… Не стой на сквозняке, пёрышки простудишь. Заходи к нам греться | Hi, sister… Don't stand in the draft, your feathers will catch cold. Come in and warm up
# nanny_boss_weeping
Коть, смотри на неё и не моргай. А ты, сестричка каменная, хватит плакать, личико потрескается | Kitten, look at it and don't blink. And you, my stony sister, stop crying or your face will crack
# nanny_boss_scp
Ой, ты откуда сбежал? У тебя даже номерок на лапке. Зайка, за спинку, сейчас отведём его домой | Oh, where did you escape from? You even have a little number tag. Bunny, behind me, we'll walk it back home
Кто-то не закрыл дверку. Ничего, няня закроет. Коть, глазки не три, постой за мной | Someone left a door open. Never mind, nanny will close it. Kitten, don't rub your eyes, just stay behind me
# nanny_boss_scp_keter
*закатывает глаза* Серьёзно?.. И ЭТО назвали в мою честь? Очень смешнооо… Стоило договариваться с братиком Люци за душу, чтобы ОНО теперь ходило и меня позорило?! | *rolls her eyes* Seriously?.. They named THIS after me? Very funnyyy… Was it worth bargaining with brother Luci over a soul, just so THIS could walk around embarrassing me?!
Класс «Кетер». Класс! «Кетер»! Я корона, между прочим. А это что? Это слюни! Малыш, отвернись, мне за них стыдно | Class Keter. Class! Keter! I happen to be a crown. And what is this? This is drool! Little one, look away, I'm embarrassed for them
%s, да? Знаешь, сколько писем я написала в этот ваш Фонд? Сорок. Ответили «данные удалены». Сейчас я вам удалю | %s, is it? Do you know how many letters I've sent to that Foundation of yours? Forty. They answered "data expunged". I'll show you expunged
# nanny_boss_scp_other
*вздыхает* Опять эти с номерками. Этот хотя бы не «Кетер». Нет, я не обижаюсь. Я СОВСЕМ не обижаюсь. За спину, малыш | *sighs* The numbered ones again. At least this one isn't a "Keter". No, I'm not offended. I am NOT offended AT ALL. Behind me, little one
Передай своему Фонду: у имени «Кетер» есть хозяйка. И у неё катана. И очень, очень плохое настроение | Tell your Foundation: the name Keter has an owner. And she has a katana. And a very, very bad mood
# nanny_boss_sun
Привет, братик Солнце! Старшая аркана, а греешь как сломанная печка. Зайка, за спинку, щёчки обгорят | Hi, brother Sun! A major arcana, and you heat like a broken stove. Bunny, behind me, or your cheeks will burn
# nanny_boss_gatekeeper
Привратник! Дверь придержал бы, а не мечом махал. Коть, за спинку, мы с пропуском | A gatekeeper! You could hold the door instead of waving a sword. Kitten, behind me, we have a pass
# nanny_boss_devil
Ой… братик… ээээ… О-оу | Oh… brother… errr… Uh-oh
Приве-е-ет, бра… Ой. ОЙ! Это же ТОТ САМЫЙ братик | Hiii, bro… Oh. OH! It's THAT brother
Братик? Ээээ… А ты разве не должен… О-оу. Коть. За спинку. Быстро | Brother? Errr… Aren't you supposed to… Uh-oh. Kitten. Behind me. Quickly
# nanny_bye_devil
В угол, братик. В самый дальний. И табуреточку не бери, ты наказан | To the corner, brother. The farthest one. And no little stool, you're grounded
Спи, братик. Мы на тебя не сердимся. Но из угла не выходи, пока не позовут | Sleep, brother. We're not angry with you. But don't leave the corner until you're called
# nanny_naughty_brother
Братик! Я же только что сказала, что ты воспитанный! Мне за тебя краснеть? Коть, за спинку | Brother! I just said you were well-mannered! Must I blush for you? Kitten, behind me
Та-а-ак. Я тебя малышу как родного представила, а ты драться? Ну, рогатый, сам напросился | Ri-i-ight. I introduced you as family, and you start a fight? Well, horns, you asked for it
# nanny_naughty_sister
Сестричка! Я за тебя ручалась! Коть, прости, беру свои слова назад. За спинку | Sister! I vouched for you! Kitten, sorry, I take it back. Behind me
Ах так? А я ещё сказала «помаши»! Сестричка, в угол пойдёшь сама или помочь? | Oh really? And I even said "wave"! Sister, will you go to the corner yourself or shall I help?
# nanny_douse
Пшшш! Всё, потушила. Попка не подгорела? | Pssshh! All out. Is your bottom not singed?
Горячо, горячо, горячо… Пуф! Вот и всё. Дай подую | Hot, hot, hot… Poof! There we go. Let me blow on it
Ой, мой пирожок подрумянился! Тушу, тушу! | Oh, my little pie is getting toasty! Putting it out!
# nanny_war_call
СЁСТРЫЫЫЫ!!! | SISTEEEERS!!!
СЁСТРЫ! ВСЕ СЮДА! БЕГОМ!!! | SISTERS! EVERYONE! HERE! NOW!!!
# nanny_war_go
Косички затянули? Бантики поправили? ВСЕ ВМЕСТЕ! | Braids tight? Bows straight? ALL TOGETHER!
За каждую колыбель на свете. ВСЕ ВМЕСТЕ! | For every cradle in the world. ALL TOGETHER!
# nanny_war_classic
За нами малыш. Дальше этого места ты не пройдёшь, братик | There's a little one behind us. You go no further than this, brother
# nanny_war_sunny
Я оставила пирог в духовке. Поэтому давай, братик, поскорее и с любовью | I left a pie in the oven. So let's do this quickly, brother, and with love
# nanny_war_sakura
Спину ровно. Клинок ниже. И смотри в глаза, когда тебя воспитывают | Back straight. Blade lower. And look at me when I'm teaching you manners
# nanny_war_ginger
УРА, БОЛЬШОЙ! Чур, я первая! И вторая! И третья! | YAY, A BIG ONE! Dibs on first! And second! And third!
# nanny_war_chestnut
Я прочла о тебе всё, братик. Там везде один и тот же конец | I have read everything about you, brother. It always ends the same way
# nanny_war_maid
Столько копоти. Я только вчера тут подметала. Ты хоть понимаешь, что ты наделал? | So much soot. I swept here only yesterday. Do you even realize what you've done?
# nanny_war_scholar
Он опускает левое плечо перед ударом. Он всегда так делал. Сёстры, слева! | He drops his left shoulder before he strikes. He always did. Sisters, on the left!
# nanny_war_moon
Ты забыл, как выглядит ночь, когда она сердится. Смотри. Это я | You have forgotten what the night looks like when it's angry. Look. It's me
# nanny_war_honey
Эта земля держит грядки, качели и маленькие ножки. Тебя она держать не будет | This earth holds garden beds, swings and tiny feet. It will not hold you
# nanny_war_keter
Меня оторвали от важного ничегонеделания. Ради ТЕБЯ. Ну всё, рогатый, теперь это личное | I was busy doing absolutely nothing, and it was important. All that for YOU? Right, Horns, now it's personal
# nanny_war_hit1
Ай! Ух ты, подрос. Сёстры, все целы? Бантики на месте? | Ow! Wow, you've grown. Sisters, is everyone alright? Bows still on?
Ого! Вот теперь верю, что это ты. Девочки, ещё разок! | Whoa! Now I believe it's you. Girls, once more!
# nanny_war_hit2
Он лечится! Так нечестно! Ну ничего. У нас тоже второе дыхание, мы по ночам не спим | He's healing! No fair! Never mind. We have a second wind too, we're up all night anyway
Опять как новенький?! Хорошо, братик. Тогда и мы сначала, только быстрее | Good as new again?! Fine, brother. Then we'll start over too, only faster
# nanny_war_hit3
Можешь рычать хоть до утра. Мы каждую ночь слышим плач погромче и ни разу не ушли | Growl till morning if you like. Every night we hear louder crying than that, and we never once walked away
# nanny_war_chorus1
Десять ветвей. Десять сестёр. Одна колыбельная | Ten branches. Ten sisters. One lullaby
Когда не было ни земли, ни неба, мы уже держались за руки | When there was neither earth nor sky, we were already holding hands
# nanny_war_chorus2
Ты падал дольше всех, братик. А мы всё это время держали для тебя открытую дверь. Но сейчас ты пойдёшь спать | You fell longer than anyone, brother. And all this time we kept the door open for you. But right now you're going to bed
# nanny_war_chorus3
Именем первого света. Именем последней звёздочки. Именем того, кто сейчас стоит у нас за спиной и сосёт соску… | In the name of the first light. In the name of the last little star. In the name of the one who stands behind us right now with a pacifier…
# nanny_war_strike
…СПОКОЙНОЙ! НОЧИ! | …GOOD! NIGHT!
# nanny_war_bye
Фуф! Давно мы так все не собирались. Чай у меня, в воскресенье. Пока-пока, малыш! | Phew! It's been ages since we all got together. Tea at mine on Sunday. Bye-bye, little one!
Ну всё, у меня там молоко на плите. Малыш, ты был очень храбрый! Пока-пока! | Right, I've got milk on the stove. Little one, you were very brave! Bye-bye!
# nanny_final_1
Я видела, как зажигались первые звёзды. Я качала рассвет на руках. И ты думаешь, я испугаюсь тебя? | I watched the first stars being lit. I rocked the dawn in my arms. And you think you frighten me?
Миры кончаются, а колыбельная нет. Слушай внимательно: это последняя, которую ты услышишь сегодня | Worlds end, but the lullaby never does. Listen closely: it is the last one you'll hear today
# nanny_final_2
За моей спиной стоит малыш. Один. Маленький. С соской. И ради него я погашу тебя, как ночник | Behind me stands a little one. Just one. Small. With a pacifier. And for that little one I'll switch you off like a night light
Ты копил силу тысячу лет. А я тысячу лет вставала по ночам на каждый плач. Угадай, кто из нас крепче | You have gathered power for a thousand years. For a thousand years I got up at night at every cry. Guess which of us is tougher
# nanny_final_3
Довольно. Именем каждой сказки со счастливым концом: спать! | Enough. In the name of every story with a happy ending: go to sleep!
Последняя страница. Герой жив, чудище спит, няня поправляет бантик. Занавес | The last page. The hero lives, the monster sleeps, the nanny fixes her bow. Curtain
# nanny_final_done
…Вот и вся легенда. *поправляет бантик* Зайка, ты кушал? | …And that's the whole legend. *fixes her bow* Bunny, have you eaten?
Тише. Конец света отменяется, он уснул. Иди ко мне, маленький, всё закончилось | Hush. The end of the world is cancelled, it fell asleep. Come here, little one, it's all over
# nanny_seal_1
Фуф! | Phew!
# nanny_seal_2
Ну… Запечатывание! | Well… Sealing time!
# nanny_seal_3
Именем Отца и Сына… | In the name of the Father and the Son…
# nanny_seal_4
ПАААААААП! | DAAAAAAAD!
# nanny_reply
Какие слова! А «здравствуйте» среди них было? | Such big words! Was there a "hello" among them?
%s, не перебивай. Сейчас говорит няня | %s, don't interrupt. Nanny is speaking now
Угрозы после обеда. Сейчас у нас тихий час | Threats come after lunch. Right now it's quiet time
Зайка, не слушай, он просто не выспался | Bunny, don't listen, someone just didn't get enough sleep
Очень страшно. Аж бантик задрожал. Нет, показалось, это ветерок | Terrifying. My bow even trembled. No, wait, that was the breeze
# nanny_reply_valkyrie
Медальки, поединки… Сестричка, у меня тут малыш без шапки, давай быстрее | Medals, duels… Sister, I have a little one here with no hat on, let's hurry this up
Красиво говоришь. Я бы дала тебе почитать сказку вслух, но сначала опусти меч | You speak beautifully. I'd let you read the bedtime story, but put the sword down first
# nanny_reply_sun
Сгорим, говоришь? У меня для таких случаев крем и панамка | We'll burn, you say? I have sun cream and a hat for that
Столько речей, а во рту пересохло, да? Водички? Нет? Ну тогда продолжим | So many speeches, your mouth must be dry. Water? No? Then let's carry on
# nanny_reply_divine
%s, милый, это была угроза или стишок? Если стишок, встань на табуреточку | %s, dear, was that a threat or a poem? If it's a poem, stand on the little stool
Ругаться при малыше? За такое у нас моют рот яблочным пюре | Swearing in front of the little one? We rinse mouths with apple puree for that
Я всё слышала. И запомнила. И записала в тетрадочку | I heard all that. And remembered it. And wrote it down in my little notebook
# nanny_reply_family
Сколько пафоса! Узнаю семейное. Но малыша всё равно не отдам | So much drama! Runs in the family, I see. You still can't have the little one
Дома договорим. За чаем. А сейчас тише, ребёнок рядом | We'll finish this at home. Over tea. Hush now, there's a child here
# nanny_reply_brother
Братик, мама просила передать: язык у тебя длинный, а хвост опять не мыт | Brother, mother says to watch that mouth. And to wash that tail
# nanny_boss_big
%s!? Хммм… какая силааа… Коть, за спинку | %s!? Hmmm… such powerrr… Kitten, behind my back
Ого. %s. Большой, грозный и, кажется, не спал днём. Зайка, постой за мной | Oh my. %s. Big, scary, and I think someone skipped their nap. Bunny, stay behind me
%s, а вытирать ножки кто будет? Солнышко, за юбочку. Я быстро | %s, and who is going to wipe those feet? Sunshine, hide behind my skirt. I won't be long
Какой страшный! %s, да? Очень приятно. Я няня. Котёнок, глазки можно закрыть | How scary! %s, is it? Pleased to meet you. I'm the nanny. Kitten, you may close your eyes
Так-так. %s пришёл без приглашения и без подарка. Коть, подержи мой фартучек | Well, well. %s came with no invitation and no present. Kitten, hold my apron
Сила есть, сказку на ночь не читали. %s, сейчас исправим. Зайка, за спинку | So much strength, and nobody read it a bedtime story. %s, we'll fix that. Bunny, behind me
# nanny_boss_ender_guardian
Страж Края! Такие большие кулачки, и всё чтобы никого не обнять? Коть, за спинку | The Ender Guardian! Such big fists, and never a hug? Kitten, behind my back
# nanny_boss_monstrosity
Незеритовое чудище! Весь в лаве, а нагрудничка нет. Зайка, отойди, капает | A netherite monstrosity! Covered in lava and not a bib in sight. Bunny, step back, it's dripping
# nanny_boss_ignis
Ой, какой горячий! Температура явно не тридцать шесть и шесть. Солнышко, за меня, сейчас остудим | Oh, so hot! That is definitely a fever. Sunshine, behind me, we'll cool this one down
Кто балуется с огнём? В тихий час? Коть, за спинку и не дуй на него, я сама | Who is playing with fire? At quiet time? Kitten, behind me, and don't blow on it, I'll do it
# nanny_boss_harbinger
Железный и с ракетами. Игрушки после ужина не разбрасываем! Зайка, за спинку | Made of iron, with rockets. We do not throw toys after supper! Bunny, behind me
# nanny_boss_leviathan
Какая большая рыбонька! И никто не научил её не плескаться. Коть, за спинку, забрызгает | What a big fishy! And nobody taught it not to splash. Kitten, behind me, you'll get wet
Щупальца, зубки… А глазки грустные. Солнышко, постой за мной, я уложу её спать | Tentacles, teeth… and such sad eyes. Sunshine, stay behind me, I'll put it to bed
# nanny_boss_remnant
Старенький какой! Косточки гремят, песочек сыплется. Зайка, за спинку. Дедушке пора отдыхать | So very old! Bones rattling, sand everywhere. Bunny, behind me. Grandpa needs his rest
# nanny_boss_maledictus
Призрак, сквозит насквозь, и без шарфика! Коть, за спинку, сейчас будет ветерок | A ghost, drafty all the way through, and no scarf! Kitten, behind me, it's about to get breezy
# nanny_boss_scylla
Гроза, волны и очень громкий характер. Солнышко, зонтик не нужен. Просто встань за мной | Thunder, waves and a very loud temper. Sunshine, no umbrella needed. Just stand behind me
# nanny_boss_crab
Крабик! Огромный! Клешнями щёлкает, а поздороваться забыл. Зайка, береги пальчики | A crab! A huge one! Clicking its claws and forgetting to say hello. Bunny, mind your fingers
# nanny_boss_wroughtnaut
Рыцарь проснулся и сразу махать топором? А умыться? Коть, за спинку | The knight woke up and went straight to swinging an axe? What about washing up? Kitten, behind me
# nanny_boss_umvuthi
Какая нарядная маска! Но на моего малыша солнышком не светим. За спинку, котёнок | What a fancy mask! But nobody shines the sun at my little one. Behind me, kitten
# nanny_boss_frostmaw
Лохматый, холодный и без варежек. Зайка, за меня, а то щёчки замёрзнут | Shaggy, freezing, and no mittens. Bunny, behind me, or your cheeks will get cold
Снежный великан! Растолкали посреди зимней спячки, вот и сердится. Сейчас снова уложим | A snow giant! Somebody woke it mid-hibernation, no wonder it's cross. Let's tuck it back in
# nanny_boss_lich
Кто-то очень старый и очень невыспавшийся. Коть, за спинку. Колыбельная будет короткая | Someone very old and very short on sleep. Kitten, behind me. This lullaby will be a short one
Колдовать без разрешения взрослых? Нельзя! Зайка, постой за мной | Casting spells without a grown-up's permission? Not allowed! Bunny, stay behind me
# nanny_boss_obsidilith
Каменный столбик сердится. Бывает, никто не играл с ним в кубики. Солнышко, за меня | A grumpy stone pillar. It happens when nobody plays blocks with you. Sunshine, behind me
# nanny_boss_gauntlet
Летающая перчатка! А где вторая? Вечно теряют. Зайка, за спинку | A flying glove! And where's the other one? They always lose one. Bunny, behind me
# nanny_boss_blossom
Цветочек, а кусается. Коть, не нюхай! Постой за мной, я его подстригу | A flower, and it bites. Kitten, no sniffing! Stay behind me, I'll give it a trim
# nanny_boss_wings
Какие крылышки! А дышать огнём в комнате нельзя. Зайка, за спинку | What wings! But no breathing fire indoors. Bunny, behind me
# nanny_boss_worm
Червячок! Ой. Червячище. Солнышко, за меня, сейчас он пойдёт домой в норку | A little worm! Oh. A very big worm. Sunshine, behind me, it's about to go home to its burrow
# nanny_boss_knight
Доспехи блестят, а манеры заржавели. Коть, за спинку. Поучим рыцаря вежливости | Shiny armor, rusty manners. Kitten, behind me. Let's teach this knight some courtesy
# nanny_boss_pirate
Пираты! А «пожалуйста» они говорят? Нет? Тогда корабль в угол. Зайка, за спинку | Pirates! Do they say please? No? Then the ship goes in the corner. Bunny, behind me
# nanny_boss_mutant
%s! Кто-то слишком хорошо кушал кашу. Коть, за спинку | %s! Somebody finished ALL their spinach. Kitten, behind me
Вырос большой, а ума не прибавилось. %s, руки за спину! Зайка, ты тоже за спину, но за мою | All grown up and none the wiser. %s, hands behind your back! Bunny, you go behind a back too, but mine
# nanny_boss_slider
Кубик, который толкается! У нас кубики складывают, а не бросают. Солнышко, за меня | A block that shoves! We stack blocks here, we don't throw them. Sunshine, behind me
# nanny_boss_valkyrie
Крылья, меч, осанка… Хороша! Но на моего малыша мечом нельзя. За спинку, котёнок | Wings, a sword, that posture… Splendid! But no swords near my little one. Behind me, kitten
# nanny_boss_mosco
Комар? КОМАР?! Зайка, за спинку. Даже моей мухобойке стало страшно | A mosquito? A MOSQUITO?! Bunny, behind me. Even my fly swatter is scared
# nanny_boss_pumpkin
Тыковка верхом! Праздник закончился, пора снимать костюм. Коть, за спинку | A pumpkin on horseback! The party's over, time to take off the costume. Kitten, behind me
# nanny_boss_krampus
Пугать малышей под праздник? При мне? Солнышко, за спинку. Он сейчас извинится | Scaring little ones at the holidays? In front of me? Sunshine, behind me. It's about to apologize
# nanny_boss_divine
%s… Какое имя, хоть в сказку. Коть, за спинку, это будет самая короткая глава | %s… What a name, straight out of a fairy tale. Kitten, behind me, this will be the shortest chapter
Издалека пришёл, устал, капризничает. %s, четыре песенки, и баиньки. Зайка, за меня | Came a long way, tired and fussy. %s, four songs and off to bed. Bunny, behind me
# nanny_foe_guest
Ой, а таких я ещё не укладывала! Постой за мной | Oh, I've never put one of these to bed before! Stay behind me
Какой необычный гость. Жалко, невоспитанный | What an unusual guest. A pity about the manners
# nanny_foe_creepers
Криперы в разных пижамках! Но хлопать всё равно нельзя | Creepers in all sorts of pajamas! Still, no popping allowed
# nanny_foe_endermen
Длинненькие, и каждый в своём наряде. Коть, в глазки им не смотри | So tall, and each in its own outfit. Kitten, don't look them in the eyes
# nanny_foe_divine
Из какой сказки вы все сбежали? Зайка, за спинку, сейчас верну их на страничку | Which fairy tale did you all escape from? Bunny, behind me, I'll put them back on their page
# nanny_foe_spooky
Страшилки только до ужина! Солнышко, не бойся, я рядом | Spooky stories end before supper! Sunshine, don't be afraid, I'm here
# nanny_foe_deep
Кто-то вылез из глубины и не вытер лапки. Сейчас поговорим | Someone crawled up from the deep and didn't wipe their paws. We'll have a talk
# mods_create
Колёсики крутятся, шестерёнки жужжат… Коть, пальчики не суй, а смотреть можно хоть весь день | Wheels turning, gears humming… Kitten, keep your fingers out, but you may watch all day
Это всё ты построил? И оно само крутится? А колыбельку так можно? | Did you build all this? And it turns by itself? Could you do that to a cradle?
# mods_tech
Сколько лампочек! Гудит, как холодильник, который выучился. Кнопочки только со взрослыми | So many lights! It hums like a fridge that went to university. Buttons only with a grown-up
Серьёзная машина. Я бы повесила на неё бантик | A serious machine. I would put a bow on it
# mods_magic
Пахнет волшебством и немножко палёным. Кто колдовал без шапочки? | Smells of magic, and slightly of something burnt. Who's been casting without a hat?
Искорки красивые, правда? В ротик не берём | Pretty sparkles, aren't they? Not in your mouth, please
# mods_furniture
Какая уютная мебель! Уголки мягкие? Проверила. Можно ползать | What cozy furniture! Are the corners soft? Checked. You may crawl
Садись, посидим. Я люблю дома, где есть куда присесть | Sit down, let's rest a while. I love a home with somewhere to sit
# mods_food
Ммм, настоящая кухня! Кашку тут варить одно удовольствие | Mmm, a proper kitchen! Making porridge here is a joy
# mods_critter
Ой, какой зверёк! Он кусается? А ты его кормил? А он тебя? | Oh, what a creature! Does it bite? Have you fed it? Has it fed you?
# mods_maid
Коллега! Здравствуйте. Вы по уборке, я по обнимашкам. Поделим | A colleague! Hello. You do the cleaning, I do the cuddles. We'll share
# mods_guard
Хороший стражник, крепкий. Я его проверила: шнурки завязаны | A fine, sturdy guard. I checked: laces tied
# nanny_boss_done
Вот и всё. Спи, моя хорошая аркана… Зайка, ты цел? Покажись! | There, all done. Sleep tight, dear arcana… Bunny, are you all right? Let me see you!
Уложила. Кто-нибудь, принесите бедняжке одеяло. Ты не испугался? | Tucked in. Somebody bring the poor thing a blanket. You weren't scared, were you?
# nanny_rescue
ЗАЙКА! Я здесь, здесь! Всё, держу. Дыши | BUNNY! I'm here, I'm here! I've got you. Breathe
Ну уж нет! Никто не уходит в мою смену! | Oh no you don't! Nobody leaves on my shift!
Динь-динь, солнышко, на голос иди! Вот так. Вот умница | Jingle, jingle, sunshine, follow my voice! That's it. That's my good one
Рано, рано, тебе ещё ужинать! Смотри на погремушку. Молодец | Too soon, too soon, you haven't had supper! Look at the rattle. Well done
# nanny_tuck
Подвинься чуть-чуть, я с краешку. Закрывай глазки | Scoot over a little, I'll sit on the edge. Close your eyes
Вот так, одеялко поправим… Спою тебе | There, let's fix that blanket… I'll sing to you
Я рядышком. Баю-бай | I'm right here. Hush-a-bye
# nanny_read_start
Хорошо, слушай. Только глазки можно уже закрыть | All right, listen. You may close your eyes already
Книжка? С удовольствием! Устраивайся | A book? Gladly! Get comfortable
# nanny_read_end
Вот и сказке конец. А ты… Спишь уже? Тсс… | And that's the end of the story. And you… Asleep already? Shh…
Конец. Спокойной ночи, моё солнышко | The end. Good night, my sunshine
# keter_wait
Ох, здесь ей негде встать. Выйдем на ровное местечко и позовём ещё раз | Oh, there's no room for her here. Let's find a flat spot and call her again
# mat
Так… Где тут перёд? | So… Which way is the front?
Липучка прилипла к пальцу! | The tape stuck to a finger!
Ой, не та сторона. Переворачиваем! | Oops, wrong side. Flip it over!
Ножка застряла! Дрыг-дрыг | A leg got stuck! Kick, kick
Куда уполз подгузник?! Лови! | Where did the diaper crawl off to?! Catch it!
Липучка прилипла к другой липучке. Классика | The tape stuck to the other tape. A classic
Почти… Почти… Нет | Almost… Almost… Nope
Кто вообще придумал эти застёжки?! | Who even invented these fasteners?!
# pen_in
Уф! Перелез. Теперь это моя крепость | Oof! Over the side. This is my fortress now
Операция «Наоборот»: сбежал внутрь | Operation Backwards: escaped inside
Ножка, вторая ножка… шлёп! Мягко | One leg, the other leg… flop! Soft
# pen_out
Побег! Никто ничего не видел | Escape! Nobody saw a thing
Свобода! Пахнет приключениями | Freedom! It smells of adventure
Через бортик, и на волю | Over the side and out into the world
# pen_blocked
С той стороны тесно, не перелезть | It's too tight on that side to climb over
# pen_cozy
Мягко, тихо и никто не лезет. Отдыхаю | Soft, quiet and nobody bothers me. Resting
Тут хорошо. Ещё бы шариков! | It's nice here. If only there were balls!
Зомби стоит за бортиком и завидует | A zombie stands outside, looking jealous
# pen_balls
Шарики везде! Даже в ботинке | Balls everywhere! Even in my shoe
Ныряю! Где-то тут был пол | Diving in! There was a floor here somewhere
Розовый мой. И голубой мой. Все мои | The pink one is mine. So is the blue. All mine
# jumper_start
Пристегнулся! Жми прыжок, когда ножки касаются пола | Strapped in! Press jump as your feet touch the floor
Раз, два… Лови момент у самого пола! | One, two… Catch the moment right at the floor!
# jumper_low
Потолок низко, макушку жалко | The ceiling is too low, think of my head
# jumper_ten
Десять подряд! Ножки теперь сами скачут | Ten in a row! My legs bounce on their own now
Десять! Пружинки аплодируют | Ten! The springs applaud
# jumper_star
Двадцать пять! Почти видно соседнюю деревню | Twenty-five! I can almost see the next village
# seat_taken
Тут уже сидят. Очередь! | Someone's sitting here. Get in line!
# chair_start
Обед подан! ПКМ по столику — «ам» | Dinner is served! Right-click the tray to munch
Нагрудник не нужен. Наверное | No bib needed. Probably
# chair_empty
Сижу. Столик пустой. Непорядок! | I'm seated. The tray is empty. This won't do!
Вид отсюда отличный. Еды не видно | Great view from here. No food in sight
# chair_bang
Бум-бум-бум! Где каша? | Bang-bang-bang! Where's the porridge?
Бам! Шеф-повара сюда! | Bam! Bring me the chef!
Стучу, значит, проголодался | I'm banging, therefore I'm hungry
# chair_full
Больше не влезет. Даже за маму | No room left. Not even for one teeny-tiny bite
# chair_done
Всё съел! Сам! И почти не уронил | All gone! By myself! And I hardly dropped any
Ам! Тарелка чистая, щёки не очень | Yum! The plate is clean, the cheeks not so much
Доел! Можно подвинуть слона, пусть теперь он ест | All gone! I could eat an elephant, but he'd want the high chair
# semolina
Манка как манка. Без комочков, даже скучно | Just semolina. No lumps, almost boring
Тёплая, сладкая. Никому не скажу, что вкусно | Warm and sweet. I won't tell anyone it's tasty
# semolina_lump
КОМОЧЕК! Я его победил! | A LUMP! I defeated it!
Там был комочек. Мы посмотрели друг на друга. Я выиграл | There was a lump. We stared at each other. I won
# powder
Пуф! Меня не видно! Ап… апчхи! | Poof! You can't see me! Ah… achoo!
Белое облако ушло. С ним ушёл я | A white cloud drifted off. So did I
Пахнет ромашкой и победой. Апчхи! | Smells of daisies and victory. Achoo!
# cream
Мазь-мазь! Щёчки к морозу готовы | Dab-dab! Cheeks are ready for the frost
Точка, точка, носик. Готово! | Dot, dot, nose. Done!
Холодненько, а потом тепло | Chilly at first, then warm
# teether
Жуй-жуй. Бусинки мягкие, а не поддаются | Chew, chew. The beads are soft, but they won't give in
Кусь! Прорезыватель не обиделся | Nom! The teether didn't mind
Розовая бусинка вкуснее голубой. Или наоборот | The pink bead tastes better than the blue one. Or the other way around
На сегодня зубик уже есть. Жую просто так | Today's tooth is already in. This is just for fun
# teether_itch
Дёсны чешутся… Ещё немножко пожевать! | My gums itch… Just a little more chewing!
Кажется, там кто-то лезет | I think someone is coming out in there
Жуй-жуй. Щекотно! | Chew, chew. It tickles!
# teether_all
Все двадцать на месте, а жевать всё равно приятно | All twenty are in, and chewing is still nice
Двадцать зубиков против одного колечка. Ничья | Twenty teeth against one ring. It's a draw
# nanny_tooth
Ой, что это блестит? Зубик! Зай, у тебя новый зубик! | Oh, what's that sparkle? A tooth! Sweetie, you have a new tooth!
Покажи-покажи! Какой беленький! Умничка | Show me, show me! So white! Good job
Зубик вылез! Сестрёнкам расскажу, обзавидуются | A tooth came in! I'll tell my sisters, they'll be so jealous
Вот почему ты сегодня всё жуёшь! Поздравляю, зай | So that's why you've been chewing everything today! Congratulations, sweetie
# nanny_tooth_last
Все двадцать! А ведь только вчера улыбка была без единого… Нет, я не плачу, это лук | All twenty! And only yesterday that smile didn't have a single one… No, I'm not crying, it's onions
# keter_tooth
Зубик. Я видела, как зажигаются звёзды. Этот ярче | A tooth. I have watched stars light up. This one is brighter
Поздравляю. Вселенная стала на один зубик веселее | Congratulations. The universe is one tooth merrier
# rocker_start
Лёг. Капюшон, ремешки, поехали | Settled in. Hood, straps, off we go
Ой, как тут мягко! Кто придумал стоять? | Oh, it's so soft! Who invented standing?
Устроился. Мир подождёт | All comfy. The world can wait
# rocker_low
Макушка упирается. Нужно место сверху и сзади | My head bumps into something. I need room above and behind
# rocker_cozy
Туда… сюда… Зверята кивают, я тоже | To and fro… The toys are nodding, and so am I
Качает, как на облаке. Только с кнопками | Like floating on a cloud. But with buttons
Хорошо-то как… Ещё минуточку | This is so nice… Just one more minute
# rocker_lulled
Будто всю ночь проспал! Фантомы могут не прилетать | As if I'd slept all night! The phantoms can stay home
Голова ясная, ножки мягкие. Отдохнул | Clear head, soft legs. Well rested
# rocker_fast
Третья скорость! Держите бегемотика! | Third gear! Hold on to the toys!
Уи-и-и! Это уже аттракцион | Whee! This is a proper ride now
# stroller_sit
Карета подана. Кучер, трогай! | The carriage is ready. Off we go!
Уселся. Ножки отдыхают, глаза работают | All settled. Legs resting, eyes working
# stroller_alone
Сижу. Стою. Никто не катит. Нужна няня или друг | Sitting. Standing still. Nobody is pushing. I need a nanny or a friend
# stroller_grab
Взялся за ручку. Поехали! Ещё раз Shift+ПКМ, и отпустишь | You took the handle. Let's go! Sneak+right-click again to let go
# stroller_let_go
Отпустил ручку. Коляска стоит смирно | You let go of the handle. The stroller stays put
# stroller_rain
Кап! А капюшон уже наверху | Drip! But the hood is already up
Капает, а мне сухо и уютно | It's pattering outside, and I'm dry and snug
# stroller_wake
Мм… Мы ещё едем? Как хорошо | Mm… Are we still rolling? How nice
Проснулся. Колёсики шуршат, мир на месте | Awake. The wheels are whispering, the world is still here
# stroller_to_nanny
Теперь еду лицом назад. Видно, кто катит | Facing back now. I can see who is pushing
# stroller_to_world
Теперь еду лицом вперёд. Мир, я смотрю на тебя! | Facing forward now. World, I'm watching you!
# nanny_stroll_early
Красивая коляска! Подружимся получше, до двух сердечек, и покатаю | What a pretty stroller! Once we're better friends, at two hearts, I'll take you for a ride
# nanny_stroll_come
О, коляска! Чур, я за рулём! | Ooh, a stroller! Dibs on driving!
Прогулка? Уже бегу! | A stroll? On my way!
# nanny_stroll_go
Поехали! Смотри, куда хочешь: туда и повернём | Off we go! Look wherever you like and that's where we'll turn
Экипаж готов? Колёсики готовы? Трогаемся! | Crew ready? Wheels ready? Here we go!
# nanny_stroll_chat
Гляди, какое облако! На булочку похоже | Look at that cloud! It looks like a bun
Кочка! Держись. Всё, проехали | A bump! Hold on. There, all done
Иногда самое важное место на свете: просто дорога | Sometimes the most important place in the world is just the road
Слышишь, как колёсики шуршат? Это они сплетничают | Hear the wheels rustling? They're gossiping
Если увидишь курицу, маши. Они это ценят | If you see a chicken, wave. They appreciate it
# nanny_stroll_bye
Приехали! Ножки, на выход | We've arrived! Feet, time to get out
Хорошо погуляли. Завтра ещё? | That was a lovely stroll. Again tomorrow?
# nanny_stroll_hood
Прикрою капюшон, чтобы солнышко не щекотало… Чш-ш | I'll put the hood up so the sun won't tickle… Shh
# nanny_stroll_stop
Постоим немножко. Я тихонько спою… | Let's stop for a bit. I'll sing softly…
# nanny_stroll_won
Ни в одном глазу! Ладно, упрямец, едем смотреть мир | Wide awake! All right, stubborn one, let's go see the world
А я уже сама зеваю… Победил! Катаемся дальше | And now I'm the one yawning… You win! Let's roll on
# nanny_stroll_slept
Тс-с… Уснул. Поедем по мягкой травке | Shh… Fast asleep. Let's take the soft grass
# nanny_stroll_on
Не хочешь песенку? Тогда просто покатаемся | No song today? Then let's just ride
# nanny_song_3
♪ Спит рулетик на руках… | ♪ Little roll-up in my arms…
♪ Спят и ушки, спит и нос… | ♪ Sleepy ears and sleepy nose…
♪ Кто-то топает в носках… | ♪ Someone tiptoes in their socks…
♪ Это сон тебе принёс… | ♪ Bringing you a dream, who knows…
# nanny_song_1
♪ Катится, катится лунный клубок… | ♪ Rolling and rolling, the moon's ball of thread…
♪ Мишка зевает и прячет носок… | ♪ Teddy is yawning and hiding his sock…
♪ Звёздочка первая села на куст… | ♪ One little star has sat down on a bush…
♪ Ветер на цыпочках, шорох и хруст… | ♪ Wind on its tiptoes, a whisper, a hush…
# nanny_song_2
♪ Едут колёсики, тихо поют… | ♪ Little wheels rolling, they quietly sing…
♪ Белые овцы по небу плывут… | ♪ Woolly white sheep on a cloud take a swing…
♪ Прячется солнышко в тёплый карман… | ♪ Sun in a pocket is tucked for the night…
♪ Стелет дорожку пушистый туман… | ♪ Fog lays a carpet, all fluffy and white…
# mat_done
Фух! Победа! И всего три потерянные липучки | Phew! Victory! And only three tapes lost
Готово! Сидит идеально. Никто не видел, как это было | Done! A perfect fit. Nobody saw how it happened
Справился! Коврик аплодирует | You did it! The mat applauds
# mat_none
Нужен чистый подгузник: в руках, в рюкзаке или в пачке | You need a clean diaper: in your hand, your backpack or a pack
# mat_clean
Тут ещё сухо и чисто. Коврик одобряет | It's still dry and clean here. The mat approves
# crib_good
Кроватка довольна: место ей нравится | The crib is happy: it likes this spot
# crib_plain
Уютно! А в любимом месте было бы ещё уютнее | Cozy! And it would be even cozier in its favorite spot
# nanny_t_name
Меня зовут %s. Приятно! | My name is %s. A pleasure!
%s, к твоим услугам! | %s, at your service!
# nanny_t_friend
Конечно, мы друзья! | Of course we're friends!
Друзья. И точка! | Friends. Full stop!
# nanny_t_friend_soon
Давай дружить! Заходи почаще | Let's be friends! Come by more often
Мы на верном пути. Ещё пара разговоров! | We're getting there. A few more talks!
# nanny_t_love
Ой, хватит, я краснею! | Oh, stop it, I'm blushing!
Хм! Я и так это знала. Но повтори | Hmph! I knew that already. But say it again
# nanny_t_rude
Это было обидно | That hurt
Так с крёстными не разговаривают! | That's no way to talk to a godmother!
# nanny_t_hello
Привет-привет! | Hello, hello!
Здравствуй, солнышко! | Hello, sunshine!
# nanny_t_thanks
Не за что! | You're welcome!
Обращайся! | Any time!
# nanny_t_age
Столько не живут, но выгляжу я отлично! | Nobody lives that long, but I look great!
Девушек о таком не спрашивают. Но мой фартук старше меня | You don't ask a lady that. But my apron is older than me
# nanny_t_monster
Монстры? Пусть только попробуют подойти | Monsters? Let them just try to come close
Не бойся. У меня для них есть кое-что длинное и острое | Don't be afraid. I have something long and sharp for them
# nanny_t_sleep
Молоко, мишка, ночник, и глазки закроются сами | Milk, a teddy, a night light, and your eyes will close by themselves
Сонно? С молоком можно вздремнуть даже днём, только в кроватке | Sleepy? With milk you can nap even in the daytime, but only in a bed
# nanny_t_items
Всё это есть в моей лавке. Заглянешь? | It's all in my shop. Will you have a look?
Полный список в книжке-каталоге, она стоит один изумруд | The full list is in the catalog book, it costs one emerald
# nanny_t_food
Печенье есть в лавке. А голодным друзьям хлеб даром | There are cookies in the shop. And bread is free for hungry friends
Сначала суп, потом торт! | Soup first, then cake!
# nanny_t_village
Хорошая у нас деревня. Тихая. Почти всегда | Our village is nice. Quiet. Almost always
Все тут свои. Даже курица | Everyone's family here. Even the chicken
'''
PHRASES += pathlib.Path('tools/phrases_nanny.txt').read_text(encoding='utf-8')
ru, en = {}, {}
def add(key, pair):
    r, e = (x.strip() for x in pair.split('|'))
    assert key not in ru and r.count('%s') == e.count('%s'), key
    ru[key], en[key] = r, e
for line in PLAIN.strip().splitlines():
    add(*line.split(' = ', 1))
for key in [k for k in ru if k.startswith('nanny.iamababymod.name.')]:   # имя без слова «няня»
    add(key.replace('.name.', '.short.'), ru[key].replace('Няня ', '') + ' | ' + en[key].replace('Nanny ', ''))
for key in [k for k in ru if k.startswith(('nanny.iamababymod.name.', 'nanny.iamababymod.short.', 'sibling.iamababymod.')) or k == 'item.iamababymod.gift_box.from']:
    add(key.replace('iamababymod', 'mymod'), ru[key] + ' | ' + en[key])   # подписи на подарках из старых миров, см. Legacy.java
counts, cur = {}, None
for line in PHRASES.strip().splitlines():
    if line.startswith('# '):
        cur = line[2:]; counts[cur] = 0
    else:
        counts[cur] += 1; add(f'phrase.iamababymod.{cur}.{counts[cur]}', line)
import dialogs
dialogs.load(add)
src = pathlib.Path('src/main/java/com/iamababymod/diaper/Phrases.java')   # число вариантов записываем прямо в код
code = src.read_text(encoding='utf-8')
head, tail = code.index('    static {\n') + 13, code.index('    }\n\n    private Phrases')
src.write_text(code[:head] + ''.join(f'        COUNTS.put("{k}", {n});\n' for k, n in counts.items()) + code[tail:], encoding='utf-8', newline='\n')
out = pathlib.Path('src/main/resources/assets/iamababymod/lang'); out.mkdir(parents=True, exist_ok=True)
for name, d in (('ru_ru', ru), ('en_us', en)):
    (out/f'{name}.json').write_text(json.dumps(d, ensure_ascii=False, indent=2) + '\n', encoding='utf-8', newline='\n')
print(len(ru), 'ключей')
