package com.kilo.mobcannon.common.firemode;

public enum AggroMode {
    NONE("none"),
    MOB("mob"),
    PLAYER("player");

    private final String key;

    AggroMode(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}