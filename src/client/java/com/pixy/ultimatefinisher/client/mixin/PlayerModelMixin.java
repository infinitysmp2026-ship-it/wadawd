package com.pixy.ultimatefinisher.client.mixin;

import com.pixy.ultimatefinisher.client.animation.FinisherAnimationController;
import com.pixy.ultimatefinisher.client.animation.FinisherPose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies the finisher pose on top of vanilla animation, per entity id.
 * Targets the 1.21.11 render-state API. If this fails to apply, re-check the method descriptor
 * and that AvatarRenderState exposes the entity id (see README "Verify first").
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void uf$applyFinisherPose(AvatarRenderState state, CallbackInfo ci) {
        float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        FinisherPose pose = FinisherAnimationController.poseFor(state.id, pt);
        if (pose == null || pose.weight <= 0f) return;
        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        apply(m.head, pose, FinisherPose.HEAD);
        apply(m.body, pose, FinisherPose.BODY);
        apply(m.leftArm, pose, FinisherPose.LARM);
        apply(m.rightArm, pose, FinisherPose.RARM);
        apply(m.leftLeg, pose, FinisherPose.LLEG);
        apply(m.rightLeg, pose, FinisherPose.RLEG);
    }

    private static void apply(ModelPart part, FinisherPose pose, int i) {
        part.xRot = Mth.lerp(pose.weight, part.xRot, pose.r[i][0]);
        part.yRot = Mth.lerp(pose.weight, part.yRot, pose.r[i][1]);
        part.zRot = Mth.lerp(pose.weight, part.zRot, pose.r[i][2]);
    }
}
