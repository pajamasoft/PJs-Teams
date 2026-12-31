package net.pajamasoft.pJsTeams;

public class TeamRequest {

    private final TeamsPlayer sender;
    private final TeamsPlayer receiver;
    private final Long timestamp;

    public TeamRequest(TeamsPlayer sender, TeamsPlayer receiver){
        this.sender = sender;
        this.receiver = receiver;
        timestamp = System.currentTimeMillis();
    }


    // GETTERS //
    public TeamsPlayer getReceiver(){
        return receiver;
    }
    public TeamsPlayer getSender(){
        return sender;
    }
    public Long getTime(){
        return timestamp;
    }
    public Long getTimeRemaining(){
        return 300000 - (System.currentTimeMillis()-timestamp);
    }
    public Team getTeam(){
        return sender.getTeam();
    }
}
