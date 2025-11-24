package Project.Common;

public class PointsPayload extends Payload {
    private long clientId;
    private int points;

    public PointsPayload() {
        setPayloadType(PayloadType.SYNC_POINTS);
    }

    public long getClientId() {
        return clientId;
    }

    public void setClientId(long clientId) {
        this.clientId = clientId;
    }

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        this.points = points;
    }
    // syv4 11/23/25
    // Requirement: properly override the toString() method for debug output
    @Override
    public String toString() {
        return String.format("PointsPayload[clientId=%d, points=%d, type=%s]", 
            clientId, points, getPayloadType());
    }
}