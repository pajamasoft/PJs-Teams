package net.pajamasoft.pJsTeams;

import com.destroystokyo.paper.event.entity.CreeperIgniteEvent;
import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.event.player.PlayerItemFrameChangeEvent;
import net.kyori.adventure.text.TextComponent;
import net.pajamasoft.pjcomputers.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;

import java.util.*;

import static net.pajamasoft.pJsTeams.PJsTeams.*;
import static net.pajamasoft.pjLib.PJLib.*;

public class listener implements Listener {

    private PJsTeams teams;
    private PJComputers computer;

    public listener(PJsTeams teams)
    {
        this.teams = teams;
        this.computer = teams.computer;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e)
    {
        Player p = e.getPlayer();
        UUID id = p.getUniqueId();

        saver.loadProfile(id);
        TeamsPlayer tp = teams.findPlayer(id);

        if(tp == null)
            return;

        Chunk c = p.getLocation().getChunk();

        teams.runPlayerTask(tp);

        if(protection.containsKey(c))
            tp.setLastTerritory(protection.get(c).getID());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e){
        Player p = e.getPlayer();
        UUID id = p.getUniqueId();
        TeamsPlayer tp = teams.findPlayer(p.getUniqueId());
        if(tp == null)
            return;
    }

    @EventHandler
    public void onCloseInv(InventoryCloseEvent e) {
        Player p = (Player) e.getPlayer();
        UUID id = p.getUniqueId();
        TeamsPlayer tp = teams.findPlayer(id);
        if (tp == null)
            return;

        Bukkit.getScheduler().scheduleSyncDelayedTask(teams, () -> {
            if (!p.getOpenInventory().getTitle().contains("§")) {
                tp.setActiveMenu(TeamsMenuType.NONE);
            }
        }, 5L);
    }

