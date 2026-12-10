package dev.dm.spotify;

/** Fixed slot order, shared by live drawing, preview and editor hit testing. */
record InventoryGrid(boolean hotbar,boolean vertical,boolean compact) {
    int count(){return hotbar?36:27;}
    int columns(){return vertical?3:9;}
    int pitch(){return compact?16:18;}
    int slot(int index){if(index<0||index>=count())throw new IndexOutOfBoundsException(index);return index<27?index+9:index-27;}
    int x(int index){return 3+index%columns()*pitch();}
    int y(int index){return 3+index/columns()*pitch()+(index>=27?4:0);}
    int width(){return 6+(columns()-1)*pitch()+16;}
    int height(){return 6+(count()/columns()-1)*pitch()+16+(hotbar?4:0);}
    double scale(double requested,int screenWidth,int screenHeight){
        double safe=Double.isFinite(requested)?Math.clamp(requested,.5,3):1;
        return Math.max(.01,Math.min(safe,Math.min(Math.max(1,screenWidth-8)/(double)width(),Math.max(1,screenHeight-8)/(double)height())));
    }
    int left(double position,int screenWidth,double scale){return position(position,screenWidth,width()*scale);}
    int top(double position,int screenHeight,double scale){return position(position,screenHeight,height()*scale);}
    private static int position(double position,int screen,double extent){return (int)Math.floor(Math.clamp((Double.isFinite(position)?position:0)*screen,0,Math.max(0,screen-extent)));}
}
