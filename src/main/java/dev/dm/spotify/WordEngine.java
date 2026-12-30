package dev.dm.spotify;

import net.minecraft.network.chat.*;
import net.minecraft.util.*;
import java.util.*;
import java.util.function.*;

/** Original render-only matcher. Inputs are never mutated; the longest matching phrase wins. */
final class WordEngine {
    static final int MAX_RULES=128,MAX_TEXT=16384,CACHE_SIZE=128;
    record Run(String text,Style style) {}
    record Glyph(int cp,Style style) {}
    private record Key(List<Run> runs,boolean legacy) {}
    private record Plan(FormattedText display,List<Glyph> glyphs,boolean changed) {}
    private static final ThreadLocal<Integer> inspecting=ThreadLocal.withInitial(()->0);
    private final List<WordRule> rules;
    private final Set<Integer> starts;private final int shortest;
    private final Map<Key,Plan> cache=new LinkedHashMap<>(CACHE_SIZE,.75f,true){@Override protected boolean removeEldestEntry(Map.Entry<Key,Plan> e){return size()>CACHE_SIZE;}};
    WordEngine(List<WordRule> input){rules=input.stream().filter(Objects::nonNull).map(WordRule::copy).peek(WordRule::sanitize).filter(r->r.enabled&&!r.find.isEmpty()).limit(MAX_RULES).toList();var first=new HashSet<Integer>();int min=Integer.MAX_VALUE;for(var r:rules){first.add(Character.toLowerCase(r.find.codePointAt(0)));first.add(Character.toUpperCase(r.find.codePointAt(0)));min=Math.min(min,r.find.length());}starts=Set.copyOf(first);shortest=min;}
    boolean empty(){return rules.isEmpty();}
    int cacheSize(){synchronized(cache){return cache.size();}}
    void clear(){synchronized(cache){cache.clear();}}
    FormattedText text(FormattedText input,Style base){
        if(input instanceof DisplayText||rules.isEmpty())return input;
        var runs=new ArrayList<Run>();int[] size={0};
        input.visit((style,text)->{size[0]+=text.length();if(size[0]>MAX_TEXT)return FormattedText.STOP_ITERATION;runs.add(new Run(text,style));return Optional.empty();},base);
        if(size[0]>MAX_TEXT)return input;
        var plan=plan(runs,true);
        return plan.changed()?new DisplayText(plan.display()):input;
    }
    private Plan plan(List<Run> runs,boolean legacy){
        if(!possible(runs,legacy))return new Plan(FormattedText.EMPTY,List.of(),false);
        var key=new Key(List.copyOf(runs),legacy);Plan plan;synchronized(cache){plan=cache.get(key);}
        if(plan==null){plan=compile(runs,legacy);synchronized(cache){cache.put(key,plan);}}return plan;
    }
    private boolean possible(List<Run> runs,boolean legacy){
        int size=0;boolean first=false;
        for(var run:runs){if(WordTag.read(run.style())!=null)return true;size+=run.text().length();if(!first)first=run.text().codePoints().anyMatch(cp->starts.contains(Character.toLowerCase(cp))||starts.contains(Character.toUpperCase(cp)));}
        if(size<shortest||!first)return false;
        var text=new StringBuilder(size);
        for(var run:runs){if(legacy)StringDecomposer.iterateFormatted(run.text(),run.style(),(i,s,cp)->{text.appendCodePoint(cp);return true;});else text.append(run.text());}
        String plain=text.toString();
        for(var rule:rules){int last=plain.length()-rule.find.length();for(int i=0;i<=last;i++)if(plain.regionMatches(!rule.caseSensitive,i,rule.find,0,rule.find.length()))return true;}
        return false;
    }
    static FormattedText mark(FormattedText line,FormattedText source){return source instanceof DisplayText d?new DisplayText(line):line;}
    static FormattedCharSequence ordered(FormattedText text,Function<FormattedText,FormattedCharSequence> order){
        var seq=order.apply(text);return seq instanceof DisplaySequence?seq:new DisplaySequence(seq,text instanceof DisplayText);
    }
    FormattedCharSequence sequence(FormattedCharSequence input){
        if(input instanceof DisplaySequence||rules.isEmpty())return input;
        var runs=new ArrayList<Run>();var b=new StringBuilder();Style[] style={null};int[] size={0};
        boolean complete;inspecting.set(inspecting.get()+1);try{complete=input.accept((i,s,cp)->{if(++size[0]>MAX_TEXT)return false;if(style[0]!=s&&!Objects.equals(style[0],s)){if(!b.isEmpty()){runs.add(new Run(b.toString(),style[0]));b.setLength(0);}style[0]=s;}b.appendCodePoint(cp);return true;});}finally{int n=inspecting.get()-1;if(n==0)inspecting.remove();else inspecting.set(n);}
        if(!complete)return input;if(!b.isEmpty())runs.add(new Run(b.toString(),style[0]));
        var result=plan(runs,false);if(!result.changed())return input;
        FormattedCharSequence seq=sink->{int index=0;for(var g:result.glyphs()){if(!sink.accept(index,g.style(),g.cp()))return false;index+=Character.charCount(g.cp());}return true;};
        return new DisplaySequence(seq);
    }
    private Plan compile(List<Run> input,boolean legacy){
        var glyphs=new ArrayList<Glyph>();var plain=new StringBuilder();boolean[] tagged={false};
        for(var r:input){
            if(legacy)StringDecomposer.iterateFormatted(r.text(),r.style(),(i,s,cp)->{glyphs.add(new Glyph(cp,s));plain.appendCodePoint(cp);if(WordTag.read(s)!=null)tagged[0]=true;return true;});
            else r.text().codePoints().forEach(cp->{glyphs.add(new Glyph(cp,r.style()));plain.appendCodePoint(cp);if(WordTag.read(r.style())!=null)tagged[0]=true;});
        }
        var source=plain.toString();var output=new ArrayList<Glyph>();boolean changed=tagged[0];int pos=0,offset=0;
        while(pos<glyphs.size()){
            WordRule found=null;int end=offset;
            if(WordTag.read(glyphs.get(pos).style())==null)for(var rule:rules){
                int n=rule.find.length(),candidate=offset+n;if(candidate>source.length()||!source.regionMatches(!rule.caseSensitive,offset,rule.find,0,n))continue;
                if(candidate<source.length()&&Character.isLowSurrogate(source.charAt(candidate)))continue;
                if(rule.wholeWord&&(offset>0&&word(source.codePointBefore(offset))||candidate<source.length()&&word(source.codePointAt(candidate))))continue;
                int count=source.codePointCount(offset,candidate);Style style=glyphs.get(pos).style();boolean compatible=true;
                for(int k=1;k<count;k++){var other=glyphs.get(pos+k).style();if(WordTag.read(other)!=null||!Objects.equals(style.getClickEvent(),other.getClickEvent())||!Objects.equals(style.getHoverEvent(),other.getHoverEvent())||!Objects.equals(style.getInsertion(),other.getInsertion())||!Objects.equals(style.getFont(),other.getFont())){compatible=false;break;}}
                if(compatible&&(found==null||rule.find.length()>found.find.length())){found=rule;end=candidate;}
            }
            if(found==null){var g=glyphs.get(pos++);output.add(g);offset+=Character.charCount(g.cp());continue;}
            changed=true;int count=source.codePointCount(offset,end);var first=glyphs.get(pos).style();int colour=found.rgb;
            int phase=output.size();
            if(found.replacement.isEmpty()&&!found.removeText){
                for(int k=0;k<count;k++){var g=glyphs.get(pos+k);output.add(new Glyph(g.cp(),WordTag.mark(paint(g.style(),found.colour,colour),found,phase)));}
            }else{
                final var rule=found;final int rgb=colour;
                StringDecomposer.iterateFormatted(rule.removeText?"":rule.replacement,first,(i,s,cp)->{output.add(new Glyph(cp,WordTag.mark(paint(s,rule.colour,rgb),rule,phase)));return true;});
            }
            if(output.size()>MAX_TEXT)return new Plan(FormattedText.EMPTY,List.of(),false);
            pos+=count;offset=end;
        }
        if(!changed)return new Plan(FormattedText.EMPTY,List.of(),false);
        var runs=new ArrayList<FormattedText>();var text=new StringBuilder();Style style=null;
        for(var g:output){if(!Objects.equals(style,g.style())){if(!text.isEmpty()){runs.add(FormattedText.of(text.toString(),style));text.setLength(0);}style=g.style();}text.appendCodePoint(g.cp());}
        if(!text.isEmpty())runs.add(FormattedText.of(text.toString(),style));
        return new Plan(FormattedText.composite(runs),List.copyOf(output),true);
    }
    private static boolean word(int cp){int type=Character.getType(cp);return Character.isLetterOrDigit(cp)||cp=='_'||type==Character.NON_SPACING_MARK||type==Character.COMBINING_SPACING_MARK||type==Character.ENCLOSING_MARK;}
    private static Style paint(Style style,WordRule.Colour mode,int rgb){return mode==WordRule.Colour.ORIGINAL?style:style.withColor(rgb);}
    static int rainbow(double seconds,double speed,int index){
        double hue=seconds*speed+index*.055;hue-=Math.floor(hue);double h=hue*6;int sector=(int)h;double f=h-sector;int full=255,low=71,up=(int)Math.round(low+(full-low)*f),down=(int)Math.round(full-(full-low)*f);
        return switch(sector){case 0->(full<<16)|(up<<8)|low;case 1->(down<<16)|(full<<8)|low;case 2->(low<<16)|(full<<8)|up;case 3->(low<<16)|(down<<8)|full;case 4->(up<<16)|(low<<8)|full;default->(full<<16)|(low<<8)|down;};
    }
    static final class DisplayText implements FormattedText {
        final FormattedText delegate;
        DisplayText(FormattedText delegate){this.delegate=delegate;}
        @Override public <T> Optional<T> visit(ContentConsumer<T> c){return delegate.visit(c);}
        @Override public <T> Optional<T> visit(StyledContentConsumer<T> c,Style s){return delegate.visit(c,s);}
    }
    static final class DisplaySequence implements FormattedCharSequence {
        final FormattedCharSequence delegate;final boolean tagged;
        DisplaySequence(FormattedCharSequence delegate){this(delegate,true);}
        DisplaySequence(FormattedCharSequence delegate,boolean tagged){this.delegate=delegate;this.tagged=tagged;}
        @Override public boolean accept(FormattedCharSink sink){return tagged?at(System.nanoTime()/1e9,sink):delegate.accept(sink);}
        boolean at(double seconds,FormattedCharSink sink){
            if(!tagged||inspecting.get()>0)return delegate.accept(sink);
            var styles=new IdentityHashMap<Style,WordTag>();var known=Collections.newSetFromMap(new IdentityHashMap<Style,Boolean>());int[] index={0};
            return delegate.accept((i,s,cp)->{if(known.add(s))styles.put(s,WordTag.read(s));var tag=styles.get(s);Style resolved=tag==null?s:tag.resolve(s,seconds,index[0]);index[0]++;return sink.accept(i,resolved,cp);});
        }
    }
}
