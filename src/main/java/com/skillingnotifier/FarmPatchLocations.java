package com.skillingnotifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.runelite.api.gameval.VarbitID;

/** Time Tracking keys derived from RuneLite 1.13.10 FarmingWorld; see REFERENCE-NOTICES.txt. */
final class FarmPatchLocations
{
    static final class Patch
    {
        final FarmType type;
        final String name;

        Patch(FarmType type, String name)
        {
            this.type = type;
            this.name = name;
        }
    }

    static final Map<String, Patch> PATCHES;

    static
    {
        Map<String, Patch> patches = new LinkedHashMap<>();
        add(patches, FarmType.CACTUS, 13106, VarbitID.FARMING_TRANSMIT_A, "Al Kharid");
        add(patches, FarmType.HOPS, 5421, VarbitID.FARMING_TRANSMIT_A, "Aldarin");
        add(patches, FarmType.HARDWOOD_TREE, 9770, VarbitID.FARMING_TRANSMIT_A, "Anglers' Retreat");
        add(patches, FarmType.BUSH, 10290, VarbitID.FARMING_TRANSMIT_A, "Ardougne");
        add(patches, FarmType.ALLOTMENT, 10548, VarbitID.FARMING_TRANSMIT_A, "Ardougne (North)");
        add(patches, FarmType.ALLOTMENT, 10548, VarbitID.FARMING_TRANSMIT_B, "Ardougne (South)");
        add(patches, FarmType.FLOWER, 10548, VarbitID.FARMING_TRANSMIT_C, "Ardougne");
        add(patches, FarmType.HERB, 10548, VarbitID.FARMING_TRANSMIT_D, "Ardougne");
        add(patches, FarmType.TREE, 5427, VarbitID.FARMING_TRANSMIT_A, "Auburnvale");
        add(patches, FarmType.BELLADONNA, 5427, VarbitID.FARMING_TRANSMIT_B, "Auburnvale");
        add(patches, FarmType.HARDWOOD_TREE, 6702, VarbitID.FARMING_TRANSMIT_A, "Avium Savannah");
        add(patches, FarmType.FRUIT_TREE, 11058, VarbitID.FARMING_TRANSMIT_A, "Brimhaven");
        add(patches, FarmType.ALLOTMENT, 11062, VarbitID.FARMING_TRANSMIT_A, "Catherby (North)");
        add(patches, FarmType.ALLOTMENT, 11062, VarbitID.FARMING_TRANSMIT_B, "Catherby (South)");
        add(patches, FarmType.FLOWER, 11062, VarbitID.FARMING_TRANSMIT_C, "Catherby");
        add(patches, FarmType.HERB, 11062, VarbitID.FARMING_TRANSMIT_D, "Catherby");
        add(patches, FarmType.FRUIT_TREE, 11317, VarbitID.FARMING_TRANSMIT_A, "Catherby");
        add(patches, FarmType.ALLOTMENT, 6192, VarbitID.FARMING_TRANSMIT_A, "Civitas illa Fortis (North)");
        add(patches, FarmType.ALLOTMENT, 6192, VarbitID.FARMING_TRANSMIT_B, "Civitas illa Fortis (South)");
        add(patches, FarmType.FLOWER, 6192, VarbitID.FARMING_TRANSMIT_C, "Civitas illa Fortis");
        add(patches, FarmType.HERB, 6192, VarbitID.FARMING_TRANSMIT_D, "Civitas illa Fortis");
        add(patches, FarmType.BUSH, 12596, VarbitID.FARMING_TRANSMIT_A, "Champions' Guild");
        add(patches, FarmType.BELLADONNA, 12340, VarbitID.FARMING_TRANSMIT_A, "Draynor Manor");
        add(patches, FarmType.HOPS, 11060, VarbitID.FARMING_TRANSMIT_A, "Entrana");
        add(patches, FarmType.BUSH, 10300, VarbitID.FARMING_TRANSMIT_A, "Etceteria");
        add(patches, FarmType.TREE, 11828, VarbitID.FARMING_TRANSMIT_A, "Falador");
        add(patches, FarmType.ALLOTMENT, 12083, VarbitID.FARMING_TRANSMIT_A, "Falador (North West)");
        add(patches, FarmType.ALLOTMENT, 12083, VarbitID.FARMING_TRANSMIT_B, "Falador (South East)");
        add(patches, FarmType.FLOWER, 12083, VarbitID.FARMING_TRANSMIT_C, "Falador");
        add(patches, FarmType.HERB, 12083, VarbitID.FARMING_TRANSMIT_D, "Falador");
        add(patches, FarmType.HARDWOOD_TREE, 14651, VarbitID.FARMING_TRANSMIT_A, "Fossil Island (East)");
        add(patches, FarmType.HARDWOOD_TREE, 14651, VarbitID.FARMING_TRANSMIT_B, "Fossil Island (Middle)");
        add(patches, FarmType.HARDWOOD_TREE, 14651, VarbitID.FARMING_TRANSMIT_C, "Fossil Island (West)");
        add(patches, FarmType.SEAWEED, 15008, VarbitID.FARMING_TRANSMIT_A, "Fossil Island (North)");
        add(patches, FarmType.SEAWEED, 15008, VarbitID.FARMING_TRANSMIT_B, "Fossil Island (South)");
        add(patches, FarmType.TREE, 9781, VarbitID.FARMING_TRANSMIT_A, "Gnome Stronghold");
        add(patches, FarmType.FRUIT_TREE, 9781, VarbitID.FARMING_TRANSMIT_B, "Gnome Stronghold");
        add(patches, FarmType.CALQUAT, 12581, VarbitID.FARMING_TRANSMIT_C, "Great Conch");
        add(patches, FarmType.ALLOTMENT, 15148, VarbitID.FARMING_TRANSMIT_A, "Harmony Island");
        add(patches, FarmType.HERB, 15148, VarbitID.FARMING_TRANSMIT_B, "Harmony Island");
        add(patches, FarmType.CALQUAT, 5423, VarbitID.FARMING_TRANSMIT_A, "Kastori");
        add(patches, FarmType.FRUIT_TREE, 5423, VarbitID.FARMING_TRANSMIT_B, "Kastori");
        add(patches, FarmType.FLOWER, 5423, VarbitID.FARMING_TRANSMIT_C, "Kastori");
        add(patches, FarmType.ALLOTMENT, 6967, VarbitID.FARMING_TRANSMIT_A, "Kourend (North East)");
        add(patches, FarmType.ALLOTMENT, 6967, VarbitID.FARMING_TRANSMIT_B, "Kourend (South West)");
        add(patches, FarmType.FLOWER, 6967, VarbitID.FARMING_TRANSMIT_C, "Kourend");
        add(patches, FarmType.HERB, 6967, VarbitID.FARMING_TRANSMIT_D, "Kourend");
        add(patches, FarmType.FRUIT_TREE, 9265, VarbitID.FARMING_TRANSMIT_A, "Lletya");
        add(patches, FarmType.HOPS, 12851, VarbitID.FARMING_TRANSMIT_A, "Lumbridge");
        add(patches, FarmType.TREE, 12594, VarbitID.FARMING_TRANSMIT_A, "Lumbridge");
        add(patches, FarmType.MUSHROOM, 13622, VarbitID.FARMING_TRANSMIT_A, "Morytania");
        add(patches, FarmType.ALLOTMENT, 14391, VarbitID.FARMING_TRANSMIT_A, "Morytania (North West)");
        add(patches, FarmType.ALLOTMENT, 14391, VarbitID.FARMING_TRANSMIT_B, "Morytania (South East)");
        add(patches, FarmType.FLOWER, 14391, VarbitID.FARMING_TRANSMIT_C, "Morytania");
        add(patches, FarmType.HERB, 14391, VarbitID.FARMING_TRANSMIT_D, "Morytania");
        add(patches, FarmType.BUSH, 11570, VarbitID.FARMING_TRANSMIT_A, "Rimmington");
        add(patches, FarmType.HOPS, 10551, VarbitID.FARMING_TRANSMIT_A, "Seers' Village");
        add(patches, FarmType.CALQUAT, 11056, VarbitID.FARMING_TRANSMIT_A, "Tai Bwo Wannai");
        add(patches, FarmType.TREE, 11573, VarbitID.FARMING_TRANSMIT_A, "Taverley");
        add(patches, FarmType.FRUIT_TREE, 9777, VarbitID.FARMING_TRANSMIT_A, "Tree Gnome Village");
        add(patches, FarmType.HERB, 11321, VarbitID.FARMING_TRANSMIT_A, "Troll Stronghold");
        add(patches, FarmType.TREE, 12854, VarbitID.FARMING_TRANSMIT_A, "Varrock");
        add(patches, FarmType.HOPS, 10288, VarbitID.FARMING_TRANSMIT_A, "Yanille");
        add(patches, FarmType.HERB, 11325, VarbitID.FARMING_TRANSMIT_A, "Weiss");
        add(patches, FarmType.TREE, 4922, VarbitID.FARMING_TRANSMIT_G, "Farming Guild");
        add(patches, FarmType.HERB, 4922, VarbitID.FARMING_TRANSMIT_E, "Farming Guild");
        add(patches, FarmType.BUSH, 4922, VarbitID.FARMING_TRANSMIT_B, "Farming Guild");
        add(patches, FarmType.FLOWER, 4922, VarbitID.FARMING_TRANSMIT_H, "Farming Guild");
        add(patches, FarmType.ALLOTMENT, 4922, VarbitID.FARMING_TRANSMIT_C, "Farming Guild (North)");
        add(patches, FarmType.ALLOTMENT, 4922, VarbitID.FARMING_TRANSMIT_D, "Farming Guild (South)");
        add(patches, FarmType.CACTUS, 4922, VarbitID.FARMING_TRANSMIT_F, "Farming Guild");
        add(patches, FarmType.FRUIT_TREE, 4922, VarbitID.FARMING_TRANSMIT_K, "Farming Guild");
        add(patches, FarmType.CELASTRUS, 4922, VarbitID.FARMING_TRANSMIT_L, "Farming Guild");
        add(patches, FarmType.REDWOOD, 4922, VarbitID.FARMING_TRANSMIT_I, "Farming Guild");
        add(patches, FarmType.ALLOTMENT, 13151, VarbitID.FARMING_TRANSMIT_A, "Prifddinas (North)");
        add(patches, FarmType.ALLOTMENT, 13151, VarbitID.FARMING_TRANSMIT_B, "Prifddinas (South)");
        add(patches, FarmType.FLOWER, 13151, VarbitID.FARMING_TRANSMIT_C, "Prifddinas");
        add(patches, FarmType.CRYSTAL_TREE, 13151, VarbitID.FARMING_TRANSMIT_E, "Prifddinas");
        PATCHES = Collections.unmodifiableMap(patches);
    }

    private static void add(Map<String, Patch> patches, FarmType type, int region, int varbit, String name)
    {
        if (patches.put(region + "." + varbit, new Patch(type, name)) != null)
        {
            throw new IllegalStateException("Duplicate farming patch");
        }
    }

    private FarmPatchLocations() { }
}
