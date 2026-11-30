package com.zooi.wkartifacts.block;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;
import java.util.Locale;
public enum PortalPeriphery implements StringRepresentable {
    DELTA, RHO, THETA;
    @Override
    public @NotNull String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
    public static PortalPeriphery fromName(String name) {
        if (name != null) {
            for (PortalPeriphery p : values()) {
                if (p.name().equalsIgnoreCase(name)) return p;
            }
        }
        return DELTA;
    }
}