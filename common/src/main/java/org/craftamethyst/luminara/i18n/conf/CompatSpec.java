package org.craftamethyst.luminara.i18n.conf;

import ninja.leaping.configurate.objectmapping.Setting;
import ninja.leaping.configurate.objectmapping.serialize.ConfigSerializable;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@ConfigSerializable
public class CompatSpec {

    @Setting("preload-bungee-chat-classes")
    private boolean preloadBungeeChatClasses = true;

    @Setting("enable-bukkit-reload-command")
    private boolean enableBukkitReloadCommand = true;

    @Setting("material-property-overrides")
    private Map<String, MaterialPropertySpec> materials = Map.of();

    @Setting("entity-property-overrides")
    private Map<String, EntityPropertySpec> entities = Map.of();

    @Setting("symlink-world")
    private boolean symlinkWorld;

    @Setting("extra-logic-worlds")
    private List<String> extraLogicWorlds = List.of();

    @Setting("permission-forwarding")
    private PermissionForwarding permissionForwarding = PermissionForwarding.DISABLED;

    @Setting("bungee-trusted-proxies")
    private List<String> bungeeTrustedProxies = List.of("127.0.0.1", "::1");

    @Setting("valid-username-regex")
    private String validUsernameRegex = "";

    @Setting("lenient-item-tag-match")
    private boolean lenientItemTagMatch;

    public Map<String, MaterialPropertySpec> getMaterials() {
        return materials == null ? Map.of() : materials;
    }

    public Optional<MaterialPropertySpec> getMaterial(String key) {
        return Optional.ofNullable(getMaterials().get(key));
    }

    public Map<String, EntityPropertySpec> getEntities() {
        return entities == null ? Map.of() : entities;
    }

    public Optional<EntityPropertySpec> getEntity(String key) {
        return Optional.ofNullable(getEntities().get(key));
    }

    public boolean isSymlinkWorld() {
        return symlinkWorld;
    }

    public List<String> getExtraLogicWorlds() {
        return extraLogicWorlds == null ? List.of() : extraLogicWorlds;
    }

    public PermissionForwarding getPermissionForwarding() {
        return permissionForwarding == null ? PermissionForwarding.DISABLED : permissionForwarding;
    }

    public List<String> getBungeeTrustedProxies() {
        return bungeeTrustedProxies == null ? List.of() : List.copyOf(bungeeTrustedProxies);
    }

    public String getValidUsernameRegex() {
        return validUsernameRegex == null ? "" : validUsernameRegex;
    }

    public boolean isLenientItemTagMatch() {
        return lenientItemTagMatch;
    }

    public boolean isPreloadBungeeChatClasses() {
        return preloadBungeeChatClasses;
    }

    public boolean isEnableBukkitReloadCommand() {
        return enableBukkitReloadCommand;
    }
}
