package net.pajamasoft.pJsTeams;

import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static net.pajamasoft.pJsTeams.PJsTeams.*;
import static net.pajamasoft.pjLib.PJLib.readLocation;
import static net.pajamasoft.pjLib.PJLib.saveLocation;

public class TeamsSaveManager {

    private FileConfiguration teamConfigFC;
    private FileConfiguration playerConfigFC;
    private FileConfiguration config;
    private TeamsPluginConfig pluginConfig;
    PJsTeams teams;

    public TeamsSaveManager(PJsTeams teams, TeamsPluginConfig pluginConfig){
        this.teams = teams;
        this.pluginConfig = pluginConfig;
        config = teams.config;
        teamConfigFC = teams.teamsConfig;
        playerConfigFC = teams.playerConfig;
    }

    public void loadTeams(){
        int i = 0;
        while(teamConfigFC.get(i+"") != null){
            UUID ownerid = UUID.fromString(teamConfigFC.getString(i+".owner"));
            String name = teamConfigFC.getString(i+".name");
            List<Chunk> chunks = new ArrayList<>();

            Team t = new Team(teams,ownerid,name);
            t.getRanks().clear();

            List<TeamWarp> warps = t.getWarps();
            List<TeamsPlayer> members = t.getMembers();

            int iter = 0;
            while(teamConfigFC.get(i+".territory."+iter) != null){
                int x = teamConfigFC.getInt(i+".territory."+iter+".x");
                int z = teamConfigFC.getInt(i+".territory."+iter+".z");
                World world = Bukkit.getWorld(teamConfigFC.getString(i+".territory."+iter+".world"));
                try {
                    Chunk c = world.getChunkAt(x, z);
                    chunks.add(c);
                    protection.put(c,t);
                }catch(Exception ex){
                    //
                }
                iter++;
            }

            iter = 0;
            while(teamConfigFC.get(i+".warps."+iter) != null){
                Location loc = readLocation(teamConfigFC,i+".warps."+iter+".location");
                String wname = teamConfigFC.getString(i+".warps."+iter+".name");
                Material icon = Material.valueOf(teamConfigFC.getString(i+".warps."+iter+".icon"));
                warps.add(new TeamWarp(null,wname,icon,loc));
                iter++;
            }

            List<TeamRank> ranks = t.getRanks();
            iter = 0;
            while(teamConfigFC.get(i+".ranks."+iter) != null){
                String path = i+".ranks."+iter+".";
                String rankname = teamConfigFC.getString(path + "name");
                Material icon = Material.valueOf(teamConfigFC.getString(path + "icon"));
                DyeColor color = DyeColor.valueOf(teamConfigFC.getString(path + "color"));
                TeamRank r = new TeamRank(rankname,icon,color);

                for(TeamPermission perm:TeamPermission.values()){
                    if(teamConfigFC.get(path+"perms."+perm.name()) != null)
                        r.getPerms().add(perm);
                }
                ranks.add(r);
                iter++;
            }

            iter = 0;
            while(teamConfigFC.get(i+".members."+iter) != null) {
                UUID id2 = UUID.fromString(teamConfigFC.getString(i + ".members." + iter + ".id"));
                TeamsPlayer tp2 = loadProfile(id2);
                members.add(tp2);
                tp2.setRank(t.findRank(teamConfigFC.getString(i + ".members." + iter + ".rank")));
                tp2.setTeam(t);
                iter++;
            }

            List<TeamPowerupType> powerups = t.getPowerUps();
            List<TeamPowerupType> active_powerups = t.getActivePowerups();
            for(int y=0;y< teams.all_powerups.size();y++) {
                if (teamConfigFC.get(i + ".powerups." + teams.all_powerups.get(y)) != null)
                    powerups.add(teams.all_powerups.get(y));
                if(teamConfigFC.getBoolean(i+".active_powerups."+teams.all_powerups.get(y)))
                    active_powerups.add(teams.all_powerups.get(y));
            }

            if(teamConfigFC.get(i+".max_claims") != null)
                t.setMaxClaims(teamConfigFC.getInt(i+".max_claims"));

            t.setDescription(teamConfigFC.getString(i+".description"));
            t.setBanner(teamConfigFC.getItemStack(i+".banner"));
            t.setCaptainRank(t.findRank(teamConfigFC.getString(i+".captain_rank")));
            t.setCaptain(teams.findPlayer(ownerid));
            t.setDefaultRank(t.findRank(teamConfigFC.getString(i+".default_rank")));
            t.setBalance(teamConfigFC.getInt(i+".balance"));
            t.setID(teamConfigFC.getInt(i+".id"));
            t.getTerritory().addAll(chunks);
            all_teams.put(t.getID(),t);
            i++;
        }
    }

