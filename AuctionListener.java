/**
 * Observer for receiving automatic state change notifications
 * from AuctionSim without polling.
 */
public interface AuctionListener 
{
    /**
     * Called whenever the simulation state changes
     *
     * @param eventMessage description of the change
     */
    void onStateChanged(String eventMessage);
}