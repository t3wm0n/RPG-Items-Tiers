package com.t3wm0n.rpgit.event;

import com.t3wm0n.rpgit.*;
import com.t3wm0n.rpgit.command.LegendaryCommand;
import com.t3wm0n.rpgit.config.RPGITConfig;
import com.t3wm0n.rpgit.util.ExperienceUtil;
import com.t3wm0n.rpgit.util.RepairCostHelper;
import com.t3wm0n.rpgit.util.RepairEntry;
import com.t3wm0n.rpgit.util.TierHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.minecraft.core.component.DataComponentPatch;

import java.util.Optional;

@EventBusSubscriber(modid = LegendaryTiers.MOD_ID)
public class ModEvents {

    private static final String SPAWNER_TAG = "legendarytiers:from_spawner";

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {

        LegendaryCommand.register(event);

    }

    public static void addExperience(ItemStack stack, int amount, Player player) {
        if (stack.isEmpty() || !TierHelper.isTierable(stack)) return;
        if (player != null && player.level().isClientSide()) return;

        // У DEMON-предметов уровней нет: бонусы уже максимальные
        TierData currentTier = stack.get(ModDataComponents.TIER_DATA);
        if (currentTier != null && !currentTier.rarity().usesLevels()) return;

        int currentExp = stack.getOrDefault(ModDataComponents.EXPERIENCE, 0);
        int oldLevel = ExperienceUtil.getLevel(currentExp);

        int newExp = currentExp + amount;
        int newLevel = ExperienceUtil.getLevel(newExp);

        stack.set(ModDataComponents.EXPERIENCE, newExp);

        // Пересчитываем прочность ТОЛЬКО при смене уровня (например, с 1 на 2)
        if (newLevel > oldLevel) {
            if (player != null) {
                player.level().playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.PLAYER_LEVELUP,
                        SoundSource.PLAYERS,
                        0.75F,
                        1.2F
                );
                Component message = Component.translatable(
                        "legendarytiers.level.up",
                        stack.getHoverName(),
                        newLevel
                ).withStyle(ChatFormatting.GREEN);
                player.sendSystemMessage(message);
            }

        }
        // Множитель зависит только от УРОВНЯ -> прочность меняется только при его росте.
        if (newLevel > oldLevel) {
            recalculateMaxDamage(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.containerMenu.broadcastChanges();
        }
    }

    public static void recalculateMaxDamage(ItemStack stack) {
        if (stack.isEmpty()) return;

        // Считываем ЧИСТУЮ базовую прочность предмета (например, 250 для железной кирки)
        Integer baseObj = stack.getItem().components().get(DataComponents.MAX_DAMAGE);
        int base = (baseObj != null) ? baseObj : 0;
        if (base <= 0) return;

        TierData tier = stack.get(ModDataComponents.TIER_DATA);

        // ВАЖНО: нельзя делать stack.remove(MAX_DAMAGE) — для компонента, который есть в прототипе
        // предмета, remove() ставит маркер "удалено" и предмет ПЕРЕСТАЁТ быть повреждаемым.
        // Запись базового значения просто убирает наш патч (значение совпадает с прототипом).
        int calculatedMax = (tier == null) ? base : calculateMaxDamage(stack, base, tier);

        // Записываем прямо в компонент Minecraft
        stack.set(DataComponents.MAX_DAMAGE, calculatedMax);
    }

    public static int calculateMaxDamage(ItemStack stack, int base, TierData tier) {
        int exp = stack.getOrDefault(ModDataComponents.EXPERIENCE, 0);
        double levelMultiplier = ExperienceUtil.getMultiplier(exp);

        double durabilityMult = 1.0;
        double durabilityAdd = 0.0;

        for (ModifierEntry entry : tier.modifiers()) {
            if (!entry.target().equals("durability")) continue;

            double scaledVal = getScaledModifierValue(entry, levelMultiplier);

            switch (entry.operation()) {
                case "multiply_total", "multiply_base" -> durabilityMult *= (1.0 + scaledVal);
                case "addition" -> durabilityAdd += scaledVal;
            }
        }

        return Math.max(1, (int) Math.round((base * durabilityMult) + durabilityAdd));
    }

