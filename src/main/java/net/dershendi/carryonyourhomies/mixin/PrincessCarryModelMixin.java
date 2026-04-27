package net.dershendi.carryonyourhomies.mixin;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;


@Mixin(HumanoidModel.class)
public class PrincessCarryModelMixin {

    @Shadow public ModelPart head;
    @Shadow public ModelPart body;
    @Shadow public ModelPart rightArm;
    @Shadow public ModelPart leftArm;
    @Shadow public ModelPart rightLeg;
    @Shadow public ModelPart leftLeg;

    private static final float CTRL_X  = 3.0f;
    private static final float CTRL_Y  = 10.0f;
    private static final float CTRL_Z  = 1.5f;
    private static final float CTRL_RX = -75.0f;
    private static final float CTRL_RY =  90.0f;

    private static final float GLOBAL_OFFSET_Y = 2.0f;

    private static final float[] PIVOT_HEAD      = {  0.0f,  0.0f, 0.0f };
    private static final float[] PIVOT_BODY      = {  0.0f,  0.0f, 0.0f };
    private static final float[] PIVOT_RIGHT_ARM = {  5.0f,  2.0f, 0.0f };
    private static final float[] PIVOT_LEFT_ARM  = { -5.0f,  2.0f, 0.0f };
    private static final float[] PIVOT_RIGHT_LEG = {  1.9f, 12.0f, 0.0f };
    private static final float[] PIVOT_LEFT_LEG  = { -1.9f, 12.0f, 0.0f };

    private static final float CLOAK_EXTRA_Y = -5.0f;

    @Inject(at = @At("HEAD"), method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V")
    private void onSetupAnimResetBonePositions(LivingEntity living, float f1, float f2, float f3, float f4, float f5, CallbackInfo ci) {
        if (!(living instanceof Player)) return;
        head.z     = 0.0F;
        body.z     = 0.0F;
        head.x     = 0.0F;
        body.x     = 0.0F;
        rightLeg.x = -1.9F;
        leftLeg.x  =  1.9F;
        // Reset cloak so vanilla can position it correctly when not carried
        if ((Object) this instanceof PlayerModel<?> pm && pm instanceof PlayerModelAccessor acc) {
            ModelPart cloak = acc.getCloak();
            cloak.x = 0.0F;
            cloak.xRot = 0.0F;
            cloak.yRot = 0.0F;
            cloak.zRot = 0.0F;
        }
    }

    @Inject(at = @At("RETURN"), method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V")
    private void onSetupAnim(LivingEntity living, float f1, float f2, float f3, float f4, float f5, CallbackInfo ci) {

        Minecraft mc = Minecraft.getInstance();

        Entity vehicle = living.getVehicle();
        if (vehicle instanceof Player carrier) {
            CarryOnData data = CarryOnDataManager.getCarryData(carrier);
            if (living instanceof Player && data.isCarrying(CarryOnData.CarryType.PLAYER)) {
                if (mc.player == living && mc.options.getCameraType() == CameraType.FIRST_PERSON) return;
                applyPrincessCarryPose();
                return;
            }
        }
    }


    private void applyPrincessCarryPose() {
        double t          = (System.currentTimeMillis() % 1000L) / 1000.0;
        float animFactor  = (float) ((1.0 - Math.cos(2 * Math.PI * t)) / 2.0);
        float animSin     = (float) Math.sin(2 * Math.PI * t);

        float[] Rc = mat3Mul(makeRy((float) Math.toRadians(CTRL_RY)), makeRx((float) Math.toRadians(CTRL_RX)));

        applyBone(body,     PIVOT_BODY,      deg(0, 0, 0), Rc);
        applyBone(rightArm, PIVOT_RIGHT_ARM, deg(70 + 0.5f * animFactor, -0, -0), Rc);
        applyBone(leftArm,  PIVOT_LEFT_ARM,  deg(-150, 30, -80), Rc);
        applyBone(rightLeg, PIVOT_RIGHT_LEG, deg(-40.0f + (-25.0f * animSin), 0, 2.0f), Rc);
        applyBone(leftLeg,  PIVOT_LEFT_LEG,  deg(-40.0f + 25.0f * animSin, 0, -2.0f), Rc);
        applyPivotOnly(head, PIVOT_HEAD, Rc);

        if ((Object) this instanceof PlayerModel<?> pm) {
            pm.jacket.copyFrom(body);
            pm.hat.copyFrom(head);
            pm.leftSleeve.copyFrom(leftArm);
            pm.rightSleeve.copyFrom(rightArm);
            pm.leftPants.copyFrom(leftLeg);
            pm.rightPants.copyFrom(rightLeg);
            if (pm instanceof PlayerModelAccessor acc) {
                // Cloak is handled by CloakCarryMixin which fires after PlayerModel.setupAnim
                // overwrites cloak.y / cloak.z — do not set it here.
            }
        }
    }

    /** Rotate bone pivot through the control group and set world rotation. */
    private void applyBone(ModelPart bone, float[] pivot, float[] localRad, float[] Rc) {
        float[] rel = rotateVec(Rc,
                pivot[0] - CTRL_X,
                pivot[1] - CTRL_Y,
                pivot[2] - CTRL_Z);
        bone.x = CTRL_X + rel[0];
        bone.y = CTRL_Y + rel[1] + GLOBAL_OFFSET_Y;
        bone.z = CTRL_Z + rel[2];

        float[] Rb    = mat3Mul(makeRz(localRad[2]), mat3Mul(makeRy(localRad[1]), makeRx(localRad[0])));
        float[] euler = decomposeZYX(mat3Mul(Rc, Rb));
        bone.xRot = euler[0];
        bone.yRot = euler[1];
        bone.zRot = euler[2];
    }

    /** Rotate bone pivot only; leave rotation to vanilla (head look). */
    private void applyPivotOnly(ModelPart bone, float[] pivot, float[] Rc) {
        float[] rel = rotateVec(Rc,
                pivot[0] - CTRL_X,
                pivot[1] - CTRL_Y,
                pivot[2] - CTRL_Z);
        bone.x = CTRL_X + rel[0];
        bone.y = CTRL_Y + rel[1] + GLOBAL_OFFSET_Y;
        bone.z = CTRL_Z + rel[2];
    }

    private static float[] deg(float x, float y, float z) {
        return new float[]{
            (float) Math.toRadians(x),
            (float) Math.toRadians(y),
            (float) Math.toRadians(z)
        };
    }

    private static float[] makeRx(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        return new float[]{ 1,0,0, 0,c,-s, 0,s,c };
    }

    private static float[] makeRy(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        return new float[]{ c,0,s, 0,1,0, -s,0,c };
    }

    private static float[] makeRz(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        return new float[]{ c,-s,0, s,c,0, 0,0,1 };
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

    private static float[] decomposeZYX(float[] R) {
        float sinY = -R[6];
        float y = (float) Math.asin(Math.max(-1.0f, Math.min(1.0f, sinY)));
        float x, z;
        if (Math.abs(Math.cos(y)) > 1e-6f) {
            x = (float) Math.atan2(R[7], R[8]);
            z = (float) Math.atan2(R[3], R[0]);
        } else {
            x = (float) Math.atan2(-R[5], R[4]);
            z = 0.0f;
        }
        return new float[]{ x, y, z };
    }
}
