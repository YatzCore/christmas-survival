package com.christmassurvival.lights;

import com.christmassurvival.lights.LightColors.Preset;
import com.christmassurvival.lights.LightColors.Swatch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One garland controller's settings ("light group"). Mutable; the server copy also holds the password hash. */
public final class LightGroup {
    public static final int MAX_NAME = 32;
    public static final int MAX_CUSTOM = 4;

    public final UUID id;
    public String name = "Lights";
    public boolean power = true;
    public LightMode mode = LightMode.STEADY;
    public Preset preset = Preset.CLASSIC;
    public List<Swatch> custom = new ArrayList<>(List.of(Swatch.RED, Swatch.GREEN));
    public int speed = 5;
    public int brightness = 100;
    @Nullable public String passwordHash;
    @Nullable public String salt;
    /** Player who first set the controller up (server only). Null for groups older than owners. */
    @Nullable public UUID owner;
    /** Clients only know whether a password is set. */
    public boolean locked;
    /** Linked lights counted on the server (garland blocks + trees), for the screen. */
    public int memberCount;

    public LightGroup(UUID id) {
        this.id = id;
    }

    public boolean hasPassword() {
        return passwordHash != null || locked;
    }

    /**
     * Who may change settings, clear the password or link as this group: anyone holding its controller while
     * it has no password; once locked, only the owner (a copied controller item is not enough).
     */
    public boolean mayManage(UUID player) {
        return passwordHash == null || owner == null || owner.equals(player);
    }

    public int[] palette() {
        return LightColors.palette(preset, custom);
    }

    public LightGroup copy() {
        return load(save(true));
    }

    /** Clamped copy, safe to store whatever a client sent. */
    public LightGroup sanitized() {
        LightGroup g = copy();
        g.speed = Math.max(1, Math.min(10, speed));
        g.brightness = Math.max(0, Math.min(100, brightness));
        g.name = name == null ? "Lights" : (name.length() > MAX_NAME ? name.substring(0, MAX_NAME) : name);
        g.custom = new ArrayList<>(custom.subList(0, Math.min(MAX_CUSTOM, custom.size())));
        if (g.custom.isEmpty()) g.custom.add(Swatch.GOLD);
        return g;
    }

    public CompoundTag save(boolean includeSecret) {
        CompoundTag t = new CompoundTag();
        t.putUUID("id", id);
        t.putString("name", name);
        t.putBoolean("power", power);
        t.putString("mode", mode.getSerializedName());
        t.putString("preset", preset.getSerializedName());
        ListTag list = new ListTag();
        for (Swatch s : custom) list.add(StringTag.valueOf(s.getSerializedName()));
        t.put("custom", list);
        t.putInt("speed", speed);
        t.putInt("brightness", brightness);
        t.putInt("members", memberCount);
        t.putBoolean("locked", hasPassword());
        if (includeSecret && passwordHash != null && salt != null) {
            t.putString("pw", passwordHash);
            t.putString("salt", salt);
        }
        if (includeSecret && owner != null) t.putUUID("owner", owner);
        return t;
    }

    public static LightGroup load(CompoundTag t) {
        LightGroup g = new LightGroup(t.getUUID("id"));
        g.name = t.getString("name");
        g.power = t.getBoolean("power");
        g.mode = LightMode.byId(t.getString("mode"));
        g.preset = Preset.byId(t.getString("preset"));
        g.custom = new ArrayList<>();
        ListTag list = t.getList("custom", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) g.custom.add(Swatch.byId(list.getString(i)));
        g.speed = t.getInt("speed");
        g.brightness = t.getInt("brightness");
        g.memberCount = t.getInt("members");
        if (t.contains("pw") && t.contains("salt")) {
            g.passwordHash = t.getString("pw");
            g.salt = t.getString("salt");
        }
        g.owner = t.hasUUID("owner") ? t.getUUID("owner") : null;
        g.locked = t.getBoolean("locked") || g.passwordHash != null;
        return g;
    }
}
