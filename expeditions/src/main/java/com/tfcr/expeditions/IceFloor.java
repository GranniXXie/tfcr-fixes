package com.tfcr.expeditions;

/** Effective cold store insulation is computed during the usual room pass. */
public interface IceFloor {
    void tfcr$resetFloor();
    void tfcr$floorTile(boolean blue);
    int tfcr$blueTiles();
    int tfcr$floorArea();
    float tfcr$cooling();
}
