package fr.cytech.dinnerphilo.tokenprotocol.dto;

public class TokenTransferDto {
    private long forkId;
    private long ts;

    public long getForkId() {
        return forkId;
    }

    public void setForkId(long forkId) {
        this.forkId = forkId;
    }

    public long getTs() {
        return ts;
    }

    public void setTs(long ts) {
        this.ts = ts;
    }
}
