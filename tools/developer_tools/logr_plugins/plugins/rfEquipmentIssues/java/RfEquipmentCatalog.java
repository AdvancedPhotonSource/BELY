/*
 * Copyright (c) UChicago Argonne, LLC. All rights reserved.
 * See LICENSE file.
 */
package gov.anl.aps.logr.portal.plugins.support.rfEquipmentIssues;

import java.util.List;
import java.util.Map;

final class RfEquipmentCatalog {

    private static final String SECTOR_WIDE = "Sector-wide";
    private static final String CABINET_A = "Cabinet A";
    private static final String CABINET_B = "Cabinet B";
    private static final String EQUIPMENT = "Equipment";

    static final List<String> SECTORS = List.of("S36", "S37", "S40", "Booster");
    private static final List<String> CAVITIES = List.of("C1", "C2", "C3", "C4", SECTOR_WIDE);
    private static final List<String> GROUPS = List.of(CABINET_A, CABINET_B, EQUIPMENT, SECTOR_WIDE);
    private static final List<String> CABINET_EQUIPMENT = List.of(
            "AC Filter Unit", "Control Unit", "AC Distribution Unit", "DC PS Bank A (A01-A15)",
            "DC PS Bank B (B01-B15)", "Driver Amp Chassis", "Water", "AC Power", "Fans",
            "FA01", "FA02", "FA03", "FA04", "FA05", "FA06", "FA07", "FA08", "FA09", "FA10", "FA11", "FA12",
            "FA13", "FA14", "FA15", "FA16", "FA17", "FA18", "FA19", "FA20", "FA21", "FA22", "FA23", "FA24");
    private static final Map<String, List<String>> EQUIPMENT_BY_GROUP = Map.of(
            CABINET_A, CABINET_EQUIPMENT,
            CABINET_B, CABINET_EQUIPMENT,
            EQUIPMENT, List.of(
                    "48 Way Radial Combiner 1", "48 Way Radial Combiner 2", "48 Way Radial Combiner 3",
                    "48 Way Radial Combiner 4", "Waveguide Combiner", "SSA PLC", "Cavity PLC", "RnK PLC",
                    "ACIS Interface Chassis", "RF Relay Chassis", "Power Monitor", "MPS Interface Chassis",
                    "Vacuum Interface Chassis", "PSS System", "LLRF", "Tuner Controller", "Circulator TCU",
                    "Network Switch", "Controls Hardware"),
            SECTOR_WIDE, List.of(SECTOR_WIDE));

    private RfEquipmentCatalog() {
    }

    static List<String> cavities(String sector) {
        return sector != null && SECTORS.contains(sector) ? CAVITIES : List.of();
    }

    static List<String> groups(String sector, String cavity) {
        return cavity != null && cavities(sector).contains(cavity) ? GROUPS : List.of();
    }

    static List<String> equipment(String sector, String cavity, String group) {
        return group != null && groups(sector, cavity).contains(group) ? EQUIPMENT_BY_GROUP.get(group) : List.of();
    }

    static boolean isValidPath(String sector, String cavity, String group, String equipment) {
        return equipment != null && equipment(sector, cavity, group).contains(equipment);
    }
}