    @EventHandler
    public void onMobSpawn(CreatureSpawnEvent e){
        Chunk c = e.getLocation().getChunk();

        if(e.getEntity() instanceof Enemy) {
            if (protection.containsKey(c)) {
                Team t = protection.get(c);
                if (t.isPowerupActive(TeamPowerupType.MOB_GUARD))
                    e.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onLiquidSpread(BlockFromToEvent e){

        // Prevent lava/water/fire spread into claimed territory
        if(protection.containsKey(e.getToBlock().getChunk())){
            Team t = protection.get(e.getToBlock().getChunk());
            if(protection.containsKey(e.getBlock().getChunk())){
                Team t2 = protection.get(e.getBlock().getChunk());
                if(!t.equals(t2))
                    e.setCancelled(true);
            }
            else e.setCancelled(true);

        }
    }

    @EventHandler
    public void onFireSpread(BlockSpreadEvent e){
        Chunk c = e.getBlock().getChunk();

        if(e.getBlock().getType().equals(Material.FIRE)) {
            if (protection.containsKey(c)) {
                Team t = protection.get(c);
                if(t.isPowerupActive(TeamPowerupType.FIREPROOF))
                    e.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onChat(AsyncChatEvent e){
        Player p = e.getPlayer();
        TeamsPlayer tp = teams.findPlayer(p.getUniqueId());
        if(tp == null)
            return;
        String chat = ((TextComponent)e.originalMessage()).content();

        // Renaming / Creating Team
        if(tp.getRenameTeam()!=null){
            e.setCancelled(true);
            boolean unique = true;
            for(int tID: all_teams.keySet()) {
                Team t = all_teams.get(tID);
                if (t.getName().equalsIgnoreCase(chat)) {
                    unique = false;
                    break;
                }
            }
            if(format(chat).length()>15) {
                tp.sendError("Name is too long, try again! Maximum characters: §e15");
                return;
            }
            else if(!unique) {
                tp.sendError("Your team name must be unique!");
                return;
            }
            else if(tp.getTeam() == null){
                Team t = new Team(teams, tp.getID(),chat);
                if(all_teams.isEmpty())
                    t.setID(1);
                else {
                    int max = -1;
                    for(int tid : all_teams.keySet()) {
                        if(tid > max)
                            max = tid;
                    }
                    t.setID(max + 1);
                }
                all_teams.put(t.getID(),t);
                tp.setTeam(t);
                t.add(tp);
                tp.setRank(t.getCaptainRank());
                p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,1,1);
                p.sendMessage("§aSuccessfully created your team §e"+chat);
                tp.setRequest(null);
                all_teams.put(t.getID(),t);
                if(computer != null){
                    PJPlayer pjp = computer.findPlayer(p.getUniqueId());
                    pjp.clearRequests(RequestType.TEAM);
                }
                Bukkit.getScheduler().scheduleSyncDelayedTask(teams,()->{
                    teams.openMenu(p,TeamsMenuType.MYTEAM);
                },5L);
            }
            else{
                Team t = tp.getTeam();
                t.setName(chat);
                p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,1,1);
                p.sendMessage("§aSuccessfully renamed your team to §e"+chat);
                Bukkit.getScheduler().scheduleSyncDelayedTask(teams,()->{
                    teams.openMenu(p,TeamsMenuType.SETTINGS);
                },5L);
            }
            tp.setRenameTeam(null);
            return;
        }

        // Renaming Team Description
        if(tp.getRenameTeamDescription()!=null && tp.getTeam() != null){
            e.setCancelled(true);
            if(format(chat).length()>30)
                tp.sendError("Description is too long, try again! Maximum characters: §e30");
            else{
                Team t = tp.getTeam();
                t.setDescription(chat);
                p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,1,1);
                p.sendMessage("§aSuccessfully set your team description to §6§o"+chat);
                tp.setRenameTeamDescription(null);
                Bukkit.getScheduler().scheduleSyncDelayedTask(teams,()->{
                    teams.openMenu(p,TeamsMenuType.SETTINGS);
                },5L);
            }
            tp.setRenameTeamDescription(null);
            return;
        }

        // Rename Team Warp
        if(tp.getRenameTeamWarp()!=null && tp.getTeam() != null){
            TeamWarp warp = tp.getRenameTeamWarp();
            boolean renamingTownWarp = tp.getTeam().getTownWarp() != null && warp.equals(tp.getTeam().getTownWarp());
            e.setCancelled(true);
            if(format(chat).length()>20)
                tp.sendError( "Name is too long, try again! Maximum characters: §e20");
            else{
                warp.setName(chat);
                p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,1,1);
                p.sendMessage("§aSuccessfully set your warp name to §6§o"+chat);
                tp.setRenameTeamWarp(null);
                if(renamingTownWarp)
                    tp.getTeam().setTownWarp(warp);
                Bukkit.getScheduler().scheduleSyncDelayedTask(teams,()->{
                    if(renamingTownWarp)
                        teams.openMenu(p,TeamsMenuType.TOWN_WARPS);
                    else teams.openMenu(p,TeamsMenuType.WARPS);
                },5L);
                teams.updateMapMarkers();
            }
            tp.setRenameTeamWarp(null);
            return;
        }

        // Create Rank
        if(tp.getRenameRank() != null){
            e.setCancelled(true);

            Team t = tp.getTeam();

            if(format(chat).length()>18) {
                tp.sendError("Rank name is too long, try again! Maximum characters: §e18");
                return;
            }

            boolean exists = false;
            for(TeamRank r:t.getRanks()){
                if(r.getName().equals(chat)){
                    exists = true;
                    break;
                }
            }
            if(exists){
                tp.sendError("A rank with this name already exists!");
            }
            else{
                TeamRank rank = tp.getRenameRank();

                p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,1,1);
                boolean isDefault = rank.equals(t.getDefaultRank());

                if(t.getRanks().contains(rank)){
                    p.sendMessage("§aSuccessfully renamed a rank: §6§o"+chat);
                }
                else{
                    p.sendMessage("§aSuccessfully created a new rank: §6§o"+chat);
                    t.getRanks().add(rank);
                }

                tp.setRenameRank(null);
                rank.setName(chat);
                if(isDefault)
                    t.setDefaultRank(rank);
                Bukkit.getScheduler().scheduleSyncDelayedTask(teams,()->{
                    teams.openMenu(p,TeamsMenuType.RANKS);
                },5L);
            }
            return;
        }

        // Team Chat
        if(tp.hasTeam()) {
            Team t = tp.getTeam();
            ChatMode chatmode = tp.getChatMode();

            if (chatmode == ChatMode.TEAM) {
                e.setCancelled(true);
                for (TeamsPlayer member : t.getMembers()) {
                    if (member.isOnline()) {
                        member.getPlayer().sendMessage(tp.getRank().getColoredName() + " §f" + tp.getName() + "§7: §f" + chat);
                        if (member.hasPermission(TeamPermission.IMPORTANT_CHAT))
                            member.getPlayer().playSound(member.getPlayer().getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.5F, 1);
                    }
                }
            } else if (chatmode == ChatMode.PRIVATE) {
                e.setCancelled(true);
                for (TeamsPlayer member : t.getMembers()) {
                    if (member.isOnline()) {
                        if (member.hasPermission(TeamPermission.PRIVATE_CHAT)){
                            member.getPlayer().sendMessage("§7§o(Private) "+tp.getRank().getColoredName() + " " + tp.getName() + "§7: §f" + chat);
                            member.getPlayer().playSound(member.getPlayer().getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.5F, 1);
                        }
                    }
                }
            }

            if(chatmode != ChatMode.GLOBAL){
                for(Player op:Bukkit.getOnlinePlayers()){
                    if(op.isOp()) {
                        if (!tp.getTeam().equals(playerMap.get(op.getUniqueId()).getTeam())) {
                            op.sendMessage("§7§l(Moderating)" + "§e§o§l" + t.getName() + "§7§o" + tp.getName() + " : " + chat);
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    public void onPistonExtend(BlockPistonExtendEvent e){

        Chunk from = e.getBlock().getChunk(); // Piston body
        Chunk to = e.getBlock().getRelative(e.getDirection()).getChunk(); // Piston head when extended
        if(e.getBlocks().size()>0)
            to = e.getBlock().getLocation().add(e.getDirection().getDirection()).add(e.getDirection().getDirection()).getChunk(); // location of first moved block

        if(protection.containsKey(to)){
            Team t1 = protection.get(to);
            if(protection.containsKey(from))
                if(t1 != protection.get(from)){ // moving from one team to different team
                    e.setCancelled(true);
                    return;
                }
                else return;
        }

        for(Block b:e.getBlocks()){
            Chunk c = b.getRelative(e.getDirection()).getChunk();
            if(protection.containsKey(c)) {
                Team tot = protection.get(c);
                if (protection.get(from) != tot) { // block in stacked piston push moves from one team to another
                    e.setCancelled(true);
                    return;
                }
                else e.setCancelled(true); // block in stacked piston push moves from free to team
            }
        }
    }

    @EventHandler
    public void onPistonRetract(BlockPistonRetractEvent e){
        Chunk head = e.getBlock().getRelative(e.getDirection()).getChunk();
        for(Block b:e.getBlocks()){
            Chunk c = b.getChunk();
            if(protection.containsKey(c)){
                Team from = protection.get(c);
                if(protection.containsKey(head)) {
                    if (from != protection.get(head)) {
                        e.setCancelled(true);
                        return;
                    }
                }
                else {
                    e.setCancelled(true);
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onOpenInv(InventoryOpenEvent e){
        if(!(e.getPlayer() instanceof Player))
            return;
        Player p = (Player)e.getPlayer();
        TeamsPlayer tp = teams.findPlayer(p.getUniqueId());
        if(tp == null)
            return;

        if(tp.getRenameTeam() != null || tp.getRenameTeamDescription() != null || tp.getRenameTeamWarp() != null || tp.getRenameRank() != null){
            tp.setRenameTeam(null);
            tp.setRenameTeamDescription(null);
            tp.setRenameTeamWarp(null);
            tp.setRenameRank(null);
            tp.sendError("Renaming canceled.");
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        Player p = (Player) e.getWhoClicked();
        UUID id = p.getUniqueId();
        TeamsPlayer tp = teams.findPlayer(id);
        int slot = e.getRawSlot();
        ClickType click = e.getClick();
        Inventory inv = e.getInventory();
        if (tp == null)
            return;

        TeamsMenuType activeMenu = tp.getActiveMenu();

        if (activeMenu != TeamsMenuType.NONE)
            if (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT)
                e.setCancelled(true);

        if (activeMenu != TeamsMenuType.NONE && slot < 54)
            p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.3F, 1);

        switch (activeMenu)
        {
            case MAIN:
            {
                if(slot<54)
                    e.setCancelled(true);
                if(slot==8) {
                    if(computer != null)
                        computer.openMenu(p,MenuType.DESKTOP);
                }

                if(slot == 4 && p.hasPermission("pjteams.admin")) {
                    teams.openMenu(p, TeamsMenuType.ADMIN);
                    return;
                }

                Team t = tp.getTeam();

                final List<Integer> teamIDs = all_teams.keySet().stream().toList();
                if(slot>8&&slot<9+ all_teams.size()){
                    Team at = all_teams.get(teamIDs.get(slot-9));
                    tp.setActiveTeam(at);
                    if(at.equals(tp.getTeam()))
                        teams.openMenu(p,TeamsMenuType.MYTEAM);
                    else teams.openMenu(p,TeamsMenuType.INFO);
                }

                if(slot==49){
                    if(t==null){ // Create team
                        if(teams.pluginConfig.maxNumTeams == 0 || all_teams.size() < teams.pluginConfig.maxNumTeams) {
                            tp.setRenameTeam("rename");
                            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 1, 1);
                            p.sendMessage("§aType the name of your new team in chat:");
                            p.closeInventory();
                            Bukkit.getScheduler().scheduleSyncDelayedTask(teams, () -> {
                                if (tp.getRenameTeam() != null) {
                                    tp.sendError("Time expired. Team name will remain the same.");
                                    tp.setRenameTeam(null);
                                }
                            }, 300L);
                            return;
                        }
                        else{
                            tp.sendError("The server has reached its limit on new teams!");
                        }
                    }
                    else {
                        tp.setActiveTeam(t);
                        teams.openMenu(p,TeamsMenuType.MYTEAM);
                    }
                }

                if(slot==46)
                    teams.openMenu(p,TeamsMenuType.MAP);

                if(slot == 52)
                    teams.openMenu(p,TeamsMenuType.TOWN_WARPS);
                break;
            }

            case MYTEAM:
            {
                if(slot<54)
                    e.setCancelled(true);
                if(slot==8)
                    teams.openMenu(p,TeamsMenuType.MAIN);

                Team myteam = tp.getTeam();

                if(slot==26 && click.equals(ClickType.LEFT)){
                    tp.cycleChatMode();
                    teams.openMenu(p,TeamsMenuType.MYTEAM);
                    p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BIT,1,1);
                }
                if(slot==18) {
                    tp.setActiveTeam(myteam);
                    teams.openMenu(p, TeamsMenuType.MEMBERS);
                }
                if(slot==20)
                    teams.openMenu(p,TeamsMenuType.WARPS);
                if(slot==22)
                    teams.openMenu(p,TeamsMenuType.MYCLAIMS);
                if(slot == 24)
                    teams.openMenu(p,TeamsMenuType.TERRITORY_POWER_UPS);
//                if(slot==11) {
//                    tp.setActiveTeam(myteam);
//                    tech.openMenu(p, TeamsMenuType.MEMBERS);
//                }
//                if(slot==13)
//                    tech.openMenu(p,TeamsMenuType.WARPS);
//                if(slot==15)
//                    tech.openMenu(p,TeamsMenuType.MYCLAIMS);
//                if(slot==30){
//                    int amt = 0;
//                    if(click.equals(ClickType.LEFT))
//                        amt = 1;
//                    if(click.equals(ClickType.RIGHT))
//                        amt = 10;
//                    if(click.equals(ClickType.SHIFT_LEFT))
//                        amt = 100;
//                    if(amt>0){
//                        tp.addBalance(-amt);
//                        myteam.addBalance(amt);
//                        tech.openMenu(p,TeamsMenuType.MYTEAM);
//                        p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,0.5F,1);
//                    }
//                }
                if(slot==49 && (tp.hasPermission(TeamPermission.EDIT_TEAM)))
                    teams.openMenu(p,TeamsMenuType.SETTINGS);

                if(slot==46 && click.equals(ClickType.SHIFT_RIGHT) && !myteam.isOwner(tp)){
                    myteam.remove(tp);
                    p.playSound(p.getLocation(),Sound.BLOCK_IRON_DOOR_CLOSE,1,1);
                    myteam.messagePlayers("§e"+tp.getName()+"§c has left the team.");
                    Bukkit.getScheduler().scheduleSyncDelayedTask(teams, ()->{
                        teams.openMenu(p,TeamsMenuType.MAIN);
                    },10L);
                }

                break;
            }

            case SETTINGS:
            {
                if(slot<54)
                    e.setCancelled(true);
                if(slot==8)
                    teams.openMenu(p, TeamsMenuType.MYTEAM);

                Team myteam2 = tp.getTeam();

                ItemStack cursor = e.getCursor();

                if(slot==28 && click.equals(ClickType.RIGHT))
                    if(myteam2.isOwner(tp)){
                        tp.setRenameTeam("rename");
                        p.closeInventory();
                        p.sendMessage("§aType a new team name into chat:");
                        p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BELL,1,1);
                        Bukkit.getScheduler().scheduleSyncDelayedTask(teams,()->{
                            if(tp.getRenameTeam() != null){
                                tp.sendError("Time expired. Team name will remain the same.");
                                tp.setRenameTeam(null);
                            }
                        },300L);
                    }

                if(slot==30 && click.equals(ClickType.RIGHT))
                    if(tp.hasPermission(TeamPermission.EDIT_TEAM)){
                        tp.setRenameTeamDescription("rename");
                        p.closeInventory();
                        p.sendMessage("§aType a new team description into chat:");
                        p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BELL,1,1);
                        Bukkit.getScheduler().scheduleSyncDelayedTask(teams,()->{
                            if(tp.getRenameTeamDescription() != null){
                                tp.sendError("Time expired. Team description will remain the same.");
                                tp.setRenameTeamDescription(null);
                            }
                        },300L);
                    }

                if(slot == 49){
                    if(click.equals(ClickType.SHIFT_RIGHT))
                        if(tp.isOwner()){
                            Team rt = tp.getTeam();
                            rt.disband();
                            teams.openMenu(p,TeamsMenuType.MAIN);
                        }
                }

                if(slot==32) {
                    if (cursor != null) {
                        if (cursor.getItemMeta() != null) {
                            if (cursor.getItemMeta() instanceof BannerMeta) {
                                BannerMeta meta = (BannerMeta) cursor.getItemMeta();
                                if (isBannerUnique(cursor)) {
                                    myteam2.updateDesign(meta);
                                    myteam2.setBannerType(cursor.getType());
                                    teams.openMenu(p, TeamsMenuType.SETTINGS);
                                    p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                                    //p.sendMessage("§c§oUsing an inappropriate banner may result in your team being removed.");
                                } else tp.sendError("This banner pattern is already in use!");

                            }
                        }
                    }
                }

                if(slot == 34) {
                    teams.openMenu(p,TeamsMenuType.RANKS);
                }

                break;
            }

            case MAP:
            {
                if(slot<54)
                    e.setCancelled(true);
                if(slot == 8)
                    teams.openMenu(p,TeamsMenuType.MAIN);

                if(slot > 8 && slot < 45){
                    Map<Integer,Chunk> chunkMap = getTerritoryMapChunks(p.getLocation());
                    if(teams.isClaimable(chunkMap.get(slot),tp)) {
                        Team tt = tp.getTeam();
                        tt.claimChunk(chunkMap.get(slot));
                        teams.openMenu(p, TeamsMenuType.MAP);
                        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                    }
                }

                break;
            }

            case WARPS:
            {
                if(slot<54)
                    e.setCancelled(true);

                if(slot==8) {
                    teams.openMenu(p, TeamsMenuType.MYTEAM);
                }

                List<TeamWarp> warps = tp.getTeam().getWarps();

                // Add new Team Warp
                if(slot==49){
                    if(tp.hasPermission(TeamPermission.CREATE_WARP) && tp.getTeam().canAddWarps()) {
                        if(protection.containsKey(p.getChunk())) {
                            if (protection.get(p.getChunk()).equals(tp.getTeam())) {
                                TeamWarp w = new TeamWarp(tp.getTeam(),"Warp " + (warps.size() + 1), p.getLocation());
                                warps.add(w);
                                teams.openMenu(p, TeamsMenuType.WARPS);
                                p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_CHIME,1,1);

                            }
                            else tp.sendError("You can only set team warps on your own territory!");
                        }
                        else tp.sendError("You can only set team warps on your own territory!");
                    }
                    else p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BASS,1,1);
                }
                if(slot>8&&slot<9+warps.size()){
                    TeamWarp w = warps.get(slot-9);
                    if(e.getCursor() != null)
                        if(!e.getCursor().getType().equals(Material.AIR)) {
                            w.setIcon(e.getCursor().getType());
                            teams.openMenu(p,TeamsMenuType.WARPS);
                        }
                        else if(click.equals(ClickType.LEFT)) {
                            p.getWorld().playSound(p.getLocation(),Sound.ENTITY_ENDERMAN_TELEPORT,1,1);
                            p.teleport(warps.get(slot - 9).getLocation());
                            p.getWorld().playSound(p.getLocation(),Sound.ENTITY_ENDERMAN_TELEPORT,1,1);
                        }
                        else if(click.equals(ClickType.RIGHT) && tp.hasPermission(TeamPermission.MANAGE_WARP)){
                            tp.setRenameTeamWarp(w);
                            inv.close();
                            p.sendMessage("§aType a new warp name in chat:");
                            p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BELL,1,1);
                            Bukkit.getScheduler().scheduleSyncDelayedTask(teams,()->{
                                if(tp.getRenameTeamWarp()!=null){
                                    tp.sendError("Time expired. Warp name will remain the same.");
                                    tp.setRenameTeamWarp(null);
                                }
                            },300L);
                        }
                        else if(click.equals(ClickType.SHIFT_RIGHT) && tp.hasPermission(TeamPermission.MANAGE_WARP)){
                            warps.remove(slot-9);
                            p.playSound(p.getLocation(),Sound.BLOCK_LAVA_EXTINGUISH,1,1);
                            teams.openMenu(p,TeamsMenuType.WARPS);
                        }
                }
                break;
            }

            case MEMBERS:
            {
                if (slot < 54)
                    e.setCancelled(true);

                if (slot == 8) {
                    if (tp.getLastPage() == TeamsMenuType.INFO)
                        teams.openMenu(p, TeamsMenuType.INFO);
                    else if (tp.hasTeam())
                        teams.openMenu(p, TeamsMenuType.MYTEAM);
                    else teams.openMenu(p, TeamsMenuType.MAIN);
                }
                Team team = tp.getActiveTeam();

                if (slot > 8 && slot < 9 + team.getNumberOfMembers()) {
                    TeamsPlayer teammate = team.getOrderedMembers().get(slot - 9);
                    OfflinePlayer teammateop = teammate.getOfflinePlayer();

                    // Remove
                    if (click.equals(ClickType.SHIFT_RIGHT) && tp.getActiveTeam().isOwner(tp) && !teammate.equals(tp)) {
                        tp.getTeam().remove(teammate);
                        p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_HURT, 1, 1);
                        teams.openMenu(p, TeamsMenuType.MEMBERS);
                    }
                    // Promote
                    else if (click.equals(ClickType.LEFT) && tp.canPromote(teammate)) {
                        tp.getActiveTeam().promote(teammate);
                        teams.openMenu(p, TeamsMenuType.MEMBERS);
                    }
                    // Demote
                    else if (click.equals(ClickType.RIGHT) && tp.canDemote(teammate)) {
                        tp.getActiveTeam().demote(teammate);
                        teams.openMenu(p, TeamsMenuType.MEMBERS);
                    }
                    else {
                        tp.setLastPage(TeamsMenuType.MEMBERS);
                        if(computer != null) {
                            if (teammateop.getUniqueId().equals(p.getUniqueId()))
                                computer.openMenu(p, MenuType.PROFILE);
                            else {
                                PJPlayer pjp = computer.findPlayer(id);
                                pjp.getComputer().setActiveFriend(teammateop);
                                computer.openMenu(p, MenuType.FRIENDS_INFO);
                            }
                        }
                    }
                }
                break;
            }

            case INFO:
            {
                if(slot<54)
                    e.setCancelled(true);

                if(slot==8)
                    teams.openMenu(p,TeamsMenuType.MAIN);

                if(slot==29)
                    teams.openMenu(p,TeamsMenuType.MEMBERS);

                break;
            }

            case MYCLAIMS:
            {
                if (slot < 54)
                    e.setCancelled(true);

                if (slot == 8)
                    teams.openMenu(p, TeamsMenuType.MYTEAM);

                Team team = tp.getTeam();
                List<Chunk> territory = team.getTerritory();
                int page3 = tp.getTerritoryPage();
                int terindex = slot - 9 + 36 * page3;
                if (slot > 8 && slot < territory.size() - 36 * page3 + 9 && slot < 45 && click.equals(ClickType.SHIFT_RIGHT)) {
                    Chunk c2 = territory.get(terindex);
                    team.unclaimChunk(c2);
                    p.playSound(p.getLocation(), Sound.BLOCK_LAVA_EXTINGUISH, 1F, 1);
                    teams.openMenu(p, TeamsMenuType.MYCLAIMS);
                }

                if (slot == 45) { // cycle territory
                    if (click.isRightClick())
                        tp.addTerritoryPage(1);
                    if (click.isLeftClick())
                        tp.addTerritoryPage(-1);
                    teams.openMenu(p, TeamsMenuType.MYCLAIMS);
                }

                if (slot == 49) { //
                    if (click.equals(ClickType.LEFT)) {
                        if (isClaimable(p.getChunk(), tp)) {
                            team.claimChunk(p.getChunk());
                            teams.openMenu(p, TeamsMenuType.MYCLAIMS);
                            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                        }
                    }
                    if (click.equals(ClickType.SHIFT_RIGHT)) {
                        int tcost = 100;
                        if (team.getMaxClaims() < teams.pluginConfig.maxNumClaims && tp.getBalance() >= tcost) {
                            if(computer != null)
                            {
                                PJPlayer pjp = computer.findPlayer(id);
                                pjp.addBalance(-tcost, TransactionType.TEAMS_UPGRADES);
                            }
                            else{
                                removeItems(p,Material.EMERALD,tcost);
                            }
                            team.setMaxClaims(team.getMaxClaims() + 1);
                            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                            teams.openMenu(p, TeamsMenuType.MYCLAIMS);
                        }
                    }
                }

                break;
            }
            case TERRITORY_POWER_UPS: {
                if (slot < 54)
                    e.setCancelled(true);

                if (slot == 8)
                    teams.openMenu(p, TeamsMenuType.MYTEAM);

                Team team = tp.getTeam();
                List<TeamPowerupType> active_powerups = team.getActivePowerups();
                List<Integer> indices = getCenteredIndexes(all_powerups.size());
                int powerupIndex = indices.indexOf(slot);
                if (powerupIndex != -1) {
                    TeamPowerupType type = all_powerups.get(powerupIndex);
                    if (!team.hasPowerUp(type)) {
                        if (tp.getBalance() >= type.getCost()) {
                            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                            if(computer != null)
                            {
                                PJPlayer pjp = computer.findPlayer(id);
                                pjp.addBalance(-type.getCost(), TransactionType.TEAMS_UPGRADES);
                            }
                            else{
                                removeItems(p,Material.EMERALD,type.getCost());
                            }
                            team.getPowerUps().add(type);
                            active_powerups.add(type);
                            teams.openMenu(p, TeamsMenuType.TERRITORY_POWER_UPS);
                        }
                    }
                    else {
                        if (active_powerups.contains(type)) {
                            active_powerups.remove(type);
                            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.8F, 1);
                        } else {
                            active_powerups.add(type);
                            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.8F, 1);
                        }
                        teams.openMenu(p, TeamsMenuType.TERRITORY_POWER_UPS);
                    }
                }
                break;
            }
            case TOWN_WARPS: {
                if (slot < 54)
                    e.setCancelled(true);
                if (slot == 8)
                {
                    if(computer != null && tp.getLastPage() == TeamsMenuType.NONE){
                        computer.openMenu(p, MenuType.TRANSPORTER);
                    }
                    else teams.openMenu(p,TeamsMenuType.MAIN);
                }
                else if (slot > 8 && slot < 9 + town_warps.size()) {
                    TeamWarp w = town_warps.get(slot - 9);
                    boolean canModify = w.getTeam().equals(tp.getTeam()) && tp.hasPermission(TeamPermission.EDIT_TOWN_WARP);
                    if (click == ClickType.LEFT) {
                        if (canModify && !e.getCursor().isEmpty()) {
                            w.setIcon(e.getCursor().getType());
                            teams.openMenu(p, TeamsMenuType.TOWN_WARPS);
                        }
                        else {
                            Location clone = w.getLocation().clone();
                            if (hasSpace(clone, 1) && clone.subtract(0, 1, 0).getBlock().isSolid()) {
                                p.teleport(w.getLocation());
                                p.getWorld().playSound(p.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1, 1);
                                p.closeInventory();
                            } else tp.sendError("This warp has been obstructed! Reach out to the owner.");
                        }
                    }
                    if (canModify) {
                        if (click == ClickType.SHIFT_RIGHT) {
                            town_warps.removeIf(pw -> pw.getTeam().equals(tp.getTeam()));
                            p.playSound(p.getLocation(), Sound.BLOCK_LAVA_EXTINGUISH, 1, 1);
                            teams.openMenu(p, TeamsMenuType.TOWN_WARPS);
                            teams.updateMapMarkers();
                        } else if (click == ClickType.RIGHT) {
                            tp.setRenameTeamWarp(w);
                            inv.close();
                            p.sendMessage("§aType a new warp name in chat:");
                            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 1, 1);

                            Bukkit.getScheduler().scheduleSyncDelayedTask(teams, () -> {
                                if (tp.getRenameTeamWarp() != null) {
                                    tp.sendError("Time expired. Warp name will remain the same.");
                                    tp.setRenameTeamWarp(null);
                                }
                            }, 300L);
                        }
                    }
                }
                // Create new team warp
                else if (slot == 49) {
                    if (tp.hasTeam()) {
                        Team t = tp.getTeam();
                        if (tp.hasPermission(TeamPermission.CREATE_TOWN_WARP) && t.getTownWarp() == null && town_warps.size() < 36 && tp.hasTeam()){
                            if (t.getTerritory().contains(p.getLocation().getChunk())) {
                                if (hasSpace(p.getLocation(), 1) && p.getLocation().subtract(0, 1, 0).getBlock().isSolid()) {
                                    TeamWarp warp = new TeamWarp(t, p.getLocation());
                                    t.setTownWarp(warp);
                                    p.playSound(p.getLocation(), Sound.ENTITY_CHICKEN_EGG, 1, 1);
                                    town_warps.add(warp);
                                    teams.updateMapMarkers();
                                    teams.openMenu(p, TeamsMenuType.TOWN_WARPS);
                                }
                                else tp.sendError("This location is unsafe! Make a clear space with a solid foundation.");
                            }
                            else tp.sendError("You can only create a town warp on your own land!");
                        }
                    }
                }
                else if (slot < 54)
                    teams.openMenu(p, TeamsMenuType.TOWN_WARPS);
                break;
            }
            case PERMISSIONS: {
                if (slot < 54)
                    e.setCancelled(true);

                if(slot == 8) {
                    teams.openMenu(p, TeamsMenuType.EDIT_RANK);
                    return;
                }

                TeamRank r = tp.getSelectedRank();
                List<TeamPermission> allowed = r.getPerms();
                List<TeamPermission> denied = new ArrayList<>(List.of(TeamPermission.values()));
                denied.removeAll(allowed);

                // Clicked in allowed box
                if(slot > 8 && slot % 9 < 4){
                    int allowed_index = slot % 9 + 4*(slot/9 - 1);
                    if(allowed_index < allowed.size()){
                        allowed.remove(allowed_index);
                        teams.openMenu(p,TeamsMenuType.PERMISSIONS);
                    }
                }
                // Clicked in not allowed box
                if(slot > 8 && slot % 9 > 4){
                    int denied_index = slot % 9 - 5 + 4*(slot/9 - 1);
                    if(denied_index < denied.size()){
                        TeamPermission perm = denied.get(denied_index);
                        allowed.add(perm);
                        teams.openMenu(p,TeamsMenuType.PERMISSIONS);
                    }
                }
                break;
            }
            case RANKS: {
                if (slot < 54)
                    e.setCancelled(true);

                if(slot == 8){
                    teams.openMenu(p, TeamsMenuType.SETTINGS);
                    return;
                }

                Team t = tp.getTeam();

                if(slot == 49){
                    List<TeamRank> ranks = t.getRanks();
                    if(ranks.size() <= pluginConfig.maxNumRanks && ranks.size() <= 36){
                        TeamRank rank = new TeamRank("Rank",Material.IRON_HELMET,DyeColor.WHITE);
                        tp.setRenameRank(rank);
                        p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BELL,1,1);
                        p.sendMessage("§aType the name of your new rank in chat:");
                        p.closeInventory();
                        Bukkit.getScheduler().scheduleSyncDelayedTask(teams,()->{
                            if(tp.getRenameRank() != null){
                                tp.sendError("Time expired. No rank was created.");
                                tp.setRenameRank(null);
                            }
                        },300L);
                        return;
                    }
                }

                int rank_slot = slot-9;
                if(slot > 8 && slot < 54 && rank_slot < t.getRanks().size()) {
                    TeamRank rank = t.getRanks().get(rank_slot);
                    if(click == ClickType.LEFT){
                        tp.setSelectedRank(rank);
                        teams.openMenu(p, TeamsMenuType.EDIT_RANK);
                    }
                    else if(click == ClickType.SHIFT_LEFT && rank_slot > 1){
                        t.getRanks().remove(rank);
                        t.getRanks().add(rank_slot-1,rank);
                        teams.openMenu(p,TeamsMenuType.RANKS);
                    }
                    else if(click == ClickType.SHIFT_RIGHT && rank_slot > 0 && rank_slot < t.getRanks().size()-1){
                        t.getRanks().remove(rank);
                        t.getRanks().add(rank_slot+1,rank);
                        teams.openMenu(p,TeamsMenuType.RANKS);
                    }
                }
            }
            case EDIT_RANK: {
                if (slot < 54)
                    e.setCancelled(true);

                if(slot == 8){
                    teams.openMenu(p, TeamsMenuType.RANKS);
                    return;
                }

                Team t = tp.getTeam();

                if(slot == 13){
                    if(!e.getCursor().isEmpty()){
                        tp.getSelectedRank().setIcon(e.getCursor().getType());
                        teams.openMenu(p,TeamsMenuType.EDIT_RANK);
                        playSound(p, Sound.ENTITY_CHICKEN_EGG,1,1);
                    }
                }

                if(slot == 28 && click == ClickType.RIGHT){
                    tp.setRenameRank(tp.getSelectedRank());
                    p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BELL,1,1);
                    p.sendMessage("§aType a new name for your rank in chat:");
                    p.closeInventory();
                    Bukkit.getScheduler().scheduleSyncDelayedTask(teams,()->{
                        if(tp.getRenameRank() != null){
                            tp.sendError("Time expired. Rank name will remain the same.");
                            tp.setRenameRank(null);
                        }
                    },300L);
                }

                else if(slot == 30){
                    if(!e.getCursor().isEmpty()){
                        try{
                            String input = e.getCursor().getType().name();
                            DyeColor color = DyeColor.valueOf(input.substring(0,input.lastIndexOf('_')));
                            tp.getSelectedRank().setColor(color);
                            teams.openMenu(p,TeamsMenuType.EDIT_RANK);
                            playSound(p, Sound.ENTITY_CHICKEN_EGG,1,1);
                        }
                        catch(Exception ex){
                            //
                        }
                    }
                }

                else if(slot == 32){
                    if(t.getCaptainRank().equals(tp.getSelectedRank()))
                        tp.sendError("Captains must have all Teams permission!");
                    else teams.openMenu(p,TeamsMenuType.PERMISSIONS);
                }

                else if(slot == 34){
                    if(t.getCaptainRank().equals(tp.getSelectedRank()))
                        tp.sendError("The Captain rank cannot become default!");
                    else {
                        t.setDefaultRank(tp.getSelectedRank());
                        teams.openMenu(p, TeamsMenuType.EDIT_RANK);
                    }
                }

                else if(slot == 49 && click == ClickType.SHIFT_RIGHT && t.canRemoveRank(tp.getSelectedRank())){
                    t.removeRank(tp.getSelectedRank());
                    p.playSound(p.getLocation(),Sound.BLOCK_LAVA_EXTINGUISH,1,1);
                    teams.openMenu(p,TeamsMenuType.RANKS);
                }
                break;
            }
            case ADMIN: {
                if(slot < 54)
                    e.setCancelled(true);

                if(slot == 8) {
                    if(tp.getLastPage() == TeamsMenuType.NONE && computer != null)
                        computer.openMenu(p,MenuType.ADMIN);
                    else teams.openMenu(p, TeamsMenuType.MAIN);
                }

                if(slot == 4 && pluginConfig.editedConfig){
                    pluginConfig.editedConfig = false;
                    saver.savePluginConfig();
                    teams.openMenu(p,TeamsMenuType.ADMIN);
                    playSound(p,Sound.ITEM_AXE_WAX_OFF,1,1);
                }
                if(slot == 19){
                    pluginConfig.chatModeration = !pluginConfig.chatModeration;
                    teams.openMenu(p,TeamsMenuType.ADMIN);
                }

                if(slot == 20){
                    if(click == ClickType.RIGHT && pluginConfig.maxNumTeams < 36){
                        pluginConfig.maxNumTeams++;
                    }
                    else if(click == ClickType.LEFT){
                        if(pluginConfig.maxNumTeams > 0)
                            pluginConfig.maxNumTeams--;
                    }
                    teams.openMenu(p,TeamsMenuType.ADMIN);
                }

                if(slot == 21){
                    if(click == ClickType.RIGHT){
                        pluginConfig.maxNumClaims++;
                    }
                    else if(click == ClickType.LEFT){
                        if(pluginConfig.maxNumClaims > 9)
                            pluginConfig.maxNumClaims--;
                    }
                    teams.openMenu(p,TeamsMenuType.ADMIN);
                }

                if(slot == 22){
                    if(click == ClickType.RIGHT){
                        pluginConfig.claimsPerNewMember++;
                    }
                    else if(click == ClickType.LEFT){
                        if(pluginConfig.claimsPerNewMember > 0)
                            pluginConfig.claimsPerNewMember--;
                    }
                    teams.openMenu(p,TeamsMenuType.ADMIN);
                }

                if(slot == 23){
                    if(click == ClickType.RIGHT){
                        pluginConfig.maxNumMembers++;
                    }
                    else if(click == ClickType.LEFT){
                        if(pluginConfig.maxNumMembers > 1)
                            pluginConfig.maxNumMembers--;
                    }
                    teams.openMenu(p,TeamsMenuType.ADMIN);
                }

                if(slot == 24){
                    if(click == ClickType.RIGHT){
                        pluginConfig.defaultNumTeamWarps++;
                    }
                    else if(click == ClickType.LEFT){
                        if(pluginConfig.defaultNumTeamWarps > 1)
                            pluginConfig.defaultNumTeamWarps--;
                    }
                    teams.openMenu(p,TeamsMenuType.ADMIN);
                }
                if(slot == 25){
                    if(click == ClickType.RIGHT){
                        pluginConfig.warpsPerNewMember++;
                    }
                    else if(click == ClickType.LEFT){
                        if(pluginConfig.warpsPerNewMember > 0)
                            pluginConfig.warpsPerNewMember--;
                    }
                    teams.openMenu(p,TeamsMenuType.ADMIN);
                }
                if(slot == 28){
                    if(click == ClickType.RIGHT){
                        pluginConfig.defaultNumClaims++;
                    }
                    else if(click == ClickType.LEFT){
                        if(pluginConfig.defaultNumClaims > 1)
                            pluginConfig.defaultNumClaims--;
                    }
                    teams.openMenu(p,TeamsMenuType.ADMIN);
                }

                break;
            }
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent e) {
        Block b = e.getBlock();
        Chunk c = b.getChunk();
        Player p = e.getPlayer();

        if (!teams.canModifyChunk(p, c))
            e.setCancelled(true);
    }

    @EventHandler
    public void onProjectileLaunch(ProjectileLaunchEvent e) {
        if (!(e.getEntity().getShooter() instanceof Player))
            return;
        Player p = (Player) e.getEntity().getShooter();
        Chunk c = e.getLocation().getChunk();
        if (!teams.canModifyChunk(p, c))
            e.setCancelled(true);
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent e) {
        Projectile proj = e.getEntity();

        if (proj.getShooter() instanceof Player p) {

            if (!teams.canModifyChunk(p, proj.getLocation().getChunk())) {
                e.setCancelled(true);
                return;
            }
        }

        if(e.getHitEntity() instanceof LivingEntity && proj instanceof Snowball) {
            LivingEntity ent = (LivingEntity) e.getHitEntity();
            if (!teams.canModifyChunk(ent.getChunk())) {
                e.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onIgnite(BlockIgniteEvent e){
        Chunk c = e.getBlock().getChunk();

        if(e.getPlayer() != null) {
            Player p = e.getPlayer();
            if (!teams.canModifyChunk(p,c))
                e.setCancelled(true);
        }
        else if(!teams.canModifyChunk(c))
            e.setCancelled(true);

    }

    @EventHandler
    public void onPotion(PotionSplashEvent e){
        if(!(e.getPotion().getShooter() instanceof Player))
            return;

        Player p = (Player)e.getPotion().getShooter();
        Chunk c = e.getEntity().getChunk();

        if(!teams.canModifyChunk(p,c))
            e.setCancelled(true);
    }

    @EventHandler
    public void onEntityBlockModify(EntityChangeBlockEvent e){
        Chunk c = e.getBlock().getChunk();
        if(e.getEntity() instanceof Player p){
            if(!teams.canModifyChunk(p,c)){
                e.setCancelled(true);
                return;
            }
        }
        else if(!(e.getEntity() instanceof Villager)) {
            if (!teams.canModifyChunk(c))
                e.setCancelled(true);
        }
    }

    @EventHandler
    public void onSignModify(SignChangeEvent e){
        Player p = e.getPlayer();
        Chunk c = e.getBlock().getChunk();
        if(!teams.canModifyChunk(p,c))
            e.setCancelled(true);
    }

    @EventHandler
    public void onTakeDamageInChunk(EntityDamageEvent e){

        if(e.getEntity() instanceof ItemFrame){
            if(e.getCause() == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION || e.getCause() == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION){
                if(!teams.canModifyChunk(e.getEntity().getChunk()))
                    e.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onDamageEntityByEntityInChunk(EntityDamageByEntityEvent e) {
        if (e.getDamager() instanceof Player p) {
            Chunk c = e.getEntity().getChunk();

            if (!teams.canModifyChunk(p, c)) {
                e.setCancelled(true);
                return;
            }

            // Disable PVP on team territory
            else if(!teams.canModifyChunk(c)){
                e.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onPlaceBlock(BlockPlaceEvent e) {

        Player p = e.getPlayer();
        Chunk c = e.getBlock().getChunk();
        if (!teams.canModifyChunk(p, c))
            e.setCancelled(true);
    }

    @EventHandler
    public void onChunkInteract(PlayerInteractEvent e){
        Player p = e.getPlayer();
        if(e.getInteractionPoint() == null)
            return;
        Chunk c = e.getInteractionPoint().getChunk();
        if(!teams.canModifyChunk(p,c))
            e.setCancelled(true);
    }

    @EventHandler
    public void onPlaceBoat(EntityPlaceEvent e){
        Player p = e.getPlayer();
        Chunk c = e.getEntity().getChunk();

        if(!teams.canModifyChunk(p,c)){
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPainting(HangingBreakByEntityEvent e){
        if(!(e.getRemover() instanceof Player))
            return;
        Chunk c = e.getEntity().getChunk();
        Player p = (Player)e.getRemover();

        if(!teams.canModifyChunk(p,c))
            e.setCancelled(true);

    }

    @EventHandler
    public void onChunkEntityInteract(PlayerInteractAtEntityEvent e){
        Player p = e.getPlayer();
        Chunk c = e.getRightClicked().getChunk();

        if(!teams.canModifyChunk(p,c))
            e.setCancelled(true);
    }

    @EventHandler
    public void onExplosion(EntityExplodeEvent e){
        Chunk c1 = e.getLocation().getChunk();
        Chunk c2 = e.getLocation().clone().add(4,0,0).getChunk();
        Chunk c3 = e.getLocation().clone().add(-4,0,0).getChunk();
        Chunk c4 = e.getLocation().clone().add(0,0,4).getChunk();
        Chunk c5 = e.getLocation().clone().add(0,0,-4).getChunk();
        List<Chunk> chunks = Arrays.asList(c1,c2,c3,c4,c5);
        for(Chunk c:chunks) {
            if (!teams.canModifyChunk(c)) {
                e.setCancelled(true);
                return;
            }
        }

        if(!teams.canModifyChunk(c1))
            e.setCancelled(true);

    }

    @EventHandler
    public void onCreeper(CreeperIgniteEvent e){
        if(!teams.canModifyChunk(e.getEntity().getChunk()))
            e.setCancelled(true);
    }

    @EventHandler
    public void onItemFrame(PlayerItemFrameChangeEvent e){
        Player p = e.getPlayer();
        Chunk c = e.getItemFrame().getChunk();

        if(!teams.canModifyChunk(p,c))
            e.setCancelled(true);

    }



}
