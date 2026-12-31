package net.pajamasoft.pJsTeams;

import org.bukkit.Material;

public enum TeamPermission {

    CLAIM(Material.MAP, "Allows claiming new land for the team"),
    CREATE_TOWN_WARP(Material.BELL, "Allows creating a Town Warp on behalf of your team"),
    CREATE_WARP(Material.ENDER_EYE, "Allows creating new Team Warps"),
    EDIT_TEAM(Material.COMMAND_BLOCK, "Allows modifying team appearance"),
    EDIT_TOWN_WARP(Material.TORCH,"Allows editing your Town Warp"),
    IMPORTANT_CHAT(Material.REDSTONE_TORCH, "Messages sent in team chat will make a noise"),
    INVITE_MEMBERS(Material.OAK_BOAT, "Allows inviting others to join the team"),
    MANAGE_WARP(Material.END_PORTAL_FRAME, "Allows modifying/deleting of Team Warps"),
    PRIVATE_CHAT(Material.TRIPWIRE_HOOK, "Receive chats from the 'Private' chat mode"),
    PROMOTE_MEMBERS(Material.GOLDEN_HELMET, "Allows promoting members to any rank below their own"),
    REMOVE_CLAIM(Material.COPPER_SHOVEL, "Allows unclaiming of team land"),
    REMOVE_MEMBERS(Material.MANGROVE_BOAT, "Allows removing members below their own rank"),
    SILENT_ALARM(Material.NOTE_BLOCK, "This rank will receive notifications from the Silent Alarm power-up"),
    TOGGLE_POWERUP(Material.REPEATER, "Allows toggling territory power-ups on and off"),
    ;

    private final Material icon;
    private final String description;

    TeamPermission(Material icon, String description){
        this.icon = icon;
        this.description = description;
    }

    public Material getIcon(){
        return icon;
    }
    public String getDescription() {
        return description;
    }
}
