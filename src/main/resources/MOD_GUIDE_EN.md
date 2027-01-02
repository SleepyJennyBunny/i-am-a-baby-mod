# I am a Baby Mod: everything in the mod

**Made by Sleepy Jenny**

A file for the player and for any AI assistant the player shows it to. The mod puts a fresh copy into `config/iamababymod/MOD_GUIDE_EN.md` on every start, so edits to that copy will be lost. The Russian version is next to it: `MOD_GUIDE.md`. Authors of cartoons, sounds and libraries: `CREDITS.md` inside the mod file.

Minecraft 1.21.1, NeoForge 21.1.265, Java 21, mod id `iamababymod` (it was `mymod` before 3.9.0: `Legacy.java` moves old worlds, settings and the cartoon folder; old worlds need the files in `data/mymod`, do not delete them; the `mymod_*` keys in player data are kept on purpose).

The mod speaks two languages. Text follows the game language: Russian for Russian, English for everything else. The nanny's voice does the same: with any language except Russian she speaks English.

## For the player

### Items

The full list with recipes and jokes is in the game: the pink **catalog**. In creative mode type "diaper" and you will find everything.

| Item | id | What it does |
|---|---|---|
| Diaper | `diaper` | Right-click to put on. Gets one mark wetter every 4–7 minutes, four marks in all; drinking speeds it up. See "Diapers" |
| Diaper pack | `diaper_pack` | Up to 16, can be placed on the ground |
| Pacifier, bottle, rattle | `pacifier`, `baby_bottle`, `rattle` | The pacifier helps you sleep, milk heals, the rattle cheers you up |
| Teether | `teether` | Hold right-click to chew; it never runs out. Three chews and a baby tooth comes in: one per game day, 20 in all (`diaper/Teeth.java`). Clears nausea, cheers you up. A pacifier pops out first. Crafting: 4 honeycombs in a cross and a string |
| Bodysuit, ballet tutu | `bodysuit`, `tutu` | Clothes |
| Sundress, denim overalls, hat | `sundress`, `overalls`, `warm_hat` | Clothes. With the hat on you chill half as fast |
| Tights | `tights` | Their own inventory slot above the off hand, so boots and trousers still fit. Right-click to wear, Shift + right-click with an empty hand to take off. Warm, and they soften falls |
| Swing | `swing` | Right-click to sit, jump in time to swing higher. A nanny with two hearts pushes you herself |
| Slide | `slide` | Right-click to climb up and slide down. Needs two free blocks in front and room overhead |
| Sandbox | `sandbox` | Neighbors join up. Right-click for a sand cake, up to four; the fifth click knocks them down |
| Carousel | `carousel` | Needs a 3×3 spot, 3 blocks high. Four seats. Right-click an animal to sit, jump for speed (1…3), right-click for the tune (0…3) |
| Kites, four kinds | `kite_bunny`, `kite_whale`, `kite_dino`, `kite_octopus` | Right-click under the open sky to launch, again to reel in. Softens falls while the spool is in your hand. Does not fly in a thunderstorm |
| Big cushion | `cushion` | A fort wall, four colors (dye changes them), soft to fall on |
| Blanket | `blanket` | A fort roof: stays up by itself, neighbors join up |
| Dream cloud | `dream_cloud` | Bouncy. From the chests in Dreamland |
| Dream star | `dream_star` | Right-click: when everything is ready for Dreamland you are sure to get in; until then it waits |
| Dollhouse | `dollhouse` | Crafting table or shop. Right-click to play with dolls. Dye recolors it |
| Sisters' bracelet | `sisters_bracelet` | Right-click to sing the song; missing beads leave silence. With all ten, nearby monsters doze off on their feet and ignore you for 10 seconds, and scratches heal. A full one rests for 30 seconds |
| Bunny button | `bunny_button` | Hides in grass and leaves while you are looking for it for the nanny |
| Rubber boots | `rubber_boots` | Worn as boots. Puddles stay outside, every third jump in a row gives Zoomies |
| Big snowball | `snowman` | Three balls, coal, a carrot, wool (scarf color). Right-click a finished one to hug it. Melts in hot places and near bright fire |
| Sleds, four colors | `sled_pink`, `sled_blue`, `sled_mint`, `sled_lilac` | Right-click the ground to place. Forward to push off, back to brake. Hit an empty one to pick it up |
| Memory album | `album` | Right-click to look at the pictures. A nanny gives you the first one |
| Crayons | `crayons` | Right-click: a 24×24 sheet, 16 colors, crayon, pencil, marker and watercolors, five widths, eraser, fill, undo |
| Drawing | `drawing` | Right-click to look. Give it to a nanny and she hangs it on a fridge. Right-click a fridge to hang it yourself |
| Plasma TV with ears | `tv` | 3 by 2 blocks, a remote, five cartoons and your own videos |
| Stove, sink, washing machine, ironing board, floor lamp, cabinet | `stove`, `sink`, `washer`, `ironing_board`, `floor_lamp`, `cabinet` | Right-click to use; the nanny does chores with them |
| Fridge with ears | `fridge` | 27 slots, up to six drawings on the door, four colors |
| Birthday cake | `birthday_cake` | With candles, seven slices |
| Present | `gift_box` | Right-click to open. Inside is something the nanny who gave it likes |
| The Universe's left sock | `universe_sock` | Keter's gift. Right-click for one of six wonders, once every 100 seconds |
| Playpen | `playpen` | Neighbors join up, rails stay on the edges. Right-click a rail to climb over. Wool adds balls, dye recolors the whole pen |
| Baby bouncer | `jumper` | Right-click to sit. Jump in time with the landing |
| High chair | `high_chair` | Put food on the tray, four bites; meals are more filling here |
| Rocker, six kinds | `rocker_midnight`, `_bunny`, `_bear`, `_dino`, `_kitty`, `_cloud` | Right-click to lie down. Buttons: speed and tune. Dye changes the style |
| Stroller, six kinds | `stroller_midnight`, `_bunny`, `_bear`, `_dino`, `_kitty`, `_cloud` | Right-click the ground to unfold, right-click to sit, Shift + right-click to take the handle. Hit an empty one to fold it. Dye changes the style |
| Lumpy semolina | `semolina` | One bowl in three has a lump; it gives absorption for two minutes |
| Baby powder | `baby_powder` | A cloud: monsters lose you for 4 seconds, speed for 10 seconds. 15 seconds of cooldown, 24 uses |
| Cheek cream | `cheek_cream` | No chill for three minutes, 12 uses |
| Pillow | `pillow` | Pillow fights: does not hurt, knocks back. No effect on nannies |
| Teddy, night light | `teddy_bear`, `night_light` | Sleep is calmer with them near the bed. You can hug the teddy in your hands |
| Cribs | `crib_moon`, `crib_forest`, `crib_sea`, `crib_rocket` | See "Sleep" |
| Mobile | `mobile` | Right-click a crib to hang it. Turns, plays, attracts dreams |
| Changing mat | `changing_mat` | Right-click to change your own diaper, with a lot of fuss. Shift stops it |

