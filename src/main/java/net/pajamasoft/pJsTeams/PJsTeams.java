package net.pajamasoft.pJsTeams;

import de.bluecolored.bluemap.api.BlueMapAPI;
import de.bluecolored.bluemap.api.markers.MarkerSet;
import de.bluecolored.bluemap.api.markers.POIMarker;
import io.papermc.paper.entity.Leashable;
import net.pajamasoft.pjCombat.PJsCombat;
import net.pajamasoft.pjcomputers.*;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.block.banner.Pattern;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.util.*;

import static net.pajamasoft.pjLib.PJLib.*;

public final class PJsTeams extends JavaPlugin {

    public PJComputers computer;
    public static PJsCombat combat;
    public BlueMapAPI bluemap;

    FileConfiguration config;
    File configFile;
    public static TeamsPluginConfig pluginConfig;
    FileConfiguration teamsConfig;
    File teamsFile;
    FileConfiguration playerConfig;
    File playerFile;

    public static TeamsSaveManager saver;

    public static HashMap<UUID, TeamsPlayer> playerMap = new HashMap<>();
    public HashMap<UUID, Long> alarm_cooldown = new HashMap<>();
    public static HashMap<Integer,Team> all_teams = new HashMap<>();
    public static HashMap<Chunk,Team> protection = new HashMap<>();
    public HashMap<UUID, Long> cooldown = new HashMap<>();
    public static List<TeamWarp> town_warps = new ArrayList<>();
    public static final List<TeamPowerupType> all_powerups = Arrays.asList(TeamPowerupType.values());
    public static final ItemStack closeItem = newItem(Material.BARRIER,"§c§lClose","§7Click to close this window");

    @Override
    public void onEnable() {
        getLogger().info("[PJsTeams] Plugin is active");

        configFile = new File(getDataFolder(), "config.yml");
        config = YamlConfiguration.loadConfiguration(configFile);
        config.options().copyDefaults(true);

        teamsFile = new File(getDataFolder(), "teams.yml");
        teamsConfig = YamlConfiguration.loadConfiguration(teamsFile);
        teamsConfig.options().copyDefaults(true);

        playerFile = new File(getDataFolder(), "playerdata.yml");
        playerConfig = YamlConfiguration.loadConfiguration(playerFile);
        playerConfig.options().copyDefaults(true);

        try {
            combat = (PJsCombat) Bukkit.getPluginManager().getPlugin("PJsCombat");
        } catch (Exception ex) {
            //
        }
        try {
            computer = (PJComputers) Bukkit.getPluginManager().getPlugin("PJComputers");
        } catch (Exception ex) {
            //
        }
        getServer().getPluginManager().registerEvents(new listener(this), this);
        this.getCommand("teams").setExecutor(new commands(this));

        pluginConfig = new TeamsPluginConfig();
        saver = new TeamsSaveManager(this, pluginConfig);
        saver.loadPluginConfig();

        saver.loadTeams();
        saver.loadProfiles();
        saver.loadTownWarps();

        if(Bukkit.getPluginManager().isPluginEnabled("BlueMap")){
            BlueMapAPI.onEnable(api -> {
                bluemap = api;
                getLogger().info("PJ's Teams - BlueMap loaded.");
                addMapMarkers();
            });
        }
    }

    @Override
    public void onDisable() {
        for(UUID id:playerMap.keySet()) {
            TeamsPlayer tp = findPlayer(id);

            if(tp != null) {
                saver.saveProfile(tp.getID());
                if(tp.isOnline())
                    tp.getPlayer().closeInventory();
            }
            else getLogger().info("Could not save player: "+tp);
        }
        saver.savePlayers();
        saver.saveTeams();
        saver.saveTownWarps();
        saver.savePluginConfig();
        getLogger().info("[PJsTeams] Plugin has been disabled");
        try {
            teamsConfig.save(teamsFile);
            config.save(configFile);
            playerConfig.save(playerFile);
        }catch (Exception e){
            getLogger().info("[PJsTeams] There was an error saving the config.");
        }
    }

    public TeamsPlayer findPlayer(UUID id){
        return playerMap.get(id);
    }

    public List<TeamsPlayer> getPlayers(){
        List<TeamsPlayer> players = new ArrayList<>();
        for(UUID id:playerMap.keySet())
            players.add(playerMap.get(id));
        return players;
    }

    public static ItemStack getMenuBanner(Team t, String name, List<String> lore){
        ItemStack banner = t.getBanner();
        BannerMeta meta = (BannerMeta)banner.getItemMeta();

        meta.setDisplayName(name);
        meta.setLore(lore);
        banner.setItemMeta(meta);
        banner.addItemFlags(ItemFlag.HIDE_ADDITIONAL_TOOLTIP);

        return banner;
    }

    public static boolean isBannerUnique(ItemStack banner){
        if(!(banner.getItemMeta() instanceof BannerMeta))
            return false;

        BannerMeta meta = (BannerMeta)banner.getItemMeta();
        List<Pattern> patterns = meta.getPatterns();

        for(int tID:all_teams.keySet()){
            Team t = all_teams.get(tID);
            List<Pattern> ps = t.getDesign().getPatterns();

            if(!t.getBanner().getType().equals(banner.getType()))
                return true;

            if(patterns.size() != ps.size())
                return true;

            for(Pattern p:patterns)
                for(Pattern s:ps)
                    if(!p.equals(s))
                        return true;
        }
        return false;
    }

    public static boolean isClaimable(Chunk c, TeamsPlayer tp){
        if(protection.containsKey(c) || !tp.getPlayer().getWorld().getEnvironment().equals(World.Environment.NORMAL))
            return false;
        if(tp.hasTeam()){
            Team t = tp.getTeam();
            if(t.isClaimable(c)) // if team power is great enough and territory size is not maxed
                if(tp.hasPermission(TeamPermission.CLAIM))
                    return true;
        }
        return false;
    }

