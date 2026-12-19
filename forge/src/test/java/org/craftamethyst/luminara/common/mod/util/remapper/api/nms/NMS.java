package org.craftamethyst.luminara.common.mod.util.remapper.api.nms;

import org.craftamethyst.luminara.common.mod.util.TabooLibTransformerSupport;

public final class NMS {

    private NMS() {}

    public static String currentBaseName() {
        return TabooLibTransformerSupport.currentNmsBaseName(NMS.class.getClassLoader());
    }
}
