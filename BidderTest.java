import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for Bidder.
 */
public class BidderTest
{

    private Bidder bidder;

    @BeforeEach
    public void setUp()
    {
        bidder = new Bidder("Bob", 500.0, "Sports");
    }


    @Test
    public void testValidCreation()
    {
        assertEquals("Bob", bidder.getName());
        assertEquals(500.0, bidder.getBudget());
        assertEquals("Sports", bidder.getPreference());
        assertEquals(0.0, bidder.getMaxProxyBid(), 0.001);
        assertTrue(bidder.getWonItems().isEmpty());
    }


    @Test
    public void testInvalidCreation()
    {
        assertThrows(
            IllegalArgumentException.class,
            () -> new Bidder("", 100, "Sports"));
        assertThrows(
            IllegalArgumentException.class,
            () -> new Bidder(null, 100, "Sports"));
        assertThrows(
            IllegalArgumentException.class,
            () -> new Bidder("Bob", -50, "Sports"));
        assertThrows(
            IllegalArgumentException.class,
            () -> new Bidder("Bob", 100, null));
    }


    @Test
    public void testDeduct()
    {
        bidder.deduct(150.0);
        assertEquals(350.0, bidder.getBudget());

        assertThrows(
            IllegalArgumentException.class,
            () -> bidder.deduct(-10.0));
        assertThrows(
            IllegalArgumentException.class,
            () -> bidder.deduct(600.0));
    }


    @Test
    public void testAddWonItem()
    {
        Item item = new Item("Bat", 50.0, "Sports");
        bidder.addWonItem(item);
        assertEquals(1, bidder.getWonItems().size());
        assertEquals(item, bidder.getWonItems().get(0));

        assertThrows(
            IllegalArgumentException.class,
            () -> bidder.addWonItem(null));
        assertThrows(
            UnsupportedOperationException.class,
            () -> bidder.getWonItems().clear());
    }


    @Test
    public void testProxyLimitAndPreferenceBoost()
    {
        assertEquals(0.0, bidder.getEffectiveProxyLimit("Sports"), 0.001);

        bidder.setMaxProxyBid(200.0);
        assertEquals(200.0, bidder.getMaxProxyBid(), 0.001);

        // Non-matching category uses base cap
        assertEquals(200.0, bidder.getEffectiveProxyLimit("Art"), 0.001);

        // Matching category ("sports") gives +10% boost -> 220.0
        assertEquals(220.0, bidder.getEffectiveProxyLimit("sports"), 0.001);

        // Boost is capped by current budget (500.0)
        bidder.setMaxProxyBid(480.0);
        assertEquals(500.0, bidder.getEffectiveProxyLimit("Sports"), 0.001);
    }


    @Test
    public void testInvalidProxyBidLimit()
    {
        assertThrows(
            IllegalArgumentException.class,
            () -> bidder.setMaxProxyBid(-10.0));
        assertThrows(
            IllegalArgumentException.class,
            () -> bidder.setMaxProxyBid(550.0));
        assertThrows(
            IllegalArgumentException.class,
            () -> bidder.setMaxProxyBid(Double.NaN));
    }
}