    public static double getScaledModifierValue(ModifierEntry entry, double levelMultiplier) {
        double val = entry.value();
        String target = entry.target().toLowerCase();

        // Проверяем, является ли атрибут инвертированным (чем меньше, тем лучше)
        boolean isInverted = target.contains("gravity");

        if (isInverted) {
            if (val < 0) {
                // БАФФ (уменьшение гравитации): с уровнем гравитация падает ещё сильнее
                return val * levelMultiplier;
            } else {
                // ШТРАФ (увеличение гравитации): с уровнем штраф уменьшается к 0
                return Math.max(0.0, val - (val * (levelMultiplier - 1.0) * 2.0));
            }
        } else {
            if (val > 0) {
                // БАФФ для обычных атрибутов (прочность, урон): растёт с уровнем
                return val * levelMultiplier;
            } else {
                // ШТРАФ для обычных атрибутов: уменьшается к 0
                return Math.min(0.0, val + (Math.abs(val) * (levelMultiplier - 1.0) * 2.0));
            }
        }
    }

    // Опыт за добычу блоков
    @SubscribeEvent
    public static void onBlockBreak(BreakBlockEvent event) {
        // 1. Опыт за блоки должен начисляться только на сервере
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        Player player = event.getPlayer();
        if (player == null) return;

        ItemStack tool = player.getMainHandItem();
        if (tool.isEmpty()) return;

        BlockState state = event.getState();

        // 2. Проверяем, подходит ли инструмент для добычи этого блока (с учётом урона/уровня)
        if (!tool.isCorrectToolForDrops(state)) return;

        // 3. Проверка через теги блоков вместо instanceof (поддерживает моды)
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            int xp = getOreXpFromConfig(state);
            if (xp > 0) {
                addExperience(tool, xp, player);
            }
        }
        else if (state.is(BlockTags.LOGS) || state.is(BlockTags.MINEABLE_WITH_AXE)) {
            int axeXp = RPGITConfig.INSTANCE.experience.axe_xp.get();
            if (axeXp > 0) {
                addExperience(tool, axeXp, player);
            }
        }
        else if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            int shovelXp = RPGITConfig.INSTANCE.experience.shovel_xp.get();
            if (shovelXp > 0) {
                addExperience(tool, shovelXp, player);
            }
        }
    }

    // Опыт за убийство мобов
    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (event.getSpawnType() == EntitySpawnReason.SPAWNER) {
            CompoundTag nbt = event.getEntity().getPersistentData();
            nbt.putBoolean(SPAWNER_TAG, true);
        }
    }


    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel)) return;

        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof Player player)) return;

        LivingEntity victim = event.getEntity();
        ItemStack weapon = ItemStack.EMPTY;
        Entity directEntity = source.getDirectEntity();

        // 1. Если убийство совершено СТРЕЛОЙ
        if (directEntity instanceof AbstractArrow) {
            ItemStack mainHand = player.getMainHandItem();
            ItemStack offHand = player.getOffhandItem();

            // Ищем лук/арбалет прямо в руках игрока
            if (isRangedWeapon(mainHand)) {
                weapon = mainHand;
            } else if (isRangedWeapon(offHand)) {
                weapon = offHand;
            } else {
                // Если игрок успел переключить хотбар, пробуем достать сохраненный предмет из стрелы
                AbstractArrow arrow = (AbstractArrow) directEntity;
                weapon = arrow.getWeaponItem();
            }
        }
        // 2. Метательные снаряды (зелья, трезубцы и т.д.)
        else if (directEntity instanceof ThrowableItemProjectile throwable) {
            weapon = throwable.getItem();
        }
        // 3. Ближний бой (нож, меч, топор, кулак)
        else {
            weapon = player.getMainHandItem();
        }

        if (weapon == null || weapon.isEmpty()) {
            return;
        }

        // --- Расчет опыта ---
        float xp = (float) (victim.getMaxHealth() * RPGITConfig.INSTANCE.experience.mob_multiplier.get());

        // Штраф за спавнер
        if (victim.getPersistentData().getBooleanOr(SPAWNER_TAG, false)) {
            xp *= 0.25f;
        }

        int finalXp = Math.round(xp);
        int minXp = RPGITConfig.INSTANCE.experience.mob_min.get();
        if (finalXp < minXp) {
            finalXp = minXp;
        }

        // Поддержка топоров через ItemTags вместо instanceof AxeItem
        if (weapon.is(ItemTags.AXES)) {
            finalXp = Math.max(1, finalXp / 2);
        }

        addExperience(weapon, finalXp, player);
    }

    // Опыт за вспахивание земли
    @SubscribeEvent
    public static void onUseItemOnBlock(UseItemOnBlockEvent event) {
        Level level = event.getLevel();
        // Начисляем опыт только на сервере и только для главной руки
        if (level.isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) return;

        ItemStack stack = event.getItemStack();
        Player player = event.getPlayer();
        if (player == null || stack.isEmpty()) return;

        // Проверяем, является ли предмет мотыгой (теги + стандартный класс)
        if (stack.is(ItemTags.HOES)) {
            BlockPos pos = event.getPos();
            BlockState state = level.getBlockState(pos);

            // Проверяем подходимость блока
            if (state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT_PATH)
                    || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT)) {

                int hoeXp = RPGITConfig.INSTANCE.experience.hoe_xp.get();
                if (hoeXp > 0) {
                    addExperience(stack, hoeXp, player);
                }
            }
        }
    }

    // Опыт для брони
    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) return;

        if (event.getEntity() instanceof Player player) {
            float damage = event.getAmount();
            if (damage <= 0) return;

            int xpPerPiece = Math.round(damage * RPGITConfig.INSTANCE.experience.armor_xp_per_damage.get() / 2.0f);
            if (xpPerPiece <= 0) return;

            EquipmentSlot[] armorSlots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (EquipmentSlot slot : armorSlots) {
                ItemStack armor = player.getItemBySlot(slot);
                if (!armor.isEmpty() && TierHelper.isTierable(armor)) {
                    addExperience(armor, xpPerPiece, player);
                }
            }
        }
    }

    private static boolean isBroken(ItemStack stack) {
        return stack.is(ModItems.BROKEN_ITEM.get());
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (isBroken(event.getEntity().getMainHandItem())) {
            event.setNewSpeed(0);
        }
    }

    @SubscribeEvent
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        if (event.getSource().getEntity() instanceof Player player) {
            if (isBroken(player.getMainHandItem())) {
                event.setNewDamage(0);
            }
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (isBroken(event.getEntity().getMainHandItem())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (isBroken(event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isBroken(event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isBroken(event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.BROKEN_ITEM.get());
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {

        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();

        if (!left.is(ModItems.BROKEN_ITEM.get())) {
            return;
        }

        Identifier originalId =
                left.get(ModDataComponents.ORIGINAL_ITEM_ID);

        if (originalId == null) {
            return;
        }

        Item originalItem =
                BuiltInRegistries.ITEM.getValue(originalId);

        if (originalItem == null) {
            return;
        }

        Optional<RepairEntry> repair =
                RepairCostHelper.get(originalItem);

        if (repair.isEmpty()) {
            return;
        }

        RepairEntry info = repair.get();

        // Количество материалов зависит от уровня предмета (см. RepairCostHelper#getAmountFor)
        int requiredAmount = RepairCostHelper.getAmountFor(info, left);

        /*
         * Проверяем материал ремонта.
         */

        if (!info.ingredient().test(right)) {
            return;
        }

        /*
         * Проверяем количество материала.
         */

        if (right.getCount() < requiredAmount) {
            return;
        }

        /*
         * Создаём восстановленный предмет.
         */


        ItemStack result =
                new ItemStack(originalItem);

        DataComponentPatch savedPatch = left.get(ModDataComponents.ORIGINAL_COMPONENTS);
        if (savedPatch != null) {
            // Полное восстановление исходника вместе с чарами, опытом и данными любых модов
            result.applyComponents(savedPatch);
        } else {
            // Фолбэк для старых broken_item без ORIGINAL_COMPONENTS
            DataComponentPatch fallbackPatch = left.getComponentsPatch().forget(type ->
                    type == ModDataComponents.ORIGINAL_ITEM_ID.get()
                            || type == DataComponents.DAMAGE
                            || type == DataComponents.MAX_DAMAGE
                            || type == DataComponents.ITEM_NAME
                            || type == DataComponents.ITEM_MODEL
                            || type == DataComponents.ATTRIBUTE_MODIFIERS
            );
            result.applyComponents(fallbackPatch);
        }

        result.setDamageValue(0);
        recalculateMaxDamage(result);

        /*
         * Стоимость ремонта.
         */

        TierData tier =
                left.get(ModDataComponents.TIER_DATA);

        int rarityCost =
                tier != null
                        ? tier.rarity().ordinal()
                        : 0;

        int enchantmentCost = 0;

        ItemEnchantments enchantments =
                left.getOrDefault(
                        DataComponents.ENCHANTMENTS,
                        ItemEnchantments.EMPTY
                );

        for (var entry : enchantments.entrySet()) {

            enchantmentCost += entry.getIntValue();

        }

        int enchantmentSurcharge =
                (int) Math.ceil(enchantmentCost * 1.2);

        int totalCost =
                requiredAmount
                        + rarityCost
                        + enchantmentSurcharge;

        event.setXpCost(
                Math.max(
                        1,
                        totalCost
                )
        );

        event.setOutput(result);

        // Материалы и уровни опыта теперь списывает сам ванильный AnvilMenu#onTake
        // (раньше это делал AnvilMenuMixin, отменяя onTake целиком).
        event.setMaterialCost(requiredAmount);

    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack cloth = event.getItemStack();
        if (isBroken(cloth)) {
            event.setCanceled(true);
            return;
        }
        Player player = event.getEntity();
        if (cloth.is(ModItems.CLEANSING_CLOTH.get())) {
            InteractionHand otherHand = event.getHand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            ItemStack target = player.getItemInHand(otherHand);
            if (!target.isEmpty() && target.has(ModDataComponents.REFORGE_ATTEMPTS) && target.getOrDefault(ModDataComponents.REFORGE_ATTEMPTS, 0) > 0) {
                target.set(ModDataComponents.REFORGE_ATTEMPTS, 0);
                cloth.shrink(1);
                event.setCanceled(true);
                player.level().playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.BRUSH_GENERIC,
                        SoundSource.PLAYERS,
                        1.50F,
                        1.2F
                );
                if (player.level() instanceof ServerLevel level) {
                    level.sendParticles(
                            ParticleTypes.ENCHANT,
                            player.getX(),
                            player.getY() + player.getBbHeight() * 0.5,
                            player.getZ(),
                            18,
                            0.25,
                            0.35,
                            0.25,
                            0.02
                    );
                }
            }
        }
    }

    // Торговля трафаретами в 26.1 — датапак: data/legendarytiers/villager_trade/** + теги
    // data/minecraft/tags/villager_trade/<профессия>/level_3.json (VillagerTradesEvent удалён).

    private static int getOreXpFromConfig(BlockState state) {
        // 1. Получаем список руд напрямую из CONFIG.experience.pickaxe_ores
        for (String entry : RPGITConfig.INSTANCE.experience.pickaxe_ores) {
            String[] parts = entry.split("@");
            if (parts.length != 2) continue;
            String blockOrTag = parts[0];
            int xp;
            try {
                xp = Integer.parseInt(parts[1]);
            } catch (NumberFormatException e) {
                continue;
            }
            if (blockOrTag.startsWith("#")) {
                TagKey<Block> tag = TagKey.create(Registries.BLOCK, Identifier.parse(blockOrTag.substring(1)));
                if (state.is(tag)) return xp;
            } else {
                Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(blockOrTag));
                if (state.is(block)) return xp;
            }
        }

        // 2. Дефолтный опыт за руды
        if (state.is(TagKey.create(Registries.BLOCK, Identifier.parse("forge:ores"))) ||
                state.is(TagKey.create(Registries.BLOCK, Identifier.parse("c:ores")))) {
            return RPGITConfig.INSTANCE.experience.default_ore_xp.get();
        }

        // 3. Опыт за обычный камень / блоки
        if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            return RPGITConfig.INSTANCE.experience.stone_xp.get();
        }

        return 0;
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {

        RepairCostHelper.buildCache(
                event.getServer().overworld()
        );

    }

    private static boolean isRangedWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;

        return stack.is(Tags.Items.TOOLS_BOW)
                || stack.is(Tags.Items.TOOLS_CROSSBOW)
                || stack.is(ItemTags.BOW_ENCHANTABLE)
                || stack.is(ItemTags.CROSSBOW_ENCHANTABLE)
                || stack.getItem() instanceof BowItem
                || stack.getItem() instanceof CrossbowItem;
    }
}