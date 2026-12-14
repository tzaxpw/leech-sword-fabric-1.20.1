package com.yuheng.leech.handler;
import com.yuheng.leech.core.LeechRules;
import com.yuheng.leech.storage.*;
import java.util.UUID;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import net.minecraft.*;
import net.minecraft.item.*;
import net.minecraft.entity.attribute.*;
import net.minecraft.nbt.*;
import static net.minecraft.entity.attribute.EntityAttributeModifier.Operation.*;

public final class Probe implements PreLaunchEntrypoint {
    static int checks;
    static void eq(double a, double b) {
        if (Math.abs(a-b)>1e-5 || !Double.isFinite(a)) throw new AssertionError(a + " != " + b);
        checks++;
    }
    static EntityAttributeModifier ext(double n, EntityAttributeModifier.Operation op) {
        return new EntityAttributeModifier(UUID.randomUUID(),"foreign",n,op);
    }
    public void onPreLaunch() {
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        try {
            for (String name: System.getProperty("testClasses").split(",")) Class.forName(name,false,getClass().getClassLoader());
        } catch(Exception e) {throw new AssertionError(e);}
        int[] dirty = {0};
        var a = new EntityAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH, ignored -> dirty[0]++);
        for(double n:new double[]{10,15,20,30,50,100,200,900,0,-20,19.99,20.5}) {
            a.setBaseValue(n);
            LeechInventoryHealthHandler.sync(a,true);
            eq(a.getValue(),Math.min(1024,Math.max(n*2,40)));
            int before = dirty[0];
            for(int i=0;i<100;i++) LeechInventoryHealthHandler.sync(a,true);
            eq(dirty[0],before);
            eq(a.getModifiers().size(),1);
            eq(a.toNbt().getList("Modifiers",10).size(),0);
            LeechInventoryHealthHandler.sync(a,false);
            eq(a.getValue(),Math.min(1024,Math.max(1,n)));
        }
        a.setBaseValue(10);
        var old = new EntityAttributeModifier(UUID.fromString("8f6c8c4a-0b7d-4e6b-9f11-9a6d2c4e1f77"),"old",20,ADDITION);
        a.addPersistentModifier(old);
        LeechInventoryHealthHandler.sync(a,true);
        eq(a.getValue(),40);eq(a.toNbt().getList("Modifiers",10).size(),0);
        var add=ext(14,ADDITION);var base=ext(.5,MULTIPLY_BASE);var total=ext(.25,MULTIPLY_TOTAL);
        a.addTemporaryModifier(add);eq(a.getValue(),48);
        a.addPersistentModifier(base);eq(a.getValue(),72);
        a.addTemporaryModifier(total);eq(a.getValue(),90);
        var zero=ext(-1,MULTIPLY_TOTAL);a.addTemporaryModifier(zero);eq(a.getValue(),40);
        a.removeModifier(zero);eq(a.getValue(),90);
        a.removeModifier(add);eq(a.getValue(),40);
        LeechInventoryHealthHandler.sync(a,false);eq(a.getValue(),18.75);eq(a.getModifiers().size(),2);
        for(double[] v:new double[][]{{20,40,6},{80,100,12},{20,400,10},{40,1024,25.6},{40,240,6},{23.5,260,6.5}})
            eq(LeechRules.trueDamage(v[0],v[1]),v[2]);
        eq(LeechRules.healing(15),1);eq(LeechRules.healing(40),1);eq(LeechRules.healing(100),2.5);
        var id=UUID.randomUUID();var id2=UUID.randomUUID();
        var n=new NbtCompound();var cds=new NbtCompound();cds.putInt(id.toString(),5900);cds.putInt(id2.toString(),2210);n.put("ReviveCooldowns",cds);
        var players=new NbtCompound();var inv=new NbtCompound();var stacks=new NbtList();
        var slot=new ItemStack(Items.DIAMOND,37).writeNbt(new NbtCompound());slot.putByte("Slot",(byte)53);stacks.add(slot);inv.put("Items",stacks);
        players.put(id.toString(),inv);n.put("Players",players);
        var state=LeechStorageState.fromNbt(n);
        eq(state.getReviveCooldownTicks(id),3600);eq(state.getReviveCooldownTicks(id2),2210);
        eq(state.getInventory(id).get(53).getCount(),37);
        for(int i=0;i<3600;i++)state.tickReviveCooldown(id);
        var again=LeechStorageState.fromNbt(state.writeNbt(new NbtCompound()));
        eq(again.getInventory(id).size(),54);eq(again.getInventory(id).get(53).getCount(),37);
        eq(again.getReviveCooldownTicks(id),0);eq(again.getReviveCooldownTicks(id2),2210);
        System.out.println("PROBE PASS "+checks);
        System.exit(0);
    }
}
