package lost.mixin;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MinecraftClient.class)
public interface ClientAccessor {
    @Accessor("itemUseCooldown") int lost$getUseCooldown();
    @Accessor("itemUseCooldown") void lost$setUseCooldown(int ticks);
    @Accessor("attackCooldown") void lost$setAttackCooldown(int ticks);
}
