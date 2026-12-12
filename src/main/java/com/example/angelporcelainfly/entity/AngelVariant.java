package com.example.angelporcelainfly.entity;

import net.minecraft.util.StringRepresentable;

public enum AngelVariant implements StringRepresentable {
    LYRE(0, "lyre"),
    HORN(1, "horn"),
    SCROLL_BOOK(2, "scroll_book"),
    LIGHT_ORB(3, "light_orb");

    private static final AngelVariant[] BY_ID = values();
    private final int id;
    private final String name;

    AngelVariant(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return this.id;
    }

    public static AngelVariant byId(int id) {
        if (id < 0 || id >= BY_ID.length) {
            return LYRE;
        }
        return BY_ID[id];
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
