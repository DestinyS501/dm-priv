package dev.dm.spotify;

import java.util.*;

/** One spawn's monotonic-clock buckets, independent of Minecraft and frame rate. */
final class DragonSplits {
    final long start;
    private final TreeMap<Integer, Integer> buckets = new TreeMap<>();
    private boolean finished;
    private long lastHit;
    private Long firstHit;
    DragonSplits(long start) { this.start = start; this.lastHit = start; }
    void hit(long now) {
        if (finished || now < start) return;
        if(firstHit==null)firstHit=now;
        buckets.merge((int)((now - start) / 1_000_000_000L), 1, Integer::sum);
        lastHit = Math.max(lastHit, now);
    }
    int firstSecond() { return buckets.getOrDefault(0,0); }
    int total() { return buckets.values().stream().mapToInt(Integer::intValue).sum(); }
    Long firstHitMillis() { return firstHit==null?null:(firstHit-start)/1_000_000L; }
    long durationMillis(long now) { return Math.max(0,Math.max(now,lastHit)-start)/1_000_000L; }
    String finish(long now) {
        if (finished) return null;
        finished = true;
        if (buckets.isEmpty()) return null;
        long elapsed = Math.max(now, lastHit) - start;
        int last = Math.max(buckets.lastKey(), (int)Math.max(0, (elapsed - 1) / 1_000_000_000L));
        StringBuilder text = new StringBuilder("landed " + buckets.values().stream().mapToInt(Integer::intValue).sum() + " arrows");
        for (int i = 0; i <= last; i++) {
            double end = Math.min(i + 1.0, elapsed / 1_000_000_000.0);
            String label = end == Math.floor(end) ? String.valueOf((int)end) : String.format(Locale.ROOT, "%.2f", end);
            text.append(" | ").append(i).append("–").append(label).append("s: ").append(buckets.getOrDefault(i, 0));
        }
        return text.toString();
    }
}
