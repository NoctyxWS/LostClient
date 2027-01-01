package lost.mixin;
import lost.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;

@Mixin(KeyboardInput.class)
public class InputMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void lost$freeze(CallbackInfo ci) {
        if (Features.freecam) { playerInput = PlayerInput.DEFAULT; movementVector = Vec2f.ZERO; }
    }
}
