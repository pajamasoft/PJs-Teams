package net.pajamasoft.pJsTeams;

import java.util.HashMap;

public class TeamsPluginConfig {

    public int maxNumTeams = 0;
    public int maxNumRanks = 9;
    public int maxNumMembers = 24;
    public int defaultNumClaims = 9;
    public int maxNumClaims = 256;
    public int claimsPerNewMember = 9;
    public int costPerAdditionalClaim = 100;
    public int defaultNumTeamWarps = 3;
    public int warpsPerNewMember = 1;
    public boolean chatModeration = false;
    public boolean editedConfig = false;
    public String worldName = "world";
    public HashMap<TeamPowerupType,Integer> powerupCosts = new HashMap<>();

    public TeamsPluginConfig() {

    }
}
