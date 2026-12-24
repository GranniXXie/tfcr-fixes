package com.tfcr.tfcrfixes.arrival;

import java.util.ArrayList;
import java.util.List;
import net.yazloysasha.tfcrealworld.config.TFCRealWorldConfig;
import net.yazloysasha.tfcrealworld.util.geography.GeographyKind;
import net.yazloysasha.tfcrealworld.util.geography.GeographyManager;
import net.yazloysasha.tfcrealworld.util.geography.GeographyNode;
import net.yazloysasha.tfcrealworld.util.geography.WaypointCoordinates;
import net.yazloysasha.tfcrealworld.util.profile.ProfileManager;

/** Use the same projection, profile and landmark translations as TFC Real World. */
public final class ArrivalCities {
    private ArrivalCities() {}
    public record City(GeographyNode node, int x, int z) {
        public String id() { return node.ref(); }
    }

    public static List<City> active() {
        var result = new ArrayList<City>();
        if (!TFCRealWorldConfig.CONTINENT_FROM_MAP.get()) return result;
        var profile = ProfileManager.getProfile(TFCRealWorldConfig.MAP_PROFILE.get());
        if (profile == null) return result;
        for (String ref : profile.waypoints()) {
            var node = GeographyManager.get(ref);
            if (node == null || node.kind() != GeographyKind.WAYPOINT ||
                node.latitude() == null || node.longitude() == null || node.ref().length() > 128) continue;
            int[] xz = WaypointCoordinates.toBlockXZ(node.latitude(), node.longitude());
            result.add(new City(node, xz[0], xz[1]));
        }
        return result;
    }
}
