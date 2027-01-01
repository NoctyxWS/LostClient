package lost;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

// Auto Mine, TriggerBot, Shield Breaker e Lunge Swap
public class Combat {
    private static int shieldBack = -1, shieldSlot = -1, shieldHit, shieldReturn, shieldCooldown;
    private static int lungeBack = -1, lungeWait, lungeCooldown, ready, blockDelay, mineTicks;
    private static boolean attackWas, mining, walking;
    private static BlockPos lastBlock;

    private static int opt(int id, int k) { return LostClient.cfg.v(id, k); }
    private static boolean server(MinecraftClient mc, int id, int k) { return mc.isInSingleplayer() || opt(id, k) == 1; }
    private static String itemId(ItemStack s) { return Registries.ITEM.getId(s.getItem()).getPath(); }
    private static boolean legit(int id, int k) { return opt(id, k) == 1; }

    private static void stop(MinecraftClient mc, int id, String why) {
        LostClient.cfg.on[id] = false;
        LostClient.cfg.save();
        mc.player.sendMessage(Text.literal(Config.NAMES[id] + " desligado: " + why), true);
    }

    static void autoMine(MinecraftClient mc) {
        Config c = LostClient.cfg;
        boolean mine = false, walk = false;
        if (!c.on[Config.AUTOMINE]) mineTicks = 0;
        else if (!Features.freecam && mc.currentScreen == null) {
            int limit = new int[]{0, 5, 15, 30, 60}[opt(Config.AUTOMINE, 4) % 5] * 1200;
            if (limit > 0 && ++mineTicks >= limit) { mineTicks = 0; stop(mc, Config.AUTOMINE, "tempo acabou"); }
            else if (opt(Config.AUTOMINE, 6) == 1 && mc.player.getInventory().getEmptySlot() < 0) stop(mc, Config.AUTOMINE, "inventário cheio");
            else {
                walk = opt(Config.AUTOMINE, 5) == 1;
                if (mc.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) mine = mineBlock(mc, hit.getBlockPos());
            }
        }
        if (mine) mc.options.attackKey.setPressed(true);
        else if (mining) mc.options.attackKey.setPressed(false);
        mining = mine;
        if (walk) mc.options.forwardKey.setPressed(true);
        else if (walking) mc.options.forwardKey.setPressed(false);
        walking = walk;
    }

    private static boolean mineBlock(MinecraftClient mc, BlockPos pos) {
        var state = mc.world.getBlockState(pos);
        if (state.isAir()) return false;
        if (opt(Config.AUTOMINE, 3) == 1) {
            String id = Registries.BLOCK.getId(state.getBlock()).getPath();
            if (!id.endsWith("_ore") && !id.equals("ancient_debris")) return false;
        }
        if (opt(Config.AUTOMINE, 3) == 2 && !LostClient.cfg.blocks.contains(Registries.BLOCK.getId(state.getBlock()).toString())) return false;
        if (!pos.equals(lastBlock)) {
            lastBlock = pos.toImmutable();
            int baseDelay = new int[]{0, 2, 5, 10, 20}[opt(Config.AUTOMINE, 2) % 5];
            blockDelay = legit(Config.AUTOMINE, 8) ? baseDelay + mc.player.getRandom().nextInt(3) : baseDelay;
        }
        if (blockDelay > 0) { blockDelay--; return false; }
        var inv = mc.player.getInventory();
        int mode = opt(Config.AUTOMINE, 0);
        if (mode < 4) {
            int best = -1;
            float speed = 1f;
            for (int i = 0; i < 9; i++) {
                ItemStack s = inv.getStack(i);
                if (mode == 0 ? s.getMiningSpeedMultiplier(state) > speed
                        : best < 0 && s.isIn(mode == 1 ? ItemTags.PICKAXES : mode == 2 ? ItemTags.AXES : ItemTags.SHOVELS)) {
                    best = i;
                    speed = s.getMiningSpeedMultiplier(state);
                }
            }
            if (best >= 0) inv.setSelectedSlot(best);
        }
        ItemStack held = mc.player.getMainHandStack();
        if (mode >= 1 && mode <= 3 && !held.isIn(mode == 1 ? ItemTags.PICKAXES : mode == 2 ? ItemTags.AXES : ItemTags.SHOVELS)) {
            mc.player.sendMessage(Text.literal("Auto Mine parado: sem " + new String[]{"picareta", "machado", "pá"}[mode - 1] + " na barra"), true);
            return false;
        }
        int min = new int[]{10, 30, 50, 100}[opt(Config.AUTOMINE, 7) % 4];
        return !(opt(Config.AUTOMINE, 1) == 0 && held.isDamageable() && held.getMaxDamage() - held.getDamage() <= min);
    }

