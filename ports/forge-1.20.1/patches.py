"""Замены для отдельных файлов: имя файла -> [(было в 1.21.1, стало в 1.20.1)]."""

# Legacy переносит миры 1.21.1 со старого имени мода; на 1.20.1 таких миров нет, вместо него пустышка из compat
SKIP = {'com/iamababymod/Legacy.java', 'com/iamababymod/gametest/WorldCheck.java'}

# Вырезается кусок от первой строчки до второй (вторая остаётся)
CUTS = {
    'ModTests.java': [('    /** Всё, что лежало в мирах под именем mymod', '    private static ServerPlayer player(GameTestHelper h) {')],
}

EYES = '''
    @Override
    public float getStandingEyeHeight(net.minecraft.world.entity.Pose pose, net.minecraft.world.entity.EntityDimensions size) {
        return %sF;
    }
'''


def recipe(name):
    return [(f'public {name}(CraftingBookCategory category) {{\n            super(category);',
             f'public {name}(net.minecraft.resources.ResourceLocation id, CraftingBookCategory category) {{\n            super(id, category);')]


def dyeable(name, parent):
    return [(f'class {name} extends {parent}', f'class {name} extends {parent} implements net.minecraft.world.item.DyeableLeatherItem')]


PATCHES = {
    'Config.java': [
        ('.defineListAllowEmpty("nannyKin", java.util.List.of(), () -> "gremlin=demon", ',
         '.<String>defineListAllowEmpty(java.util.List.of("nannyKin"), java.util.List::of, '),
    ],
    'MyMod.java': [
        ('        Legacy.config();\n        Legacy.aliases(COMPONENTS, ATTACHMENTS, EFFECTS, SOUNDS, BLOCKS, BLOCK_ENTITIES, ENTITIES, ITEMS, TABS, RECIPES);\n', ''),
        ('        modBus.addListener((net.neoforged.neoforge.event.ModMismatchEvent e) -> e.markResolved(Legacy.OLD));\n', ''),
        ('        game.register(Legacy.class);\n', ''),
        ('DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID)', 'DeferredRegister.createDataComponents(MOD_ID)'),
        ('    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MOD_ID);\n', ''),
        ('''    public static final Supplier<AttachmentType<DiaperData>> DIAPER_DATA =
            ATTACHMENTS.register("diaper", () -> AttachmentType.builder(() -> new DiaperData()).serialize(DiaperData.CODEC).build());
''', ''),
        ('        ATTACHMENTS.register(modBus);\n', '''        modBus.addListener((net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent e) -> e.register(com.iamababymod.compat.Attach.Holder.class));
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(() ->
                net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES.put(USED_DIAPER.get(), 0.3F)));
'''),
        ('import net.neoforged.neoforge.attachment.AttachmentType;\n', ''),
        ('import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;\n', ''),
        ('import net.neoforged.neoforge.network.registration.PayloadRegistrar;\n', ''),
        ('import net.neoforged.neoforge.registries.NeoForgeRegistries;\n', ''),
        ('import net.neoforged.fml.ModContainer;\n', ''),
        ('.addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, id("drowsy_mining"), -0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)', ''),
        ('\n                    .addAttributeModifier(Attributes.JUMP_STRENGTH, id("giggles_jump"), 0.06, AttributeModifier.Operation.ADD_VALUE)', ''),
        ('\n                    .addAttributeModifier(Attributes.JUMP_STRENGTH, id("thinking_jump"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)', ''),
        ('Attributes.STEP_HEIGHT', 'net.minecraftforge.common.ForgeMod.STEP_HEIGHT_ADDITION.get()'),
        ('\n                    .usingConvertsTo(net.minecraft.world.item.Items.BOWL)', ''),
        ('public MyMod(IEventBus modBus, ModContainer container) {',
         'public MyMod() {\n        IEventBus modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();'),
        ('container.registerConfig(', 'net.minecraftforge.fml.ModLoadingContext.get().registerConfig('),
        ('modBus.addListener(MyMod::registerPayloads);', 'registerPayloads();'),
        ('        Guide.write();\n', '''        game.register(com.iamababymod.compat.Bridge.class);
        game.register(com.iamababymod.compat.Attach.class);
        game.register(com.iamababymod.compat.Body.class);
        Guide.write();
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> new MyModClient(modBus));
'''),
        ('registerPayloads(RegisterPayloadHandlersEvent event) {\n        PayloadRegistrar registrar = event.registrar(',
         'registerPayloads() {\n        com.iamababymod.compat.Packets registrar = new com.iamababymod.compat.Packets(id("main"), '),
    ],
    'ModEffect.java': [
        ('''        super(category, color);
    }
''', '''        super(category, color);
    }

    public ModEffect addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attribute what, net.minecraft.resources.ResourceLocation id, double amount,
            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation how) {
        addAttributeModifier(what, com.iamababymod.compat.Mods.uuid(id).toString(), amount, how);
        return this;
    }

    /** В 1.20.1 эффект по умолчанию каждый тик ищет себя среди ванильных; нашим делать нечего. */
    @Override
    public void applyEffectTick(net.minecraft.world.entity.LivingEntity who, int level) {}
'''),
    ],
    'MyModClient.java': [
        ('@Mod(value = MyMod.MOD_ID, dist = Dist.CLIENT)\n', ''),
        ('public MyModClient(IEventBus modBus, ModContainer container) {\n        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);',
         'public MyModClient(IEventBus modBus) {'),
        ('import net.neoforged.neoforge.client.gui.ConfigurationScreen;\n', ''),
        ('import net.neoforged.neoforge.client.gui.IConfigScreenFactory;\n', ''),
        ('import net.minecraft.client.resources.PlayerSkin;\n', ''),
        ('PlayerSkin.Model skin', 'String skin'),
        ('''        modBus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> e.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            private com.iamababymod.client.DrawingArt.ItemRenderer renderer;

            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                renderer = renderer == null ? new com.iamababymod.client.DrawingArt.ItemRenderer() : renderer;
                return renderer;
            }
        }, MyMod.DRAWING_ITEM.get()));
''', ''),
        ('''        modBus.addListener((net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent e) -> e.registerItem(new net.neoforged.neoforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(net.minecraft.world.entity.LivingEntity who, net.minecraft.world.InteractionHand hand, net.minecraft.world.item.ItemStack stack) {
                return who.isUsingItem() && who.getUsedItemHand() == hand ? net.minecraft.client.model.HumanoidModel.ArmPose.TOOT_HORN : null;
            }
        }, MyMod.TEETHER.get()));
''', ''),
    ],
    'TeetherItem.java': [
        ('getUseDuration(ItemStack stack, LivingEntity entity)', 'getUseDuration(ItemStack stack)'),
        ('''    /** Как питьё:''', '''    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> out) {
        out.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            @Override
            public net.minecraft.client.model.HumanoidModel.ArmPose getArmPose(net.minecraft.world.entity.LivingEntity who, net.minecraft.world.InteractionHand hand, net.minecraft.world.item.ItemStack stack) {
                return who.isUsingItem() && who.getUsedItemHand() == hand ? net.minecraft.client.model.HumanoidModel.ArmPose.TOOT_HORN : null;
            }
        });
    }

    /** Как питьё:'''),
    ],
    'DrawingItem.java': [
        ('''    @Override
    public Optional<TooltipComponent> getTooltipImage''', '''    @Override
    public void initializeClient(Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> out) {
        out.accept(new net.minecraftforge.client.extensions.common.IClientItemExtensions() {
            private com.iamababymod.client.DrawingArt.ItemRenderer renderer;

            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                renderer = renderer == null ? new com.iamababymod.client.DrawingArt.ItemRenderer() : renderer;
                return renderer;
            }
        });
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage'''),
    ],
    'CribBlock.java': [('Holder<MobEffect> gift', 'MobEffect gift')],
    'DiaperPackBlock.java': [
        ('LevelReader level, BlockPos pos, BlockState state) {\n        ItemStack stack = super', 'BlockGetter level, BlockPos pos, BlockState state) {\n        ItemStack stack = super'),
        ('stack.applyComponents(pack.collectComponents());', 'pack.writeTo(stack);'),
    ],
    'DiaperPackItem.java': dyeable('DiaperPackItem', 'BlockItem') + [
        ('    public static int count(ItemStack stack) {', '''    @Override
    protected boolean updateCustomBlockEntityTag(net.minecraft.core.BlockPos pos, Level level, @javax.annotation.Nullable Player player, ItemStack stack,
            net.minecraft.world.level.block.state.BlockState state) {
        if (level.getBlockEntity(pos) instanceof com.iamababymod.block.DiaperPackBlockEntity pack) {
            pack.readFrom(stack);
        }
        return super.updateCustomBlockEntityTag(pos, level, player, stack, state);
    }

    public static int count(ItemStack stack) {'''),
    ],
    'DiaperItem.java': dyeable('DiaperItem', 'LookItem'),
    'PacifierItem.java': dyeable('PacifierItem', 'LookItem'),
    'RattleItem.java': dyeable('RattleItem', 'LookItem'),
    'TightsItem.java': dyeable('TightsItem', 'LookItem'),
    'OutfitItem.java': [
        ('implements Equipable', 'implements Equipable, net.minecraft.world.item.DyeableLeatherItem'),
        ('public Holder<SoundEvent> getEquipSound', 'public SoundEvent getEquipSound'),
    ],
    'DiaperPackBlockEntity.java': [
        # в 1.20.1 onLoad приходит сразу при установке, ещё до данных пачки; в 1.21 — на следующем тике
        ('        super.onLoad();\n        refreshLooks();', '''        super.onLoad();
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            server.getServer().tell(new net.minecraft.server.TickTask(server.getServer().getTickCount(), () -> {
                if (!isRemoved()) {
                    refreshLooks();
                }
            }));
        }'''),
        ('import net.minecraft.core.component.DataComponentMap;\n', ''),
        ('''    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
''', '    public void readFrom(net.minecraft.world.item.ItemStack stack) {\n'),
        ('input.', 'stack.'),
        ('''    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
''', '    public void writeTo(net.minecraft.world.item.ItemStack stack) {\n'),
        ('builder.', 'stack.'),
        ('''    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("count");
        tag.remove("color");
        tag.remove("design");
    }

''', ''),
        ('        tag.putInt("color", color);\n', '''        tag.putInt("color", color);
        if (color != DiaperData.WHITE) {
            tag.putInt("dye", color); // отсюда цвет берёт таблица добычи
        }
'''),
    ],
    'FridgeBlock.java': [
        ('public BlockState playerWillDestroy', 'public void playerWillDestroy'),
        ('return super.playerWillDestroy', 'super.playerWillDestroy'),
        ('(tag, items, provider)', '(tag, items)'),
    ],
    'TvBlock.java': [
        ('public BlockState playerWillDestroy', 'public void playerWillDestroy'),
        ('return super.playerWillDestroy', 'super.playerWillDestroy'),
    ],
    'HomeBlock.java': [
        ('import net.minecraft.world.item.alchemy.PotionContents;\n', ''),
        ('PotionContents.createItemStack(Items.POTION, Potions.WATER)', 'net.minecraft.world.item.alchemy.PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER)'),
    ],
    'NurseryBlock.java': [('tray.saveOptional(registries)', 'com.iamababymod.compat.Stacks.save(tray)')],
    'DollArt.java': [
        ('import net.minecraft.client.resources.PlayerSkin;\n', ''),
        ('private static PlayerSkin skin(', 'private static ResourceLocation skin('),
        ('info.getSkin() : DefaultPlayerSkin.get(', 'info.getSkinLocation() : DefaultPlayerSkin.getDefaultSkin('),
        ('skin(you).texture()', 'skin(you)'),
    ],
    'DollScreen.java': [('renderTransparentBackground(g);', 'g.fillGradient(0, 0, width, height, 0xC0101010, 0xD0101010);')],
    'DreamSky.java': [
        ('FastColor.ARGB32.color((int) (230 * blink * Math.min(1, up / (night ? 12 : 40))), i % 3 == 0 ? 0xFFF3B8 : 0xFFFFFF)',
         '(int) (230 * blink * Math.min(1, up / (night ? 12 : 40))) << 24 | (i % 3 == 0 ? 0xFFF3B8 : 0xFFFFFF)'),
        ('float partial, Matrix4f view, Camera camera', 'float partial, PoseStack pose, Camera camera'),
        ('        PoseStack pose = new PoseStack();\n        pose.mulPose(view);\n        Matrix4f at', '        Matrix4f at'),
    ],
    'NurseryRenderer.java': [('getUseDuration(mc.player)', 'getUseDuration()')],
    'RockerRenderer.java': [('event.setCanRender(', 'event.setResult(')],
    'SleepyClient.java': [
        ('button.setRectangle(dream ? 100 : 200, dream ? 16 : 20, dream ? screen.width - 104 : screen.width / 2 - 100, screen.height - (dream ? 20 : 40));',
         '''button.setWidth(dream ? 100 : 200);
                    button.setHeight(dream ? 16 : 20);
                    button.setPosition(dream ? screen.width - 104 : screen.width / 2 - 100, screen.height - (dream ? 20 : 40));'''),
    ],
    'SwaddleClient.java': [
        ('import net.minecraft.client.resources.PlayerSkin;\n', ''),
        ('Map<PlayerSkin.Model, Wrapped> RENDERERS = new EnumMap<>(PlayerSkin.Model.class)', 'Map<String, Wrapped> RENDERERS = new java.util.HashMap<>()'),
        ('PlayerSkin.Model skin', 'String skin'),
        ('skin == PlayerSkin.Model.SLIM', '"slim".equals(skin)'),
        ('player.getSkin().model()', 'player.getModelName()'),
        ('MultiBufferSource buffers, int light, float partial) {\n            if (!SwaddleLogic.lying', 'MultiBufferSource buffers, int light) {\n            if (!SwaddleLogic.lying'),
        ('renderNameTag(player, name, pose, buffers, light, partial)', 'renderNameTag(player, name, pose, buffers, light)'),
    ],
    'TvScreen.java': [('openPath(TvLibrary.folder())', 'openFile(TvLibrary.folder().toFile())')],
    'Milestones.java': [
        ('import net.minecraft.advancements.AdvancementHolder;', 'import net.minecraft.advancements.Advancement;'),
        ('AdvancementHolder advancement =', 'Advancement advancement ='),
        ('getAdvancements().get(', 'getAdvancements().getAdvancement('),
    ],
    'Mood.java': [('Holder<Attribute> what', 'Attribute what')],
    'DreamLand.java': [('net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY', 'net.minecraftforge.common.ForgeMod.ENTITY_GRAVITY.get()')],
    'SleepLogic.java': [('ObfuscationReflectionHelper.findField(Player.class, "sleepCounter")', 'com.iamababymod.compat.Fields.find(Player.class, "sleepCounter", "f_36110_")')],
    'DreamWhale.java': [
        ('''    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity rider, EntityDimensions size, float scale) {
        int place = Math.max(0, getPassengers().indexOf(rider));
        return new Vec3(0, BACK, 1.0 - place * 0.85).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }
''', '''    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        int place = Math.max(0, getPassengers().indexOf(rider));
        Vec3 at = position().add(new Vec3(0, BACK - (rider instanceof Player ? 0.6 : 0), 1.0 - place * 0.85).yRot(-getYRot() * Mth.DEG_TO_RAD));
        move.accept(rider, at.x, at.y, at.z);
    }
'''),
    ],
    'Errands.java': [('Blocks.SHORT_GRASS', 'Blocks.GRASS')],
    'NannyHouses.java': [
        ('ObfuscationReflectionHelper.getPrivateValue(StructureTemplatePool.class, pool, "templates")', 'com.iamababymod.compat.Fields.get(StructureTemplatePool.class, pool, "templates", "f_210560_")'),
        ('ObfuscationReflectionHelper.<List<Pair<StructurePoolElement, Integer>>, StructureTemplatePool>getPrivateValue(StructureTemplatePool.class, pool, "rawTemplates")',
         'com.iamababymod.compat.Fields.<List<Pair<StructurePoolElement, Integer>>>get(StructureTemplatePool.class, pool, "rawTemplates", "f_210559_")'),
        ('ObfuscationReflectionHelper.setPrivateValue(StructureTemplatePool.class, pool, raw, "rawTemplates")', 'com.iamababymod.compat.Fields.set(StructureTemplatePool.class, pool, raw, "rawTemplates", "f_210559_")'),
        ('(CompoundTag tag, HolderLookup.Provider provider)', '(CompoundTag tag)'),
        ('new SavedData.Factory<>(Built::new, Built::load)', 'Built::load, Built::new'),
    ],
    'NannySafety.java': [('net.neoforged.neoforge.event.EventHooks', 'net.minecraftforge.event.ForgeEventFactory'), ('EventHooks.onEntity', 'ForgeEventFactory.onEntity')],
    'NannyShop.java': [('offer.getItemCostA().itemStack()', 'offer.getBaseCostA()')],
    'OtherMods.java': [
        ('nanny.damageSources().source(BLADE, nanny)',
         'new DamageSource(nanny.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(BLADE), nanny)'),
    ],
    'PillowShot.java': [('protected double getDefaultGravity() {\n        return 0.045;', 'protected float getGravity() {\n        return 0.045F;')],
    'TeddyEntity.java': [
        ('.add(Attributes.STEP_HEIGHT, 1)', ''),
        ('        ((GroundPathNavigation) getNavigation()).setCanOpenDoors(true);\n    }\n', '        ((GroundPathNavigation) getNavigation()).setCanOpenDoors(true);\n        setMaxUpStep(1);\n    }\n' + EYES % 0.85),
    ],
    'NannyEntity.java': [('    private void chooseName() {', EYES.lstrip('\n') % 1.62 + '\n    private void chooseName() {'),
        ('public boolean canBeLeashed() {', 'public boolean canBeLeashed(Player player) {')],
    'BabyBottleItem.java': [('getUseDuration(ItemStack stack, LivingEntity entity)', 'getUseDuration(ItemStack stack)')],
    'SemolinaItem.java': [
        ('ItemStack left = super.finishUsingItem(stack, level, entity);', '''ItemStack left = super.finishUsingItem(stack, level, entity);
        if (!(entity instanceof net.minecraft.world.entity.player.Player eater) || !eater.getAbilities().instabuild) {
            ItemStack bowl = new ItemStack(net.minecraft.world.item.Items.BOWL);
            if (left.isEmpty()) {
                left = bowl;
            } else if (entity instanceof ServerPlayer eater) {
                DiaperLogic.give(eater, bowl);
            }
        }'''.replace('ServerPlayer eater', 'ServerPlayer who').replace('give(eater', 'give(who')),
    ],
    'LookRecipes.java': recipe('Decorate') + recipe('DrawOn') + recipe('FillBottles') + [
        ('input.items()', 'input.getItems()'), ('input.size()', 'input.getContainerSize()'),
    ],
    'Demo.java': [
        ('addListener((sound, events, range) ->', 'addListener((sound, events) ->'),
        ('mc.player.connection.sendCommand(c);', 'mc.player.connection.sendCommand(Ported.command(c));'),
        ('import net.neoforged.fml.common.EventBusSubscriber;', 'import net.minecraftforge.fml.common.Mod;'),
        ('@EventBusSubscriber(modid', '@Mod.EventBusSubscriber(modid'),
        ('createWorldDimensions(),\n                    new TitleScreen());', 'createWorldDimensions());'),
        ('p.serverLevel().getBlockState(pos).useWithoutItem(', 'Ported.useWithoutItem(p.serverLevel().getBlockState(pos), '),
        ('p.level().getBlockState(at).useWithoutItem(', 'Ported.useWithoutItem(p.level().getBlockState(at), '),
        ('p.server.getAverageTickTimeNanos() / 1e6', 'p.server.getAverageTickTime()'),
    ],
    'ModTests.java': [
        # только для 1.20.1: предмет -> блок -> предмет вместе с рисунком и цветом
        ('    private static ItemStack craft(', '''    @GameTest(template = FLOOR)
    public static void packLook(GameTestHelper h) {
        BlockPos floor = new BlockPos(3, 1, 3), pos = floor.above();
        ServerPlayer p = player(h);
        ItemStack pack = dyed(MyMod.DIAPER_PACK, PINK);
        com.iamababymod.compat.Stacks.set(pack, MyMod.DESIGN, Pattern.KITTY);
        h.setBlock(floor, Blocks.STONE);
        p.setItemInHand(InteractionHand.MAIN_HAND, pack.copy());
        h.useBlock(floor, p, new net.minecraft.world.phys.BlockHitResult(h.absolutePos(floor).getCenter(), net.minecraft.core.Direction.UP, h.absolutePos(floor), false));
        h.runAfterDelay(5, () -> {
            h.assertTrue(h.getBlockState(pos).getValue(DiaperPackBlock.PATTERN) == Pattern.KITTY, "мордочка на блоке: " + h.getBlockState(pos));
            var drops = net.minecraft.world.level.block.Block.getDrops(h.getBlockState(pos), h.getLevel(), h.absolutePos(pos), h.getBlockEntity(pos));
            h.assertTrue(drops.size() == 1 && DiaperDesign.sameLook(drops.get(0), pack) && DiaperDesign.colorOf(drops.get(0)) == PINK
                    && DiaperPackItem.count(drops.get(0)) == DiaperPackItem.count(pack), "сломали и подняли такую же: " + drops.get(0).getTag());
            h.succeed();
        });
    }

    private static ItemStack craft('''),
        # рядом с чужим зомби няня бросает песню и идёт защищать
        ('@GameTest(template = FLOOR, timeoutTicks = 700)\n    public static void dreamRule(', '@GameTest(template = FLOOR, timeoutTicks = 700, batch = "dreamRule")\n    public static void dreamRule('),
        ('"друг думает в углу"', '"друг думает в углу " + friend.getActiveEffects() + other.isAngryAt(friend) + other.isScolding() + friend.hurtTime + friend.getVehicle() + friend.isAlive()'),
        ('"из качалки в сон"', '"из качалки в сон: не хватает " + com.iamababymod.diaper.DreamLand.missing(p, com.iamababymod.diaper.DreamLand.teddy(p), true) + ", обещан " + com.iamababymod.diaper.DreamLand.promised(p) + ", сидит на " + p.getVehicle() + ", няня " + nanny.position().distanceTo(p.position()) + " " + nanny.isAlive() + nanny.isAngryAt(p) + nanny.getStyle() + " жизни " + p.getHealth()'),
        # Страна снов в проверках 1.20.1 открыта, а второй раз подряд туда пускает только звёздочка (иначе как повезёт)
        ('            d.pacifier = d.worn = true;\n            com.iamababymod.diaper.DreamLand.singAt(p);',
         '            d.pacifier = d.worn = true;\n            com.iamababymod.diaper.DreamLand.promise(p, true);\n            com.iamababymod.diaper.DreamLand.singAt(p);'),
        ('net.neoforged.neoforge.gametest.GameTestHooks', 'net.minecraftforge.gametest.ForgeGameTestHooks'),
        ("""        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "rider"), false);
        var server = h.getLevel().getServer();
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
""", '        ServerPlayer p = Ported.join(h.getLevel());\n'),
        ('h.getBounds()', 'Ported.bounds(h)'),
        ('DiaperData.CODEC.parse(NbtOps.INSTANCE, DiaperData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow()).getOrThrow()',
         'Ported.value(DiaperData.CODEC.parse(NbtOps.INSTANCE, Ported.value(DiaperData.CODEC.encodeStart(NbtOps.INSTANCE, d))))'),
        ("""DiaperData.CODEC.parse(h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE),
                DiaperData.CODEC.encodeStart(h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), d).getOrThrow()).getOrThrow()""",
         'Ported.value(DiaperData.CODEC.parse(NbtOps.INSTANCE, Ported.value(DiaperData.CODEC.encodeStart(NbtOps.INSTANCE, d))))'),
        ('DiaperPackBlockEntity pack = h.getBlockEntity(pos);', 'DiaperPackBlockEntity pack = (DiaperPackBlockEntity) h.getBlockEntity(pos);'),
        ('pack.applyComponentsFromItemStack(item)', 'pack.readFrom(item)'),
        ('net.minecraft.world.item.crafting.CraftingInput.of(', 'Ported.grid('),
        ('CraftingInput.of(', 'Ported.grid('),
        ('r.value().assemble', 'r.assemble'),
        ('.orElseThrow().value()', '.orElseThrow()'),
        ('ComposterBlock.getValue(new ItemStack(MyMod.USED_DIAPER.get()))', 'ComposterBlock.COMPOSTABLES.getFloat(MyMod.USED_DIAPER.get())'),
        ('getAdvancements().get(', 'getAdvancements().getAdvancement('),
        (').value().criteria()', ').getCriteria()'),
        ('new net.neoforged.neoforge.common.damagesource.DamageContainer(h.getLevel().damageSources().onFire(), 1)', 'h.getLevel().damageSources().onFire(), 1'),
        ('.is(MyMod.ROCKERS.get(com.iamababymod.block.RockerBlock.Kind.BUNNY))', '.is(MyMod.ROCKERS.get(com.iamababymod.block.RockerBlock.Kind.BUNNY).get())'),
        ('h.getBlockState(pos).useWithoutItem(', 'Ported.useWithoutItem(h.getBlockState(pos), '),
        ('copy.loadWithComponents(tag, h.getLevel().registryAccess())', 'copy.load(tag)'),
        ('copy.loadWithComponents(house.saveWithoutMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess())', 'copy.load(house.saveWithoutMetadata())'),
        ('p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).hasModifier(MyMod.id("mood_speed"))',
         'com.iamababymod.compat.Mods.has(p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED), MyMod.id("mood_speed"))'),
        ('.AttackEntityEvent(p, p)).isCanceled()', '.AttackEntityEvent(p, p))'),
        ('.RightClickItem(p, InteractionHand.MAIN_HAND)).isCanceled()', '.RightClickItem(p, InteractionHand.MAIN_HAND))'),
    ],
}
