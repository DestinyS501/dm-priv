package dev.dm.spotify;

import java.util.HashSet;

final class InventoryGridChecks {
    private static int checks;
    private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("Inventory grid check "+checks);}
    static int run(){
        for(boolean hotbar:new boolean[]{false,true})for(boolean vertical:new boolean[]{false,true})for(boolean compact:new boolean[]{false,true}){
            var grid=new InventoryGrid(hotbar,vertical,compact);var indices=new HashSet<Integer>();
            for(int i=0;i<grid.count();i++){
                indices.add(grid.slot(i));
                check(grid.x(i)>=0&&grid.x(i)+16<=grid.width());
                check(grid.y(i)>=0&&grid.y(i)+16<=grid.height());
            }
            check(indices.size()==(hotbar?36:27));check(indices.contains(9)&&indices.contains(35));check(indices.contains(0)==hotbar);
            for(int width:new int[]{320,427,854})for(int height:new int[]{240,480})for(double wanted:new double[]{.5,1,3,Double.NaN}){
                double scale=grid.scale(wanted,width,height);
                check(Double.isFinite(scale)&&scale>0);
                check(grid.width()*scale<=width&&grid.height()*scale<=height);
                check(grid.left(1,width,scale)+grid.width()*scale<=width);
                check(grid.top(1,height,scale)+grid.height()*scale<=height);
            }
            check(grid.left(-10,320,1)==0);check(grid.top(Double.NaN,240,1)==0);
        }
        var normal=new InventoryGrid(false,false,false);check(normal.slot(0)==9&&normal.slot(26)==35);
        var full=new InventoryGrid(true,false,false);check(full.slot(27)==0&&full.slot(35)==8);
        check(full.y(27)>normal.y(26)+16);
        return checks;
    }
}
