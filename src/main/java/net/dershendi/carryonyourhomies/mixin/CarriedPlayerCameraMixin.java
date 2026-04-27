package net.dershendi.carryonyourhomies.mixin;

import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;

@Mixin(Camera.class)
public class CarriedPlayerCameraMixin {

    @Shadow private Vec3 position;
    @Shadow protected void setPosition(double x, double y, double z) {}

    private static final float HEAD_CTRL_PX         = 0.0f;
    private static final float HEAD_CTRL_PY         = 12.0f;  // CTRL_PY
    private static final float HEAD_CTRL_PZ         = 0.0f;
    private static final float HEAD_GLOBAL_X        = (float) Math.toRadians(-90.0);
    private static final float HEAD_GLOBAL_Y        = (float) Math.toRadians(85.0);
    private static final float HEAD_GLOBAL_OFFSET_Y = 4.0f;
    private static final float PLAYER_SCALE         = 0.9375f;
    private static final float MODEL_ROOT_Y         = 1.501f;  
    
    @Inject(at = @At("RETURN"), method = "setup(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V")
    private void onSetup(BlockGetter level, Entity entity, boolean detached, boolean mirrorMode, float partialTick, CallbackInfo ci) {
        if (!(entity instanceof Player player)) return;
        Entity vehicle = player.getVehicle();
        if (!(vehicle instanceof Player carrier)) return;
        CarryOnData data = CarryOnDataManager.getCarryData(carrier);
        if (!data.isCarrying(CarryOnData.CarryType.PLAYER)) return;

        
        float[] Rc  = mat3Mul(makeRy(HEAD_GLOBAL_Y), makeRx(HEAD_GLOBAL_X));
        float[] rel = rotateVec(Rc, 0f - HEAD_CTRL_PX, 0f - HEAD_CTRL_PY, 0f - HEAD_CTRL_PZ);
        float headX = HEAD_CTRL_PX + rel[0];
        float headY = HEAD_CTRL_PY + rel[1] + HEAD_GLOBAL_OFFSET_Y;
        float headZ = HEAD_CTRL_PZ + rel[2];

        
        float lx = -headX / 16.0f * PLAYER_SCALE;
        float ly = -headY / 16.0f * PLAYER_SCALE + MODEL_ROOT_Y;
        float lz =  headZ / 16.0f * PLAYER_SCALE;

        
        float bodyYaw = Mth.rotLerp(partialTick, carrier.yBodyRotO, carrier.yBodyRot);
        float angle   = (float) Math.toRadians(180.0 - bodyYaw);
        float cosA    = Mth.cos(angle);
        float sinA    = Mth.sin(angle);
        double wx = lx * cosA + lz * sinA;
        double wy = ly;
        double wz = -lx * sinA + lz * cosA;

        Vec3 entityPos  = entity.position();
        Vec3 vanillaEye = new Vec3(entityPos.x, entity.getEyeY(), entityPos.z);
        Vec3 headWorld  = entityPos.add(wx, wy, wz);
        Vec3 delta      = headWorld.subtract(vanillaEye);

        
        Vec3 newPos = this.position.add(delta);
        setPosition(newPos.x, newPos.y, newPos.z);
    }
    

    private static float[] makeRx(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        return new float[]{ 1, 0, 0,  0, c, -s,  0, s, c };
    }

    private static float[] makeRy(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        return new float[]{ c, 0, s,  0, 1, 0,  -s, 0, c };
    }

    private static float[] mat3Mul(float[] A, float[] B) {
        float[] R = new float[9];
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++)
                for (int k = 0; k < 3; k++)
                    R[i * 3 + j] += A[i * 3 + k] * B[k * 3 + j];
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