    public static Map<Integer,Chunk> getTerritoryMapChunks(Location center){
        List<Chunk> near = new ArrayList<>();
        int px = center.getChunk().getX();
        int pz = center.getChunk().getZ();
        BlockFace dir = getCardinalDirection(center);
        int xmod = 4;
        int zmod = switch (dir) {
            case EAST, WEST -> {
                xmod = 2;
                yield 4;
            }
            default -> 2;
        };

        for(int x=-xmod;x<=xmod;x++) {
            for (int z = -zmod; z <= zmod; z++) {
                Chunk newChunk = center.getWorld().getChunkAt(px+x,pz+z);
                near.add(newChunk);
            }
        }

        Map<Integer,Chunk> chunkMap = new HashMap<>();
        for(Chunk tchunk:near) {
            int dx = px - tchunk.getX();
            int dz = pz - tchunk.getZ();
            int icenter = 31;
            int inv_slot = icenter + (-9 * dz) - dx;
            switch(dir){
                case EAST:
                    inv_slot = icenter + (9 * dx) - dz;
                    break;
                case WEST:
                    inv_slot = icenter + (-9 * dx) + dz;
                    break;
                case SOUTH:
                    inv_slot = icenter + (9 * dz) + dx;
                    break;
            }

            chunkMap.put(inv_slot,tchunk);
        }
        return chunkMap;
    }

    public boolean canModifyChunk(Chunk c){
        return !(protection.containsKey(c));
    }
    public boolean canModifyChunk(Player p, Chunk c, boolean quiet){
        UUID id = p.getUniqueId();
        TeamsPlayer tp = findPlayer(id);
        if(tp == null)
            return true;

        cooldown.putIfAbsent(id,0L);

        if(protection.containsKey(c)) {
            Team t = protection.get(c);
            if (!t.isMember(tp)) {
                if(System.currentTimeMillis()-cooldown.get(id) >= 500) {
                    if(!quiet) {
                        tp.sendError("You can't do this on §e" + t.getName() + " §cterritory!");
                        cooldown.put(id, System.currentTimeMillis());
                    }
                }
                return false;
            }
        }
        return true;
    }

    public boolean canModifyChunk(Player p, Chunk c){
        return canModifyChunk(p,c,false);
    }

    public void openMenu(Player p, TeamsMenuType menu){
        openMenu(p,p,menu);
    }