    private static boolean wants(LivingEntity e) {
        if (e instanceof PlayerEntity) return opt(Config.TRIGGER, 1) == 1;
        if (!(e instanceof MobEntity) || e instanceof TameableEntity pet && pet.isTamed()) return false;
        return opt(Config.TRIGGER, 0) == 1 || (e instanceof Monster ? opt(Config.TRIGGER, 2) == 0 : opt(Config.TRIGGER, 3) == 1);
    }

    static void triggerBot(MinecraftClient mc) {
        Config c = LostClient.cfg;
        var p = mc.player;
        if (!c.on[Config.TRIGGER] || Features.freecam || mc.currentScreen != null || !server(mc, Config.TRIGGER, 4)
                || !(mc.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity e)
                || !e.isAlive() || !wants(e)) { ready = 0; return; }
        double range = new double[]{3.0, 2.8, 2.5, 2.0}[opt(Config.TRIGGER, 7) % 4];
        if (hit.getPos().distanceTo(p.getEyePos()) > range) return;
        if (opt(Config.TRIGGER, 8) == 1) { // só com arma
            String id = itemId(p.getMainHandStack());
            if (!(id.endsWith("sword") || id.endsWith("axe") && !id.endsWith("pickaxe") || id.endsWith("spear") || id.equals("trident") || id.equals("mace"))) return;
        }
        if (opt(Config.TRIGGER, 9) == 0 && p.isUsingItem()) return; // pausa ao comer ou defender
        if (opt(Config.TRIGGER, 10) == 1 && (p.isOnGround() || p.getVelocity().y >= 0)) return; // só crítico
        if (c.on[Config.SHIELDBREAK] && e instanceof PlayerEntity t && t.isBlocking()) return;
        float charge = new float[]{1f, 0.9f, 0.8f}[opt(Config.TRIGGER, 6) % 3];
        if (p.getAttackCooldownProgress(0f) < charge) return;
        if (legit(Config.TRIGGER, 11)) {
            // legit mode: rotação suave em vez de snap
            double dx = e.getX() - p.getX();
            double dz = e.getZ() - p.getZ();
            float targetYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
            float diff = Math.abs(MathHelper.wrapDegrees(targetYaw - p.getYaw()));
            if (diff > 5f) return; // não ataca se precisar virar muito
        }
        if (ready++ < new int[]{0, 1, 2, 4, 6, 10, 20}[opt(Config.TRIGGER, 5) % 7]) return;
        ready = 0;
        mc.interactionManager.attackEntity(p, e);
        p.swingHand(Hand.MAIN_HAND);
    }

    static void shield(MinecraftClient mc) {
        if (mc.player == null) { shieldBack = -1; return; }
        var inv = mc.player.getInventory();
        boolean attack = mc.options.attackKey.isPressed();
        boolean click = attack && !attackWas;
        attackWas = attack;
        if (shieldCooldown > 0) shieldCooldown--;
        if (shieldBack >= 0) {
            if (shieldSlot >= 0) { // esperando para bater
                if (shieldHit-- > 0) return;
                inv.setSelectedSlot(shieldSlot);
                shieldSlot = -1;
                if (mc.crosshairTarget instanceof EntityHitResult h && h.getEntity() instanceof PlayerEntity t && t.isBlocking()) {
                    mc.interactionManager.attackEntity(mc.player, t);
                    mc.player.swingHand(Hand.MAIN_HAND);
                }
            } else if (--shieldReturn <= 0) {
                if (opt(Config.SHIELDBREAK, 3) == 0) inv.setSelectedSlot(shieldBack);
                shieldBack = -1;
            }
            return;
        }
        Config c = LostClient.cfg;
        if (!c.on[Config.SHIELDBREAK] || mc.currentScreen != null || shieldCooldown > 0 || !server(mc, Config.SHIELDBREAK, 0)) return;
        if (!(mc.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof PlayerEntity target) || !target.isBlocking()) return;
        boolean bot = c.on[Config.TRIGGER] && opt(Config.TRIGGER, 1) == 1 && server(mc, Config.TRIGGER, 4);
        boolean auto = opt(Config.SHIELDBREAK, 5) == 1;
        if (!click && !bot && !auto) return;
        for (int i = 0; i < 9; i++) {
            if (!inv.getStack(i).isIn(ItemTags.AXES)) continue;
            shieldBack = inv.getSelectedSlot();
            shieldSlot = i;
            shieldHit = new int[]{0, 1, 2, 4, 6, 10}[opt(Config.SHIELDBREAK, 1) % 6];
            shieldReturn = new int[]{2, 1, 4, 8, 12}[opt(Config.SHIELDBREAK, 2) % 5];
            shieldCooldown = new int[]{20, 10, 5, 40}[opt(Config.SHIELDBREAK, 4) % 4];
            return;
        }
    }

