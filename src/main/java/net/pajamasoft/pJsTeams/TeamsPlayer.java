package net.pajamasoft.pJsTeams;

import net.pajamasoft.pjcomputers.PJComputers;
import net.pajamasoft.pjcomputers.PJPlayer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.UUID;

import static net.pajamasoft.pJsTeams.PJsTeams.all_teams;
import static net.pajamasoft.pjLib.PJLib.*;

public class TeamsPlayer {

    PJsTeams teams;
    Player p;
    OfflinePlayer op;
    UUID id;

    private int teamid = -1;
    private Team active_team = null;
    private Team team;
    private int territory_page = 0;
    private int last_territory = -1;
    private String rename_team = null;
    private String rename_team_description = null;
    private TeamRank rename_rank = null;
    private TeamWarp rename_team_warp = null;
    private TeamsMenuType active_menu = TeamsMenuType.NONE;
    private TeamsMenuType last_page = TeamsMenuType.NONE;
    private TeamRank rank = null;
    private ChatMode chatmode = ChatMode.GLOBAL;
    private TeamRank selectedRank = null;
    private TeamsPlayer selectedPlayer = null;

    private TeamRequest request = null;
    private PJComputers computer;

    public TeamsPlayer(PJsTeams teams, UUID id){
        this.id = id;
        p = Bukkit.getPlayer(id);
        op = Bukkit.getOfflinePlayer(id);
        this.teams = teams;
        this.computer = teams.computer;
    }


    // GETTERS
    public Team getTeam(){
        return team;
    }
    public boolean hasTeam(){
        return team != null;
    }
    public String getRenameTeamDescription(){
        return rename_team_description;
    }
    public TeamRank getRenameRank(){
        return rename_rank;
    }
    public UUID getID(){
        return id;
    }
    public boolean isOwner(){
        if(team!=null)
            if(team.isOwner(this))
                return true;
        return false;
    }
    public boolean isRenaming(){
        return rename_rank != null || rename_team != null || rename_team_description != null || rename_team_warp != null;
    }
    public int getTeamID(){
        return teamid;
    }
    public Team getActiveTeam(){
        return active_team;
    }
    public boolean canInvitePlayer(TeamsPlayer guest){
        if(hasPermission(TeamPermission.INVITE_MEMBERS))
            if(team.getNumberOfMembers() < 36)
                if(guest.getTeam() == null)
                    return true;
        return false;
    }
    public int getLastTerritory(){
        return last_territory;
    }
    public int getTerritoryPage(){
        return territory_page;
    }
    public TeamsMenuType getLastPage()
    {
        return last_page;
    }
    public boolean isOnline()
    {
        return  op.isOnline();
    }
    public String getName(){
        if(computer != null)
        {
            PJPlayer pjp = computer.findPlayer(id);
            return pjp.getFormattedName();
        }
        return op.getName();
    }
    public Player getPlayer(){
        return p;
    }
    public OfflinePlayer getOfflinePlayer()
    {
        return op;
    }
    public String getRenameTeam(){
        return rename_team;
    }
    public TeamWarp getRenameTeamWarp(){
        return rename_team_warp;
    }
    public TeamsMenuType getActiveMenu(){
        return active_menu;
    }
    public TeamRequest getRequest(){
        return request;
    }
    public ChatMode getChatMode(){
        return chatmode;
    }
    public int getBalance(){
        if(computer != null && computer.findPlayer(id) != null){
            PJPlayer pjp = computer.findPlayer(id);
            return pjp.getBalance();
        }
        else return countItem(p.getInventory(), Material.EMERALD);
    }
    public TeamRank getRank()
    {
        return rank;
    }
    public boolean hasPermission(TeamPermission perm){
        if(team == null || rank == null)
            return false;
        if(rank == team.getCaptainRank())
            return true;
        return rank.getPerms().contains(perm);
    }
    public boolean canManageMembers(){
        return hasPermission(TeamPermission.REMOVE_MEMBERS) || hasPermission(TeamPermission.PROMOTE_MEMBERS);
    }
    public boolean canBePromoted(){
        if(team == null || rank == null)
            return false;
        return team.getRanks().indexOf(rank) >= 2;
    }
    public boolean canBeDemoted(){
        if(team == null || rank == null || rank.equals(team.getCaptainRank()))
            return false;
        return team.getRanks().indexOf(rank) < team.getRanks().size() - 1;
    }
    public boolean canPromote(TeamsPlayer tp2){
        if(tp2 == null || tp2.getTeam() == null || tp2.getRank() == null)
            return false;
        return hasPermission(TeamPermission.PROMOTE_MEMBERS) && tp2.canBePromoted() && team.getRanks().indexOf(tp2.getRank()) + 1 > team.getRanks().indexOf(rank);
    }
    public boolean canDemote(TeamsPlayer tp2){
        if(tp2 == null || tp2.getTeam() == null || tp2.getRank() == null)
            return false;
        return hasPermission(TeamPermission.PROMOTE_MEMBERS) && tp2.canBeDemoted() && team.getRanks().indexOf(tp2.getRank()) > team.getRanks().indexOf(rank);
    }
    public TeamRank getSelectedRank(){
        return selectedRank;
    }
    public TeamsPlayer getSelectedPlayer(){
        return selectedPlayer;
    }



    // SETTERS
    public void setTeam(Team team){
        this.team = team;
        if(team != null)
            teamid = team.getID();
        else teamid = -1;
    }
    public void setTeamID(int id){
        teamid = id;
    }
    public void setLastTerritory(int id){
        last_territory = id;
    }
    public void setRenameTeam(String name){
        rename_team = name;
    }
    public void setRenameTeamDescription(String desc){
        rename_team_description = desc;
    }
    public void setRenameTeamWarp(TeamWarp warp){
        rename_team_warp = warp;
    }
    public void setRenameRank(TeamRank rank){
        rename_rank = rank;
    }
    public void setActiveTeam(Team t){
        active_team = t;
    }
    public void addTerritoryPage(int amt){
        if(territory_page + amt < 0)
            return;
        if(team.getTerritory().size() < (territory_page + amt) * 36)
            return;
        territory_page += amt;
    }
    public void setPlayer(Player player)
    {
        p = player;
    }
    public void setActiveMenu(TeamsMenuType menu){
        active_menu = menu;
    }
    public void setLastPage(TeamsMenuType menu){
        last_page = menu;
    }
    public void setRequest(TeamRequest request)
    {
        this.request = request;
    }
    public void setRank(TeamRank rank){
        this.rank = rank;
    }
    public void setChatMode(ChatMode mode){
        this.chatmode = mode;
    }
    public void cycleChatMode(){
        int current = chatmode.ordinal();
        current ++;
        if(current >= ChatMode.values().length)
            current = 0;
        chatmode = ChatMode.values()[current];
        if(chatmode == ChatMode.PRIVATE && !hasPermission(TeamPermission.PRIVATE_CHAT))
            cycleChatMode();;
    }
    public void setSelectedRank(TeamRank r){
        selectedRank = r;
    }
    public void setSelectedPlayer(TeamsPlayer tp){
        selectedPlayer = tp;
    }



    // UTIL
    public void sendError(String msg){
        teams.cooldown.putIfAbsent(id,0L);

        if(System.currentTimeMillis() - teams.cooldown.get(id) >= 500) {
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
            p.sendMessage("§c" + msg);
            teams.cooldown.put(id,System.currentTimeMillis());
        }
    }
    public void sendMessage(String msg){
        if(isOnline())
            p.sendMessage("§a"+msg);
    }
}
