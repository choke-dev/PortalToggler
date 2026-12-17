package dev.choke.portalToggler.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.choke.portalToggler.fabric.PortalHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.portal.PortalShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

/** Nether portal creation: fire placed in a frame looks for a portal shape to fill. */
@Mixin(BaseFireBlock.class)
public abstract class BaseFireBlockMixin {
    @WrapOperation(method = "onPlace", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/portal/PortalShape;findEmptyPortalShape(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction$Axis;)Ljava/util/Optional;"))
    private Optional<PortalShape> portaltoggler$checkPortalCreation(LevelAccessor level, BlockPos pos, Direction.Axis axis,
                                                                    Operation<Optional<PortalShape>> original) {
        Optional<PortalShape> shape = original.call(level, pos, axis);
        if (shape.isPresent() && level instanceof ServerLevel && !PortalHooks.allowNetherPortalCreation()) {
            return Optional.empty(); // no portal forms; the fire stays, as on Paper
        }
        return shape;
    }
}
