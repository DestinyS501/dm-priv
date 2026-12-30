package dev.dm.spotify;

import net.minecraft.client.StringSplitter;
import net.minecraft.client.resources.language.FormattedBidiReorder;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import java.util.*;
import org.objectweb.asm.*;

/** Exercises actual vanilla wrapping/Bidi with synthetic glyph advances; no game window or network. */
final class WordChecks {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    private static WordRule rule(String from,String to){var r=new WordRule();r.find=from;r.replacement=to;r.colour=WordRule.Colour.ORIGINAL;return r;}
    private static FormattedCharSequence visual(FormattedText t){return WordEngine.ordered(t,x->FormattedBidiReorder.reorder(x,false));}
    private static String plain(FormattedCharSequence s){var b=new StringBuilder();s.accept((i,st,cp)->{b.appendCodePoint(cp);return true;});return b.toString();}
    private static List<Style> styles(FormattedCharSequence s){var out=new ArrayList<Style>();s.accept((i,st,cp)->{out.add(st);return true;});return out;}
    static int run(){checks=0;matching();styles();wrapping();imports();rainbow();bounds();context();settingsBackup();signatures();return checks;}
    private static void matching(){
        var a=rule("alpha","beta");var b=rule("beta","gamma");var e=new WordEngine(List.of(a,b));var raw=Component.literal("alpha and beta");var once=e.text(raw,Style.EMPTY);
        check(once.getString().equals("beta and gamma"),"Rules apply to original input once");
        check(raw.getString().equals("alpha and beta"),"Original component is never mutated");
        var continuation=FormattedCharSequence.composite(FormattedCharSequence.codepoint(' ',Style.EMPTY),visual(once));
        check(plain(e.sequence(continuation)).equals(" beta and gamma"),"Actual vanilla continuation sequence cannot cascade");
        check(plain(e.sequence(continuation)).equals(" beta and gamma"),"Continuation render remains stable on repeated frames");
        check(e.text(once,Style.EMPTY)==once,"Direct repeated render stage is idempotent");
        var nested=FormattedText.composite(FormattedText.of("prefix "),once);var again=e.text(nested,Style.EMPTY);
        check(again.getString().equals("prefix beta and gamma"),"Nested vanilla composites do not cascade replacements");
        check(plain(e.sequence(visual(again))).equals("prefix beta and gamma"),"Sequence stage cannot cascade again");
        check(e.text(FormattedText.of("ALPHA Alpha alpha"),Style.EMPTY).getString().equals("beta beta beta"),"Default case insensitive");
        a.caseSensitive=true;e=new WordEngine(List.of(a));check(e.text(FormattedText.of("ALPHA alpha"),Style.EMPTY).getString().equals("ALPHA beta"),"Case sensitivity");
        a.caseSensitive=false;a.wholeWord=true;e=new WordEngine(List.of(a));check(e.text(FormattedText.of("alpha alphabeta _alpha alpha_ (alpha)"),Style.EMPTY).getString().equals("beta alphabeta _alpha alpha_ (beta)"),"Whole-word boundaries include underscores");
        var longer=rule("alpha beta","long");var shorter=rule("alpha","short");check(new WordEngine(List.of(shorter,longer)).text(FormattedText.of("alpha beta"),Style.EMPTY).getString().equals("long"),"The longest phrase wins regardless of creation order");
        var emoji=rule("😀","🐱");check(new WordEngine(List.of(emoji)).text(FormattedText.of("a😀b"),Style.EMPTY).getString().equals("a🐱b"),"Supplementary Unicode survives matching and replacement");
        a.enabled=false;var disabled=new WordEngine(List.of(a));check(disabled.empty()&&disabled.text(raw,Style.EMPTY)==raw,"Disabled rules return the exact original object");
        var same=rule("alpha","alpha");var sameEngine=new WordEngine(List.of(same));var sameOut=sameEngine.text(FormattedText.of("alpha"),Style.EMPTY);check(sameEngine.text(FormattedText.composite(sameOut),Style.EMPTY).getString().equals("alpha"),"Identical replacement is safe in nested stages");
    }
    private static void styles(){
        var click=new ClickEvent.RunCommand("/example");var hover=new HoverEvent.ShowText(Component.literal("hover"));var font=new FontDescription.Resource(Identifier.fromNamespaceAndPath("example","font"));
        var base=Style.EMPTY.withColor(0x102030).withBold(true).withItalic(true).withClickEvent(click).withHoverEvent(hover).withInsertion("original insertion").withFont(font);
        var r=rule("alpha","kitty");r.colour=WordRule.Colour.SOLID;r.rgb=0xFF2EB2;
        var raw=Component.literal("pre alpha post").setStyle(base);var result=new WordEngine(List.of(r)).text(raw,Style.EMPTY);var seq=visual(result);var values=styles(seq);
        check(plain(seq).equals("pre kitty post"),"Styled replacement wording");
        for(int i=0;i<values.size();i++){
            var s=values.get(i);boolean inside=i>=4&&i<9;check(s.getColor().getValue()==(inside?0xFF2EB2:0x102030),"Colour only affects matched word");
            check(s.getClickEvent().equals(click)&&s.getHoverEvent().equals(hover)&&s.getInsertion().equals("original insertion")&&s.getFont().equals(font)&&s.isBold()&&s.isItalic(),"Actions, insertion, font and other styles preserved at visible sink");
            check(WordTag.read(s)==null,"Internal marker never reaches the visible sink");
        }
        check(raw.getString().equals("pre alpha post")&&raw.getStyle().equals(base),"Raw rich component and style unchanged");
        var left=Component.literal("al").setStyle(base);var right=Component.literal("pha").withStyle(Style.EMPTY.withClickEvent(new ClickEvent.RunCommand("/different")));
        var split=Component.empty().append(left).append(right);check(new WordEngine(List.of(r)).text(split,Style.EMPTY).getString().equals("alpha"),"Never merge two different click actions into one replacement");
        r.replacement="";var mixed=Component.literal("AL").withColor(0x123456).append(Component.literal("PHA").withColor(0x654321));
        var colourOnly=visual(new WordEngine(List.of(r)).text(mixed,Style.EMPTY));check(plain(colourOnly).equals("ALPHA")&&styles(colourOnly).stream().allMatch(s->s.getColor().getValue()==r.rgb),"Colour-only preserves matched spelling across style boundaries");
    }
    private static void wrapping(){
        var r=rule("x","a much longer word");var second=rule("longer","CASCADE");var e=new WordEngine(List.of(r,second));var raw=Component.literal("before x after");var edited=e.text(raw,Style.EMPTY);
        var splitter=new StringSplitter((cp,s)->s.isBold()?2:1);check(splitter.stringWidth(edited)=="before a much longer word after".length(),"Vanilla measures the replacement length");
        var lines=new ArrayList<FormattedText>();splitter.splitLines(edited,8,Style.EMPTY,(line,next)->lines.add(WordEngine.mark(line,edited)));
        check(lines.size()>1,"Longer replacement wraps");
        var joined=new StringBuilder();for(var line:lines){check(splitter.stringWidth(line)<=8,"All wrapped lines fit the requested width");var nested=FormattedText.composite(FormattedText.of(""),line);var display=e.text(nested,Style.EMPTY);check(!display.getString().contains("CASCADE"),"Wrapped fragments keep already-applied markers");joined.append(plain(visual(display))).append(' ');}
        check(joined.toString().replace(" ","").equals("beforeamuchlongerwordafter"),"Every wrapped character survives with no cutoff");
        var head=splitter.headByWidth(edited,4,Style.EMPTY);check(plain(visual(e.text(FormattedText.composite(head),Style.EMPTY))).equals("befo"),"Vanilla truncated prefix remains valid");
        var code=rule("alpha","short");var legacy=new WordEngine(List.of(code)).text(FormattedText.of("§aal§bpha"),Style.EMPTY);check(plain(visual(legacy)).equals("short"),"Matching can cross legacy colour runs");
        var literal=FormattedCharSequence.forward("price §cQ x",Style.EMPTY);check(plain(e.sequence(literal)).equals("price §cQ a much longer word"),"Literal section codes in unformatted sequences stay literal");
        check(raw.getString().equals("before x after"),"Wrapping never changes original message used by chat/copy/parsers");
    }
    private static void imports(){
        String json="{\"modifiedWords\":[{\"phrase\":\"Example Item\",\"replacement\":\"&&b new item\",\"enabled\":true,\"caseSensitive\":false},{\"phrase\":\"Example Fragmen\",\"replacement\":\"&&d tiny\",\"enabled\":false,\"caseSensitive\":true}]}";
        var imported=WordImport.read(json);check(imported.size()==2,"SkyHanni format imports");var first=imported.getFirst();check(first.replacement.equals(" new item")&&first.colour==WordRule.Colour.SOLID&&first.rgb==0x55FFFF,"Double ampersand colour becomes direct swatch with leading space preserved");
        check(imported.get(1).find.equals("Example Fragmen")&&!imported.get(1).enabled&&imported.get(1).caseSensitive,"Truncated phrase and per-rule preferences preserved");
        var rules=new ArrayList<WordRule>();check(WordImport.merge(rules,imported)==2&&WordImport.merge(rules,WordImport.read(json))==0,"Repeated import is idempotent");
        rules.getFirst().replacement="edited";check(WordImport.merge(rules,WordImport.read(json))==0&&rules.getFirst().replacement.equals("edited"),"Re-import preserves local edits");
        var changedSource=imported.getFirst().copy();changedSource.replacement="changed in SkyHanni";changedSource.importKey+="changed";
        check(WordImport.merge(rules,List.of(changedSource))==0&&rules.getFirst().replacement.equals("edited"),"Import cannot duplicate a matching phrase or override a locally edited rule");
        var draft=rules.getFirst().copy();draft.replacement="cancelled";draft.rgb=0;check(rules.getFirst().replacement.equals("edited")&&rules.getFirst().rgb==0x55FFFF,"Unapplied editor draft cannot alter saved rule");
        var mixed=WordImport.parse("{\"modifiedWords\":[null,{\"phrase\":null,\"replacement\":\"bad\"},{\"phrase\":\"&&6Gold\",\"replacement\":\"silver\"},{\"phrase\":\"normal\",\"replacement\":\"fine\"}]}");
        check(mixed.rules().size()==1&&mixed.skipped()==3,"Invalid and colour-qualified imports are reported, not silently broadened");
        var removed=WordImport.read("{\"modifiedWords\":[{\"phrase\":\"hide\",\"replacement\":\"&&b\"}]}").getFirst();
        check(removed.removeText&&new WordEngine(List.of(removed)).text(FormattedText.of("pre hide post"),Style.EMPTY).getString().equals("pre  post"),"Imported colour-only replacement removes text rather than recolouring its wording");
        boolean rejected=false;try{WordImport.read("{\"error\":true}");}catch(RuntimeException ex){rejected=true;}check(rejected,"Malformed import is rejected before merging");
    }
    private static void rainbow(){
        var r=rule("alpha","rainbow");r.colour=WordRule.Colour.RAINBOW;r.speed=.25;var e=new WordEngine(List.of(r));var displayed=e.text(FormattedText.of("alpha"),Style.EMPTY);
        var seq=(WordEngine.DisplaySequence)visual(displayed);var a=new ArrayList<Integer>();var b=new ArrayList<Integer>();seq.at(0,(i,s,cp)->{a.add(s.getColor().getValue());return true;});seq.at(.5,(i,s,cp)->{b.add(s.getColor().getValue());return true;});
        check(!a.equals(b),"The same cached sequence animates while idle");check(new HashSet<>(a).size()>1,"Rainbow highlights individual characters");check(plain(seq).equals("rainbow"),"Animated colour never changes wording");
        var nested=e.text(FormattedText.composite(FormattedText.of("prefix "),displayed),Style.EMPTY);var nestedSeq=(WordEngine.DisplaySequence)visual(nested);var colours=new ArrayList<Style>();nestedSeq.at(.5,(i,s,cp)->{colours.add(s);return true;});
        check(colours.stream().allMatch(s->WordTag.read(s)==null),"Nested rainbow render contains no internal insertion markers");
        check(WordEngine.rainbow(1,.1,0)!=WordEngine.rainbow(1,.4,0),"Speed changes visible colour");
        int entries=e.cacheSize();
        for(int i=0;i<4;i++){var composite=FormattedCharSequence.composite(FormattedCharSequence.codepoint(' ',Style.EMPTY),seq);e.sequence(composite);}
        check(e.cacheSize()<=entries+1,"Wrapped rainbow frames do not churn the matcher cache");
        check(e.sequence(seq)==seq,"An already-processed animated sequence is not transformed again");
    }
    private static void bounds(){
        var e=new WordEngine(List.of(rule("a","b")));for(int i=0;i<200;i++)e.text(FormattedText.of("sample a "+i),Style.EMPTY);check(e.cacheSize()<=WordEngine.CACHE_SIZE,"Display cache bounded");
        var noMatch=new WordEngine(List.of(rule("unlikely phrase","x")));for(int i=0;i<200;i++)noMatch.text(FormattedText.of("unrelated status "+i),Style.EMPTY);
        check(noMatch.cacheSize()==0,"Cheap negative prefilter avoids hashing/storing unrelated style trees");
        var large=FormattedText.of("a".repeat(WordEngine.MAX_TEXT+1));check(e.text(large,Style.EMPTY)==large,"Oversized input leaves original untouched");
        var expansion=new WordEngine(List.of(rule("a","x".repeat(512))));var input=FormattedText.of("a".repeat(100));check(expansion.text(input,Style.EMPTY)==input,"Excessive replacement expansion is bounded and leaves input intact");
        var r=rule("a","b");r.speed=Double.NaN;r.find="x".repeat(255)+"😀";r.sanitize();check(r.find.length()<=256&&!Character.isHighSurrogate(r.find.charAt(r.find.length()-1))&&Double.isFinite(r.speed),"Rule bounds preserve surrogate pairs and finite speeds");
    }
    private static void context(){
        long before=Words.cacheRevision();Words.mute();try{check(Words.cacheRevision()!=before,"Editable text has a separate component-cache context");Words.mute();Words.unmute();check(Words.cacheRevision()!=before,"Nested edit scopes remain muted");}finally{Words.unmute();}
        check(Words.cacheRevision()==before,"Editable cache context restores after render");
        try{Words.without(()->{throw new IllegalStateException("probe");});}catch(IllegalStateException expected){}
        check(Words.cacheRevision()==before,"An editor exception cannot leak muted state");
    }
    private static void settingsBackup(){
        try{var dir=java.nio.file.Files.createTempDirectory("dm-words-backup-");var path=dir.resolve("dm-words.json");try{
            java.nio.file.Files.writeString(path,"{invalid original");Words.writeSettings(path,"{\"enabled\":true}",true);
            check(java.nio.file.Files.readString(path).equals("{\"enabled\":true}"),"New settings can be saved after rejected input");
            try(var files=java.nio.file.Files.list(dir)){var backups=files.filter(f->f.getFileName().toString().contains(".bad-")).toList();check(backups.size()==1&&java.nio.file.Files.readString(backups.getFirst()).equals("{invalid original"),"Rejected settings bytes are preserved in a backup");}
        }finally{try(var files=java.nio.file.Files.list(dir)){for(var f:files.toList())java.nio.file.Files.deleteIfExists(f);}java.nio.file.Files.deleteIfExists(dir);}}catch(java.io.IOException ex){throw new AssertionError(ex);}
    }
    private static void signatures(){
        var targets=Map.of("WordsFontMixin","net/minecraft/client/gui/Font","WordsLanguageMixin","net/minecraft/client/resources/language/ClientLanguage","WordsSplitterMixin","net/minecraft/client/StringSplitter","WordsComponentCacheMixin","net/minecraft/network/chat/MutableComponent","WordsEditBoxMixin","net/minecraft/client/gui/components/EditBox","WordsSignEditMixin","net/minecraft/client/gui/screens/inventory/AbstractSignEditScreen","WordsMultilineEditMixin","net/minecraft/client/gui/components/MultiLineEditBox","WordsMultilineFieldMixin","net/minecraft/client/gui/components/MultilineTextField");
        var loader=WordChecks.class.getClassLoader();
        for(var entry:targets.entrySet()){
            var methods=new HashSet<String>();try(var in=loader.getResourceAsStream(entry.getValue()+".class")){if(in==null)throw new AssertionError("Missing actual MC target");new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9){@Override public MethodVisitor visitMethod(int access,String name,String desc,String sig,String[] exceptions){methods.add(name+desc);return null;}},ClassReader.SKIP_CODE);}catch(java.io.IOException ex){throw new AssertionError(ex);}
            try(var in=loader.getResourceAsStream("dev/dm/mixin/"+entry.getKey()+".class")){new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9){@Override public MethodVisitor visitMethod(int access,String name,String desc,String sig,String[] exceptions){return new MethodVisitor(Opcodes.ASM9){@Override public AnnotationVisitor visitAnnotation(String desc,boolean visible){return new AnnotationVisitor(Opcodes.ASM9){@Override public AnnotationVisitor visitArray(String name){if(!name.equals("method"))return null;return new AnnotationVisitor(Opcodes.ASM9){@Override public void visit(String name,Object value){if(value instanceof String s&&s.contains("("))check(methods.contains(s),"Exact actual Minecraft target exists: "+entry.getKey()+" "+s);}};}};}};}},ClassReader.SKIP_CODE);}catch(java.io.IOException ex){throw new AssertionError(ex);}
        }
    }
}
