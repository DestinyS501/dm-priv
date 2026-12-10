package dev.dm.spotify;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Image decoding, aspect fitting and rounded alpha masking; called only by the image worker. */
final class InventoryImageBaker {
    static boolean supported(String name){String s=name.toLowerCase(Locale.ROOT);return s.endsWith(".png")||s.endsWith(".jpg")||s.endsWith(".jpeg");}
    static Path resolve(Path folder,String name)throws IOException{
        if(name==null||name.isBlank()||!supported(name)||!Path.of(name).getFileName().toString().equals(name))throw new IOException("Choose a PNG or JPEG from the image folder.");
        Path file=folder.resolve(name).normalize();if(!file.startsWith(folder.normalize()))throw new IOException("Choose an image from the image folder.");return file;
    }
    static BufferedImage read(Path file)throws IOException{
        if(!Files.isRegularFile(file)||Files.size(file)>32_000_000)throw new IOException("Image is missing or exceeds 32 MB.");
        try(var stream=ImageIO.createImageInputStream(file.toFile())){
            if(stream==null)throw new IOException("Cannot read image.");
            var readers=ImageIO.getImageReaders(stream);if(!readers.hasNext())throw new IOException("Not a readable PNG/JPEG.");
            var reader=readers.next();
            try{
                reader.setInput(stream);int w=reader.getWidth(0),h=reader.getHeight(0);
                if(w<1||h<1||(long)w*h>40_000_000)throw new IOException("Image exceeds 40 million pixels.");
                var options=reader.getDefaultReadParam();int sample=Math.max(1,(int)Math.ceil(Math.max(w,h)/2048.0));options.setSourceSubsampling(sample,sample,0,0);
                return reader.read(0,options);
            }finally{reader.dispose();}
        }
    }
    static BufferedImage bake(BufferedImage source,int width,int height,boolean cover){
        if(width<1||height<1||width>256||height>256)throw new IllegalArgumentException("Invalid inventory image dimensions.");
        int w=width*4,h=height*4;var result=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);var g=result.createGraphics();
        try{
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            double scale=cover?Math.max(w/(double)source.getWidth(),h/(double)source.getHeight()):Math.min(w/(double)source.getWidth(),h/(double)source.getHeight());
            int dw=Math.max(1,(int)Math.round(source.getWidth()*scale)),dh=Math.max(1,(int)Math.round(source.getHeight()*scale));
            g.drawImage(source,(w-dw)/2,(h-dh)/2,dw,dh,null);
        }finally{g.dispose();}
        // Match the panel's 7-unit corners and .75-unit inset, with a one-pixel alpha edge.
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            double qx=Math.abs((x+.5)/4-width/2.0)-(width/2.0-.75-7),qy=Math.abs((y+.5)/4-height/2.0)-(height/2.0-.75-7);
            double distance=Math.hypot(Math.max(qx,0),Math.max(qy,0))+Math.min(Math.max(qx,qy),0)-7;
            double coverage=Math.clamp(.5-distance*4,0,1);int pixel=result.getRGB(x,y);result.setRGB(x,y,((int)Math.round((pixel>>>24)*coverage)<<24)|(pixel&0xFFFFFF));
        }
        return result;
    }
}
