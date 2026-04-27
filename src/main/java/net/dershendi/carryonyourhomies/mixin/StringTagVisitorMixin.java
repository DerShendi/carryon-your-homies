package net.dershendi.carryonyourhomies.mixin;

import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Mixin(net.minecraft.nbt.StringTagVisitor.class)
public class StringTagVisitorMixin {

    @Redirect(
        method = "visitCompound(Lnet/minecraft/nbt/CompoundTag;)V",
        at = @At(value = "INVOKE", target = "Ljava/util/Collections;sort(Ljava/util/List;)V")
    )
    private void coy$sortNullSafe(List<String> list) {
        list.removeIf(Objects::isNull);
        Collections.sort(list);
    }
}
