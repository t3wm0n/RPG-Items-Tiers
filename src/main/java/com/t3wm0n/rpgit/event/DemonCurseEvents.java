package com.t3wm0n.rpgit.event;

import com.t3wm0n.rpgit.LegendaryTiers;
import com.t3wm0n.rpgit.demon.DemonCurse;
import com.t3wm0n.rpgit.demon.DemonCurses;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Поведение проклятий DEMON-предметов.
 * <ul>
 *   <li>При использовании (удар, выстрел, заклинание, добыча блока): HUNGER_DRAIN, BLOOD_PRICE, SOUL_TAX,
 *       BACKLASH, DECAYING — {@link #payUseCosts}.</li>
 *   <li>Пассивные (в руке/на игроке): NO_HEALING, FRAGILE (здесь), LEADEN (в ModAttributeEvents),
 *       HUNGER_DRAIN на броне/щите (раз в секунду).</li>
 * </ul>
 * Плата за использование НЕ вызывает урон через DamageSource (меняет здоровье напрямую), поэтому
 * не запускает остальные обработчики и не может зациклиться. Здоровье никогда не опускается ниже 1.
 */
@EventBusSubscriber(modid = LegendaryTiers.MOD_ID)
public final class DemonCurseEvents {

    /** Расход сытости на броне/щите: единицы истощения в секунду на 1.0 силы проклятия. */
    private static final double PASSIVE_EXHAUSTION_PER_SECOND = 0.1;

    private DemonCurseEvents() {
    }

    // ---------------------------------------------------------------- плата за использование

    @SubscribeEvent
    public static void onDamageDealt(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        if (event.getEntity() == player || player.isCreative()) return;

        ItemStack weapon = weaponOf(player, event.getSource());
        if (weapon.isEmpty()) return;

        payUseCosts(player, weapon, event.getInflictedDamage(), true);
    }

    @SubscribeEvent
    public static void onBlockBreak(BreakBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative()) return;
        payUseCosts(player, player.getMainHandItem(), 0f, false);
    }

    private static void payUseCosts(ServerPlayer player, ItemStack stack, float dealtDamage, boolean allowBacklash) {
        for (DemonCurses.Active a : DemonCurses.forStack(stack)) {
            double m = a.magnitude();
            switch (a.curse()) {
                case HUNGER_DRAIN -> player.causeFoodExhaustion((float) m);
                case BLOOD_PRICE -> loseHealth(player, m);
                case SOUL_TAX -> {
                    int points = (int) Math.round(m);
                    if (player.totalExperience >= points) {
                        player.giveExperiencePoints(-points);
                    } else {
                        loseHealth(player, 0.5); // нечем платить опытом — платите кровью
                    }
                }
                case BACKLASH -> {
                    if (allowBacklash && dealtDamage > 0) loseHealth(player, dealtDamage * m);
                }
                case DECAYING -> {
                    ItemStack main = player.getMainHandItem();
                    // у стрел/снарядов оружие — копия, поэтому сравниваем по предмету, а не по ссылке
                    if (main.is(stack.getItem())) {
                        main.hurtAndBreak((int) Math.round(m), player, EquipmentSlot.MAINHAND);
                    }
                }
                default -> {
                }
            }
        }
    }

    private static ItemStack weaponOf(ServerPlayer player, DamageSource source) {
        if (source.getDirectEntity() instanceof AbstractArrow arrow) {
            ItemStack w = arrow.getWeaponItem();
            return w == null ? ItemStack.EMPTY : w;
        }
        return player.getMainHandItem();
    }

    private static void loseHealth(ServerPlayer player, double amount) {
        float hp = player.getHealth();
        float newHp = Math.max(1.0F, hp - (float) amount);
        if (newHp < hp) {
            player.setHealth(newHp);
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT,
                    SoundSource.PLAYERS, 0.6F, 0.8F);
        }
    }

    // ---------------------------------------------------------------- пассивные проклятия

    /** NO_HEALING: пока предмет в руке/на вас — лечение отменяется (регенерация, зелья, еда). */
    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof Player player
                && DemonCurses.total(player, DemonCurse.NO_HEALING, true) > 0) {
            event.setCanceled(true);
        }
    }

    /** FRAGILE: входящий урон увеличивается. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            double extra = DemonCurses.total(player, DemonCurse.FRAGILE, true);
            if (extra > 0) {
                event.setAmount(event.getAmount() * (float) (1.0 + extra));
            }
        }
    }

    /** HUNGER_DRAIN на броне/щите: постоянный расход сытости (раз в секунду). */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if ((player.tickCount + player.getId()) % 20 != 0 || player.isCreative()) return;

        // главная рука не учитывается: оружие тратит сытость только при использовании
        double drain = DemonCurses.total(player, DemonCurse.HUNGER_DRAIN, false);
        if (drain > 0) {
            player.causeFoodExhaustion((float) (drain * PASSIVE_EXHAUSTION_PER_SECOND));
        }
    }
}
