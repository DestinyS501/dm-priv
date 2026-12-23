package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.TestBlockMode;
import java.nio.file.*;
import java.util.*;

/** End-only model palette. Never changes client/server block states or physics. */
public final class DarkEnd {
    static final String PACK="file/DM-Dark-End-26.3.zip";
    public static final Identifier MARKER=Identifier.fromNamespaceAndPath("dm_dark_end","block/end_stone");
    public static final BlockState STONE_MODEL=Blocks.TEST_BLOCK.defaultBlockState().setValue(TestBlock.MODE,TestBlockMode.START);
    private static final BlockState OBSIDIAN_MODEL=Blocks.TEST_BLOCK.defaultBlockState().setValue(TestBlock.MODE,TestBlockMode.LOG);
    private static final Map<BlockState,BlockState> PALETTE=palette();
    private static final class Settings {boolean enabled=false;}
    private static Settings settings=new Settings();
    private static volatile boolean active;
    private static Object world;
    private static int ticks;
    private static final PalettePresence presence=new PalettePresence();
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-dark-end.json");}
    static boolean enabled(){return settings.enabled;}
    public static BlockState replacement(BlockState source){return active?PALETTE.get(source):null;}
    static boolean active(){return active;}
    static boolean endArea(String line){return DarkEndAreas.matches(line);}
    private static Map<BlockState,BlockState> palette(){
        var out=new HashMap<BlockState,BlockState>();out.put(Blocks.END_STONE.defaultBlockState(),STONE_MODEL);out.put(Blocks.OBSIDIAN.defaultBlockState(),OBSIDIAN_MODEL);
        Block[][] pairs={{Blocks.END_STONE_BRICKS,Blocks.DEEPSLATE_BRICKS},{Blocks.END_STONE_BRICK_STAIRS,Blocks.DEEPSLATE_BRICK_STAIRS},{Blocks.END_STONE_BRICK_SLAB,Blocks.DEEPSLATE_BRICK_SLAB},{Blocks.END_STONE_BRICK_WALL,Blocks.DEEPSLATE_BRICK_WALL},
            {Blocks.STONE,Blocks.POLISHED_DEEPSLATE},{Blocks.COBBLESTONE,Blocks.COBBLED_DEEPSLATE},{Blocks.COBBLESTONE_STAIRS,Blocks.COBBLED_DEEPSLATE_STAIRS},{Blocks.COBBLESTONE_SLAB,Blocks.COBBLED_DEEPSLATE_SLAB},{Blocks.COBBLESTONE_WALL,Blocks.COBBLED_DEEPSLATE_WALL},
            {Blocks.STONE_BRICKS,Blocks.POLISHED_BLACKSTONE_BRICKS},{Blocks.STONE_BRICK_STAIRS,Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS},{Blocks.STONE_BRICK_SLAB,Blocks.POLISHED_BLACKSTONE_BRICK_SLAB},{Blocks.STONE_BRICK_WALL,Blocks.POLISHED_BLACKSTONE_BRICK_WALL},
            {Blocks.CRACKED_STONE_BRICKS,Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS},{Blocks.MOSSY_STONE_BRICKS,Blocks.POLISHED_BLACKSTONE_BRICKS},{Blocks.STONE_STAIRS,Blocks.POLISHED_DEEPSLATE_STAIRS},{Blocks.STONE_SLAB,Blocks.POLISHED_DEEPSLATE_SLAB},{Blocks.SMOOTH_STONE_SLAB,Blocks.POLISHED_BLACKSTONE_SLAB},{Blocks.SMOOTH_STONE,Blocks.POLISHED_BLACKSTONE},{Blocks.QUARTZ_BLOCK,Blocks.POLISHED_BLACKSTONE},{Blocks.QUARTZ_STAIRS,Blocks.POLISHED_BLACKSTONE_STAIRS},{Blocks.QUARTZ_SLAB,Blocks.POLISHED_BLACKSTONE_SLAB},{Blocks.CHISELED_QUARTZ_BLOCK,Blocks.CHISELED_POLISHED_BLACKSTONE}};
        Block[][] pale={{Blocks.SMOOTH_QUARTZ,Blocks.POLISHED_BLACKSTONE},{Blocks.SMOOTH_QUARTZ_STAIRS,Blocks.POLISHED_BLACKSTONE_STAIRS},{Blocks.SMOOTH_QUARTZ_SLAB,Blocks.POLISHED_BLACKSTONE_SLAB},{Blocks.QUARTZ_BRICKS,Blocks.DEEPSLATE_TILES},{Blocks.QUARTZ_PILLAR,Blocks.POLISHED_BASALT},
            {Blocks.SANDSTONE,Blocks.DEEPSLATE_TILES},{Blocks.SANDSTONE_STAIRS,Blocks.DEEPSLATE_TILE_STAIRS},{Blocks.SANDSTONE_SLAB,Blocks.DEEPSLATE_TILE_SLAB},{Blocks.SANDSTONE_WALL,Blocks.DEEPSLATE_TILE_WALL},{Blocks.CHISELED_SANDSTONE,Blocks.CHISELED_DEEPSLATE},{Blocks.CUT_SANDSTONE,Blocks.POLISHED_DEEPSLATE},{Blocks.CUT_SANDSTONE_SLAB,Blocks.POLISHED_DEEPSLATE_SLAB},{Blocks.SMOOTH_SANDSTONE,Blocks.POLISHED_BLACKSTONE},{Blocks.SMOOTH_SANDSTONE_STAIRS,Blocks.POLISHED_BLACKSTONE_STAIRS},{Blocks.SMOOTH_SANDSTONE_SLAB,Blocks.POLISHED_BLACKSTONE_SLAB},
            {Blocks.DIORITE,Blocks.COBBLED_DEEPSLATE},{Blocks.DIORITE_STAIRS,Blocks.COBBLED_DEEPSLATE_STAIRS},{Blocks.DIORITE_SLAB,Blocks.COBBLED_DEEPSLATE_SLAB},{Blocks.DIORITE_WALL,Blocks.COBBLED_DEEPSLATE_WALL},{Blocks.POLISHED_DIORITE,Blocks.POLISHED_DEEPSLATE},{Blocks.POLISHED_DIORITE_STAIRS,Blocks.POLISHED_DEEPSLATE_STAIRS},{Blocks.POLISHED_DIORITE_SLAB,Blocks.POLISHED_DEEPSLATE_SLAB},
            {Blocks.ANDESITE,Blocks.BLACKSTONE},{Blocks.ANDESITE_STAIRS,Blocks.BLACKSTONE_STAIRS},{Blocks.ANDESITE_SLAB,Blocks.BLACKSTONE_SLAB},{Blocks.ANDESITE_WALL,Blocks.BLACKSTONE_WALL},{Blocks.POLISHED_ANDESITE,Blocks.POLISHED_BLACKSTONE},{Blocks.POLISHED_ANDESITE_STAIRS,Blocks.POLISHED_BLACKSTONE_STAIRS},{Blocks.POLISHED_ANDESITE_SLAB,Blocks.POLISHED_BLACKSTONE_SLAB},
            {Blocks.GRANITE,Blocks.BLACKSTONE},{Blocks.GRANITE_STAIRS,Blocks.BLACKSTONE_STAIRS},{Blocks.GRANITE_SLAB,Blocks.BLACKSTONE_SLAB},{Blocks.GRANITE_WALL,Blocks.BLACKSTONE_WALL},{Blocks.POLISHED_GRANITE,Blocks.POLISHED_BLACKSTONE},{Blocks.POLISHED_GRANITE_STAIRS,Blocks.POLISHED_BLACKSTONE_STAIRS},{Blocks.POLISHED_GRANITE_SLAB,Blocks.POLISHED_BLACKSTONE_SLAB},
            {Blocks.PURPUR_BLOCK,Blocks.DEEPSLATE_TILES},{Blocks.PURPUR_STAIRS,Blocks.DEEPSLATE_TILE_STAIRS},{Blocks.PURPUR_SLAB,Blocks.DEEPSLATE_TILE_SLAB},{Blocks.PURPUR_PILLAR,Blocks.POLISHED_BASALT},{Blocks.BONE_BLOCK,Blocks.POLISHED_BASALT},
            {Blocks.DYED_TERRACOTTA.white(),Blocks.BLACKSTONE},{Blocks.DYED_TERRACOTTA.lightGray(),Blocks.POLISHED_DEEPSLATE},{Blocks.DYED_TERRACOTTA.yellow(),Blocks.POLISHED_BLACKSTONE},{Blocks.CLAY,Blocks.COBBLED_DEEPSLATE},{Blocks.DYED_TERRACOTTA.cyan(),Blocks.POLISHED_DEEPSLATE},{Blocks.DYED_TERRACOTTA.lightBlue(),Blocks.DEEPSLATE_TILES},
            {Blocks.MOSSY_COBBLESTONE,Blocks.COBBLED_DEEPSLATE},{Blocks.MOSSY_COBBLESTONE_STAIRS,Blocks.COBBLED_DEEPSLATE_STAIRS},{Blocks.MOSSY_COBBLESTONE_SLAB,Blocks.COBBLED_DEEPSLATE_SLAB},{Blocks.MOSSY_COBBLESTONE_WALL,Blocks.COBBLED_DEEPSLATE_WALL},
            {Blocks.MOSSY_STONE_BRICK_STAIRS,Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS},{Blocks.MOSSY_STONE_BRICK_SLAB,Blocks.POLISHED_BLACKSTONE_BRICK_SLAB},{Blocks.MOSSY_STONE_BRICK_WALL,Blocks.POLISHED_BLACKSTONE_BRICK_WALL},
            {Blocks.SAND,Blocks.BLACKSTONE},{Blocks.GRAVEL,Blocks.COBBLED_DEEPSLATE},{Blocks.TERRACOTTA,Blocks.POLISHED_DEEPSLATE},{Blocks.IRON_BLOCK,Blocks.NETHERITE_BLOCK},
            {Blocks.GLOWSTONE,Blocks.CRYING_OBSIDIAN},{Blocks.SEA_LANTERN,Blocks.SCULK}};
        for(var group:new Block[][][]{pairs,pale})for(var pair:group)for(var state:pair[0].getStateDefinition().getPossibleStates())out.put(state,pair[1].withPropertiesOf(state));
        return Map.copyOf(out);
    }
    static void initialize(){
        try{if(Files.exists(file())){var s=new Gson().fromJson(Files.readString(file()),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}
        ClientTickEvents.END_CLIENT_TICK.register(mc->{if(++ticks%5==0||world!=mc.level)update();});
    }
    private static void update(){
        var mc=Minecraft.getInstance();world=mc.level;
        boolean seen=false;
        boolean allowed=enabled()&&mc.level!=null&&mc.player!=null&&mc.getResourcePackRepository().getSelectedIds().contains(PACK);
        if(allowed){
            var q=SlayerContext.get();seen=q.skyblock()&&(q.lines().stream().anyMatch(DarkEnd::endArea)||RogueReminder.skyHanniEnd());
        }
        boolean next=presence.update(mc.level,allowed,seen);
        boolean changed=active!=next;active=next;
        // Meshes are rebuilt once on a palette transition; no world/block scan or per-frame work.
        if(changed&&mc.level!=null)mc.levelExtractor.allChanged();
    }
    static void toggle(){settings.enabled=!settings.enabled;try{var tmp=file().resolveSibling("dm-dark-end.json.tmp");Files.writeString(tmp,new Gson().toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){DmChat.send("Could not save Dark End settings.");}update();}
}
