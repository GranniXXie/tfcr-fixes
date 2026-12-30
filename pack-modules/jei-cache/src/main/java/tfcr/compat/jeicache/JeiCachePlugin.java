package tfcr.compat.jeicache;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import com.bawnorton.mixinsquared.canceller.MixinCancellerRegistrar;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class JeiCachePlugin implements IMixinConfigPlugin {
    static final String ACCESSOR = "dev.uncandango.alltheleaks.mixin.core.main.accessor.RecipeTransferManagerAccessor";
    static final String MANAGER = "mezz.jei.library.recipes.RecipeTransferManager";

    @Override
    public void onLoad(String mixinPackage) {
        var mods = LoadingModList.get();
        var atl = mods.getModFileById("alltheleaks");
        var jei = mods.getModFileById("jei");
        if (atl == null || jei == null) return;
        if (matches(atl.versionString(), jei.versionString())) {
            MixinCancellerRegistrar.register(new CacheGate());
        }
    }

    static boolean matches(String atl, String jei) {
        return "1.1.12+1.21.1-neoforge".equals(atl) && "19.76.1.484".equals(jei);
    }

    public static final class CacheGate implements MixinCanceller {
        @Override
        public boolean shouldCancel(List<String> targets, String mixin) {
            if (ACCESSOR.equals(mixin) && targets.size() == 1 && MANAGER.equals(targets.getFirst().replace('/', '.'))) {
                System.out.println("[TFCR-JEI] Skipping obsolete ATL unsupportedContainers accessor for JEI 19.76.1.484");
                return true;
            }
            return false;
        }
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return true; }
    @Override public void acceptTargets(Set<String> own, Set<String> others) {}
    @Override public List<String> getMixins() { return List.of(); }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