Most items come with ten characters (bunny, kitten, panda, penguin, whale, unicorn, dino, astrobear, strawberry, octopus) and in plain colors.

### Nannies

- They live in villages next to the villagers. Every village has a nanny's house: if the world did not create one, she builds it herself on a free spot when you come close. She does not touch buildings, paths or garden beds, but may remove a couple of trees on a slope.
- Right-click to talk, Shift + right-click for the shop. In the window you can pick a line or type your own words. If the nanny did not understand, she says so.
- Two icons in the corner of the window: `$` is the shop, `⚙` is her temperament (sliders).
- Friendship grows from talks, flowers, cookies and cakes: stranger → acquaintance (5) → pal (10) → friend (15) → close friend (25) → best friend (35) → family (60).
- A nanny tells which sefira she is only to a friend who already knows about the sisters.
- "Come with me": she follows until you ask her to stay. There is no time limit.
- She introduces herself: shouts from afar and runs to meet you. Run away and she gives up after 10 seconds, but remembers it.
- She notices what you wear and hold, and teases you kindly.
- She removes enemies with her own weapon: a katana, a spear, twin blades or a scythe. If there are two nannies and you are talking to one, the other protects you. She brags in chat at most once every five minutes. She notices bosses from 48 blocks away.
- A deadly blow within 20 blocks of a nanny is not deadly: she makes it in time with her rattle. The `/kill` command and falling into the void are stronger than she is.
- Other mods can't bully a nanny either: she won't sit in boats, minecarts or other mods' seats, and she won't go on a lead. When her health runs low or she is hit five times in half a minute, she goes home unharmed and sulks at whoever did it until tomorrow. 
- A cage is a place where a nanny can walk over fewer than 16 blocks with no way out: no wooden door, no ladder, no gap two blocks high (a gap at her feet doesn't count). With a friend inside it is a den, not a cage. After a minute in a cage that is closed from above too, she says "Almighty Push!" and breaks its walls and lid within 5 by 5 blocks; the blocks drop. The floor, chests, this mod's things, unbreakable blocks and everything behind the walls stay. From a pen or a pit open from above, or with `mobGriefing false`, she quietly goes home.
- She forgives the first hit. For a second one within 15 seconds she takes out a pillow: a bonk on the head, no damage. Below "pal" you get three bonks and the Bump of Shame for a minute (three hearts fewer, weakness, slowness). Pals and up: two bonks and a minute in the corner.
- The tenth nanny, **Keter**, does not come uninvited. Become family to a nanny and ask why you have never met her. She appears next to her sister. Only she makes references to other worlds.
- Errands: each of the nine sisters has her own story. Offer help to a nanny you know (5 friendship). The reward is a bead for the bracelet.

| Sister | What she asks for |
|---|---|
| `classic`, beauty | three different small flowers |
| `sunny`, kindness | feed three different animals |
| `sakura`, severity | sleep through the night |
| `ginger`, victory | win a pillow fight or hide-and-seek |
| `chestnut`, understanding | solve three riddles |
| `maid`, splendor | find a button in grass or leaves (12 bushes at most) |
| `scholar`, wisdom | on a clear night, look up at seven stars under the open sky |
| `moon`, foundation | a dream star |
| `honey`, kingdom | plant five sprouts |

- After the first bead you can ask a nanny to invite a sister whose bead you do not have yet. One guest at a time; then she stays or goes home, as you say.
- With all nine beads any nanny will call Keter, even if you are not family yet. Only Keter knows the secret.
- If you lose the bracelet, a nanny gives it back with all its beads.

### The nannies' day, habits and memory

- **Morning (until 9:30 game time):** the nanny cooks at a furnace, campfire or crafting table within 10 blocks of home, then brings breakfast to a player she knows. One breakfast a day per player, and every sister has her own dish: pancakes, bread, cookies, honey, pie, potatoes, apples or semolina.
- **Day:** she walks near home, smells flowers, looks at the bell, chats with her sisters. Once a day she invites a friend for a walk; if you stayed close and it was a walk to a flower, you get a flower.
- **Evening (from about 17:20):** she comes to a friend and says in chat that it is almost bedtime. At night she comes looking for you to put you to bed.
- Fights, games, talks and anything else come before the routine. Keter, guests and nannies busy with a party do not follow it. Switch it off with `nannyRoutine`.
- **Habits in hide-and-seek and pillow fights:** Tiferet plays fair, Chesed lets you win, Gevurah searches strictly and warns before a blow, Netzach peeks at "fifteen" and once claims an extra point (then gives it back), Binah hears giggles from afar and dodges more, Hod bows after a hit and is wide open, Chokhmah starts with the nearest spots and throws pillows more often, Yesod falls asleep at "ten", Malkhut laughs from tickles and forgets to defend herself.
- **Memory:** the next day the nanny asks about yesterday: the snowman, hide-and-seek, the fight, the dream, the whale, the fort, the kite, the sled, puddles, the carousel, the drawing, the stroller, the dollhouse, the swing, the walk and breakfast.

### Mood and the Diary of Deeds

- **The icon** to the right of the hotbar, with a fun bar below it. Six moods: calm, rested (slept recently, 8% faster), joy (played a lot, two extra hearts), boredom, sleepiness and hunger. A bad mood never punishes you.
- **Fun** grows from deeds in the diary: something new today gives 20, a repeat gives 7, the same thing twice in a row does not count. Without games it slowly goes down.
- **A nanny friend** nearby notices each mood once a day. If you are bored she suggests a deed you have not tried, and the first time she gives you the diary.
- **Diary of Deeds:** 48 deeds in five chapters, each with a hint and the time you did it. A full chapter gives a sticker and a dream star. Crafting table: a book, paper and light blue dye.
- **Scribbles and stickers** (`diaper/Notebook`, `client/NotebookArt`): you can draw on any of the 9 pages, one cell is 2 pixels, 150 by 93. New strokes can be erased while the page is open; after the check mark, turning the page or closing they stay forever. Black and gray are always there, other colors need crayons in your pocket. Stickers come from a pack (48), up to 40 per page, and a peeled one goes back into the pack.
- **A new diary** comes from a nanny (topics `diary_*` in `tools/dialog.txt`), only if you already had one. Your deeds are kept. The two latest old versions stay with the player in `mymod_notebook_old`, and the nanny gives them back if you ask.
- **TV** (`block/TvBlock`, `client/TvShow`, `TvClient`, `TvLibrary`, `TvScreen`): the server remembers the video name, its start tick, pause and volume; every player decodes picture and sound (JCodec, the "Diaper Mod TV" thread), at most two TVs at once and within 28 blocks. The next video is chosen by the remote of whoever turned it on. Built-in videos are in `assets/iamababymod/tv` (H.264 without B-frames, 426 by 240, mono AAC), the list is in `TvBlock.CARTOONS`, authors in `VIDEOS.md`. Your own: the `iamababymod_tv` folder next to `saves`, mp4 or mov, H.264 and AAC, order and settings in `library.json` there.
- **Other mods** (`entity/OtherMods`): none is required, everything is recognized by registry names. The nanny fights a boss in combos (`entity/NannyCombo`): 100 ticks, a quarter of its health, 11 dashes, a flip, six seraphs with swords, a blow from above. The seraphs and the hand are `entity/HeavenEntity`, drawn by `client/HeavenRenderer`. If the boss has `nannySealHealth` health or more (10000), combos go down to half, then `entity/NannySeal`: the nanny steps back, a seal holds the boss, and a hand from heaven finishes it with one blow. The `iamababymod:nanny_blade` damage passes armor, shields and resistance, and damage cut by the other mod is made up directly. An unknown modded enemy with 150 health or more, or with the `c:bosses` tag, counts as a boss too. Sleeping bosses and other players' helpers are left alone. A new boss: a line in `BOSSES` and a phrase `nanny_boss_KEY` in `tools/gen_lang.py`. Other mods' stoves: the tag `iamababymod:nanny_stoves`.
- **What the nanny says to bosses** (`OtherMods.special`, phrases `nanny_boss_*`): demons, angels and major arcana are her brothers and sisters; final bosses get a speech before each combo, `nanny_final_1..3`. A mob with an SCP number in its name: Keter rolls her eyes, and if its class really is Keter (017, 035, 058, 076, 106, 610, 682, 939) she is especially outraged; SCP-999 is kind and is left alone. When a boss writes in chat (`OtherMods.speech`, `BossSaid`), the nearest nanny answers with `nanny_reply*`, at most once every eight seconds.
- **Family dictionary** (`entity/Kin`): a demon, angel, fallen one or major arcana is recognized by words in the registry name, then by tags, then by the displayed name, Russian or English. Words like queen, lady or succubus mean a sister; if unclear, it is a brother. Fish, animals and demon hunters do not count. Your own words: the `nannyKin` setting, for example `"gremlin=demon"` or `"somemod:lady_dusk=fallen_sister"`; `none` removes something from the family. Phrases: `nanny_boss_KIND` before a fight, `nanny_bye_KIND` after, `mods_kin_KIND` for peaceful ones.
- **Family and fire**: a modded brother or sister who targets a player is an enemy even if the nanny hardly knows that player (`NannyGuard.threatens`); if she greeted them recently she says `nanny_naughty_*`. A burning player within 32 blocks is put out (`NannyEntity.douse`); the damage itself goes through, and the rattle saves you from death (`RescueLogic`).
- **A sleeping brother** (`OtherMods.hush`): if the scariest one (see below) is within 24 blocks but has not noticed anybody, the nanny does not touch him. She whispers in chat and asks you to be quiet, at most once every ten minutes: `nanny_hush`, or `nanny_hush_pacifier` if your pacifier is in.
- **"Sisters!"** (`entity/NannyWar`): the Devil, Satan, Lucifer or the Scarlet King (`Kin.devil`; the whole name must match, in the registry, in the displayed name or on a monster's name tag; in `nannyKin` it is the kind `devil`). The nanny squeals and calls everyone: ten styles gather, those who live nearby come running, the others come as guests and then vanish. The fight follows a schedule of 1260 ticks: a wave of dashes, a counterattack, a carousel, a counterattack with healing to 55%, a fast wave, a counterattack, a circle in the sky with seraphs and one blow together. Health goes down by shares, so only players can end it sooner. Small enemies are cleared once a second. The sisters gather once per enemy, and for weak modded mobs at most once every five minutes. Phrases `nanny_war_*`, advancement `nanny_war`.
- **Visiting brothers and sisters** (`entity/SiblingEntity`, `client/SiblingRenderer`): the topic `n_white` opens after a boss is beaten together with a nanny (`boss_won`) and after she tells who she is (`who`). Misha, Sasha, Anya, Gavryusha and Rafa stand in a half circle, wave, say hello in chat and leave into the light after sixteen seconds. Skins come from `tools/gen_battle.py`. Keter has the topic `k_name`: after it she is labeled "Nanny Nastya".
- **Home things** (`block/HomeBlock`) and chores (`NannyRoutine`, step CHORE): the nanny looks for them within 8 blocks of home. Once a day a nanny friend calls you to the TV. Models come from `tools/gen_tv.py`, the house from `tools/gen_house.py`.
- Pencil pictures, stickers and tools come from `tools/gen_notebook.py`. A new sticker: a picture there and a name at the end of `Notebook.STICKERS`.
- Settings: `moodIcon`, `moodBonus`. Code: `diaper/Mood`, `diaper/Diary`, `client/MoodHud`, `client/DiaryScreen`. A new deed: a line in `Diary.Deed`, texts `diary.iamababymod.<flag>` and `.hint`, a flag from `Story.set`.

### Diapers

- **Their own slot:** in the survival inventory above the tights. Click with a clean diaper to put it on (the old one comes back), with an empty cursor to take it off.
- **Full diapers and pull-ups:** pull-ups (kitten, penguin, dino) get wetter every 4–7 minutes, Soggy after 10. All others get wet 1.5 times slower, Soggy after 20. The settings give the times for pull-ups.
- **Sounds:** rustling, steps, the fastener and wriggling are recordings of soft fabric.
- **Your own drawing:** crayons in one hand, a diaper in the other, right-click. Or a diaper and a drawing on the crafting table; you keep the drawing. Big picture at the back, small one in front.
- **Cloudy and rainbow:** only from Dreamland's chests, in about one of eight, two at a time. Sparkles follow them.
- **Getting wet:** an icon with a strip next to the mood face. The strip on the diaper and on the icon changes color smoothly, about ten seconds a step, from the bottom up: yellow, faded, light green, turquoise, blue. With each mark the diaper gets puffier and bouncier, you waddle, and steps change from a rustle to a squish.
- **The mat:** eight seconds: tapes, a cloud of powder, a clean diaper, tapes, "poof". The player does it all alone, over clothes. A nanny pal nearby stands opposite and makes you laugh: peekaboo, four funny faces, a rattle. She does not change the player.
- Settings: `wetEveryMinMinutes`, `wetEveryMaxMinutes`, `wetIcon`, `diaperPhysics`, `diaperSounds`. Code: `diaper/DiaperArt`, `client/DiaperPhysics`, `diaper/MatLogic`, faces in `entity/NannyPlay` (step `FACES`). Pictures: `tools/gen_diaper.py`, sounds: `tools/gen_sounds.py`.

### Swaddles

- Eight kinds: `swaddle_rose`, `sky`, `bunny`, `kitty`, `bear`, `whale`, `duck`, `stars`. Right-click to bundle up over your clothes. The item stays in your backpack.
- Forward: a caterpillar crawl (35% speed). Space: a hop, longer together with forward.
- **You can always get out:** 8 quick presses of Shift, anywhere; after a second of rest the count slowly drops. A hit, water, digging, swinging and flying with elytra open it at once. After rejoining the world you are no longer in it. While riding, Shift does not dismount you until you have wriggled out.
- You do not get cold in it, fall asleep 1.4 times faster and more calmly, and healing in a stroller or rocker is level two.
- A nanny pal bundles you up only when you ask (nodes `sw_wrap`, `sw_bow`). If you have no swaddle, she gives you one. She ties the bow and picks you up (`NannyCarry`).
- **Hands inside:** no hitting, digging or using items. The pacifier, nannies, beds, rockers and strollers work.
- **The bow:** alone you make a plain swaddle. A friend: right-click a player with a swaddle, they agree with a click in return, then the friend holds right-click (swaddle, then bow). The swaddle stays with the bundled player.
- **In her arms:** "Comfy?" (`sw_comfy`): "just right" and "it's tight" lead to rocking, "a bit longer" cancels it. Pacifier after 1 minute, rocking after 2, sleep for about 45 seconds, then the nanny lays you in a rocker, a stroller or (at night) a bed. Requests `sw_more`, `sw_sleep`, `sw_down`. She does chores with one hand meanwhile.
- **Dreamland:** in a swaddle you need only the pacifier and the lullaby. In the dream the swaddle is gone, back home it is on again.
- **Stroller:** lying down only.
- Code: `diaper/SwaddleLogic`, `item/SwaddleItem`, `client/SwaddleClient` (its own player renderer without arms, legs and armor). Pictures and recipes: `tools/gen_swaddle.py`.

### The nursery

- Hide-and-seek: the "Hide-and-seek!" button of any nanny you know except Keter. 20 seconds of counting, 60 of seeking, winning gives 4 cookies. Hide in a chest, barrel, bed or leaves.
- Puddles: appear near the player in the rain (up to 12) and dry by themselves. Switch off with `puddles`. A nanny nearby gives you your first boots when you jump into a puddle without them.
- Fort: at least 10 big cushions and 4 blankets within three blocks around you, and a blanket overhead. Inside, wounds heal and monsters do not notice you.
- Pillow fight: bonk a nanny you know with a pillow (or throw it, right-click). First to five; crouch to dodge a big swing. A win gives 4 cushions, a loss 2 cookies. Keter does not fight.
- Sleds: speed comes from the slope; they slide far on snow and ice and stop on grass. From two hearts a nanny pulls the rope if you sit on snow for three seconds; you steer by looking, "back" lets go.
- Rattle: from two hearts, every 1.5–3.5 minutes while you are in a stroller, playpen, rocker, bouncer or high chair.
- Album: 30 events in `diaper/Album.java` (`Kind`), captions `album.iamababymod.<event>` and `.text`. A picture appears when something happens for the first time.
- Drawing: giving one to a nanny adds 3 friendship. She takes it to the nearest fridge, or keeps it until she finds one.
- "Shall I show the other kids?" (`diaper/Share`, `client/ShareScreen`): the nanny asks an artist who gives her their own drawing, and "yes" opens a screen that says what is sent and where, with an optional nickname and an optional letter of up to 500 characters. The website fridge shows the drawing and the nickname; only the site owner reads the letter. The player's own game sends the drawing to imababyofficial.space, only after the Send button, up to ten a day. After a "no" she does not ask again until tomorrow. Turn it off with `shareDrawings`, for everyone on a server or just for yourself.
- Birthday: the first about a week after you enter the world, then every `birthdayEveryDays` game days (96, zero turns it off). The nanny next to you starts it; the others come as guests and leave later. The candles wait a minute. Code in `entity/Party.java`.
- Living teddy: friendship grows from hugs (three a day) and nights next to him; he needs 20, about four days. After that a teddy placed within 4 blocks of the bed comes alive at night, chases monsters with a pillow and sits down again in the morning. Switch: `livingTeddy`.
- Playpen: soft to fall into, monsters cannot climb over, heals a little every 10 seconds. Up to 100 blocks in one pen.
- Bouncer: pressing space within 6 ticks before touching the floor or in the first 3 after counts as in time. Each such jump is higher, up to one block; a miss resets the count. 10 in a row give Zoomies and jump boost, 25 an advancement. Needs room overhead.
- High chair: while seated, right-click anywhere to put down food from your hand or take a bite. Shift + right-click from outside takes the food back. The player eats alone.
- Bouncers and high chairs can be dyed: pink, blue, mint, lilac (`block/Look.java`).
- Rocker: you lie down and it starts at speed one. Lying down, right-click changes speed (0…3), space the tune (0…3), Shift gets up; with food in hand right-click eats. From outside, the same buttons on the panel (left half speed, right half tune) or Shift + right-click. Needs room above and behind for your head. Heals every 10 seconds, resets insomnia after a minute (no phantoms). An empty one stops after a minute.
- Stroller: you sit down yourself, and a nanny within 12 blocks takes the handle from two hearts (`PAL`). It usually goes where you look, up to 48 blocks from the start. Right-click for the hood, space to turn the seat, Shift to get up, right-click the nanny to talk. In rain and snow the hood goes up by itself. You can push a friend yourself.
- Lullaby: after 3 minutes of strolling (then every 6) the nanny stops, sometimes raises the hood, rocks you and sings. The "Stay awake!" mini-game lasts 35 seconds: click the sleepy critters, the star perks you up, space shoos the nearest one. Win and you ride on. Lose and you sleep for up to a minute with a cartoon, which heals and counts as rest. Esc: no game, just ride.
- Rocker tunes are notes in `block/RockerBlock.java` (`TUNES`): step in ticks, notes 0…24, -1 is a rest. Note block sound.
- A new rocker: `RockerBlock.Kind`, a line in `ROCKERS` and `RTOYS` in `tools/gen_data.py`, fabric in `tools/gen_nursery.py`, a recipe and texts.
- Powder and cream are used by the player with one click: a cloud, or a dab on the cheeks.

### Cold and tights

- In a cold biome under the open sky without tights you get cold after 30 seconds: three hearts fewer and minus 5 food. Warm up with tights, in a lit house or by a fire, in about 20 seconds; the food comes back.
- If a nanny walks with you in the cold, she stops you and asks for your foot. Where it does not snow (taiga) you can beg off for five minutes. You can run for 15 seconds, then she catches up. On a horse or with elytra she uses omnipresence.
- Tights go on over your clothes. Tights put on by a nanny stay on for five minutes.

### Sleep

- Calm builds up in bed. A pacifier, teddy, nanny, drowsiness and a crib soothe you: far less tossing and turning. A wet diaper gets in the way.
- The nanny sits on the edge of an ordinary bed (stands next to a crib) and sings. The button "A story, please!": she reads one of five books.
- When your eyes close, a dream starts: a cartoon, jumping sheep (space or click) or music. The sheep runs by itself; jump on the bright strip, and once more in the air. The sheep has three hearts: touching a fence takes one, and with none left it lies down for a rest, then you can run again. The best run is kept until you wake up. Sometimes you simply sleep until morning. By the seventeenth group of fences speed reaches its cap (4.095); from 5 points two fences may stand in a row, from 12 even three (one jump, one heart), and fences are spaced so there is always time for the next jump (`SheepGame.gap`).
- From "friend" (three hearts) the nanny calls you to bed at night: "all right", "five more minutes" (two real minutes) or "I don't want to" (will not help). She takes your hand and leads you to a bed within 20 blocks, or puts up a crib if there is none. On the way she notices monsters from 10 blocks; if disturbed a second time, from 30.
- Two nannies tuck you in together.
- Chat is hidden in bed: only the last message shows, small and briefly.
- When a new version is out, Mila says so in chat once per launch, with a link to the website. To know that, the game downloads imababyofficial.space/update.json on launch. To turn it off: `versionCheck = false` in `config/fml.toml`.
- A teddy near the bed joins the dream: now and then (every tenth fence and while the sheep rests) peeks from below with a sign in the sheep game, plays a part in cartoons.
- `Q` while asleep: wake and get up. Drowsiness from milk is gone after sleep.
- In the morning the nanny asks what you dreamed about.

| Crib | Where it likes to be | Morning gift | Cartoons |
|---|---|---|---|
| Moon | under the open sky | night vision | the cow and the moon, starfall, the moon swing |
| Forest | leaves nearby | regeneration | the hedgehog and the apple, the owl and the fireflies, the squirrel |
| Sea | water nearby | water breathing | the whale, the octopus orchestra, the crab dance |
| Rocket | height 90 and up | slow falling | the rocket, the astronaut, the flying saucer and the cow |

An ordinary bed has three cartoons of its own: the kitten in the box, the teddy parade, the star.

Dreamland: instead of a cartoon you enter the dimension `iamababymod:dreamland`. You need everything at once: a diaper on, a pacifier in, a teddy (in hand, hugged in bed or standing near) and a nanny singing a lullaby. Works in a bed, a stroller and a rocker, and brings you back there. With everything ready the first time is certain, then 60% of dreams (`dreamlandReadyChance`), but never two misses in a row. In bed four little windows show what is missing. Five islands, cloud sheep that bounce you, a chest on each island; you keep the things. No damage, no breaking blocks, if you fall you are brought back. The dream lasts `dreamlandSeconds` seconds, Q wakes you sooner. Switch off with `dreamland`.

Before any sleep your eyes slowly blink twice and close (5 seconds, `DreamLand.EYES`): in bed, stroller, rocker and in arms. They open just as slowly. Drawn by `client/Eyes.java`, started by the server through `DreamLand.closeEyes`.

### Dreams by crib

An ordinary bed, stroller and rocker lead to the clouds, the moon crib to a starry night, the forest crib to a sweet forest, the sea crib to the sea (you can breathe there), the rocket to the Moon (everything is light there). Your teddy walks with you and points at the nearest chest with sparkles. The cloud whale waits at the edge of the island: right-click or jump on his back, Shift to get off. Carries up to four.

15 dream toys hide in the chests, three for each kind of dream. The chance is 30% per chest, and if the first four are empty the fifth is certain, while there is something left to find in that dream. The whole collection gives three dream stars.

### The dollhouse

Five rooms, ten spots for a doll, eight dolls at once. Drag dolls with the mouse from the shelf and back; lamps click. Five granted wishes give a present once per game day. A nanny who is a pal or closer sits down and moves her own doll. Keter's doll appears after you meet her. The "Dreams" tab opens dream toys: up to ten in the house, and only the one who found a toy can put it there.

### Childlike abilities

| Ability | How to get it |
|---|---|
| Under Her Wing | a nanny patted your head: healing and a little armor |
| Safe Zone | crouch with a teddy in your hands: monsters lose you for 10 seconds, once a minute |
| Zoomies | sleep well: you run faster for a minute |
| Soft landing | a diaper, tights and Under Her Wing soften falls |
| Hiccups | sometimes after milk. A pacifier cures them |
| The Giggles | from a nanny's cuddles. Almost no use |

### Settings

`config/iamababymod-common.toml` or "Mods → I am a Baby Mod → Config". The main ones: `nannyGuard`, `nannyBosses`, `nannySealHealth` (boss health that calls the hand), `nannyKin` (your own words for the family dictionary), `nannyRescue`, `nannyRescueRadius`, `nannyBedtime`, `nannyTights`, `coldWeather` and `coldHunger`, `babyPowers`, `nannyHouses`, `nannyChancePercent`, `birthdayEveryDays`, `livingTeddy`, `dreams`, `dreamSeconds`, `drowsyEyes`, `drowsyStumble`, and the diaper timings.

## For an AI assistant

You are helping a person change this mod. Ask for the source folder first: the mod cannot be rebuilt from the `.jar` alone.

### Rules of the mod

1. Everything is kind and innocent: coziness, care, jokes. No nudity and nothing adult. The nanny does not check, change or feed the player; on the mat the player does everything alone, over clothes. She puts tights on in a cartoon way, in one "zip", also over everything. No spanking: whoever misbehaves gets a pillow and the corner.
2. Characters and tunes are our own. References to other worlds are short, joking and only from Keter.
3. We say "Tree of Life" and "sefirot". The nannies are angels too: hints of faith are warm, never mocking.
4. The physics in the jokes is real. The link between physics and faith is the nanny's wordplay, not science.
5. Do not change the look of the `classic` nanny: it is approved.
6. All texts exist in two languages, Russian and English. Voice lines too: the English ones are in `sounds/en`.
7. Update notes are written by "mom" (see `CHANGELOG.md`).

### Where things are

| Path | What is there |
|---|---|
| `src/main/java/com/iamababymod/MyMod.java`, `Config.java` | registration and settings |
| `entity/NannyEntity.java` | the nanny: talks, friendship, chores, bed |
| `entity/NannyGuard.java`, `NannyShop.java`, `NannyHouses.java` | katana, shop, houses |
| `entity/NannyBedtime.java`, `NannyDuet.java` | bedtime and the scene with Keter |
| `block/NurseryBlock.java`, `PlaypenBlock`, `JumperBlock`, `HighChairBlock`, `entity/SeatEntity.java`, `client/NurseryRenderer.java`, `diaper/NurseryLogic.java` | playpen, bouncer, high chair |
| `entity/NannyHide.java`, `HideEntity.java` | hide-and-seek |
| `entity/NannyPlay.java`, `diaper/Album.java`, `client/AlbumScreen.java`, `NannyBookLayer.java` | rattle, phone, swings with a nanny, the album and the book in hands |
| `diaper/Drawing.java`, `client/DrawScreen.java`, `DrawingArt.java`, `block/FridgeBlock.java` | drawings, the crayon screen, the fridge |
| `entity/Party.java`, `block/BirthdayCakeBlock.java`, `item/GiftItem.java`, `SockItem.java` | birthday |
| `diaper/TeddyBond.java`, `entity/TeddyEntity.java`, `client/TeddyRenderer.java` | living teddy |
| `block/SwingBlock.java`, `SlideBlock`, `SandboxBlock` | playground |
| `block/CarouselBlock.java`, `entity/CarouselSeat.java` | carousel and its seats |
| `diaper/WeatherLogic.java`, `block/PuddleBlock.java`, `SnowmanBlock.java`, `entity/SledEntity.java`, `client/SledRenderer.java` | puddles, snowman, sleds |
| `entity/KiteEntity.java`, `item/KiteItem.java`, `client/KiteRenderer.java` | kites |
| `entity/Errands.java`, `item/BraceletItem.java` | errands, the bracelet and the song. Words: nodes `e_*` and `k_secret*` in `tools/dialog.txt` |
| `block/FortBlock.java`, `diaper/FortLogic.java` | cushions, blankets, clouds; fort rules |
| `entity/NannyPillow.java`, `entity/PillowShot.java`, `item/PillowItem.java` | pillow fights |
| `block/DollhouseBlock.java`, `client/DollScreen.java`, `client/DollArt.java`, `tools/gen_dollhouse.py` | dollhouse: rules and wishes, screen, dolls, pictures |
| `entity/DreamWhale.java`, `entity/DreamTeddy.java`, `diaper/DreamToy.java`, `client/ToyArt.java`, `tools/gen_dreams2.py` | the whale, the teddy in dreams, dream toys |
| `diaper/DreamLand.java`, `diaper/DreamBuilder.java`, `client/DreamSky.java`, `entity/DreamSheep.java` | Dreamland: entering and leaving, islands, sky, sheep |
| `block/RockerBlock.java`, `client/RockerRenderer.java` | rocker: buttons, tunes, pose |
| `entity/StrollerEntity.java`, `NannyStroll.java`, `client/StrollerRenderer.java`, `StrollerClient.java`, `StrollerGame.java` | stroller, strolls, "Stay awake!" |
| `item/CareItem.java`, `SemolinaItem.java` | powder, cream, semolina |
| `entity/NannyTights.java`, `NannyScold.java` | the tights chase; kick, pillow and corner |
| `entity/NannyDialog.java`, `Story.java`, `NannyMemory.java`, `NannyChat.java` | dialog tree, player flags, nanny memory, understanding typed words |
| `client/Voice.java` | picks the nanny's voice by game language |
| `diaper/` | diaper, sleep, abilities (`BabyLogic`), cold (`ColdLogic`), tights slot (`TightsLogic`), mat, rescue, drowsiness |
| `client/` | talk window, nanny model, eyelids, dreams, mobile |
| `gametest/` | automated tests (`ModTests`) and the demo with screenshots (`Demo`) |
| `tools/` | generators. Edit pictures, models, translations, recipes and houses **there**, not in the generated files |

### Commands (from the source folder, where `gradlew.bat` is)

```
python tools/gen_lang.py        texts and dialogs
python tools/gen_data.py        models, recipes, loot, advancements (then gen_diaper.py and gen_tv.py)
python tools/gen_dreams.py      dream characters
python tools/gen_nursery.py     nursery fabric, semolina, powder, cream
python tools/gen_clothes.py     sundress, overalls, hat, pillow, icons
python tools/gen_weather.py     boots, puddles, kites
python tools/gen_park.py        carousel, sleds, snowman (and all of gen_data)
python tools/gen_dreams2.py     whale and dream toys (and all of gen_dollhouse)
python tools/gen_dollhouse.py   dollhouse (and all of gen_errands)
python tools/gen_fort.py        fort and Dreamland (and all of gen_park)
python tools/gen_errands.py     bracelet, button (and all of gen_fort)
python tools/gen_house.py       houses
gradlew.bat runGameTestServer   automated tests
gradlew.bat runDemo             demo with screenshots (DEMO_PART=N for other scenes)
gradlew.bat build               the finished file in build/libs
```

Run the automated tests after every change. After changing pictures or poses look at the `runDemo` screenshots: you cannot check looks by reading code.

### Dialogs

Everything the nanny says in branches is in `tools/dialog.txt`. Each line is a pair, `Russian | English`.

```
== name ; if condition,condition ; prio 9
? Реплика игрока | The player's line that opens the topic
> Слова няни | Nanny's words
~                                   the next variant of the same answer
> Другие слова | Other words
! +flag,giggle                      what to do
- Ответ игрока | Answer -> node     go to a node (hub is the topic list)
- Ответ | Answer => реакция | reaction => напоминание | recall later
```

- **Conditions:** `first`/`others` (one nanny met, or more), `acq`, `pal`, `friend`, `close`, `best`, `family` (friendship at least), `keter`/`-keter`, `evening`, `dream1`–`dream4` (cartoon, sheep, music, Dreamland), `katana`/`scythe`/`spear`/`twins` (her weapon), what the player has (`diaper`, `pacifier`, `swaddled`, `bodysuit`, `tutu`, `tights`, `sundress`, `overalls`, `hat`, `teddy`, `pack`, `rattle`), `snow`, `chilly`, `powder`, `creamy`, `hurt`, `drowsy`, `rain`, `thunder`, `two` (a second nanny nearby), `is_<style>` (which sister), `y_<flag>` (the flag was set yesterday), `mood_<mood>`, `ready` (her errand is done), `given` (you have her bead), `beads`, `bracelet`, `visitor`, `sock`, `+flag`/`-flag`. `!` before a condition means "not". The full list is the method `holds` in `NannyEntity`. For an answer the condition goes last: `; if best`.
- **Node marks:** `prio` importance, `rep` may repeat, `keep` is never hidden, `ask` a question from the nanny (asked once per player), `wake` after sleep, `open` the nanny starts with it when the conditions fit.
- **Actions:** `+flag`, `happy`, `surprised`, `giggle`, `shine`, `trust`, `book`, `keter`, `smirk`, `cookie`, `swaddle`, `carry_rock`, `carry_long`, `carry_sleep`, `carry_down`, `tights_on`, `tights_wait`, `tights_run`, `blush_off`, `take`, `bead`, `bracelet`, `sister`, `home`.
- **Nothing out of the blue:** you can ask about an event only after it happened. The mod sets flags itself: `sung`, `mobile`, `crib`, `read`, `patted`, `snack`, `ran`, `saved`, `boss`, `fight:katana` and others. Start with a lead-in: first "you sang to me", then the question.
- `K:` at the start of a line means Keter speaks, `S:` means the sister nanny cuts in. `%name%` and `%sefira%` are the nanny's name and sefira.
- A `>` line has no `|` inside a phrase and no stray `%`.

Bedtime books: `tools/books.txt`, a line `== id ; Russian title | English title`, then the pages. A new book is picked up automatically.
