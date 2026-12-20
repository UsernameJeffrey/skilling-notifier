package com.skillingnotifier;

/** Each independently configurable farming run. */
enum FarmType
{
    HERB("Herb run", "herbs", false, "🌿"),
    TREE("Tree patches", "trees", true, "🌳"),
    FRUIT_TREE("Fruit tree patches", "fruit trees", true, "🍎"),
    HARDWOOD_TREE("Hardwood trees", "hardwood trees", true, "🌳"),
    SEAWEED("Seaweed patches", "seaweed patches", false, "🌊"),
    CACTUS("Cactus patches", "cactus patches", true, "🌵"),
    CALQUAT("Calquat patches", "calquat trees", true, "🌳"),
    CRYSTAL_TREE("Crystal tree patches", "crystal trees", true, "💎"),
    CELASTRUS("Celastrus patch", "celastrus trees", true, "🌳"),
    REDWOOD("Redwood patch", "redwood trees", true, "🌳"),
    HOPS("Hops patches", "hops", false, "🌱"),
    FLOWER("Flower patches", "flowers", false, "🌼"),
    ALLOTMENT("Allotment patches", "allotments", false, "🌱"),
    BUSH("Bush patches", "bushes", true, "🌿"),
    MUSHROOM("Mushroom patch", "mushrooms", false, "🍄"),
    BELLADONNA("Belladonna patches", "belladonna patches", false, "🌱");

    final String label;
    final String subject;
    final boolean healthCheck;
    final String emoji;

    FarmType(String label, String subject, boolean healthCheck, String emoji)
    {
        this.label = label;
        this.subject = subject;
        this.healthCheck = healthCheck;
        this.emoji = emoji;
    }

    boolean enabled(SkillingNotifierConfig config)
    {
        switch (this)
        {
            case HERB: return config.notifyHerbs();
            case TREE: return config.notifyTrees();
            case FRUIT_TREE: return config.notifyFruitTrees();
            case HARDWOOD_TREE: return config.notifyHardwoodTrees();
            case SEAWEED: return config.notifySeaweed();
            case CACTUS: return config.notifyCactus();
            case CALQUAT: return config.notifyCalquat();
            case CRYSTAL_TREE: return config.notifyCrystalTree();
            case CELASTRUS: return config.notifyCelastrus();
            case REDWOOD: return config.notifyRedwood();
            case HOPS: return config.notifyHops();
            case FLOWER: return config.notifyFlowers();
            case ALLOTMENT: return config.notifyAllotments();
            case BUSH: return config.notifyBushes();
            case MUSHROOM: return config.notifyMushroom();
            case BELLADONNA: return config.notifyBelladonna();
            default: throw new IllegalStateException("Unknown farm type");
        }
    }
}
