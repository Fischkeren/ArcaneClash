package com.arcaneclash.game;

public enum GamePhase {
    CLOSED("closed"),
    WAITING("waiting"),
    COUNTDOWN("countdown"),
    RUNNING("running"),
    ROUND_END("round_end"),
    ENDING("ending");

    private final String id;

    GamePhase(String id) {
        this.id = id;
    }

    public String hudKey() {
        return "hud.arcane_clash." + id;
    }
}
