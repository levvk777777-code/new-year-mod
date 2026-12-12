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
}
