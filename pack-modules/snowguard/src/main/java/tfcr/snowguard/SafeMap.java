package tfcr.snowguard;

import java.util.concurrent.ConcurrentHashMap;

/** Only for AttachmentType keys. NeoForge 21.1.268 uses a final class with Object identity equality. */
public final class SafeMap<K,V> extends ConcurrentHashMap<K,V> {
    public interface Owner {
        void tfcrSnowGuard$prepareClientChunk();
    }
    public SafeMap() {
        super(4);
    }
}
