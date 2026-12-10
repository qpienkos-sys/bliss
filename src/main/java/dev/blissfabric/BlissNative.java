package dev.blissfabric;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.*;

public final class BlissNative implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("BlissFabric");
    public static volatile MinecraftServer SERVER;
    private static long tick;
    private static boolean pvp = false;
    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final String[][] NAMES = {
        {"Astral Daggers","Astral Projection","Dimensional Drift","Dimensional Void"},
        {"Charged Fireball","Campfire","Crisp","Meteor Shower"},
        {"Flux Beam","Ground","Flashbang","Kinetic Burst"},
        {"Heart Drainer","Circle of Life","Vitality Vortex","Heart Lock"},
        {"Dash","Breezy Bash","Group Bash","Updraft"},
        {"Blur","Speed Storm","Terminal Velocity","Gale Clouds"},
        {"Chad Strength","Frailer","Shadow Stalker","Nullify"},
        {"Unfortunate","Rich Rush","Item Lock","Amplification"}
    };
    private static final int[][] COOLDOWN = {
        {90,300,45,150},{75,600,42,75},{30,30,45,30},{75,180,45,75},
        {40,75,75,10},{90,20,50,45},{150,240,300,240},{200,420,200,420}
    };
    private static final boolean[][] SUPPORTED = {
        {true,false,true,true},{true,true,false,true},{true,true,true,true},{true,true,true,false},
        {true,true,true,true},{true,true,true,false},{true,true,true,true},{false,true,false,true}
    };
    enum Kind { ASTRA,FIRE,FLUX,LIFE,PUFF,SPEED,STRENGTH,WEALTH }
    record Gem(Kind kind, int tier) {}
    static final class State {
        long global, suppressed, fieldUntil, fieldNext;
        final long[][] ready = new long[8][4];
        Kind fieldKind;
        int fieldSlot;
    }

    @Override public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            SERVER=s; tick=0; STATES.clear(); pvp=false;
            LOG.info("BLISS_NATIVE_READY 0.2.0");
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            SERVER=null; STATES.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(BlissNative::onTick);
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (player instanceof ServerPlayer p && !p.isSpectator() && gem(p.getItemInHand(hand)) != null) {
                cast(p, p.isShiftKeyDown()?1:0);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (player instanceof ServerPlayer p && !p.isSpectator() && gem(p.getItemInHand(hand)) != null) {
                cast(p, p.isShiftKeyDown()?1:0);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {
            var root=Commands.literal("bliss").executes(c -> info(c.getSource().getPlayerOrException()));
            root.then(Commands.literal("info").executes(c -> info(c.getSource().getPlayerOrException())));
            root.then(Commands.literal("diagnose").executes(c -> {
                c.getSource().sendSuccess(() -> Component.literal("Bliss Native 0.2.0: native commands registered; tick="+tick+"; PvP="+pvp), false);
                return 1;
            }));
            var ability=Commands.literal("ability");
            String[] slots={"primary","secondary","tertiary","quaternary"};
            for(int i=0;i<4;i++){
                final int slot=i;
                ability.then(Commands.literal(slots[i]).executes(c -> cast(c.getSource().getPlayerOrException(),slot)?1:0));
                ability.then(Commands.literal(Integer.toString(i+1)).executes(c -> cast(c.getSource().getPlayerOrException(),slot)?1:0));
                root.then(Commands.literal("ability:"+slots[i]).executes(c -> cast(c.getSource().getPlayerOrException(),slot)?1:0));
            }
            root.then(ability);
            var give=Commands.literal("give").requires(BlissNative::admin);
            for(Kind kind:Kind.values()){
                var type=Commands.literal(kind.name().toLowerCase(Locale.ROOT));
                for(int i=1;i<=2;i++){
                    final int tier=i;
                    type.then(Commands.literal(Integer.toString(i)).executes(c -> give(c.getSource().getPlayerOrException(),new Gem(kind,tier))));
                }
                give.then(type);
            }
            root.then(give);
            root.then(Commands.literal("pvp").requires(BlissNative::admin)
                .then(Commands.literal("on").executes(c -> {pvp=true; c.getSource().sendSuccess(() -> Component.literal("Bliss PvP enabled; vanilla PvP and team rules still apply."),false);return 1;}))
                .then(Commands.literal("off").executes(c -> {pvp=false; c.getSource().sendSuccess(() -> Component.literal("Bliss PvP disabled."),false);return 1;})));
            root.then(Commands.literal("resetcooldowns").requires(BlissNative::admin).executes(c -> {
                STATES.remove(c.getSource().getPlayerOrException().getUUID()); return 1;
            }));
            root.then(Commands.literal("selftest").requires(BlissNative::admin).executes(c -> selftest(c.getSource())));
            var node=dispatcher.register(root);
            dispatcher.register(Commands.literal("gems").redirect(node));
        });
    }
    private static boolean admin(CommandSourceStack source) {
        return Commands.LEVEL_GAMEMASTERS.check(source.permissions());
    }
    private static String title(Kind kind) {
        String s=kind.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0))+s.substring(1);
    }
    private static State state(ServerPlayer p) { return STATES.computeIfAbsent(p.getUUID(),u -> new State()); }
    private static void message(ServerPlayer p,String text) { p.sendSystemMessage(Component.literal("[Bliss] "+text)); }
    private static Gem gem(ItemStack stack) {
        if(stack.isEmpty() || !stack.is(Items.NAUTILUS_SHELL)) return null;
        CustomData data=stack.get(DataComponents.CUSTOM_DATA);
        if(data==null) return null;
        CompoundTag tag=data.copyTag();
        try {
            Kind k=Kind.valueOf(tag.getStringOr("bliss_fabric","").toUpperCase(Locale.ROOT));
            int tier=tag.getIntOr("tier",0);
            return tier==1||tier==2?new Gem(k,tier):null;
        } catch(IllegalArgumentException ex){return null;}
    }
    private static ItemStack stack(Gem gem) {
        ItemStack stack=new ItemStack(Items.NAUTILUS_SHELL);
        CompoundTag tag=new CompoundTag();
        tag.putString("bliss_fabric",gem.kind.name().toLowerCase(Locale.ROOT));
        tag.putInt("tier",gem.tier);
        stack.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));
        stack.set(DataComponents.CUSTOM_NAME,Component.literal(title(gem.kind)+" Gem • Tier "+gem.tier));
        stack.set(DataComponents.MAX_STACK_SIZE,1);
        int model=(gem.tier*1000)+41+gem.kind.ordinal();
        stack.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(List.of((float)model),List.of(),List.of(),List.of()));
        List<Component> lore=new ArrayList<>();
        lore.add(Component.literal("Native preview • /bliss info"));
        for(int i=0;i<4;i++) lore.add(Component.literal((i+1)+". "+NAMES[gem.kind.ordinal()][i]+(SUPPORTED[gem.kind.ordinal()][i]?"":" (not ported)")));
        stack.set(DataComponents.LORE,new ItemLore(lore));
        return stack;
    }
    private static int give(ServerPlayer p,Gem gem) {
        ItemStack item=stack(gem);
        if(!p.getInventory().add(item)) {
            message(p,"Inventory full; clear a slot and try again.");return 0;
        }
        message(p,"Received "+title(gem.kind)+" Gem T"+gem.tier+". Equip in offhand or hold it.");
        return 1;
    }
    private static Gem equipped(ServerPlayer p) {
        Gem g=gem(p.getOffhandItem());
        if(g==null) g=gem(p.getMainHandItem());
        return g;
    }
    private static Gem passiveGem(ServerPlayer p) {
        Gem g=equipped(p);
        if(g!=null)return g;
        for(int i=0;i<9;i++){g=gem(p.getInventory().getItem(i)); if(g!=null)return g;}
        return null;
    }
    private static int info(ServerPlayer p) {
        Gem g=equipped(p);
        if(g==null){message(p,"Equip a gem. OP: /bliss give speed 2");return 1;}
        message(p,title(g.kind)+" T"+g.tier+" — right-click / sneak-right-click / F / sneak-F");
        State st=state(p);
        for(int i=0;i<4;i++){
            long left=Math.max(0,(st.ready[g.kind.ordinal()][i]-tick+19)/20);
            message(p,(i+1)+": "+NAMES[g.kind.ordinal()][i]+" | "+(!SUPPORTED[g.kind.ordinal()][i]?"Not ported":left+"s remaining"));
        }
        return 1;
    }
    public static boolean swap(ServerPlayer p) {
        if(p.isSpectator() || equipped(p)==null)return false;
        cast(p,p.isShiftKeyDown()?3:2);
        return true;
    }
    private static boolean cast(ServerPlayer p,int slot) {
        if(p.isSpectator()||!p.isAlive())return false;
        Gem g=equipped(p);
        if(g==null){message(p,"Equip a Bliss gem first.");return false;}
        State st=state(p);
        int k=g.kind.ordinal();
        if(st.suppressed>tick){message(p,"Your gem is temporarily suppressed.");return false;}
        if(slot>0&&g.tier<2){message(p,"This preview unlocks additional abilities at Tier 2.");return false;}
        if(!SUPPORTED[k][slot]){message(p,NAMES[k][slot]+" has not been ported yet.");return false;}
        if(st.global>tick)return false;
        if(st.ready[k][slot]>tick){
            message(p,NAMES[k][slot]+" cooldown: "+((st.ready[k][slot]-tick+19)/20)+"s");return false;
        }
        boolean ok=perform(p,g.kind,slot,st);
        if(ok){
            st.global=tick+20;
            st.ready[k][slot]=tick+20L*COOLDOWN[k][slot];
            message(p,NAMES[k][slot]+" activated ("+COOLDOWN[k][slot]+"s cooldown).");
            spark(p);
        }else message(p,"No valid target for "+NAMES[k][slot]+".");
        return ok;
    }
    private static void effect(LivingEntity e,Holder<MobEffect> type,int seconds,int amplifier){
        e.addEffect(new MobEffectInstance(type,20*seconds,amplifier,false,true,true));
    }
    private static void spark(LivingEntity e){
        if(e.level() instanceof ServerLevel level)
            level.sendParticles(ParticleTypes.CRIT,e.getX(),e.getY()+1,e.getZ(),16,0.5,0.5,0.5,0.1);
    }
    private static boolean enemy(ServerPlayer p,LivingEntity e) {
        if(e==p||!e.isAlive()||e.isSpectator()||p.isAlliedTo(e))return false;
        if(e instanceof Player other) return pvp&&p.canHarmPlayer(other)&&!other.isCreative();
        return true;
    }
    private static List<LivingEntity> nearby(ServerPlayer p,double r) {
        return p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(r),
            e -> enemy(p,e)&&p.distanceToSqr(e)<=r*r&&p.hasLineOfSight(e));
    }
    private static LivingEntity aim(ServerPlayer p,double r){
        Vec3 origin=p.getEyePosition(),dir=p.getLookAngle();
        return nearby(p,r).stream().filter(e -> {
            Vec3 d=e.getBoundingBox().getCenter().subtract(origin);
            return d.dot(dir)>0&&d.normalize().dot(dir)>0.96;
        }).min(Comparator.comparingDouble(p::distanceToSqr)).orElse(null);
    }
    private static void hit(ServerPlayer p,LivingEntity e,float damage){
        if(e.level() instanceof ServerLevel level&&enemy(p,e)){
            e.hurtServer(level,p.damageSources().playerAttack(p),damage);
            spark(e);
        }
    }
    private static void velocity(LivingEntity e,Vec3 v){
        e.setDeltaMovement(v);
        if(e instanceof ServerPlayer p) p.connection.send(new ClientboundSetEntityMotionPacket(e));
    }
    private static void forward(ServerPlayer p,double speed,double lift){
        Vec3 look=p.getLookAngle();
        Vec3 flat=new Vec3(look.x,0,look.z).normalize().scale(speed);
        velocity(p,new Vec3(flat.x,lift,flat.z));
    }
    private static void field(State st,Kind kind,int slot,int duration){
        st.fieldKind=kind;st.fieldSlot=slot;st.fieldUntil=tick+20L*duration;st.fieldNext=tick;
    }
    private static boolean perform(ServerPlayer p,Kind kind,int slot,State st) {
        LivingEntity t;
        List<LivingEntity> list;
        switch(kind){
            case ASTRA:
                if(slot==0){t=aim(p,30);if(t==null)return false;hit(p,t,5);effect(t,MobEffects.GLOWING,3,0);}
                else if(slot==2){forward(p,2.8,.35);effect(p,MobEffects.INVISIBILITY,3,0);effect(p,MobEffects.SLOW_FALLING,6,0);}
                else if(slot==3){for(LivingEntity e:nearby(p,10))if(e instanceof ServerPlayer other) state(other).suppressed=tick+240;}
                else return false;
                break;
            case FIRE:
                if(slot==0){t=aim(p,24);if(t==null)return false;hit(p,t,9);t.igniteForSeconds(4);}
                else if(slot==1){field(st,kind,slot,15);p.heal(1);}
                else if(slot==3){field(st,kind,slot,10);}
                else return false;
                break;
            case FLUX:
                if(slot==0){t=aim(p,24);if(t==null)return false;hit(p,t,14);}
                else if(slot==1){t=aim(p,15);if(t==null)return false;effect(t,MobEffects.SLOWNESS,4,8);effect(t,MobEffects.JUMP_BOOST,4,128);}
                else if(slot==2){for(LivingEntity e:nearby(p,8)){effect(e,MobEffects.BLINDNESS,6,0);effect(e,MobEffects.NAUSEA,6,0);spark(e);}}
                else if(slot==3){for(LivingEntity e:nearby(p,6)){Vec3 d=e.position().subtract(p.position());Vec3 v=new Vec3(d.x,0,d.z).normalize().scale(2.6);velocity(e,new Vec3(v.x,.45,v.z));}}
                break;
            case LIFE:
                if(slot==0){t=aim(p,15);if(t==null)return false;float before=t.getHealth();hit(p,t,4);p.heal(Math.max(0,before-t.getHealth()));}
                else if(slot==1){effect(p,MobEffects.HEALTH_BOOST,10,0);p.heal(4);for(LivingEntity e:nearby(p,6))effect(e,MobEffects.WEAKNESS,10,0);}
                else if(slot==2){field(st,kind,slot,15);}
                else return false;
                break;
            case PUFF:
                if(slot==0){forward(p,1.6,.1);effect(p,MobEffects.SLOW_FALLING,3,0);t=aim(p,5);if(t!=null)hit(p,t,4);}
                else if(slot==1){t=aim(p,12);if(t==null){for(LivingEntity e:nearby(p,6))velocity(e,new Vec3(0,1.8,0));velocity(p,new Vec3(0,1.8,0));}else{velocity(t,new Vec3(0,2.2,0));hit(p,t,6);}}
                else if(slot==2){for(LivingEntity e:nearby(p,6))velocity(e,new Vec3(0,1.8,0));velocity(p,new Vec3(0,1.8,0));}
                else if(slot==3){velocity(p,new Vec3(0,3.2,0));effect(p,MobEffects.SLOW_FALLING,12,0);for(LivingEntity e:nearby(p,6))velocity(e,new Vec3(0,3.2,0));}
                break;
            case SPEED:
                if(slot==0){t=aim(p,20);if(t==null)return false;hit(p,t,3.5f);effect(t,MobEffects.GLOWING,3,0);}
                else if(slot==1){effect(p,MobEffects.SPEED,45,1);effect(p,MobEffects.HASTE,45,1);field(st,kind,slot,12);}
                else if(slot==2){terminal(p);}
                else return false;
                break;
            case STRENGTH:
                if(slot==0){effect(p,MobEffects.STRENGTH,10,1);}
                else if(slot==1){t=aim(p,15);if(t==null)return false;frailer(t);}
                else if(slot==2){for(LivingEntity e:nearby(p,32))effect(e,MobEffects.GLOWING,60,0);}
                else if(slot==3){t=aim(p,20);if(t==null)return false;t.removeAllEffects();if(t instanceof ServerPlayer other)state(other).suppressed=tick+160;}
                break;
            case WEALTH:
                if(slot==1){effect(p,MobEffects.LUCK,120,3);effect(p,MobEffects.HASTE,120,1);}
                else if(slot==3){
                    for(MobEffectInstance existing:new ArrayList<>(p.getActiveEffects())){
                        if(existing.getEffect().value().isBeneficial()){
                            int amp=Math.min(4,existing.getAmplifier()+1);
                            int duration=Math.min(900,existing.getDuration());
                            if(duration>0)p.addEffect(new MobEffectInstance(existing.getEffect(),duration,amp));
                        }
                    }
                }else return false;
                break;
        }
        return true;
    }
    private static void onTick(MinecraftServer server) {
        tick++;
        for(ServerPlayer p:server.getPlayerList().getPlayers()){
            if(!p.isAlive()||p.isSpectator())continue;
            State st=STATES.get(p.getUUID());
            if(st!=null&&st.suppressed>tick)continue;
            if(st!=null&&st.fieldUntil>tick&&st.fieldNext<=tick){
                Gem g=equipped(p);
                if(g==null||g.kind!=st.fieldKind){st.fieldUntil=0;}
                else{
                    st.fieldNext=tick+20;
                    if(st.fieldKind==Kind.FIRE){
                        if(st.fieldSlot==1){p.heal(1);for(LivingEntity e:nearby(p,5)){hit(p,e,3);e.igniteForSeconds(3);}}
                        else {LivingEntity e=aim(p,20);if(e!=null){hit(p,e,10);e.igniteForSeconds(3);}}
                    }else if(st.fieldKind==Kind.LIFE){
                        p.heal(0.5f);for(LivingEntity e:nearby(p,6))effect(e,MobEffects.SLOWNESS,2,0);
                    }else if(st.fieldKind==Kind.SPEED){
                        for(LivingEntity e:nearby(p,6)){hit(p,e,3);effect(e,MobEffects.SLOWNESS,2,2);}
                    }
                    spark(p);
                }
            }
            if(tick%20!=0)continue;
            Gem g=passiveGem(p);if(g==null)continue;
            switch(g.kind){
                case FIRE -> effect(p,MobEffects.FIRE_RESISTANCE,2,0);
                case SPEED -> effect(p,MobEffects.SPEED,2,g.tier-1);
                case STRENGTH -> effect(p,MobEffects.STRENGTH,2,0);
                case WEALTH -> effect(p,MobEffects.LUCK,2,g.tier-1);
                case PUFF -> effect(p,MobEffects.SLOW_FALLING,2,0);
                case LIFE -> {if(tick%100==0)p.heal(g.tier==1?0.6f:1f);}
                default -> {}
            }
        }
    }
    private static void terminal(LivingEntity target){
        effect(target,MobEffects.SPEED,15,2);effect(target,MobEffects.HASTE,15,1);
    }
    private static void frailer(LivingEntity target){
        effect(target,MobEffects.WEAKNESS,20,0);effect(target,MobEffects.WITHER,40,0);effect(target,MobEffects.SLOWNESS,20,1);
    }
    private static int selftest(CommandSourceStack source){
        for(Kind k:Kind.values())for(int t=1;t<=2;t++){
            Gem g=new Gem(k,t);
            ItemStack item=stack(g);
            if(!g.equals(gem(item)))throw new IllegalStateException("Gem roundtrip failed: "+g);
            CustomModelData model=item.get(DataComponents.CUSTOM_MODEL_DATA);
            if(model==null||model.floats().get(0)!=(t*1000+41+k.ordinal()))
                throw new IllegalStateException("Model mismatch "+g);
        }
        if(source.getServer().getCommands().getDispatcher().getRoot().getChild("bliss")==null)
            throw new IllegalStateException("Commands not registered");
        // A real server-world entity, not added to the world or persisted.
        LivingEntity dummy=EntityTypes.PIG.create(source.getLevel(),EntitySpawnReason.COMMAND);
        if(dummy==null)throw new IllegalStateException("Cannot create test entity");
        terminal(dummy);
        MobEffectInstance speed=dummy.getEffect(MobEffects.SPEED);
        MobEffectInstance haste=dummy.getEffect(MobEffects.HASTE);
        if(speed==null||speed.getAmplifier()!=2||speed.getDuration()!=300||
           haste==null||haste.getAmplifier()!=1||haste.getDuration()!=300)
            throw new IllegalStateException("Terminal Velocity effect test failed");
        frailer(dummy);
        MobEffectInstance wither=dummy.getEffect(MobEffects.WITHER);
        if(wither==null||wither.getDuration()!=800||!dummy.hasEffect(MobEffects.WEAKNESS)||!dummy.hasEffect(MobEffects.SLOWNESS))
            throw new IllegalStateException("Frailer effect test failed");
        source.sendSuccess(() -> Component.literal("BLISS_SELFTEST_OK: 16 item roundtrips, model IDs, commands, Terminal Velocity and Frailer effects"),false);
        LOG.info("BLISS_SELFTEST_OK");
        return 1;
    }
}
