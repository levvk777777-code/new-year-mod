package com.newyear;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NewYear.MODID);
    public static final DeferredItem<Item> ENVELOPE = ITEMS.registerSimpleItem("envelope", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> PAPER = ITEMS.registerSimpleItem("paper_letter", new Item.Properties().stacksTo(1));
}
