package dev.dm.spotify;

/** Small thread-safe artwork request gate shared by worker and upload failures. No I/O. */
final class ArtworkRequestState {
    static final long RETRY=60_000_000_000L;
    private String requested="",failed="";
    private long failedAt;
    private boolean stopped;
    synchronized boolean needs(String url,long now){
        return !stopped&&url!=null&&!url.isEmpty()&&!url.equals(requested)
            &&(!url.equals(failed)||now-failedAt>=RETRY);
    }
    synchronized boolean begin(String url,long now){if(!needs(url,now))return false;requested=url;return true;}
    synchronized boolean current(String url){return !stopped&&url!=null&&url.equals(requested);}
    synchronized void fail(String url,long now){
        if(!current(url))return;failed=url;failedAt=now;requested="";
    }
    synchronized void stop(){stopped=true;requested="";}
}
