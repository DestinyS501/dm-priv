package dev.dm.spotify;

import java.util.List;

final class CommandBindingChecks {
    private static int checks;
    private static void check(boolean value){checks++;if(!value)throw new AssertionError("Command binding check "+checks);}
    private static CommandBinding bind(String id,String key,int mods,CommandBinding.Where where,boolean hypixel,boolean enabled){
        return new CommandBinding(id,id,id,key,mods,where,hypixel,enabled);
    }
    static int run(){
        checks=0;
        check(CommandBinding.command(" /warp basecamp ").equals("warp basecamp"));
        check(CommandBinding.command("ld").equals("ld"));
        for(String bad:new String[]{"","  ","/","//warp hub","warp\nhub","say\u0000hello","say\u202Ehello","say §ahello","a".repeat(257)})check(CommandBinding.command(bad)==null);
        check(CommandBinding.command(null)==null);
        var fresh=new CommandBindings.Settings();check(!fresh.enabled&&fresh.bindings.isEmpty());
        var engine=new CommandBinding.Engine();
        var plain=bind("plain","key.keyboard.v",0,CommandBinding.Where.GAME,false,true);
        var shift=bind("shift","key.keyboard.v",1,CommandBinding.Where.GAME,false,true);
        var mouse=bind("mouse","key.mouse.4",0,CommandBinding.Where.BOTH,false,true);
        engine.configure(List.of(plain,shift,mouse));
        var first=engine.input("key.keyboard.v",0,1,true,true,1,false);check(first.consume()&&first.command().equals("plain"));
        var repeat=engine.input("key.keyboard.v",0,2,true,true,1,false);check(repeat.consume()&&repeat.command()==null);
        var duplicate=engine.input("key.keyboard.v",0,1,true,true,1,false);check(duplicate.consume()&&duplicate.command()==null);
        check(engine.input("key.keyboard.v",0,0,true,true,1,false).command()==null);
        check(engine.input("key.keyboard.v",1,1,true,true,1,false).command().equals("shift"));
        engine.clear();check(engine.input("key.keyboard.v",65,1,true,true,1,false).command().equals("shift"));
        engine.clear();check(engine.input("key.keyboard.v",2,1,true,true,1,false).command().equals("plain"));
        engine.clear();check(engine.input("key.mouse.4",0,1,true,true,2,false).command().equals("mouse"));
        for(int context:new int[]{0,2}){engine.clear();check(!engine.input("key.keyboard.v",0,1,true,true,context,false).consume());}
        engine.clear();check(!engine.input("key.keyboard.v",0,1,false,true,1,false).consume());
        engine.clear();check(!engine.input("key.keyboard.v",0,1,true,false,1,false).consume());
        engine.clear();check(engine.input("key.keyboard.v",0,1,true,true,0,false).command()==null);
        check(engine.input("key.keyboard.v",0,2,true,true,1,false).command()==null); // A held menu key cannot fire after closing.
        engine.input("key.keyboard.v",0,0,true,true,1,false);
        check(engine.input("key.keyboard.v",0,1,true,true,1,false).command().equals("plain"));
        var onlyHypixel=bind("hypixel","key.keyboard.v",0,CommandBinding.Where.GAME,true,true);
        engine.configure(List.of(onlyHypixel));check(engine.input("key.keyboard.v",0,1,true,true,1,false).command()==null);
        engine.clear();check(engine.input("key.keyboard.v",0,1,true,true,1,true).command().equals("hypixel"));
        engine.configure(List.of(bind("disabled","key.keyboard.v",0,CommandBinding.Where.BOTH,false,false)));
        check(engine.input("key.keyboard.v",0,1,true,true,1,true).command()==null);
        engine.configure(List.of(plain,bind("duplicate","key.keyboard.v",0,CommandBinding.Where.GAME,false,true)));
        check(engine.input("key.keyboard.v",0,1,true,true,1,true).command().equals("plain")); // One command even with a malformed duplicate file.
        check(engine.held());engine.clear();check(!engine.held());
        engine.configure(List.of(plain));check(engine.input("key.keyboard.b",0,1,true,true,1,true).command()==null);
        var persisted=new com.google.gson.Gson().fromJson(new com.google.gson.Gson().toJson(shift),CommandBinding.class);
        check(persisted.equals(shift));
        islandChecks();
        return checks;
    }
    private static void islandChecks(){
        var gson=new com.google.gson.Gson();
        var legacy=gson.fromJson("{\"id\":\"legacy\",\"name\":\"legacy\",\"command\":\"hub\",\"key\":\"key.keyboard.v\",\"modifiers\":0,\"where\":\"GAME\",\"hypixelOnly\":true,\"enabled\":true}",CommandBinding.class);
        check(legacy.islands().isEmpty()&&legacy.matches(0,1,true,"combat_3"));
        for(var selected:CommandIsland.values()){
            var restricted=new CommandBinding("restricted","restricted","hub","key.keyboard.v",0,CommandBinding.Where.BOTH,false,true,java.util.Set.of(selected.name()));
            check(restricted.islands().equals(java.util.Set.of(selected.id)));
            check(gson.fromJson(gson.toJson(restricted),CommandBinding.class).equals(restricted));
            for(var actual:CommandIsland.values())check(restricted.matches(0,1,true,actual.id)==(selected==actual));
            check(!restricted.matches(0,1,true,""));check(!restricted.matches(0,1,false,selected.id));
        }
        var end=new CommandBinding("end","End command","warp hub","key.keyboard.v",0,CommandBinding.Where.GAME,true,true,java.util.Set.of("combat_3"));
        var hub=new CommandBinding("hub","Hub command","warp end","key.keyboard.v",0,CommandBinding.Where.GAME,true,true,java.util.Set.of("hub"));
        check(!CommandIsland.overlap(end.islands(),hub.islands()));check(CommandIsland.overlap(java.util.Set.of(),end.islands()));check(CommandIsland.overlap(end.islands(),end.islands()));
        var engine=new CommandBinding.Engine();engine.configure(List.of(end,hub));check(engine.needsIsland("key.keyboard.v"));check(!engine.needsIsland("key.keyboard.b"));
        check(engine.input("key.keyboard.v",0,1,true,true,1,true,"combat_3").command().equals("warp hub"));
        check(engine.input("key.keyboard.v",0,2,true,true,1,true,"hub").command()==null); // Holding during a warp never sends another command.
        engine.clear();check(engine.input("key.keyboard.v",0,1,true,true,1,true,"hub").command().equals("warp end"));
        engine.clear();check(!engine.input("key.keyboard.v",0,1,true,true,1,true,"mining_3").consume());
        engine.clear();check(!engine.input("key.keyboard.v",0,1,true,true,1,true,"").consume());
        var multi=new CommandBinding("multi","multi","hub","key.mouse.4",0,CommandBinding.Where.BOTH,true,true,java.util.Set.of("THE_END","mining_3"));
        check(multi.matches(0,2,true,"combat_3")&&multi.matches(0,2,true,"mining_3")&&!multi.matches(0,2,true,"mineshaft"));
        var unknown=new CommandBinding("bad","bad","hub","key.keyboard.v",0,CommandBinding.Where.GAME,true,true,java.util.Set.of("NEW_UNKNOWN_ISLAND"));
        check(!unknown.islands().isEmpty()&&!unknown.matches(0,1,true,"hub")&&!unknown.matches(0,1,true,""));
        check(CommandIsland.area(List.of("⏣ Void Sepulture")).equals("combat_3"));check(CommandIsland.area(List.of("⏣ Dwarven Base Camp")).equals("mining_3"));
        check(CommandIsland.area(List.of("The Catacombs (M7)")).equals("dungeon"));check(CommandIsland.area(List.of("⏣ Dungeon Hub")).equals("dungeon_hub"));
        check(CommandIsland.area(List.of("⏣ Unknown Area")).isEmpty());
    }
}
