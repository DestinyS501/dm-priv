package dev.dm.spotify;

import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** Vertical landmark signatures observed in Nebulune 0.3.5; see research/hollows-hybrid-0.21.3.
 * Matching/scheduling are independently implemented. Rare anchors prune ordinary stone sections. */
final class HollowsSignatures {
    enum Quarter {
        ANY,JUNGLE,PRECURSOR_REMNANTS,GOBLIN_HOLDOUT,MITHRIL_DEPOSITS,MAGMA_FIELDS;
        boolean contains(int x,int y,int z){
            return switch(this){
                case ANY->true;
                case JUNGLE->x<=576&&z<=576;
                case PRECURSOR_REMNANTS->x>448&&z>448;
                case GOBLIN_HOLDOUT->x<=576&&z>448;
                case MITHRIL_DEPOSITS->x>448&&z<=576;
                case MAGMA_FIELDS->y<80;
            };
        }
    }
    record Cell(Block block,SlabType slab){
        boolean matches(BlockState state){return state!=null&&state.is(block)&&(slab==null||state.hasProperty(SlabBlock.TYPE)&&state.getValue(SlabBlock.TYPE)==slab);}
    }
    record Pattern(String id,HollowsLandmark kind,Quarter quarter,int dx,int dy,int dz,int anchor,Cell[] column){
        Cell anchorCell(){return column[anchor];}
        Vec3 marker(int x,int baseY,int z){return new Vec3(x+dx+.5,baseY+dy,z+dz+.5);}
    }
    private static Cell cell(Block block){return new Cell(block,null);}
    private static Cell slab(Block block,SlabType type){return new Cell(block,type);}
    static final List<Pattern> ALL=List.of(
        new Pattern("KING",HollowsLandmark.KING,Quarter.GOBLIN_HOLDOUT,1,-1,2,0,new Cell[]{cell(Blocks.WOOL.red()),cell(Blocks.DARK_OAK_STAIRS),cell(Blocks.DARK_OAK_STAIRS),cell(Blocks.DARK_OAK_STAIRS)}),
        new Pattern("QUEEN",HollowsLandmark.QUEEN,Quarter.ANY,0,5,0,5,new Cell[]{cell(Blocks.STONE),cell(Blocks.ACACIA_WOOD),cell(Blocks.ACACIA_WOOD),cell(Blocks.ACACIA_WOOD),cell(Blocks.ACACIA_WOOD),cell(Blocks.CAULDRON)}),
        new Pattern("DIVAN",HollowsLandmark.DIVAN,Quarter.MITHRIL_DEPOSITS,0,5,0,0,new Cell[]{cell(Blocks.QUARTZ_PILLAR),cell(Blocks.QUARTZ_STAIRS),cell(Blocks.STONE_BRICK_STAIRS),cell(Blocks.CHISELED_STONE_BRICKS)}),
        new Pattern("CITY",HollowsLandmark.CITY,Quarter.PRECURSOR_REMNANTS,24,0,-17,6,new Cell[]{cell(Blocks.STONE_BRICKS),cell(Blocks.COBBLESTONE),cell(Blocks.COBBLESTONE),cell(Blocks.COBBLESTONE),cell(Blocks.COBBLESTONE),cell(Blocks.COBBLESTONE_STAIRS),cell(Blocks.POLISHED_ANDESITE),cell(Blocks.POLISHED_ANDESITE),cell(Blocks.DARK_OAK_STAIRS)}),
        new Pattern("TEMPLE",HollowsLandmark.TEMPLE,Quarter.ANY,-45,47,-18,12,new Cell[]{cell(Blocks.BEDROCK),cell(Blocks.BEDROCK),cell(Blocks.BEDROCK),cell(Blocks.BEDROCK),cell(Blocks.STONE),cell(Blocks.CLAY),cell(Blocks.CLAY),cell(Blocks.CLAY),cell(Blocks.OAK_LEAVES),cell(Blocks.OAK_LEAVES),cell(Blocks.DYED_TERRACOTTA.lime()),cell(Blocks.DYED_TERRACOTTA.lime()),cell(Blocks.DYED_TERRACOTTA.green())}),
        new Pattern("BAL",HollowsLandmark.BAL,Quarter.MAGMA_FIELDS,0,1,0,1,new Cell[]{cell(Blocks.LAVA),cell(Blocks.BARRIER),cell(Blocks.BARRIER),cell(Blocks.BARRIER),cell(Blocks.BARRIER),cell(Blocks.BARRIER),cell(Blocks.BARRIER),cell(Blocks.BARRIER),cell(Blocks.BARRIER),cell(Blocks.BARRIER),cell(Blocks.BARRIER)}),
        new Pattern("CORLEONE_DOCK",HollowsLandmark.CORLEONE,Quarter.MITHRIL_DEPOSITS,23,11,17,26,new Cell[]{cell(Blocks.STONE_BRICKS),cell(Blocks.STONE_BRICKS),cell(Blocks.STONE_BRICKS),cell(Blocks.STONE_BRICKS),null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,cell(Blocks.STONE_BRICKS),cell(Blocks.STONE_BRICKS),cell(Blocks.FIRE),cell(Blocks.STONE_BRICKS)}),
        new Pattern("CORLEONE_HOLE",HollowsLandmark.CORLEONE,Quarter.MITHRIL_DEPOSITS,-18,-1,29,0,new Cell[]{slab(Blocks.SMOOTH_STONE_SLAB,SlabType.DOUBLE),cell(Blocks.POLISHED_ANDESITE),cell(Blocks.STONE_BRICKS),cell(Blocks.POLISHED_GRANITE),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.DYED_TERRACOTTA.lightGray()),cell(Blocks.JUNGLE_STAIRS),cell(Blocks.GRANITE),cell(Blocks.POLISHED_GRANITE),cell(Blocks.STONE_BRICKS),cell(Blocks.STONE_BRICKS)}),
        new Pattern("GOLDEN_DRAGON",HollowsLandmark.DRAGON,Quarter.ANY,0,-3,5,4,new Cell[]{cell(Blocks.STONE),cell(Blocks.DYED_TERRACOTTA.red()),cell(Blocks.DYED_TERRACOTTA.red()),cell(Blocks.DYED_TERRACOTTA.red()),cell(Blocks.PLAYER_HEAD),cell(Blocks.WOOL.red())})
    );
    static boolean jasper(BlockState state){return state.is(Blocks.STAINED_GLASS.magenta())||state.is(Blocks.STAINED_GLASS_PANE.magenta());}
    static boolean nucleus(int x,int z){return x>=449&&x<577&&z>=449&&z<577;}
}