    public void openMenu(Player p, Player p2, TeamsMenuType menu) {
        TeamsPlayer owner = findPlayer(p2.getUniqueId());
        TeamsPlayer user = findPlayer(p.getUniqueId());
        PJPlayer pjp = null;
        if(computer != null)
            pjp = computer.findPlayer(p2.getUniqueId());
        String playername = p2.getName();
        user.setLastPage(user.getActiveMenu());
        assert owner != null;
        DyeColor color = DyeColor.YELLOW;
        if(pjp != null){
            color = pjp.getComputer().getWindowcolor();
            pjp.setActiveMenu(MenuType.NONE);
        }
        ItemStack window = getWindow(color);
        String c = getTextColor(color) + "§l";
        Inventory inv = Bukkit.createInventory(p, 54, c + "Teams");

        user.setActiveMenu(menu);

        switch(menu)
        {
            case MAIN: {
                Team team = owner.getTeam();

                for (int i = 0; i < 9; i++)
                    inv.setItem(i, window);
                for (int i = 36; i < 54; i++)
                    inv.setItem(i, window);

                inv.setItem(0, newItem(Material.GOLDEN_CHESTPLATE, c + "Teams", "§7The main teams menu"));
                if(computer != null)
                    inv.setItem(8, closeItem);
                if(p.hasPermission("pjteams.admin"))
                    inv.setItem(4,newItem(Material.REPEATING_COMMAND_BLOCK,c+"Admin Menu","§7Configure PJ's Teams"));

                for (int i = 9; i < 36; i++)
                    inv.setItem(i, newItem(Material.GRAY_STAINED_GLASS_PANE, owner.hasTeam() ? "" : "§7Create a team and it'll appear here!"));
                final List<Integer> teamIDs = all_teams.keySet().stream().toList();
                for (int i = 9; i < all_teams.size() + 9; i++) {
                    Team t = all_teams.get(teamIDs.get(i - 9));
                    inv.setItem(i, getMenuBanner(t, c + t.getName(), Arrays.asList("§f§o" + t.getDescription(), "", "§eMembers: §a" + t.getNumberOfMembers())));
                }

                inv.setItem(46, newItem(Material.MAP, c + "Territory Map", "§7Click to view all nearby territory claims"));
                inv.setItem(49, team == null ? newItem(Material.ANVIL, "§a§l(+) §aCreate New Team", "§7Click to create a new team") :
                        getMenuBanner(team, c + "My Team", Arrays.asList("§aTeam: §6" + team.getName(), "§eClick to view your team")));
                inv.setItem(52,newItem(Material.BELL,c+"Town Warps","§7Click to visit the Town Warps menu"));

                break;
            }

            case MYTEAM: {
                Team team = owner.getTeam();

                for (int i = 0; i < 9; i++)
                    inv.setItem(i, window);
                for (int i = 36; i < 54; i++)
                    inv.setItem(i, window);

                inv.setItem(0, getMenuBanner(team, c + "Your Team", List.of("§aTeam: §6" + team.getName())));
                inv.setItem(8, closeItem);

                inv.setItem(18, getSkull(team.getCaptain().getID(), c + "Team Members", Collections.singletonList("§7Click to view all of your teammates"), 1));
                inv.setItem(20, newItem(Material.ENDER_PEARL, c + "Team Warps", "§7Click to view your team's warps"));
                inv.setItem(22, newItem(Material.MAP, c + "Team Territory", Arrays.asList("§7Click to view a list of all", "§7claimed regions",
                        "§eClaims: §a" + team.getTerritory().size()), 1));
                inv.setItem(24, newItem(Material.CALIBRATED_SCULK_SENSOR, c + "Territory Powerups", "§7Purchase powerups for your claims"));
                List<String> teamChatLore = new ArrayList<>();
                teamChatLore.add("§c(Left-Click) §7- §9Change Scope §6(§e" + format(owner.getChatMode().name()) + "§6)");
                if(owner.getChatMode() == ChatMode.PRIVATE)
                    teamChatLore.add("§4§oServer administrators can moderate private team chats.");
                inv.setItem(26, newItem(Material.FEATHER, c + "Team Chat", teamChatLore, 1));

                if (!user.isOwner())
                    inv.setItem(46, newItem(Material.MANGROVE_DOOR, c + "Leave Team", "§6[Shift] §7+ §a(Right-Click) §7- §cLeave Team"));
                if (user.hasPermission(TeamPermission.EDIT_TEAM))
                    inv.setItem(49, newItem(Material.COMMAND_BLOCK, c + "Team Settings", "§7Click to view your team's settings"));
                break;
            }

            case SETTINGS: {
                Team team = owner.getTeam();

                for (int i = 0; i < 18; i++)
                    inv.setItem(i, window);
                for (int i = 45; i < 54; i++)
                    inv.setItem(i, window);

                inv.setItem(8, closeItem);
                inv.setItem(0, newItem(Material.COMMAND_BLOCK, c + "Team Settings", "§7Modify aspects of your team"));

                if (team.isOwner(user))
                    inv.setItem(49, newItem(Material.LAVA_BUCKET, "§c§lDisband Team", "§6[Shift] §7+ §a(Right-Click) §7- §4Disband"));

                inv.setItem(28, newItem(Material.NAME_TAG, c + "Team Name", Arrays.asList(
                        "§7Team Name: §6" + team.getName(),
                        owner.hasPermission(TeamPermission.EDIT_TEAM) ? "§a(Right-Click) §7- §bRename Team" : ""
                ), 1));

                inv.setItem(30, newItem(Material.BOOK, c + "Team Description", Arrays.asList(
                        "§7Team Description: §f§o" + team.getDescription(),
                        owner.hasPermission(TeamPermission.EDIT_TEAM) ? "§a(Right-Click) §7- §bChange Description" : ""
                ), 1));

                List<String> bannerLore = new ArrayList<>();
                if(owner.hasPermission(TeamPermission.EDIT_TEAM))
                    bannerLore.add("§c(Left-Click) §7with §aBanner §7- §bChange Pattern");
                inv.setItem(32, getMenuBanner(team, c + "Team Banner", bannerLore));

                inv.setItem(34, newItem(Material.IRON_HELMET,c+"Manage Ranks","§7Create or modify team ranks"));
                break;
            }

            case MAP: {
                for (int i = 1; i < 8; i++)
                    inv.setItem(i, window);
                for (int i = 9; i < 54; i++)
                    inv.setItem(i, newItem(Material.GRAY_STAINED_GLASS_PANE, "§8§lNo Man's Land",
                            (owner.hasPermission(TeamPermission.CLAIM)) && owner.getTeam().canClaimMore() ? "§aClick to claim" : "§cUnclaimed"));

                ItemStack compass = newItem(Material.COMPASS, c + "Compass", "§7Pointing §bNorth");
                CompassMeta meta = (CompassMeta) compass.getItemMeta();
                meta.setLodestone(p.getLocation().add(0, 0, -100));
                meta.setLodestoneTracked(true);
                compass.setItemMeta(meta);
                inv.setItem(4, compass);

                inv.setItem(0, newItem(Material.MAP, c + "Territory Map", "§7View the surrounding team claims"));
                inv.setItem(8, closeItem);

                Map<Integer, Chunk> chunkMap = getTerritoryMapChunks(p.getLocation());
                for (int inv_slot : chunkMap.keySet()) {
                    if(inv_slot == 31)
                        continue;
                    Chunk tchunk = chunkMap.get(inv_slot);
                    if (protection.containsKey(tchunk)) {
                        Team t = protection.get(tchunk);
                        boolean sameteam = false;
                        if (owner.getTeam() != null)
                            sameteam = owner.getTeam().equals(t);
                        inv.setItem(inv_slot, getMenuBanner(t, sameteam ? "§a§lYOUR TEAM" : c + t.getName() + "'s Territory", Arrays.asList("", "§7Total claims: §e" + t.getTerritory().size())));
                    }
                    else if (computer != null) {
                        if (computer.spawn_protection.contains(tchunk)) {
                            inv.setItem(inv_slot, newItem(Material.END_CRYSTAL, "§e§lSpawn", "§cUnclaimable"));
                        }
                    }
                }

                // Center of map should be your skull alternating with the territory that is underneath
                inv.setItem(31, getSkull(owner.getID(), c + "Your Location", Arrays.asList(
                        protection.containsKey(p.getChunk()) ? "§7Currently on §c" + protection.get(p.getChunk()).getName() + " §7territory" : "§7Currently on §efree §7territory",
                        isClaimable(p.getChunk(), owner) ? "§aClick to claim" : "§cCannot be claimed"
                ), 1));

                break;
            }

            case WARPS:
            {
                Team tw = user.getTeam();
                List<TeamWarp> twarps = tw.getWarps();
                for(int i=1;i<8;i++)
                    inv.setItem(i,window);
                for(int i=45;i<54;i++)
                    inv.setItem(i,window);

                inv.setItem(0, newItem(Material.ENDER_PEARL,c+"Team Warps","§7View your team's personal warps"));
                if(user.hasPermission(TeamPermission.CREATE_WARP)) {
                    inv.setItem(49, newItem(Material.ENDER_EYE, "§a§l(+) New Warp",
                            Arrays.asList(tw.canAddWarps() ? "§c(Left-Click) §7- §aCreate a new team warp" : "§cOut of warps!","",
                                    "§eNumber of warps left: "+getColorMagnitude((double)tw.getNumWarpsLeft() / (double)tw.getMaxWarps()) + tw.getNumWarpsLeft())
                            ,tw.getNumWarpsLeft() > 0 ? tw.getNumWarpsLeft() : 1));
                }
                inv.setItem(8,closeItem);

                for(int i=0;i<twarps.size();i++) {
                    TeamWarp w = twarps.get(i);
                    List<String> warplore = new ArrayList<>();
                    warplore.add("§c(Left-Click) §7- §aTeleport");
                    if(owner.hasPermission(TeamPermission.MANAGE_WARP)) {
                        warplore.add("§c(Left-Click)§7 with §aItem§7 - §dChange Icon");
                        warplore.add("§a(Right-Click)§7 - §bRename");
                        warplore.add("§6[Shift] §7+ §a(Right-Click)§7 - §cDelete");
                    }
                    inv.setItem(i + 9, newItem(w.getIcon(),c+w.getName(),warplore,1));
                }
                break;
            }
            case MEMBERS: {
                Team team = user.getActiveTeam();
                List<TeamsPlayer> ordered = team.getOrderedMembers();

                for(TeamsPlayer mem:ordered)
                    if(mem != null)
                        saver.loadProfile(mem.getID());

                for(int i=1;i<8;i++)
                    inv.setItem(i,window);
                for(int i=45;i<54;i++)
                    inv.setItem(i,window);

                inv.setItem(8,closeItem);
                inv.setItem(0,newItem(Material.BIRCH_HANGING_SIGN,c+"Team Members",(owner.canManageMembers()) ? "§7View your team members" : "§7View and manage your team members"));

                for(int i=9;i<ordered.size()+9;i++) {
                    TeamsPlayer mem = ordered.get(i-9);
                    List<String> memlore = new ArrayList<>();
                    List<TeamRank> ranks = team.getRanks();
                    memlore.addAll(Arrays.asList("§6Rank: §e"+mem.getRank().getColoredName(),mem.isOnline() ? "§aOnline" : "§4§oOffline"));
                    if(team.equals(owner.getTeam()) && owner.canPromote(mem))
                        memlore.add("§c(Left-Click) §7- §dPromote to "+ranks.get(ranks.indexOf(mem.getRank())-1).getColoredName());
                    if(team.equals(owner.getTeam()) && owner.canDemote(mem))
                        memlore.add("§a(Right-Click) §7- §6Demote to "+ranks.get(ranks.indexOf(mem.getRank())+1).getColoredName());
                    if(team.equals(owner.getTeam()) && owner.hasPermission(TeamPermission.REMOVE_MEMBERS) && !mem.equals(owner))
                        memlore.add("§6[Shift] §7+ §a(Right-Click) §7- §cRemove from team");
                    inv.setItem(i, getSkull(mem.getOfflinePlayer().getUniqueId(), c+mem.getName(),memlore,1));
                }

                break;
            }
            case INFO:
            {
                Team team = user.getActiveTeam();

                for(int i=1;i<54;i++)
                    inv.setItem(i,window);

                inv.setItem(0,getMenuBanner(team,c+"Team "+team.getName(),Arrays.asList(team.getDescription(),"","§7View info about this team")));
                inv.setItem(8,closeItem);

                for(int i=18;i<38;i++) {
                    inv.setItem(i, window);
                    if((i-2)%9==0)
                        i+=7;
                }

                inv.setItem(29,getSkull(Bukkit.getOfflinePlayer(team.getOwnerID()),c+"Team Members",
                        Arrays.asList("§eMembers: §a"+team.getNumberOfMembers(),"","§aClick to view members"),1));

                inv.setItem(31,newItem(Material.MAP,c+"Territory","§eClaimed Regions: §a"+team.getTerritory().size()));
                inv.setItem(33,newItem(Material.EXPERIENCE_BOTTLE,c+"Team Level","§eLevel: §a"+team.getLevel()));

                break;
            }
            case MYCLAIMS: {
                Team t = owner.getTeam();

                List<Chunk> myclaims = t.getTerritory();

                for(int i=1;i<8;i++)
                    inv.setItem(i,window);
                for(int i=45;i<54;i++)
                    inv.setItem(i,window);
                inv.setItem(0,newItem(Material.MAP,c+"Team Territory",owner.hasPermission(TeamPermission.REMOVE_CLAIM) ? "§7Manage your team's territory" : "§7View your team's territory"));
                inv.setItem(8,closeItem);
                int tcost = pluginConfig.costPerAdditionalClaim;
                inv.setItem(49,getMenuBanner(owner.getTeam(),c+"Claim Current Territory",
                        Arrays.asList(isClaimable(p.getChunk(),owner) ? "§c(Left-Click) §7- §aClaim current chunk" : "§cYou are not able to claim this territory!",
                                t.getMaxClaims() < 144 ? owner.getBalance() >= tcost ? "§6[Shift] §7+ §a(Right-Click) §7- §bPurchase +1 Claim" : "" : "",
                                t.getMaxClaims() < 144 ? owner.getBalance() >= tcost ? "§7Cost: §a"+tcost+star : "§7Cost: §c"+tcost+star : "§6§oNo more claims can be bought",
                                "","§eNumber of claims left: "+getColorMagnitude(((double)(t.getClaimsLeft()))/((double)t.getMaxClaims())) + t.getClaimsLeft()
                        )
                ));

                if(myclaims.size() > 36)
                    inv.setItem(45,newItem(Material.RECOVERY_COMPASS,c+"Page Controller",Arrays.asList("§c<Left-Click §7| §aRight-Click>","§7Page "+(owner.getTerritoryPage()+1)),1));

                int territory_page = user.getTerritoryPage();
                for(int i=9;i<45;i++){
                    int territory_index = i-9 + 36*territory_page;
                    if(myclaims.size() <= territory_index)
                        break;
                    Chunk mychunk = myclaims.get(territory_index);
                    inv.setItem(i,newItem(getMaterialFromBiome(mychunk.getBlock(8,150,8).getBiome()),c+"Region "+territory_index
                            ,Arrays.asList("§7Location: §e(x="+mychunk.getBlock(8,0,8).getX()+",z="+mychunk.getBlock(8,0,8).getZ()+")",
                                    owner.hasPermission(TeamPermission.REMOVE_CLAIM) ? "§6[Shift] §7+ §a(Right-Click) §7- §cUnclaim" : ""),1));
                }

                break;
            }
            case TERRITORY_POWER_UPS: {
                Team team = owner.getTeam();

                for (int i = 1; i < 54; i++)
                    inv.setItem(i, window);
                inv.setItem(0, newItem(Material.CALIBRATED_SCULK_SENSOR, c + "Territory Power-Ups",
                        Arrays.asList((owner.hasPermission(TeamPermission.TOGGLE_POWERUP) ? "§7View " : "§7Manage ") + "§7what power-ups apply to your",
                                "§7team's territory"), 1));
                inv.setItem(8, closeItem);

                List<Integer> indices = getCenteredIndexes(all_powerups.size());
                for(int i = 0;i < all_powerups.size(); i++){
                    TeamPowerupType type = all_powerups.get(i);
                    ItemStack item = newItem(type.getIcon(), c + type.getDisplayname(), Arrays.asList(
                            "§7"+type.getDescription(), "",
                            team.hasPowerUp(type) ?
                                    (team.getActivePowerups().contains(type) ?
                                     "§aACTIVE" : "§cINACTIVE")
                                    : "§eCost: §a"+ getCommaNumeral(type.getCost()) + star,
                            owner.hasPermission(TeamPermission.TOGGLE_POWERUP) && !team.hasPowerUp(type) ? owner.getBalance() >= type.getCost() ? "§aClick to purchase" : "§cInsufficient funds" : "§eClick to toggle"
                    ),1);
                    item.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
                    inv.setItem(indices.get(i),item);
                }
                break;
            }
            case TOWN_WARPS: {
                boolean hasTownWarp = owner.hasTeam() && owner.getTeam().getTownWarp() != null;
                for (int i = 1; i < 8; i++)
                    inv.setItem(i, window);
                for (int i = 45; i < 54; i++)
                    inv.setItem(i, window);
                inv.setItem(0, newItem(Material.BELL, c + "Town Warps", "§7Choose a town warp or create your own"));
                inv.setItem(8, closeItem);
                inv.setItem(49, newItem(Material.ENDER_EYE, c + "Create Town Warp", hasTownWarp ? "§cYour team already has a town!" :
                        !owner.hasPermission(TeamPermission.CREATE_TOWN_WARP) ? "§cYou don't have permission to create a Town Warp" :
                        hasTownWarp ? "§cYour team already has a Town Warp!" : "§c(Left-Click) §7- §aCreate Town Warp at your location"));
                for (int i = 9; i < 9 + town_warps.size(); i++) {
                    TeamWarp w = town_warps.get(i - 9);
                    int wx = (int) w.getLocation().getX();
                    int wy = (int) w.getLocation().getY();
                    int wz = (int) w.getLocation().getZ();
                    List<String> lore = new ArrayList<>(Arrays.asList("§e§oCreated by §a" + w.getTeam().getName(),
                            "§7(§a" + wx + "§7,§b" + wy + "§7,§c" + wz + "§7)", "", "§c(Left-Click)§7 - §aTeleport"));
                    if (owner.hasPermission(TeamPermission.MANAGE_WARP))
                        lore.addAll(Arrays.asList("§c(Left-Click)§7 with §aItem§7 - §dChange Icon",
                                "§a(Right-Click) §7- §bRename", "§6[Shift]§7 + §a(Right-Click)§7 - §cDelete"));
                    inv.setItem(i, newItem(w.getIcon(), c + w.getName(), lore, 1));
                }

                break;
            }
            case PERMISSIONS: {
                TeamRank r = owner.getSelectedRank();
                inv.setItem(0,newItem(r.getIcon(),r.getColoredName(),"§7Edit this rank's permissions"));
                inv.setItem(8, closeItem);

                int[] slots = {9,10,11,12,18,19,20,21,27,28,29,30,36,37,38,39,45,46,47,48};
                List<TeamPermission> allowed = r.getPerms();
                List<TeamPermission> denied = new ArrayList<>(List.of(TeamPermission.values()));
                denied.removeAll(allowed);

                for(int i=1;i<4;i++)
                    inv.setItem(i,newItem(Material.LIME_CONCRETE,"§a§lAllowed"));
                for(int i=5;i<8;i++)
                    inv.setItem(i,newItem(Material.RED_CONCRETE,"§c§lNot Allowed"));
                for(int i=4;i<56;i+=9)
                    inv.setItem(i,window);
                for(int i=0;i<allowed.size();i++){
                    TeamPermission perm = allowed.get(i);
                    inv.setItem(slots[i],newItem(perm.getIcon(),"§a§l"+format(perm.name()),Arrays.asList("§7"+perm.getDescription(),"§c(Left-Click) §7- §cRemove Permission"),1));
                }
                for(int i=0;i<denied.size();i++){
                    TeamPermission perm = denied.get(i);
                    inv.setItem(slots[i]+5,newItem(perm.getIcon(),"§c§l"+format(perm.name()),Arrays.asList("§7"+perm.getDescription(),"§c(Left-Click) §7- §aGrant Permission"),1));
                }
                break;
            }
            case RANKS: {
                Team t = owner.getTeam();
                inv.setItem(0,newItem(Material.IRON_HELMET,c+"Manage Ranks","§7Create or modify team ranks"));
                inv.setItem(8, closeItem);

                for(int i=1;i<8;i++)
                    inv.setItem(i,window);
                for(int i=45;i<54;i++)
                    inv.setItem(i,window);

                List<TeamRank> ranks = t.getRanks();

                List<String> rankLore = new ArrayList<>();
                if(ranks.size() <= pluginConfig.maxNumRanks && ranks.size() <= 36)
                    rankLore.add("§c(Left-Click) §7- §aCreate New Rank");
                rankLore.add("§eNumber of ranks: "+getColorMagnitude((pluginConfig.maxNumRanks - (double)ranks.size())/pluginConfig.maxNumRanks)+ranks.size() + "/"+pluginConfig.maxNumRanks);
                inv.setItem(49,newItem(Material.GOLDEN_HELMET,"§a§l+ "+c+"New Rank",rankLore,1));

                int rankid = 9;
                for(TeamRank rank:ranks){
                    List<String> lore = new ArrayList<>();
                    int rankIndex = ranks.indexOf(rank);
                    lore.add("§7Rank Hierarchy: "+getColorMagnitude((rankIndex+0.0)/ranks.size())+(rankIndex+1));
                    lore.add("§c(Left-Click) §7- §eEdit");
                    if(rankIndex > 1)
                        lore.add( "§6[Shift] §7+ §c(Left-Click) §7- §bReorder §a§l+");
                    if(rankIndex > 0 && rankIndex != ranks.size()-1)
                        lore.add("§6[Shift] §7+ §a(Right-Click) §7- §bReorder §c§l-");
                    ItemStack item = newItem(rank.getIcon(),rank.getColoredName(),lore,1);
                    item.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
                    inv.setItem(rankid,item);
                    rankid++;
                }

                break;
            }
            case EDIT_RANK: {
                Team t = owner.getTeam();
                TeamRank rank = owner.getSelectedRank();

                for(int i=0;i<9;i++) {
                    inv.setItem(i, window);
                    inv.setItem(i+9, window);
                    inv.setItem(i+45, window);
                }

                inv.setItem(8,closeItem);
                inv.setItem(13,newItem(rank.getIcon(),c+"Edit Rank",Arrays.asList(
                        "§7Edit settings for "+rank.getColoredName(),
                        "§c(Left-Click) §7with §aItem §7- §bChange Icon"
                ),1));

                inv.setItem(28,newItem(Material.NAME_TAG,c+"Rank Name",Arrays.asList(
                        "§7Rank name: "+rank.getColoredName(),
                        "§a(Right-Click) §7- §bRename Rank"
                ),1));
                inv.setItem(30,newItem(Material.valueOf(rank.getColor().name()+"_DYE"),c+"Rank Color",Arrays.asList(
                        "§7Rank Color: "+getTextColor(rank.getColor())+"§l"+format(rank.getColor().name()),
                        "§c(Left-Click) §7with §aDye §7- §bChange Color"
                ),1));

                inv.setItem(32,newItem(Material.COPPER_DOOR,c+"Permissions",
                        rank.equals(t.getCaptainRank()) ? "§cCaptain permissions cannot be edited!" : "§7Edit permissions for rank "+rank.getColoredName()
                ));
                inv.setItem(34,newItem(Material.LEATHER_HELMET,c+"Make Default",
                        t.getDefaultRank().equals(rank) ?
                                "§aThis is the default rank" :
                                t.getCaptainRank().equals(rank) ? "§cThe Captain rank can't be default!" : "§c(Left-Click) §7- §aMake Default"
                ));

                if(!t.getCaptainRank().equals(rank) && t.canRemoveRank(rank))
                    inv.setItem(49,newItem(Material.LAVA_BUCKET,c+"Delete Rank","§6[Shift] §7+ §a(Right-Click) §7- §4Delete Rank"));

                break;
            }
            case ADMIN: {
                for(int i=1;i<54;i++) {
                    inv.setItem(i, window);
                }
                inv.setItem(8,closeItem);
                inv.setItem(0,newItem(Material.REPEATING_COMMAND_BLOCK,c+"Admin Menu","§7Manage PJ's Teams at an administrative level"));

                inv.setItem(19,newItem(Material.SPYGLASS,c+"Chat Moderation",Arrays.asList(
                        "§7Allow administrators to monitor private Team Chat messages for safety",
                        pluginConfig.chatModeration ? "§a§lON" : "§c§lOFF"
                ),1));
                inv.setItem(20,newItem(Material.GOLDEN_CHESTPLATE,c+"Max Number of Teams",Arrays.asList(
                        "§7Max number of teams the server will allow",
                        "§7Current maximum: §a"+ (pluginConfig.maxNumTeams > 0 ? pluginConfig.maxNumTeams : "§cUnlimited"),
                        "§c(Left-Click) §7- §c-1",
                        "§a(Right-Click) §7- §a+1"
                ),1));
                inv.setItem(21,newItem(Material.MAP,c+"Max Claims Per Team",Arrays.asList(
                        "§7Max number of claims a team can gain by inviting new members or purchasing upgrades",
                        "§7Current maximum: §a"+ (pluginConfig.maxNumClaims > 0 ? pluginConfig.maxNumClaims : "§cUnlimited"),
                        "§c(Left-Click) §7- §c-1",
                        "§a(Right-Click) §7- §a+1"
                ),1));
                inv.setItem(22,newItem(Material.OAK_CHEST_BOAT,c+"Number of Claims Per New Member",Arrays.asList(
                        "§7Number of new available claims a team will gain when a new player joins",
                        "§7Current amount: §a"+ pluginConfig.claimsPerNewMember,
                        "§c(Left-Click) §7- §c-1",
                        "§a(Right-Click) §7- §a+1"
                ),1));
                inv.setItem(23,newItem(Material.TROPICAL_FISH_BUCKET,c+"Max Members Per Team",Arrays.asList(
                        "§7Max number of players a team can have",
                        "§7Current maximum: §a"+ (pluginConfig.maxNumMembers > 1 ? pluginConfig.maxNumMembers : "§cUnlimited"),
                        "§c(Left-Click) §7- §c-1",
                        "§a(Right-Click) §7- §a+1"
                ),1));
                inv.setItem(24,newItem(Material.ENDER_PEARL,c+"Starting Number of Warps",Arrays.asList(
                        "§7How many Team Warps a team starts with when created",
                        "§7Current amount: §a"+ pluginConfig.defaultNumTeamWarps,
                        "§c(Left-Click) §7- §c-1",
                        "§a(Right-Click) §7- §a+1"
                ),1));
                inv.setItem(25,newItem(Material.ENDER_EYE,c+"Number of Warps Per New Member",Arrays.asList(
                        "§7How many Team Warps a team will gain when a player is added",
                        "§7Current amount: §a"+ pluginConfig.warpsPerNewMember,
                        "§c(Left-Click) §7- §c-1",
                        "§a(Right-Click) §7- §a+1"
                ),1));
                inv.setItem(28,newItem(Material.CHEST,c+"Starting Number of Claims",Arrays.asList(
                        "§7Number of claims a team gets before adding any members",
                        "§7Current amount: §a"+ pluginConfig.defaultNumClaims,
                        "§c(Left-Click) §7- §c-1",
                        "§a(Right-Click) §7- §a+1"
                ),1));


//                if(pluginConfig.editedConfig)
//                    inv.setItem(4,newItem(Material.WEATHERED_COPPER,c+"Save Config","§aSettings have been modified. Click to save."));
//                else inv.setItem(4,newItem(Material.COPPER_BLOCK,c+"Save Config","§aSettings have been modified. Click to save."));
                break;
            }
        }
        p.openInventory(inv);
    }

