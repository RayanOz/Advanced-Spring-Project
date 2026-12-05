package fr.cytech.dinnerphilo.tokenprotocol.dto;

public class TokenRequestDto {
    private long requesterId;
    private long targetForkId;
    private long logicalTs;

    public TokenRequestDto() {}

    public TokenRequestDto(long requesterId, long targetForkId, long logicalTs) {
        this.requesterId = requesterId;
        this.targetForkId = targetForkId;
        this.logicalTs = logicalTs;
    }

    public long getRequesterId() {
        return requesterId;
    }
    public void setRequesterId(long requesterId) {
        this.requesterId = requesterId;
    }
    public long getTargetForkId() {
        return targetForkId;
    }
    public void setTargetForkId(long targetForkId) {
        this.targetForkId = targetForkId;
    }
    public long getLogicalTs() {
        return logicalTs;
    }
    public void setLogicalTs(long logicalTs) {
        this.logicalTs = logicalTs;
    }

    @Override
    public String toString() {
        return "TokenRequestDto{" +
                "requesterId=" + requesterId +
                ", targetForkId=" + targetForkId +
                ", logicalTs=" + logicalTs +
                '}';
    }
}
