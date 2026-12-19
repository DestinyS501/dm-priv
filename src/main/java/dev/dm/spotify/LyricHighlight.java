package dev.dm.spotify;

/** Character boundaries plus the fraction of the current word to paint in the accent colour. */
record LyricHighlight(int from,int to,double fraction,boolean estimated) {
    static LyricHighlight at(SpotifyLyrics.Frame frame,boolean estimate){
        var line=frame.line();var words=line.words();long now=frame.position();
        if(!words.isEmpty()){
            int lo=0,hi=words.size();while(lo<hi){int mid=(lo+hi)>>>1;if(words.get(mid).at()<=now)lo=mid+1;else hi=mid;}
            if(lo==0)return new LyricHighlight(0,0,0,false);
            var word=words.get(lo-1);long end=word.end();
            if(end<0){end=frame.end();for(int i=lo;i<words.size();i++)if(words.get(i).at()>word.at()){end=Math.min(end,words.get(i).at());break;}}
            double fraction=end<=word.at()?1:Math.clamp((now-word.at())/(double)(end-word.at()),0,1);
            return new LyricHighlight(word.from(),word.to(),fraction,false);
        }
        if(!estimate)return null;
        // Explicitly approximate: line timing cannot tell us when an individual word is sung.
        int count=line.text().codePointCount(0,line.text().length());
        long duration=Math.clamp(frame.end()-line.at(),200,10000);
        double progress=Math.clamp((now-line.at())/(double)duration,0,1)*count;int done=(int)progress;
        int from=line.text().offsetByCodePoints(0,done),to=done<count?line.text().offsetByCodePoints(from,1):from;
        return new LyricHighlight(from,to,progress-done,true);
    }
}
