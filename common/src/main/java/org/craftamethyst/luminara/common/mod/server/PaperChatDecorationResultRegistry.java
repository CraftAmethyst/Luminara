package org.craftamethyst.luminara.common.mod.server;

import io.papermc.paper.adventure.ChatDecorationProcessor;

import net.minecraft.network.chat.Component;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/** Transfers decoration metadata through PlayerChatMessage.withUnsignedContent. */
public final class PaperChatDecorationResultRegistry {
    private static final ReferenceQueue<Component> STALE_COMPONENTS = new ReferenceQueue<>();
    private static final Map<IdentityReference, ArrayDeque<Template>> PENDING = new HashMap<>();

    private PaperChatDecorationResultRegistry() {}

    public static synchronized Component registerAndGetComponent(
            ChatDecorationProcessor.Result result) {
        expungeStaleComponents();
        Component component = result.component();
        IdentityReference key = new IdentityReference(component, STALE_COMPONENTS);
        PENDING.computeIfAbsent(key, ignored -> new ArrayDeque<>()).addLast(Template.from(result));
        return component;
    }

    public static synchronized ChatDecorationProcessor.Result take(Component component) {
        expungeStaleComponents();
        IdentityReference lookup = new IdentityReference(component, null);
        ArrayDeque<Template> templates = PENDING.get(lookup);
        if (templates == null) return null;

        Template template = templates.removeFirst();
        if (templates.isEmpty()) PENDING.remove(lookup);
        return template.create(component);
    }

    private static void expungeStaleComponents() {
        IdentityReference reference;
        while ((reference = (IdentityReference) STALE_COMPONENTS.poll()) != null) {
            PENDING.remove(reference);
        }
    }

    private record Template(
            boolean legacy,
            String format,
            ChatDecorationProcessor.MessagePair message,
            boolean hasNoFormatting,
            boolean modernized) {
        private static Template from(ChatDecorationProcessor.Result result) {
            if (result instanceof ChatDecorationProcessor.LegacyResult legacyResult) {
                return new Template(
                        true,
                        legacyResult.format(),
                        legacyResult.message(),
                        legacyResult.hasNoFormatting(),
                        legacyResult.modernized());
            }
            return new Template(false, null, null, result.hasNoFormatting(), result.modernized());
        }

        private ChatDecorationProcessor.Result create(Component component) {
            if (this.legacy) {
                return new ChatDecorationProcessor.LegacyResult(
                        component,
                        this.format,
                        this.message,
                        this.hasNoFormatting,
                        this.modernized);
            }
            return new ChatDecorationProcessor.ModernResult(
                    component, this.hasNoFormatting, this.modernized);
        }
    }

    private static final class IdentityReference extends WeakReference<Component> {
        private final int hashCode;

        private IdentityReference(Component component, ReferenceQueue<Component> queue) {
            super(component, queue);
            this.hashCode = System.identityHashCode(component);
        }

        @Override
        public int hashCode() {
            return this.hashCode;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof IdentityReference reference)) return false;
            Component component = this.get();
            return component != null && component == reference.get();
        }
    }
}
