package com.t3wm0n.rpgit.mixin;

import com.t3wm0n.rpgit.ModDataComponents;
import com.t3wm0n.rpgit.ModItems;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

@Mixin(ItemStack.class)
public class ItemBreakMixin {

    @Inject(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), cancellable = true)
    private void onHurtAndBreak(int damage, ServerLevel level, LivingEntity entity,
                                Consumer<Item> onBreak, CallbackInfo ci) {
        if (entity == null || entity.level().isClientSide()) return;

        ItemStack original = (ItemStack) (Object) this;
        if (original.isEmpty() || original.getMaxDamage() <= 0) return;
        if (!original.has(ModDataComponents.TIER_DATA)) return;

        if (original.getDamageValue() + damage >= original.getMaxDamage()) {
            if (entity instanceof ServerPlayer player) {
                // 100% всех компонентов исходника: чары, опыт, тир, атрибуты, камни/аффиксы Apotheosis, NBT
                DataComponentPatch savedPatch = original.getComponentsPatch().forget(type ->
                        type == ModDataComponents.ORIGINAL_ITEM_ID.get()
                                || type == ModDataComponents.ORIGINAL_COMPONENTS.get()
                );

                ItemStack broken = new ItemStack(ModItems.BROKEN_ITEM.get());
                broken.set(ModDataComponents.ORIGINAL_ITEM_ID, BuiltInRegistries.ITEM.getKey(original.getItem()));
                broken.set(ModDataComponents.ORIGINAL_COMPONENTS, savedPatch);
                broken.set(ModDataComponents.TIER_DATA, original.get(ModDataComponents.TIER_DATA));

                Integer exp = original.get(ModDataComponents.EXPERIENCE);
                if (exp != null) broken.set(ModDataComponents.EXPERIENCE, exp);

                Integer attempts = original.get(ModDataComponents.REFORGE_ATTEMPTS);
                if (attempts != null) broken.set(ModDataComponents.REFORGE_ATTEMPTS, attempts);

                var enchants = original.get(DataComponents.ENCHANTMENTS);
                if (enchants != null && !enchants.isEmpty()) {
                    broken.set(DataComponents.ENCHANTMENTS, enchants);
                }

                var customName = original.get(DataComponents.CUSTOM_NAME);
                if (customName != null) {
                    broken.set(DataComponents.CUSTOM_NAME, customName);
                }

                original.setCount(0);
                if (!player.addItem(broken)) {
                    player.drop(broken, false, Prediction.SERVER_ONLY);
                }
            } else {
                original.setCount(0);
            }
            ci.cancel();
        }
    }
}
