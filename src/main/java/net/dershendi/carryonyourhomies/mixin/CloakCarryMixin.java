package net.dershendi.carryonyourhomies.mixin;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;

@Mixin(PlayerModel.class)
public class CloakCarryMixin {

    @Inject(at = @At("RETURN"), method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V")
    private void onPlayerSetupAnim(LivingEntity living, float f1, float f2, float f3, float f4, float f5, CallbackInfo ci) {
        if (!(living instanceof Player)) return;

        Entity vehicle = living.getVehicle();
        if (!(vehicle instanceof Player carrier)) return;

        CarryOnData data = CarryOnDataManager.getCarryData(carrier);
        if (!data.isCarrying(CarryOnData.CarryType.PLAYER)) return;

        PlayerModel<?> pm = (PlayerModel<?>) (Object) this;
        if (!(pm instanceof PlayerModelAccessor acc)) return;

        ModelPart body = pm.body;
        ModelPart cloak = acc.getCloak();

        // Copy body's carry-pose transform so rotation matches
        cloak.copyFrom(body);

        // Offset the cloak to sit on the back of the torso.
        // Body local +Z = back face. We rotate (0, 0, +2) through the control
        // rotation to get the world-space back-offset vector, then apply it.
        float ctrlRX = -75.0f;
        float ctrlRY =  90.0f;

        float[] Rc = mat3Mul(
            makeRy((float) Math.toRadians(ctrlRY)),
            makeRx((float) Math.toRadians(ctrlRX))
        );

        // +2 units behind (body local +Z), +0.5 up (body local -Y in MC)
        float[] offset = rotateVec(Rc, 0f, 0.5f, 2.0f);
        cloak.x = body.x + offset[0];
        cloak.y = body.y + offset[1];
        cloak.z = body.z + offset[2];
    }

    private static float[] makeRx(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        return new float[]{ 1,0,0, 0,c,-s, 0,s,c };
    }

    private static float[] makeRy(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        return new float[]{ c,0,s, 0,1,0, -s,0,c };
    }

    private static float[] mat3Mul(float[] A, float[] B) {
        float[] R = new float[9];
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                for (int k = 0; k < 3; k++)
                    R[i*3+j] += A[i*3+k] * B[k*3+j];
        return R;
    }

    private static float[] rotateVec(float[] R, float x, float y, float z) {
        return new float[]{
            R[0]*x + R[1]*y + R[2]*z,
            R[3]*x + R[4]*y + R[5]*z,
            R[6]*x + R[7]*y + R[8]*z
        };
    }
}
