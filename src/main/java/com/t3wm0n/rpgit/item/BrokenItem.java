package com.t3wm0n.rpgit.item;

import net.minecraft.world.item.Item;

/**
 * «Сломанный предмет». В 26.x у Item больше нет isEnchantable/isRepairable: зачарование определяется
 * компонентом ENCHANTABLE (его у предмета нет), а ремонт полностью делает {@code ModEvents} через наковальню.
 */
public class BrokenItem extends Item {
    public BrokenItem(Properties properties) {
        super(properties);
    }
}
