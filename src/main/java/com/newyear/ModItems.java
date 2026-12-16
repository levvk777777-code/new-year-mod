package com.newyear;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NewYear.MODID);
    public static final DeferredItem<Item> ENVELOPE = ITEMS.registerSimpleItem("envelope", new Item.Properties().stacksTo(1));
    public static final DeferredItem<LetterItem> PAPER = ITEMS.registerItem("paper_letter", LetterItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> PLUG = ITEMS.registerSimpleItem("plug_half", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> BANANA_PEEL = ITEMS.registerSimpleItem("banana_peel", new Item.Properties());
    public static final DeferredItem<BananaGunItem> BANANA_GUN = ITEMS.registerItem("banana_gun", BananaGunItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> GIFT = ITEMS.registerSimpleItem("gift", new Item.Properties().stacksTo(16));
    public static final DeferredItem<?> ROPE_ITEM = ITEMS.registerSimpleBlockItem(ModBlocks.ROPE);
}
