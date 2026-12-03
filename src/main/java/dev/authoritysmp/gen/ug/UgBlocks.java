package dev.authoritysmp.gen.ug;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.concurrent.ConcurrentHashMap;

/** blocks the 26.2 Blocks class no longer names one by one (dyed sets, the iron chain): looked up by id */
public final class UgBlocks {
    private static final ConcurrentHashMap<String, Block> CACHE = new ConcurrentHashMap<>();

    public static Block get(String id) {
        return CACHE.computeIfAbsent(id, k -> {
            for (String name : k.split("\\|")) {
                var b = BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace(name));
                if (b.isPresent() && b.get() != Blocks.AIR) return b.get();
            }
            return Blocks.STONE;
        });
    }

    private UgBlocks() {}
}
