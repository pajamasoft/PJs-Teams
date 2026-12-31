package net.pajamasoft.pJsTeams;

import net.pajamasoft.pjcomputers.Warp;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;

public class TeamWarp {

    private String name = "Warp";
    private Material icon = Material.ENDER_PEARL;
    private Location loc;
    private long timestamp = System.currentTimeMillis();
    private Team team;

    public TeamWarp(Team team, String name, Material icon, Location loc){
        this.team = team;
        this.name = name;
        this.icon = icon;
        this.loc = loc;
    }
    public TeamWarp(Team team, Location loc){
        this.team = team;
        this.loc = loc;
    }

    public TeamWarp(Team team){
        this.team=team;
    }

    public TeamWarp(Team team, String name, Location loc){
        this.team = team;
        this.name = name;
        this.loc = loc;
    }

    //GETTERS//
    public Team getTeam(){
        return team;
    }
    public String getName(){
        return name;
    }
    public Location getLocation(){
        return loc;
    }
    public Material getIcon(){
        return icon;
    }

    public String toString(){
        return "WARP{"+name+",WORLD:"+getLocation().getWorld()+"}";
    }
    public long getTimestamp(){
        return timestamp;
    }




    //SETTERS//
    public void setTeam(Team team){
        this.team = team;
    }
    public void setIcon(Material icon){
        this.icon = icon;
    }
    public void setName(String name){
        this.name = name;
    }
    public void setLocation(Location loc){
        this.loc = loc;
    }


    public boolean equals(TeamWarp w){
        if(w == null)
            return false;
        if(loc.getWorld().equals(w.getLocation().getWorld()))
            return loc.distance(w.getLocation()) <= 5 && team.equals(w.getTeam()) && name.equals(w.getName());
        return false;
    }
}
