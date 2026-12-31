package net.pajamasoft.pJsTeams;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import static net.pajamasoft.pJsTeams.PJsTeams.isClaimable;
import static net.pajamasoft.pJsTeams.PJsTeams.pluginConfig;
import static net.pajamasoft.pjLib.PJLib.playSound;

public class commands implements CommandExecutor {

    private PJsTeams teams;

    public commands(PJsTeams teams){
        this.teams = teams;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if(sender instanceof Player p) {
            TeamsPlayer tp = teams.findPlayer(p.getUniqueId());
            if(tp == null)
                return true;
            try {
                if(args.length == 0){
                    teams.openMenu(p,TeamsMenuType.MAIN);
                }
                else if (args[0].equalsIgnoreCase("help")) {
                    p.sendMessage("§e§l         §b§lPJ's §e§lTeams         ");
                    p.sendMessage("§e§l------------------------------------");
                    p.sendMessage("§6/teams §7- §aMain command §7(opens the Teams menu)");
                    p.sendMessage("§6/teams §einvite §d{player} §7- Sends a Team invite to the specified player");
                    p.sendMessage("§6/teams §aaccept §7- Accepts a pending Team invite that was sent to you");
                    p.sendMessage("§6/teams §cdecline §7- Declines a pending Team invite that was sent to you");
                } else if (args[0].equalsIgnoreCase("invite")) {
                    if(!tp.hasTeam()){
                        tp.sendError("You need to be on a team in order to invite another player!");
                    }
                    else if(!tp.hasPermission(TeamPermission.INVITE_MEMBERS)){
                        tp.sendError("You must be a higher rank within your team to invite other players!");
                    }
                    else if(tp.getTeam().getNumberOfMembers() >= pluginConfig.maxNumMembers){
                        tp.sendError("Your team has reached the maximum number of members!");
                    }
                    else if(args.length == 2){
                        Player other = Bukkit.getPlayer(args[1]);
                        if(other != null){
                            TeamsPlayer tpo = teams.findPlayer(other.getUniqueId());
                            if(tpo.hasTeam()){
                                tp.sendError("This player already has a team!");
                            }
                            else if(tpo.getRequest() != null){
                                tp.sendError("This player already has a pending Team request.");
                            }
                            else{
                                TeamRequest request = new TeamRequest(tp,tpo);
                                teams.postRequest(request);
                            }
                        }
                        else{
                            tp.sendError("Cannot find player §e§o"+args[1]+"§c.");
                        }
                    }
                    else{
                        tp.sendError("That didn't work. Usage: §e§o/teams §a§oinvite §b§o{player}");
                    }
                } else if (args[0].equalsIgnoreCase("accept")) {
                    if(tp.getRequest() == null) {
                        tp.sendError("You do not have any active requests to accept!");
                    }
                    else if(tp.hasTeam()){
                        tp.sendError("You already have a team!");
                    }
                    else{
                        Team t = tp.getRequest().getTeam();
                        t.add(tp);
                        tp.setRequest(null);
                        tp.sendMessage("You have just joined the team §e§l"+t+"§a!");
                        playSound(p,Sound.ENTITY_PLAYER_LEVELUP,1,1);
                    }
                }
                else if (args[0].equalsIgnoreCase("decline")) {
                    if(tp.getRequest() == null) {
                        tp.sendError("You don't have any active requests to decline!");
                    }
                    else{
                        tp.sendMessage("You have declined the team request from §e§l"+tp.getRequest().getTeam().getName());
                        tp.setRequest(null);
                    }
                }
                else if(args[0].equalsIgnoreCase("claim")){
                    if(!tp.hasTeam()){
                        tp.sendError("You must be on a team to claim land.");
                    }
                    else if(!tp.hasPermission(TeamPermission.CLAIM)){
                        tp.sendError("You do not have permission to claim land at your rank.");
                    }
                    else if(!tp.getTeam().canClaimMore()){
                        tp.sendError("Your team cannot claim any more land!");
                    }
                    else if(!isClaimable(p.getLocation().getChunk(),tp)) {
                        tp.sendError("This chunk cannot be claimed!");
                    }
                    else{
                        Team tt = tp.getTeam();
                        tt.claimChunk(p.getLocation().getChunk());
                        teams.openMenu(p, TeamsMenuType.MAP);
                        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                    }
                }
                return true;
            }
            catch(Exception ex)
            {
                tp.sendError("Unknown command. Type §6§o/teams help §cfor a list of commands, or just type §6§o/teams §cto open the Teams Menu.");
                playSound(p, Sound.BLOCK_NOTE_BLOCK_BASS,1,1);
                ex.printStackTrace();
            }
        }
        return true;
    }
}
