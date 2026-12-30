package tfcr.snowguard.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.util.Map;
import tfcr.snowguard.SafeMap;
import net.neoforged.neoforge.attachment.AttachmentHolder;
import net.neoforged.neoforge.attachment.AttachmentType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=AttachmentHolder.class, remap=false)
public abstract class ClientMaps implements SafeMap.Owner {
    @Shadow Map<AttachmentType<?>,Object> attachments;
    @Override
    public void tfcrSnowGuard$prepareClientChunk() {
        // Refuse to replace an already used map. This should be unreachable during construction.
        if (attachments == null) {
            attachments = new SafeMap<>();
        }
    }

    // getData supplies a default after a miss. A packet or another reader can win while it is built.
    // Keep that value and hand it back to the caller. Explicit setData / sync / remove remain unwrapped.
    @WrapOperation(method="getData(Lnet/neoforged/neoforge/attachment/AttachmentType;)Ljava/lang/Object;",
        at=@At(value="INVOKE",target="Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"),require=1,allow=1)
    private Object tfcrSnowGuard$claim(Map<Object,Object> map,Object key,Object candidate,Operation<Object> original,
                                  @Local(index=2) LocalRef<Object> result) {
        if (!(map instanceof SafeMap)) {
            return original.call(map, key, candidate);
        }
        Object winner = map.putIfAbsent(key, candidate);
        if (winner != null) {
            result.set(winner);
        }
        return winner;
    }
}