    public void postRequest(TeamRequest request){
        TeamsPlayer receiver = request.getReceiver();
        TeamsPlayer sender = request.getSender();
        Team t = sender.getTeam();
        receiver.setRequest(request);
        playSound(receiver.getPlayer(),Sound.BLOCK_NOTE_BLOCK_CHIME,1,1);
        playSound(receiver.getPlayer(),Sound.ENTITY_CHICKEN_EGG,1,1);
        sender.sendMessage("You have sent a Team invite to §e"+receiver.getName());
        receiver.sendMessage("You have received a new Team invite from §e§l" + t.getName()+"§a. Type §6/teams accept §ato accept this invite.");
        new BukkitRunnable(){
            public void run(){
                if(receiver.getRequest() == null){
                    cancel();
                }
                else if(request.getTimeRemaining() <= 0) {
                    cancel();
                    receiver.setRequest(null);
                    playSound(receiver.getPlayer(),Sound.BLOCK_LAVA_EXTINGUISH,1,1);
                    receiver.sendError("Your Team invite to §e§l" + t.getName() + " §chas expired.");
                    sender.sendError("Your Team invite to " + receiver.getName() + " §chas expired.");
                }
            }
        }.runTaskTimer(this,20L,20L);
    }

    public void runPlayerTask(TeamsPlayer tp){
        new BukkitRunnable(){
            public void run(){
                if(tp==null) {
                    cancel();
                    return;
                }
                if(!tp.isOnline()){
                    cancel();
                    return;
                }
                Player pl = tp.getPlayer();
                UUID plid = pl.getUniqueId();

                Chunk chunk = pl.getChunk();

                if(protection.containsKey(chunk)){
                    Team t = protection.get(chunk);
                    if(tp.getLastTerritory() != protection.get(chunk).getID()){
                        tp.setLastTerritory(t.getID());
                        tp.sendMessage("You are now entering " + (t.isMember(tp) ? "§b" : "§c") +t.getName()+" territory.");
                        pl.playSound(pl.getLocation(),t.isMember(tp) ? Sound.BLOCK_NOTE_BLOCK_BELL : Sound.BLOCK_NOTE_BLOCK_BASS,1,1);
                        if(!t.isMember(tp)){

                            // Prevent players from leading boats into other's territory to capture mobs or deliver creepers
                            for(Entity ent:pl.getNearbyEntities(20,20,20)){
                                if(ent instanceof Leashable lead){
                                    if(lead.isLeashed() && lead.getLeashHolder() instanceof Player leader){
                                        if(leader.equals(pl)){
                                            lead.setLeashHolder(null);
                                        }
                                    }
                                }
                            }

                            alarm_cooldown.putIfAbsent(plid,0L);
                            if(t.isPowerupActive(TeamPowerupType.SILENT_ALARM) && System.currentTimeMillis() - alarm_cooldown.get(plid) >= 8000){
                                for(TeamsPlayer member: t.getMembers()){
                                    if(member.hasPermission(TeamPermission.SILENT_ALARM)){
                                        member.sendMessage("§cPlayer §e§l"+tp.getName()+" §chas entered your territory.");
                                        playSound(member.getPlayer(),Sound.ENTITY_PILLAGER_DEATH,1,1);
                                    }
                                }
                                alarm_cooldown.put(plid,System.currentTimeMillis());
                            }
                            if(t.isPowerupActive(TeamPowerupType.DRAGON_WARNING))
                                pl.playSound(pl.getLocation(),Sound.ENTITY_ENDER_DRAGON_GROWL,5F,1);
                        }
                    }
//                    if(t.isPowerupActive(TeamPowerupType.BORDER)){
//                        Chunk cn = pl.getLocation().clone().add(0,0,-16).getChunk();
//                        Chunk cs = pl.getLocation().clone().add(0,0,16).getChunk();
//                        Chunk ce = pl.getLocation().clone().add(16,0,0).getChunk();
//                        Chunk cw = pl.getLocation().clone().add(-16,0,0).getChunk();
//
//                        boolean bcn = !protection.containsKey(cn);
//                        if(!bcn)
//                            bcn = !protection.get(cn).equals(t);
//                        boolean bcs = !protection.containsKey(cs);
//                        if(!bcs)
//                            bcs = !protection.get(cs).equals(t);
//                        boolean bce = !protection.containsKey(ce);
//                        if(!bce)
//                            bce = !protection.get(ce).equals(t);
//                        boolean bcw = !protection.containsKey(cw);
//                        if(!bcw)
//                            bcw = !protection.get(cw).equals(t);
//
//                        if(bcn){
//                            Location loc = new Location(cn.getWorld(),cn.getX()-16,pl.getLocation().getY(),cn.getZ()-15);
//                            for(double i=0;i<16;i+=0.25){
//                                cn.getWorld().spawnParticle(Particle.SMALL_FLAME,loc.clone().add(i,0,0),0);
//                            }
//                        }
//                        if(bcs){
//                            Location loc = new Location(cs.getWorld(),cs.getX()-16,pl.getLocation().getY(),cs.getZ());
//                            for(double i=0;i<16;i+=0.25){
//                                cs.getWorld().spawnParticle(Particle.SMALL_FLAME,loc.clone().add(i,0,0),0);
//                            }
//                        }
//                        if(bce){
//                            Location loc = new Location(ce.getWorld(),ce.getX(),pl.getLocation().getY(),ce.getZ()-16);
//                            for(double i=0;i<16;i+=0.25){
//                                ce.getWorld().spawnParticle(Particle.SMALL_FLAME,loc.clone().add(0,0,i),0);
//                            }
//                        }
//                        if(bcw){
//                            Location loc = new Location(cw.getWorld(),cw.getX()-16,pl.getLocation().getY(),cw.getZ()-15);
//                            for(double i=0;i<16;i+=0.25){
//                                cw.getWorld().spawnParticle(Particle.SMALL_FLAME,loc.clone().add(0,0,i),0);
//                            }
//                        }
//                    }
                    if(t.isMember(tp)){
                        if(t.isPowerupActive(TeamPowerupType.REGEN))
                            pl.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION,80,0));
                        if(t.isPowerupActive(TeamPowerupType.SPEED))
                            pl.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,80,1));
                        if(t.isPowerupActive(TeamPowerupType.STRENGTH))
                            pl.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH,80,0));
                        if(t.isPowerupActive(TeamPowerupType.NIGHT_VISION))
                            pl.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION,240,0));
                        if(t.isPowerupActive(TeamPowerupType.JUMP_BOOST))
                            pl.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST,80,1));
                        if(t.isPowerupActive(TeamPowerupType.NO_HUNGER)) {
                            pl.setFoodLevel(20);
                            pl.addPotionEffect(new PotionEffect(PotionEffectType.SATURATION,80,0));
                        }
                    }
                }
                else {
                    if(computer != null) {
                        if (computer.isInSpawn(chunk)) {
                            if (tp.getLastTerritory() != -2) {
                                tp.setLastTerritory(-2);
                            }
                        }
                    }
                    if(tp.getLastTerritory() > -1 ){
                        tp.setLastTerritory(-1);
                        tp.sendMessage("You are now entering §efree territory");
                        pl.playSound(pl.getLocation(),Sound.BLOCK_NOTE_BLOCK_XYLOPHONE,1,1);
                    }
                }
            }
        }.runTaskTimer(this,0L,20L);
    }

    public void addMapMarkers(){
        if(bluemap != null) {
            bluemap.getMap(pluginConfig.worldName).ifPresent(map -> {
                MarkerSet publicWarpSet = map.getMarkerSets().computeIfAbsent("public-warps", id ->
                        MarkerSet.builder()
                                .label("Town Warps")
                                .toggleable(true)
                                .defaultHidden(false)
                                .build()
                );

                for (TeamWarp w : town_warps) {
                    POIMarker marker = POIMarker.builder()
                            .label(w.getName())
                            .position(w.getLocation().getX(), w.getLocation().getY(), w.getLocation().getZ())
                            .icon("https://github.com/pajamasoft/pjs-media/blob/main/icons/town-warp.png?raw=true", 16, 16)
                            .build();
                    publicWarpSet.getMarkers().put(w.getName().toLowerCase(), marker);
                }
            });
        }
    }

    public void updateMapMarkers() {
        if (bluemap != null) {
            bluemap.getMap(pluginConfig.worldName).ifPresent(map -> {
                if (map.getMarkerSets().containsKey("public-warps")) {
                    map.getMarkerSets().get("public-warps").getMarkers().clear();
                }
            });

            addMapMarkers();
        }
    }
}