    public void saveTeams(){
        final List<Integer> teamIDs = all_teams.keySet().stream().toList();
        for(int i = 0; i< all_teams.size(); i++){
            int id = teamIDs.get(i);
            Team t = all_teams.get(id);
            List<Chunk> territory = t.getTerritory();
            List<TeamWarp> warps = t.getWarps();
            List<TeamsPlayer> members = t.getMembers();
            List<TeamRank> ranks = t.getRanks();
            teamConfigFC.set(i+".owner", t.getOwnerID().toString());
            teamConfigFC.set(i+".name", t.getName());
            teamConfigFC.set(i+".description", t.getDescription());
            teamConfigFC.set(i+".banner", t.getBanner());
            teamConfigFC.set(i+".id",t.getID());
            teamConfigFC.set(i+".balance",t.getBalance());
            teamConfigFC.set(i+".max_claims",t.getMaxClaims());
            teamConfigFC.set(i+".default_rank",t.getDefaultRank().getName());
            teamConfigFC.set(i+".captain_rank",t.getCaptainRank().getName());

            // Clean up unclaimed territories
            int x = territory.size();
            while(teamConfigFC.get(i+".territory."+x)!=null) {
                teamConfigFC.set(i + ".territory." + x, null);
                x++;
            }

            for(int y=0; y<territory.size(); y++){
                Chunk c = territory.get(y);
                teamConfigFC.set(i+".territory."+y+".world", c.getWorld().getName());
                teamConfigFC.set(i+".territory."+y+".x", c.getX());
                teamConfigFC.set(i+".territory."+y+".z", c.getZ());
            }

            // Clean up removed members
            x = members.size();
            while(teamConfigFC.get(i+".members."+x) != null){
                teamConfigFC.set(i+".members."+x,null);
                x++;
            }

            // Clean up deleted ranks
            x = ranks.size();
            while(teamConfigFC.get(i+".ranks."+x)!=null) {
                teamConfigFC.set(i + ".ranks." + x, null);
                x++;
            }

            // Preserves rank order
            for(int y=0; y<ranks.size(); y++){
                TeamRank r = ranks.get(y);
                String path = i+".ranks."+y+".";
                teamConfigFC.set(path+"name", r.getName());
                teamConfigFC.set(path+"icon", r.getIcon().name());
                teamConfigFC.set(path+"color", r.getColor().name());

                for(TeamPermission perm:TeamPermission.values()){
                    if(r.getPerms().contains(perm)){
                        teamConfigFC.set(path+"perms."+perm.name(), true);
                    }
                    else teamConfigFC.set(path+"perms."+perm.name(), null);
                }
            }

            // Save powerups
            for(int y=0;y<t.getPowerUps().size();y++)
                teamConfigFC.set(i+".powerups."+t.getPowerUps().get(y),true);

            // Set all powerups to disabled first
            for(int y=0;y<all_powerups.size();y++)
                teamConfigFC.set(i+".active_powerups."+all_powerups.get(y),false);
            // Save only the unlocked ones that are active
            for(int y=0;y<t.getActivePowerups().size();y++)
                teamConfigFC.set(i+".active_powerups."+t.getActivePowerups().get(y),true);


            for(int y=0;y<members.size();y++) {
                TeamsPlayer member = members.get(y);
                teamConfigFC.set(i + ".members." + y +".id",member.getID().toString());
                teamConfigFC.set(i + ".members." + y +".rank",member.getRank().getName());
            }

            // Clean up deleted warps
            x = warps.size();
            while(teamConfigFC.get(i+".warps."+x)!=null) {
                teamConfigFC.set(i + ".warps." + x, null);
                x++;
            }

            for(int y=0;y<warps.size();y++){
                TeamWarp warp = warps.get(y);
                teamConfigFC.set(i+".warps."+y+".icon",warp.getIcon().name());
                teamConfigFC.set(i+".warps."+y+".name",warp.getName());
                saveLocation(warp.getLocation(), teamConfigFC,i+".warps."+y+".location");
            }
        }

        // Clean up disbanded teams
        int x = all_teams.size();
        while(teamConfigFC.get(x+"")!=null){
            teamConfigFC.set(x+"",null);
            x++;
        }

    }

    public void loadProfiles(){
        int x = 0;
        while(config.get("unique_players."+x) != null){
            UUID id = UUID.fromString(config.getString("players."+x));
            loadProfile(id);
            TeamsPlayer tp = teams.findPlayer(id);
            x++;
        }
    }

    public TeamsPlayer loadProfile(UUID id){
        OfflinePlayer player = Bukkit.getOfflinePlayer(id);
        if(playerMap.containsKey(id)){
            if (player.getPlayer() != null) { // Player already loaded, don't try loading again
                TeamsPlayer tp = playerMap.get(id);
                tp.setPlayer(player.getPlayer());
                pointPlayer(tp);
            }
            return playerMap.get(id);
        }
        TeamsPlayer tp = new TeamsPlayer(teams, id);

        // Load individual TeamsPlayer data
        //
        if(playerConfigFC.get(id+".teamid") != null)
            tp.setTeamID(playerConfigFC.getInt(id + ".teamid"));

        playerMap.put(id, tp);
        if(tp.getPlayer() == null)
            tp.setPlayer(Bukkit.getPlayer(id));
        pointPlayer(tp);
        return tp;
    }

