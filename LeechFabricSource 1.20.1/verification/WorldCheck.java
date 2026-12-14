package validation;
import com.mojang.authlib.GameProfile;
import com.yuheng.leech.handler.*;
import com.yuheng.leech.item.LeechSwordItem;
import com.yuheng.leech.reach.LeechReach;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.entity.attribute.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.EntityType;
import net.minecraft.test.*;
import net.minecraft.block.Blocks;
import net.minecraft.util.Hand;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.world.ServerWorld;
import java.util.UUID;

public final class WorldCheck implements FabricGameTest {
    private static final class Player extends FakePlayer {
        Player(ServerWorld world, UUID id) {super(world,new GameProfile(id,"Tester"));}
        @Override public boolean isInvulnerableTo(DamageSource s) {return false;}
    }
    private static void eq(double actual, double expected) {
        if (!(Math.abs(actual-expected)<.0001)) throw new AssertionError(actual+" expected "+expected);
    }
    @GameTest(templateName=EMPTY_STRUCTURE, tickLimit=150)
    public void leech(TestContext ctx) {
        var world=ctx.getWorld();
        var id=UUID.randomUUID();
        var p=new Player(world,id);
        var a=p.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        a.setBaseValue(15);p.setHealth(9);
        var sword=LeechSwordItem.createDefaultStack();
        p.getInventory().setStack(20,sword.copy());
        LeechInventoryHealthHandler.updatePlayer(p);eq(p.getMaxHealth(),40);eq(p.getHealth(),9);
        p.setAbsorptionAmount(8);eq(p.getMaxHealth(),40);p.setAbsorptionAmount(0);
        p.setStackInHand(Hand.MAIN_HAND,sword);
        LeechInventoryHealthHandler.updatePlayer(p);eq(p.getMaxHealth(),40);
        eq(LeechReach.extend(p,4.75),5.75);
        eq(LeechReach.extendSquared(p,25),36);
        a.setBaseValue(30);eq(p.getMaxHealth(),60);
        p.addStatusEffect(new StatusEffectInstance(StatusEffects.HEALTH_BOOST,200,1));eq(p.getMaxHealth(),76);
        p.removeStatusEffect(StatusEffects.HEALTH_BOOST);eq(p.getMaxHealth(),60);
        p.setHealth(52);var n=new NbtCompound();p.writeCustomDataToNbt(n);
        var load=new Player(world,id);load.readCustomDataFromNbt(n);eq(load.getMaxHealth(),60);eq(load.getHealth(),52);
        p.getInventory().clear();LeechInventoryHealthHandler.updatePlayer(p);eq(p.getMaxHealth(),30);eq(p.getHealth(),30);
        for(int i=0;i<20;i++) {
            p.setStackInHand(Hand.MAIN_HAND,sword);LeechInventoryHealthHandler.updatePlayer(p);
            eq(p.getHealth(),30);eq(p.getMaxHealth(),60);
            p.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);LeechInventoryHealthHandler.updatePlayer(p);eq(p.getMaxHealth(),30);
        }
        p.setStackInHand(Hand.MAIN_HAND,sword);
        p.fallDistance=10;
        for(var e:new StatusEffect[]{StatusEffects.SLOWNESS,StatusEffects.NAUSEA,StatusEffects.DARKNESS,StatusEffects.BLINDNESS,StatusEffects.SLOW_FALLING,StatusEffects.MINING_FATIGUE,StatusEffects.UNLUCK,StatusEffects.WEAKNESS,StatusEffects.LEVITATION}) p.addStatusEffect(new StatusEffectInstance(e,120));
        sword.use(world,p,Hand.MAIN_HAND);eq(p.getHealth(),31.5);eq(p.getStatusEffects().size(),0);eq(p.fallDistance,0);
        eq(p.isBlocking()?1:0,0);
        eq(Blocks.COBWEB.getDefaultState().calcBlockBreakingDelta(p,world,BlockPos.ORIGIN),.5);
        eq(sword.getMiningSpeedMultiplier(Blocks.STONE.getDefaultState()),8);
        var mob=EntityType.ZOMBIE.create(world);
        mob.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(400);
        mob.setHealth(400);mob.timeUntilRegen=20;
        sword.getItem().postHit(sword,mob,p);
        eq(mob.getHealth(),390);eq(mob.timeUntilRegen,20);
        eq(mob.getStatusEffect(StatusEffects.SLOWNESS).getAmplifier(),1);
        eq(mob.getStatusEffect(StatusEffects.SLOWNESS).getDuration(),120);
        LeechPlayer.applyAirJump(p);eq(p.getVelocity().y,.3337786666666667);
        p.damage(p.getDamageSources().genericKill(),10);eq(p.getHealth(),28);
        p.kill();eq(p.getHealth(),60);eq(LeechReviveHandler.isProtected(p)?1:0,1);
        p.kill();p.damage(p.getDamageSources().outOfWorld(),99);eq(p.getHealth(),60);
        System.out.println("V26 WORLD PASS");
        ctx.complete();
    }
}
