package net.pajamasoft.pJsTeams;

import org.bukkit.Material;

public enum TeamPowerupType {

    // BORDER(Material.BRICKS,"Border","Displays a "),
    DRAGON_WARNING(Material.DRAGON_HEAD,"Dragon Warning","Scare off intruders with a dragon roar",300),
    SILENT_ALARM(Material.NOTE_BLOCK,"Silent Alarm","Be notified if an outsider enters your territory",500),
    FIREPROOF(Material.BLAZE_POWDER,"Fireproof","Prevent fire from spreading on team land",800),
    MOB_GUARD(Material.SPAWNER,"MobGuard","Prevent monsters from spawning on team land",1000),
    JUMP_BOOST(Material.RABBIT_FOOT,"Jump Boost","Teammates get jump boost when on team land"),
    NIGHT_VISION(Material.GOLDEN_CARROT,"Night Vision","Teammates get night vision when on team land"),
    NO_HUNGER(Material.COOKED_CHICKEN,"Anti-Starvation","Prevent hunger on team land"),
    REGEN(Material.GOLDEN_APPLE,"Healing","Teammates get regeneration when on team land"),
    SPEED(Material.DIAMOND_BOOTS,"Speed","Teammates get speed when on team land"),
    STRENGTH(Material.COPPER_SWORD,"Strength","Teammates get strength when on team land"),
    ;


    private final Material icon;
    private final int cost;
    private final String description;
    private final String displayname;

    TeamPowerupType(Material icon, String displayname, String description){
        this.icon = icon;
        this.displayname = displayname;
        this.description = description;
        this.cost = 1500;
    }

    TeamPowerupType(Material icon, String displayname, String description, int cost){
        this.icon = icon;
        this.displayname = displayname;
        this.description = description;
        this.cost = cost;
    }

    public Material getIcon(){
        return icon;
    }

    public String getDisplayname(){
        return displayname;
    }

    public String getDescription(){
        return description;
    }

    public int getCost(){
        return cost;
    }
}

