package net.pajamasoft.pJsTeams;

import org.bukkit.DyeColor;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

import static net.pajamasoft.pjLib.PJLib.getTextColor;

public class TeamRank {

    private Material icon;
    private String name;
    private List<TeamPermission> perms = new ArrayList<>();
    private DyeColor color;

    public TeamRank(){

    }

    public TeamRank(String name, Material icon, DyeColor color){
        this.name = name;
        this.icon = icon;
        this.color = color;
    }


    // GETTERS
    public String getName(){
        return name;
    }
    public List<TeamPermission> getPerms(){
        return perms;
    }
    public Material getIcon(){
        return icon;
    }
    public DyeColor getColor(){
        return color;
    }
    public String getColoredName(){
        return getTextColor(color) + "§l" + name;
    }


    // SETTERS
    public void setName(String name){
        this.name = name;
    }
    public void setIcon(Material icon){
        this.icon = icon;
    }
    public void setColor(DyeColor color){
        this.color = color;
    }


    public boolean equals(TeamRank r){
        return r.getName().equals(this.name);
    }
}
