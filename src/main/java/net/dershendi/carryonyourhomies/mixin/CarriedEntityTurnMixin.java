package net.dershendi.carryonyourhomies.mixin;

import net.dershendi.carryonyourhomies.IEntityCarryInfo;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;

/**
 * Overrides CarryOn's yRot clamp on carried players.
 *
 * CarryOn's EntityMixin (priority 1000) injects into onPassengerTurned at HEAD
 * and calls clampRotation(), which locks the passenger to ±90° of the carrier.
 *
 * Strategy:
 *  1. In Entity.turn() RETURN (passenger side, priority 2000): compute our
 *     ±270°-clamped yRot and store it in coy$desiredYRot on the passenger entity.
 *  2. In Entity.onPassengerTurned() HEAD (carrier side, priority 2000): this fires
 *     AFTER CarryOn's HEAD (priority 1000) because higher numeric priority = runs
 *     later for the same @At point. At this point CarryOn has already clamped the
 *     passenger's yRot. We restore it from coy$desiredYRot saved in step 1.
 */
@Mixin(value = Entity.class, priority = 2000)
public abstract class CarriedEntityTurnMixin implements IEntityCarryInfo {

    @Shadow public float yRot;

    // Per-entity fields (on every Entity instance via mixin injection)
    @Unique private float   coy$desiredYRot   = 0.0f;
    @Unique private boolean coy$savedThisTick = false;

    // ── IEntityCarryInfo implementation ─────────────────────────────────────────
    @Override public float   coy$getDesiredYRot()          { return coy$desiredYRot; }
    @Override public void    coy$setDesiredYRot(float v)   { coy$desiredYRot = v; }
    @Override public boolean coy$hasDesiredYRot()          { return coy$savedThisTick; }
    @Override public void    coy$setHasDesiredYRot(boolean v) { coy$savedThisTick = v; }

    // ── PASSENGER side: Entity.turn ──────────────────────────────────────────────
    // Entity.turn runs every tick from GameRenderer when the client moves the mouse.
    // It adds delta to yRot before positionRider / onPassengerTurned runs.

    @Inject(at = @At("RETURN"), method = "turn(DD)V")
    private void onTurnReturn(double deltaYRot, double deltaXRot, CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        if (!(self instanceof Player player)) { coy$savedThisTick = false; return; }
        Entity vehicle = player.getVehicle();
        if (!(vehicle instanceof Player carrier)) { coy$savedThisTick = false; return; }
        CarryOnData data = CarryOnDataManager.getCarryData(carrier);
        if (!data.isCarrying(CarryOnData.CarryType.PLAYER)) { coy$savedThisTick = false; return; }

        // Clamp to ±270° relative to carrier, then store for later restoration.
        float carrierYRot = carrier.getYRot();
        float relY = this.yRot - carrierYRot;
        while (relY >  180.0f) relY -= 360.0f;
        while (relY < -180.0f) relY += 360.0f;
        float clamped = carrierYRot + Mth.clamp(relY, -270.0f, 270.0f);
        this.yRot      = clamped;
        coy$desiredYRot   = clamped;
        coy$savedThisTick = true;
    }

    // ── CARRIER side: Entity.onPassengerTurned ───────────────────────────────────
    // Priority 2000 HEAD fires AFTER CarryOn's priority-1000 HEAD (clampRotation).
    // At this point CarryOn has already narrowed the passenger's yRot; we restore
    // it to the desired value saved during turn().

    @Inject(at = @At("HEAD"), method = "onPassengerTurned(Lnet/minecraft/world/entity/Entity;)V")
    private void onPassengerTurnedHead(Entity pEntity, CallbackInfo ci) {
        Entity self = (Entity)(Object)this;
        if (!(self instanceof Player carrier)) return;
        if (!(pEntity instanceof Player passenger)) return;
        CarryOnData data = CarryOnDataManager.getCarryData(carrier);
        if (!data.isCarrying(CarryOnData.CarryType.PLAYER)) return;

        // Restore the yRot that we saved during turn() on the passenger entity.
        IEntityCarryInfo info = (IEntityCarryInfo) passenger;
        if (!info.coy$hasDesiredYRot()) return;
        float desired = info.coy$getDesiredYRot();
        passenger.setYRot(desired);
    }
}
