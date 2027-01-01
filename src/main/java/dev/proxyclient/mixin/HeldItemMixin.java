package dev.proxyclient.mixin;

import dev.proxyclient.ProxyClient;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void proxy$move(net.minecraft.client.network.AbstractClientPlayerEntity player, float tickDelta, float pitch,
            net.minecraft.util.Hand hand, float swing, net.minecraft.item.ItemStack item, float equip,
            MatrixStack matrices, net.minecraft.client.render.VertexConsumerProvider vertices, int light, CallbackInfo ci) {
        matrices.push();
        float side = hand == net.minecraft.util.Hand.MAIN_HAND ? 1 : -1;
        matrices.translate(ProxyClient.vm[0] * side, ProxyClient.vm[1], ProxyClient.vm[2]);
        matrices.scale(ProxyClient.vm[3], ProxyClient.vm[3], ProxyClient.vm[3]);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void proxy$restore(net.minecraft.client.network.AbstractClientPlayerEntity player, float tickDelta, float pitch,
            net.minecraft.util.Hand hand, float swing, net.minecraft.item.ItemStack item, float equip,
            MatrixStack matrices, net.minecraft.client.render.VertexConsumerProvider vertices, int light, CallbackInfo ci) {
        matrices.pop();
    }
}
