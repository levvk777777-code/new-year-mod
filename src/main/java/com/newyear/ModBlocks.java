package com.newyear;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NewYear.MODID);
    public static final DeferredBlock<Block> ROPE = BLOCKS.registerSimpleBlock("rope",
            BlockBehaviour.Properties.of().noCollission().noOcclusion().strength(0.3F)
                    .sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<Block> SOFT_LEAVES = BLOCKS.registerBlock("soft_leaves", SoftLeavesBlock::new,
            BlockBehaviour.Properties.of().noCollission().noOcclusion().strength(0.2F)
                    .sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<Block> GHOST_WALL = BLOCKS.registerSimpleBlock("ghost_wall",
            BlockBehaviour.Properties.of().noCollission().strength(0.5F).sound(SoundType.WOOD));
    public static final DeferredBlock<Block> STATION_TOYS = BLOCKS.registerSimpleBlock("station_toys",
            BlockBehaviour.Properties.of().strength(3.0F).noOcclusion().lightLevel(s -> 11).sound(SoundType.METAL));
    public static final DeferredBlock<Block> STATION_GARLAND = BLOCKS.registerSimpleBlock("station_garland",
            BlockBehaviour.Properties.of().strength(3.0F).noOcclusion().lightLevel(s -> 11).sound(SoundType.METAL));
    public static final DeferredBlock<Block> STATION_TINSEL = BLOCKS.registerSimpleBlock("station_tinsel",
            BlockBehaviour.Properties.of().strength(3.0F).noOcclusion().lightLevel(s -> 11).sound(SoundType.METAL));
    public static final DeferredBlock<Block> TERMINAL = BLOCKS.registerSimpleBlock("terminal",
            BlockBehaviour.Properties.of().strength(3.0F).noOcclusion().lightLevel(s -> 12).sound(SoundType.METAL));
}
