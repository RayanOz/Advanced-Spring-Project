package fr.cytech.dinnerphilo.tokenprotocol.model;

public class ForkToken {
    private long forkId;
    private boolean owned;

    public ForkToken(long forkId, boolean owned) {
        this.forkId = forkId;
        this.owned = owned;
    }

    public long getForkId() {
        return forkId;
    }
    public boolean isOwned() {
        return owned;
    }
    public void setOwned(boolean owned) {
        this.owned = owned;
    }
}
