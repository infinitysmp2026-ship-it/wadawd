package com.pixy.ultimatefinisher.client.animation;

import com.pixy.ultimatefinisher.entities.FinisherRemainsEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Intentionally draws nothing: the remains visual is particles emitted from FinisherRemainsEntity#tick on the client. */
public class FinisherRemainsRenderer extends EntityRenderer<FinisherRemainsEntity, EntityRenderState> {
    public FinisherRemainsRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public EntityRenderState createRenderState() { return new EntityRenderState(); }
}
