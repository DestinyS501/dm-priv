package dev.dm.spotify;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

final class InventoryImageChecks {
    private static int checks;
    private static void check(boolean condition){checks++;if(!condition)throw new AssertionError("Inventory image check "+checks);}
    static int run(){
        try{
            var image=new BufferedImage(8,16,BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<16;y++)for(int x=0;x<8;x++)image.setRGB(x,y,0x8000FF00);
            var fit=InventoryImageBaker.bake(image,60,24,false);
            check(fit.getWidth()==240&&fit.getHeight()==96);
            check(fit.getRGB(120,48)>>>24==128); // Preserve source alpha.
            check(fit.getRGB(20,48)>>>24==0); // Whole portrait stays centred with transparent sides.
            var cover=InventoryImageBaker.bake(image,60,24,true);
            check(cover.getRGB(20,48)>>>24==128);
            check(cover.getRGB(0,0)>>>24==0); // Clip the rounded outer corner.
            check(cover.getRGB(120,48)==0x8000FF00); // No channel swap or forced opaque background.
            check(InventoryImageBaker.supported("Picture.JPEG")&&!InventoryImageBaker.supported("file.gif"));
            Path folder=Files.createTempDirectory("dm-inventory-image-");
            try{
                Path file=folder.resolve("sample.png");ImageIO.write(image,"png",file.toFile());
                check(InventoryImageBaker.resolve(folder,"sample.png").equals(file));
                check(InventoryImageBaker.read(file).getRGB(4,8)==0x8000FF00);
                boolean rejected=false;try{InventoryImageBaker.resolve(folder,"../elsewhere.png");}catch(java.io.IOException e){rejected=true;}check(rejected);
                Path bad=folder.resolve("bad.jpg");Files.writeString(bad,"not an image");
                rejected=false;try{InventoryImageBaker.read(bad);}catch(java.io.IOException e){rejected=true;}check(rejected);
                Files.delete(bad);Files.delete(file);
            }finally{Files.delete(folder);}
            return checks;
        }catch(Exception e){throw new AssertionError(e);}
    }
}
