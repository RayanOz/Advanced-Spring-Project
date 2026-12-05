package fr.cytech.dinnerphilo.tokenprotocol.dto;

public class OkDto {
    private long fromNodeId;
    private long forkId;

    public OkDto(){}
    public OkDto(long fromNodeId, long forkId){
        this.fromNodeId = fromNodeId;
        this.forkId = forkId;
    }

    public long getFromNodeId() {
        return fromNodeId;
    }

    public void setFromNodeId(long fromNodeId) {
        this.fromNodeId = fromNodeId;
    }

    public long getForkId() {
        return forkId;
    }

    public void setForkId(long forkId) {
        this.forkId = forkId;
    }
}
