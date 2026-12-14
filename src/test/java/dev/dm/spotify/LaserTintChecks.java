package dev.dm.spotify;

final class LaserTintChecks {
    static int run(){
        int checks=0;
        for(int shift:new int[]{0,8,16}){checks++;if(LaserTint.channel(73,shift)!=73)throw new AssertionError("Untinted RGB changed");}
        int old=LaserTint.enter(0xFFFF2EB2);
        try{
            checks++;if(LaserTint.channel(0,16)!=255||LaserTint.channel(0,8)!=46||LaserTint.channel(0,0)!=178)throw new AssertionError("Hot pink channels");
            int nested=LaserTint.enter(0);try{checks++;if(LaserTint.channel(73,8)!=73)throw new AssertionError("Unrelated nested beam tint");}finally{LaserTint.leave(nested);}
            checks++;if(LaserTint.channel(0,8)!=46)throw new AssertionError("Nested scope did not restore");
            var seen=new int[]{-1};var thread=new Thread(()->seen[0]=LaserTint.channel(73,8));thread.start();try{thread.join();}catch(InterruptedException e){throw new AssertionError(e);}
            checks++;if(seen[0]!=73)throw new AssertionError("Tint leaked across threads");
        }finally{LaserTint.leave(old);}
        checks++;if(LaserTint.channel(73,8)!=73)throw new AssertionError("Tint leaked after submission");
        checks++;if(!EmanLasers.near(.5,5,-.5))throw new AssertionError("Laser origin boundary");
        for(double[] d:new double[][]{{.5001,0,0},{0,5.001,0},{0,0,-.5001},{Double.NaN,0,0}}){checks++;if(EmanLasers.near(d[0],d[1],d[2]))throw new AssertionError("Distant guardian classified as own boss laser");}
        return checks;
    }
}
