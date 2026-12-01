import static org.junit.jupiter.api.Assertions.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for AuctionSim.
 */
public class AuctionSimTest
{

    private AuctionSim sim;

    @BeforeEach
    public void setUp()
    {
        sim = new AuctionSim();
    }


    @Test
    public void testAddAndRunBasicAuction()
    {
        Bidder b1 = new Bidder("Alice", 100, "Art");
        Bidder b2 = new Bidder("Bob", 100, "Art");
        Item item = new Item("Painting", 20, "Art");

        sim.addBidder(b1);
        sim.addBidder(b2);
        sim.addItem(item);

        assertTrue(sim.hasMoreItems());
        assertEquals(item, sim.startNextItem());
        assertTrue(sim.isRoundActive());
        assertEquals(1, sim.getCurrentLoop());

        assertEquals(b1, sim.getCurrentBidder());
        assertTrue(sim.placeBid(30));
        assertEquals(b2, sim.getCurrentBidder());
        sim.passTurn();

        while (!sim.isReadyToClose())
        {
            sim.passTurn();
        }

        assertTrue(sim.isReadyToClose());
        sim.closeCurrentItem();

        assertEquals(item, sim.getLastClosedItem());
        assertEquals(b1, item.getHighestBidder());
        assertEquals(70.0, b1.getBudget());
    }


    @Test
    public void testBidLoopExecution()
    {
        Bidder b1 = new Bidder("Alice", 200, "Tech");
        Bidder b2 = new Bidder("Bob", 200, "Tech");
        Item item = new Item("Tablet", 50, "Tech");

        sim.addBidder(b1);
        sim.addBidder(b2);
        sim.addItem(item);

        sim.startNextItem();

        sim.passTurn();
        sim.passTurn();

        assertEquals(2, sim.getCurrentLoop());

        while (!sim.isReadyToClose())
        {
            sim.passTurn();
        }

        assertTrue(sim.isReadyToClose());
        sim.closeCurrentItem();
        assertFalse(sim.isRoundActive());
    }


    @Test
    public void testObserverListenerNotifications()
    {
        List<String> events = new ArrayList<>();
        sim.addListener(events::add);

        Bidder b1 = new Bidder("Alice", 100, "Art");
        Item item = new Item("Vase", 10, "Art");
        sim.addBidder(b1);
        sim.addItem(item);

        sim.startNextItem();
        sim.placeBid(20);
        while (!sim.isReadyToClose())
        {
            sim.passTurn();
        }
        sim.closeCurrentItem();

        assertTrue(events.stream().anyMatch(e -> e.contains("Vase")));
        assertTrue(events.stream().anyMatch(e -> e.contains("Alice bid $20.00")));
        assertTrue(events.stream().anyMatch(e -> e.contains("CLOSED: Vase won by Alice")));
    }


    @Test
    public void testAutoProxyTurnsWithPreferenceBoost()
    {
        Bidder proxySports = new Bidder("Tyler", 500, "Sports");
        proxySports.setMaxProxyBid(40.0); // 10% boost on Sports -> 44.0 cap

        Bidder proxyDrinks = new Bidder("Andrew", 500, "Drinks");
        proxyDrinks.setMaxProxyBid(35.0); // No boost on Sports -> 35.0 cap

        Item ball = new Item("Football", 20.0, "Sports");
        sim.addBidder(proxySports);
        sim.addBidder(proxyDrinks);
        sim.addItem(ball);

        sim.startNextItem();
        sim.processAutoProxyTurns();

        assertTrue(sim.isReadyToClose());
        sim.closeCurrentItem();

        assertEquals(proxySports, ball.getHighestBidder());
        assertEquals(35.0, ball.getCurrentBid(), 0.001);
        assertEquals(465.0, proxySports.getBudget(), 0.001);
    }


    @Test
    public void testExportSummaryFile() throws IOException
    {
        Bidder b1 = new Bidder("Alice", 150, "Art");
        Item item = new Item("Sculpture", 50, "Art");
        sim.addBidder(b1);
        sim.addItem(item);

        sim.startNextItem();
        sim.placeBid(70);
        while (!sim.isReadyToClose())
        {
            sim.passTurn();
        }
        sim.closeCurrentItem();

        File outFile = File.createTempFile("auction_summary_", ".txt");
        outFile.deleteOnExit();

        sim.exportSummary(outFile.getAbsolutePath());
        String text = Files.readString(outFile.toPath());

        assertTrue(text.contains("Sculpture [Art]: Won by Alice for $70.00"));
        assertTrue(text.contains("Alice: $80.00 remaining (1 items won)"));
    }


    @Test
    public void testBadInputsAndNulls()
    {
        assertThrows(IllegalArgumentException.class, () -> new AuctionSim(0));
        assertThrows(IllegalArgumentException.class, () -> sim.addListener(null));
        assertThrows(IllegalArgumentException.class, () -> sim.addBidder(null));
        assertThrows(IllegalArgumentException.class, () -> sim.addItem(null));
        assertThrows(IllegalArgumentException.class, () -> sim.exportSummary(""));
        assertThrows(IllegalStateException.class, () -> sim.startNextItem());
    }


    @Test
    public void testActionWithoutActiveTurnThrowsException()
    {
        assertThrows(IllegalStateException.class, () -> sim.placeBid(50.0));
        assertThrows(IllegalStateException.class, () -> sim.passTurn());
        assertThrows(IllegalStateException.class, () -> sim.closeCurrentItem());
    }


    @Test
    public void testExceptionsWhenStartingEmpty()
    {
        assertThrows(IllegalStateException.class, () -> sim.startNextItem());
    }
}