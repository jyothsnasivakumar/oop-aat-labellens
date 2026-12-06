package com.labellens.fx.model;

import java.util.List;

/** Shopping regions (same list as server/data/regions.ts). */
public record Region(String code, String name) {

    public static final String DEFAULT = "IN";

    public static final List<Region> ALL = List.of(
            new Region("IN", "India"),
            new Region("US", "United States"),
            new Region("GB", "United Kingdom"),
            new Region("CA", "Canada"),
            new Region("AU", "Australia"),
            new Region("AE", "United Arab Emirates"),
            new Region("SG", "Singapore"),
            new Region("DE", "Germany"),
            new Region("FR", "France"),
            new Region("JP", "Japan"),
            new Region("ALL", "All Regions (Global)"));

    public static Region byCode(String code) {
        return ALL.stream().filter(r -> r.code.equals(code)).findFirst().orElse(ALL.get(0));
    }

    @Override
    public String toString() {
        return name;
    }
}
