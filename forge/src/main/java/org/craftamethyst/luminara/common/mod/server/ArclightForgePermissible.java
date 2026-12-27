package org.craftamethyst.luminara.common.mod.server;

import io.izzel.arclight.api.Unsafe;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.permission.PermissionAPI;
import net.minecraftforge.server.permission.handler.IPermissionHandler;
import net.minecraftforge.server.permission.nodes.PermissionDynamicContextKey;
import net.minecraftforge.server.permission.nodes.PermissionNode;
import net.minecraftforge.server.permission.nodes.PermissionType;
import net.minecraftforge.server.permission.nodes.PermissionTypes;

import org.bukkit.craftbukkit.v.entity.CraftHumanEntity;
import org.bukkit.permissions.PermissibleBase;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.ServerOperator;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;

public class ArclightForgePermissible extends PermissibleBase {

    private static final MethodHandle H_handler, H_newNode;

    static {
        try {
            H_handler =
                    Unsafe.lookup()
                            .findStaticGetter(
                                    PermissionAPI.class, "activeHandler", IPermissionHandler.class);
            H_newNode =
                    Unsafe.lookup()
                            .findConstructor(
                                    PermissionNode.class,
                                    MethodType.methodType(
                                            void.class,
                                            String.class,
                                            PermissionType.class,
                                            PermissionNode.PermissionResolver.class,
                                            PermissionDynamicContextKey[].class));
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }

    private static final ThreadLocal<Boolean> RESOLVING_PERMISSION = new ThreadLocal<>();

    private final CraftHumanEntity player;

    public ArclightForgePermissible(@Nullable ServerOperator opable) {
        super(opable);
        this.player = (CraftHumanEntity) opable;
    }

    private static IPermissionHandler getHandler() {
        try {
            return (IPermissionHandler) H_handler.invokeExact();
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> PermissionNode<T> newNode(
            String nodeName,
            PermissionNode.PermissionResolver<T> defaultResolver,
            PermissionDynamicContextKey... dynamics) {
        try {
            return (PermissionNode<T>)
                    H_newNode.invokeExact(
                            nodeName, PermissionTypes.BOOLEAN, defaultResolver, dynamics);
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean hasPermission(@NotNull String inName) {
        if (Boolean.TRUE.equals(RESOLVING_PERMISSION.get())) {
            return super.hasPermission(inName);
        }
        var node = newNode(inName, (player, playerUUID, context) -> super.hasPermission(inName));
        RESOLVING_PERMISSION.set(Boolean.TRUE);
        try {
            if (player.getHandle() instanceof ServerPlayer serverPlayer) {
                return getHandler().getPermission(serverPlayer, node);
            } else {
                return getHandler().getOfflinePermission(player.getUniqueId(), node);
            }
        } finally {
            RESOLVING_PERMISSION.remove();
        }
    }

    @Override
    public boolean hasPermission(@NotNull Permission perm) {
        if (Boolean.TRUE.equals(RESOLVING_PERMISSION.get())) {
            return super.hasPermission(perm);
        }
        var node =
                newNode(perm.getName(), (player, playerUUID, context) -> super.hasPermission(perm));
        RESOLVING_PERMISSION.set(Boolean.TRUE);
        try {
            if (player.getHandle() instanceof ServerPlayer serverPlayer) {
                return getHandler().getPermission(serverPlayer, node);
            } else {
                return getHandler().getOfflinePermission(player.getUniqueId(), node);
            }
        } finally {
            RESOLVING_PERMISSION.remove();
        }
    }
}