    public void pointPlayer(TeamsPlayer tp) {
        Team t = all_teams.get(tp.getTeamID());
        if (t != null && t.getID() == tp.getTeamID()) {
            tp.setTeam(t);
            t.add(tp);
            if (tp.getID().equals(t.getOwnerID()))
                t.setCaptain(tp);
        }
    }

    public void loadPluginConfig(){
        pluginConfig.maxNumTeams = config.getInt("maxNumTeams",pluginConfig.maxNumTeams);
        pluginConfig.maxNumRanks = config.getInt("maxRanksPerTeam",pluginConfig.maxNumRanks);
        pluginConfig.maxNumMembers = config.getInt("maxMembersPerTeam",pluginConfig.maxNumMembers);
        pluginConfig.defaultNumClaims = config.getInt("startingNumberOfClaims",pluginConfig.defaultNumClaims);
        pluginConfig.maxNumClaims = config.getInt("maxClaimsPerTeam",pluginConfig.maxNumClaims);
        pluginConfig.claimsPerNewMember = config.getInt("claimsPerNewMember",pluginConfig.claimsPerNewMember);
        pluginConfig.chatModeration = config.getBoolean("enableChatModeration",pluginConfig.chatModeration);
        pluginConfig.worldName = config.getString("mainWorldName",pluginConfig.worldName);
        pluginConfig.defaultNumTeamWarps = config.getInt("startingNumberOfWarps",pluginConfig.defaultNumTeamWarps);
        pluginConfig.costPerAdditionalClaim = config.getInt("costPerAdditionalClaim",pluginConfig.costPerAdditionalClaim);
        pluginConfig.warpsPerNewMember = config.getInt("warpsPerNewMember",pluginConfig.warpsPerNewMember);
    }

    public void savePluginConfig(){
        config.set("maxNumTeams",pluginConfig.maxNumTeams);
        config.set("maxRanksPerTeam",pluginConfig.maxNumRanks);
        config.set("maxMembersPerTeam",pluginConfig.maxNumMembers);
        config.set("startingNumberOfClaims",pluginConfig.defaultNumClaims);
        config.set("maxClaimsPerTeam",pluginConfig.maxNumClaims);
        config.set("claimsPerNewMember",pluginConfig.claimsPerNewMember);
        config.set("enableChatModeration",pluginConfig.chatModeration);
        config.set("mainWorldName",pluginConfig.worldName);
        config.set("startingNumberOfWarps",pluginConfig.defaultNumTeamWarps);
        config.set("costPerAdditionalClaim",pluginConfig.costPerAdditionalClaim);
        config.set("warpsPerNewMember",pluginConfig.warpsPerNewMember);
    }

    public void savePlayers(){
        for(UUID id:playerMap.keySet()){
            saveProfile(id);
        }
    }

    public void saveProfile(UUID id){
        TeamsPlayer tp = playerMap.get(id);

        // Save individual TeamsPlayer info
        //
        playerConfigFC.set(id+".teamid",tp.getTeamID());
        if(tp.getRank() != null)
            playerConfigFC.set(id+".rank",tp.getRank().getName());
        else playerConfigFC.set(id+".rank",null);
    }

    public void saveTownWarps(){
        int x = 0;
        for(TeamWarp warp: town_warps){
            saveLocation(warp.getLocation(), teamConfigFC,"public_warps."+x+".location");
            teamConfigFC.set("public_warps."+x+".team",warp.getTeam().getID());
            teamConfigFC.set("public_warps."+x+".icon",warp.getIcon().name());
            teamConfigFC.set("public_warps."+x+".name",warp.getName());
            x++;
        }
        // Clean up deleted warps
        while(teamConfigFC.get("public_warps."+x) != null){
            teamConfigFC.set("public_warps."+x,null);
            x++;
        }
    }

    public void loadTownWarps(){
        int x = 0;
        while(teamConfigFC.get("public_warps."+x)!=null){
            int id = Integer.parseInt(teamConfigFC.getString("public_warps."+x+".team"));
            Material icon = Material.valueOf(teamConfigFC.getString("public_warps."+x+".icon"));
            Location loc = readLocation(teamConfigFC,"public_warps."+x+".location");
            String name = teamConfigFC.getString("public_warps."+x+".name");
            if(all_teams.containsKey(id)){
                Team t = all_teams.get(id);
                TeamWarp w = new TeamWarp(t,name,loc);
                w.setIcon(icon);
                town_warps.add(w);
            }
            x++;
        }
    }
}
