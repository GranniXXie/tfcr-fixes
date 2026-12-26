package com.tfcr.tfcrfixes;

/** True only while a loaded solar drier is holding a batch through rain. */
public interface SolarDrying {
    boolean tfcr$pausedForRain();
}
