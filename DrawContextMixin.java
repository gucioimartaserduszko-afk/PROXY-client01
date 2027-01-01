package dev.proxyclient.mixin;

import dev.proxyclient.ProxyClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(DrawContext.class)
public class DrawContextMixin {
    // tylko wyglad na Twoim ekranie, serwer nic o tym nie wie
    @ModifyVariable(method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I",
            at = @At("HEAD"), argsOnly = true)
    private Text proxy$sidebar(Text text) {
        return ProxyClient.fakeLine(text);
    }
}
