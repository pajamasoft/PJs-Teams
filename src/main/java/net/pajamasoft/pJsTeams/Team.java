package net.pajamasoft.pJsTeams;

import net.pajamasoft.pjcomputers.*;
import org.bukkit.Chunk;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;

import java.util.*;

import static net.pajamasoft.pJsTeams.PJsTeams.*;
import static net.pajamasoft.pjLib.PJLib.*;

public class Team {


    private TeamsPlayer captain;
    private UUID owner_id;
    private List<TeamsPlayer> members = new ArrayList<>();
    private List<TeamsPlayer> captains = new ArrayList<>();
    private List<TeamWarp> warps = new ArrayList<>();
    private List<SmartDevice> devices = new ArrayList<>();
    private int max_members;
    private int team_id = -1;
    private int max_claims;
    private String team_name;
    private ItemStack banner = new ItemStack(Material.WHITE_BANNER,1);
    private BannerMeta design = (BannerMeta)banner.getItemMeta();
    private String description = "This is our new team!";
    private List<Chunk> territory = new ArrayList<>();
    private List<TeamPowerupType> powerups = new ArrayList<>();
    private List<TeamPowerupType> active_powerups = new ArrayList<>();
    private long creation_timestamp;
    private int balance = 0;
    private PJsTeams teams;;
    private TeamWarp townWarp = null;
    private List<TeamPermission> captainPerms = new ArrayList<>();
    private List<TeamPermission> memberPerms = new ArrayList<>();
    private List<TeamRank> ranks = new ArrayList<>();
    private TeamRank defaultRank = new TeamRank("Member",Material.COPPER_HELMET, DyeColor.LIGHT_GRAY);
    private TeamRank captainRank = new TeamRank("Captain",Material.NETHERITE_HELMET,DyeColor.RED);



    public Team(PJsTeams teams, UUID owner_id, String name){
        team_name = name;
        this.owner_id = owner_id;
        creation_timestamp = System.currentTimeMillis();
        this.teams = teams;
        captain = teams.findPlayer(owner_id);
        ItemStack banner = genRandomBanner();
        this.banner = banner;
        max_claims = pluginConfig.defaultNumClaims;
        ranks.add(captainRank);
        ranks.add(defaultRank);
    }




    // Getters
    public TeamsPlayer getCaptain(){
        return teams.findPlayer(owner_id);
    }

    public UUID getOwnerID(){
        return owner_id;
    }

    public List<TeamsPlayer> getMembers(){
        return members;
    }
    public int getBalance(){
        return balance;
    }

    public List<TeamPowerupType> getPowerUps(){
        return powerups;
    }
    public List<TeamPowerupType> getActivePowerups(){
        return active_powerups;
    }
    public List<TeamRank> getRanks(){
        return ranks;
    }
    public TeamRank getDefaultRank(){
        return defaultRank;
    }
    public TeamRank getCaptainRank(){
        return captainRank;
    }
    public List<TeamsPlayer> getOrderedMembers(){
        List<TeamsPlayer> ordered = new ArrayList<>();
        ordered.add(captain);
        List<TeamsPlayer> unranked = new ArrayList<>(members);
        unranked.remove(captain);
        unranked.removeAll(captains);
        ordered.addAll(captains);
        ordered.addAll(unranked);

        List<TeamsPlayer> offline = new ArrayList<>();

        for(int i=0;i<ordered.size();i++){ // Shift all offline players to the end
            TeamsPlayer p = ordered.get(i);
            if(p != null) {
                if (!p.isOnline()) {
                    ordered.remove(p);
                    offline.add(p);
                    i--;
                }
            }
        }

        ordered.addAll(offline);

        return ordered;
    }
    public int getID(){
        return team_id;
    }
    public int getLevel(){
        return members.size() + territory.size();
    }
    public String getName(){
        return team_name;
    }
    public int getMaxMembers(){
        return max_members;
    }
    public int getNumberOfMembers(){
        return members.size();
    }
    public ItemStack getBanner(){
        return banner;
    }
    public BannerMeta getDesign(){
        return design;
    }
    public List<Chunk> getTerritory(){
        return territory;
    }
    public String getDescription(){
        return description;
    }
    public List<TeamsPlayer> getCaptains(){
        return captains;
    }
    public List<TeamWarp> getWarps(){
        return warps;
    }
    public String toString(){
        return team_name;
    }
    public List<SmartDevice> getSmartDevices(){
        return devices;
    }
    public int getMaxWarps(){
        return getNumberOfMembers() * pluginConfig.warpsPerNewMember + pluginConfig.defaultNumTeamWarps;
    }
    public int getNumWarpsLeft(){
        return getMaxWarps() - warps.size();
    }
    public int getMaxClaims(){
        return max_claims;
    }
    public int getClaimsLeft(){
        return getMaxClaims() - territory.size();
    }
    public TeamWarp getTownWarp(){
        return townWarp;
    }
    public List<TeamPermission> getMemberPerms(){
        return memberPerms;
    }
    public List<TeamPermission> getCaptainPerms(){
        return captainPerms;
    }
    public TeamRank findRank(String name){
        for(TeamRank rank:ranks)
            if(rank.getName().equalsIgnoreCase(name))
                return rank;
        return null;
    }