    private static float clickBudget = 1f;

    // segurando o botão esquerdo: em bloco o jogo quebra normal; fora dele, clica no ritmo escolhido
    static void autoClick(MinecraftClient mc) {
        boolean held = LostClient.cfg.on[Config.AUTOCLICK] && mc.player != null && mc.currentScreen == null
                && mc.options.attackKey.isPressed() && !LostClient.cfg.on[Config.AUTOMINE] && !mc.player.isUsingItem();
        if (!held) { clickBudget = 0f; return; } // o primeiro clique é o seu
        if (mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.BLOCK) { clickBudget = 1f; return; }
        if (opt(Config.AUTOCLICK, 1) == 1) {
            String id = itemId(mc.player.getMainHandStack());
            if (!(id.endsWith("sword") || id.endsWith("_axe") || id.endsWith("spear") || id.equals("trident") || id.equals("mace"))) return;
        }
        boolean legit = legit(Config.AUTOCLICK, 2);
        int cps = opt(Config.AUTOCLICK, 0) + 1;
        if (legit) {
            // legit mode: respeita cooldown nativo, adiciona variação ±10%
            float progress = mc.player.getAttackCooldownProgress(0f);
            if (progress < 0.9f + mc.player.getRandom().nextFloat() * 0.2f) return;
        }
        clickBudget = Math.min(clickBudget + cps / 20f, 1.95f);
        if (clickBudget < 1f) return;
        clickBudget -= 1f;
        if (!legit) ((lost.mixin.ClientAccessor) mc).lost$setAttackCooldown(0);
        KeyBinding.onKeyPressed(KeyBindingHelper.getBoundKeyOf(mc.options.attackKey));
        LostClient.clicks.add(System.currentTimeMillis());
    }

    // roda no INÍCIO do tick: o golpe sai antes de o jogo zerar a recarga da troca
    static void lunge(MinecraftClient mc) {
        boolean pressed = false;
        while (LostClient.lungeKey.wasPressed()) pressed = true;
        if (mc.player == null) { lungeBack = -1; return; }
        var inv = mc.player.getInventory();
        if (lungeCooldown > 0) lungeCooldown--;
        if (lungeBack >= 0) {
            if (--lungeWait <= 0) {
                if (opt(Config.LUNGE, 1) == 0) inv.setSelectedSlot(lungeBack);
                lungeBack = -1;
            }
            return;
        }
        if (!pressed || lungeCooldown > 0 || !LostClient.cfg.on[Config.LUNGE] || mc.currentScreen != null) return;
        for (int i = 0; i < 9; i++) {
            if (!hasLunge(inv.getStack(i))) continue;
            lungeBack = inv.getSelectedSlot();
            lungeWait = new int[]{1, 2, 3, 5, 10}[opt(Config.LUNGE, 0) % 5];
            lungeCooldown = new int[]{0, 5, 10, 20}[opt(Config.LUNGE, 2) % 4];
            inv.setSelectedSlot(i);
            KeyBinding.onKeyPressed(KeyBindingHelper.getBoundKeyOf(mc.options.attackKey));
            return;
        }
    }

    private static boolean hasLunge(ItemStack s) {
        for (var e : s.getEnchantments().getEnchantments())
            if (e.getIdAsString().equals("minecraft:lunge")) return true;
        return false;
    }
}
