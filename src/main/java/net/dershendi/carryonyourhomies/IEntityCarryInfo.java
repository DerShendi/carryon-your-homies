package net.dershendi.carryonyourhomies;

/**
 * Exposes the @Unique fields injected into Entity by CarriedEntityTurnMixin,
 * so the carrier can read the passenger's saved desired yRot.
 * Must live outside the mixin package to be referenceable at runtime.
 */
public interface IEntityCarryInfo {
    float   coy$getDesiredYRot();
    void    coy$setDesiredYRot(float yRot);
    boolean coy$hasDesiredYRot();
    void    coy$setHasDesiredYRot(boolean v);
}