    // Evaluators
    public boolean isOwner(TeamsPlayer tp){
        return owner_id.equals(tp.getID());
    }
    public boolean equals(Team t){
        if(t == null)
            return false;
        return t.getID() == team_id;
    }
    public boolean isMember(TeamsPlayer tp){
        return tp.getTeamID() == team_id;
    }
    public boolean isClaimable(Chunk c){
        if(!protection.containsKey(c))
            if(territory.size() < max_claims)
                return true;
        return false;
    }
    public boolean canRemoveRank(TeamRank r){
        if(ranks.size() < 3 || captainRank.equals(r) || defaultRank.equals(r))
            return false;
        return true;
    }

    public boolean canAddWarps(){
        return warps.size() < 36 && warps.size() < members.size() + 3;
    }
    public boolean hasPowerUp(TeamPowerupType powerup){
        return powerups.contains(powerup);
    }
    public boolean isPowerupActive(TeamPowerupType powerup){
        if(hasPowerUp(powerup))
            return active_powerups.contains(powerup);
        return false;
    }
    public boolean canClaimMore(){
        return territory.size() < max_claims && max_claims < 36;
    }




    // Setters
    public void add(TeamsPlayer tp){
        if(!members.contains(tp) && members.size()<pluginConfig.maxNumMembers) {
            members.add(tp);
            tp.setTeam(this);
            tp.setRank(defaultRank);

            for(TeamsPlayer member:members) {
                if(!member.equals(tp)) {
                    member.sendMessage("Player §e§l" + tp.getName() + " §ahas just joined the team!");
                    playSound(member.getPlayer(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                }
            }

            if(members.size() > 1)
                setMaxClaims(getMaxClaims() + pluginConfig.claimsPerNewMember);
        }
    }

    public void remove(TeamsPlayer tp){
        if(tp.getTeam() == null)
            saver.loadProfile(tp.getID());
        if(tp.getTeam().equals(this)){
            members.remove(tp);
            captains.remove(tp);

            if(isOwner(tp)) {
                for(TeamsPlayer p : members) {
                    if(p.hasPermission(TeamPermission.EDIT_TEAM)) {
                        owner_id = p.getID();
                        return;
                    }
                }
                if(!members.isEmpty())
                    owner_id = members.getFirst().getID();
                else disband();
            }

            tp.setTeam(null);
            tp.setTeamID(-1);

            tp.setChatMode(ChatMode.GLOBAL);
            tp.sendError("You have been removed from your team.");
            teams.openMenu(tp.getPlayer(),TeamsMenuType.MAIN);
            messagePlayers("§e"+tp.getName()+" §chas been removed from the team");
            setMaxClaims(getMaxClaims() - 9);
        }
    }

    public void promote(TeamsPlayer member){
        int tier = ranks.indexOf(member.getRank());
        if(tier > 1) {
            TeamRank newRank = ranks.get(tier - 1);
            member.setRank(newRank);
            if(member.isOnline()) {
                member.getPlayer().playSound(member.getPlayer().getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                member.sendMessage("§aYou have been promoted to rank §e"+newRank.getColoredName()+"§a!");
            }
        }
    }

    public void demote(TeamsPlayer member){
        int tier = ranks.indexOf(member.getRank());
        if(tier < ranks.size() - 1) {
            TeamRank newRank = ranks.get(tier + 1);
            member.setRank(newRank);
            if(member.isOnline()) {
                member.getPlayer().playSound(member.getPlayer().getLocation(), Sound.ENTITY_VILLAGER_HURT, 1, 1);
                member.sendMessage("§cYou have been §edemoted §cto rank "+newRank.getColoredName()+"§c!");
            }
        }
    }

    public void setBalance(int amount){
        balance = amount;
    }

    public void addBalance(int amount){
        balance += amount;
    }

    public void updateDesign(BannerMeta design){
        this.design = design;
        banner.setItemMeta(design);
    }
    public void setBannerType(Material mat){
        banner.setType(mat);
    }
    public void setMaxMembers(int max){
        max_members = max;
    }
    public void setName(String name){
        team_name = name;
    }
    public void setDescription(String desc){
        description = desc;
    }
    public void setCaptain(TeamsPlayer captain){
        this.captain = captain;
        captain.setRank(captainRank);
    }
    public void setDefaultRank(TeamRank rank){
        defaultRank = rank;
    }
    public void setCaptainRank(TeamRank rank){
        captainRank = rank;
    }
    public void setMaxClaims(int amt){
        max_claims = amt;
        if(max_claims > 144)
            max_claims = 144;
    }
    public void claimChunk(Chunk c){
        territory.add(c);
        protection.put(c,this);
    }
    public void unclaimChunk(Chunk c){
        if(territory.contains(c)) {
            // Remove all team devices and warps within the chunk
            warps.removeIf(w -> w.getLocation().getChunk().equals(c));
            teams.town_warps.removeIf(w->w.getLocation().getChunk().equals(c));
            devices.removeIf(d->d.getLoc().getChunk().equals(c));
            territory.remove(c);
            protection.remove(c);
        }
    }
    public void setID(int id){
        team_id = id;
    }
    public void setBanner(ItemStack i){
        banner = i;
        if(banner.hasItemMeta()){
            BannerMeta meta = (BannerMeta)banner.getItemMeta();
            design = meta;
        }
    }
    public void setTownWarp(TeamWarp warp){
        townWarp = warp;
    }
    public void disband(){
        for(TeamsPlayer tp:members) {
            if(tp.getActiveMenu() != TeamsMenuType.NONE || tp.getActiveMenu() != TeamsMenuType.MAIN)
                teams.openMenu(tp.getPlayer(),TeamsMenuType.MAIN);
            playSound(tp.getPlayer(),Sound.BLOCK_LAVA_EXTINGUISH,1,1);
            tp.sendError("Your team has been disbanded.");
            tp.setRank(null);
        }
        long delay = System.currentTimeMillis();
        while(!members.isEmpty()) {
            remove(members.getFirst());
            if(System.currentTimeMillis()-delay >= 3000)
                break;
        }

        for(Chunk c:territory)
            protection.remove(c);
        for(TeamsPlayer p: teams.getPlayers())
            if(p.getActiveMenu() == TeamsMenuType.MAIN)
                teams.openMenu(p.getPlayer(),TeamsMenuType.MAIN);
        all_teams.remove(team_id);
    }

    public void messagePlayers(String msg, Sound sound){
        for(TeamsPlayer p:members) {
            Player pl = p.getPlayer();
            p.sendMessage(msg);
            if(sound != null && pl != null)
                pl.playSound(pl.getLocation(),sound,0.5F,1);
        }
    }

    public void messagePlayers(String msg){
        messagePlayers(msg,null);
    }

    public void removeRank(TeamRank rank){
        if(defaultRank != rank) {
            ranks.remove(rank);
            for (TeamsPlayer member : members)
                member.setRank(defaultRank);
        }

    }
}