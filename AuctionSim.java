import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Core auction simulation. Owns the item queue and the bidder queue, runs one
 * item at a time, evaluates bids, and decides winners. MVP rules: each bidder
 * gets exactly one turn per item (bid or pass). The highest valid bid wins and
 * only the winner pays. If everybody passes, the item will not be sold. After a
 * bidder's turn, they will move to the back of the queue. When an item closes,
 * the queue is rotated one extra place so a different bidder goes first on the
 * next item. 
 * 
 * Deliverable 4 update: Supports multi-round Bid Loops where active
 * bidders go around the queue repeatedly until competition narrows or max loops
 * are hit.
 */
public class AuctionSim
{
    public static final int DEFAULT_MAX_LOOPS = 3;
    public static final double PROXY_BID_INCREMENT = 5.0;

    private final AuctionQueue<Bidder> bidders;
    private final AuctionQueue<Item> items;
    private final List<Item> closedItems;
    private final List<Bidder> allBidders;
    private final List<AuctionListener> listeners;

    private Item currentItem;
    private Item lastClosedItem;
    private int currentLoop;
    private final int maxLoops;
    private int turnsRemainingInLoop;
    private boolean roundActive;

    public AuctionSim()
    {
        this(DEFAULT_MAX_LOOPS);
    }


    public AuctionSim(int maxLoops)
    {
        if (maxLoops <= 0)
        {
            throw new IllegalArgumentException("Max loops must be positive.");
        }
        this.bidders = new AuctionQueue<>();
        this.items = new AuctionQueue<>();
        this.closedItems = new ArrayList<>();
        this.allBidders = new ArrayList<>();
        this.listeners = new ArrayList<>();
        this.maxLoops = maxLoops;
        this.currentLoop = 0;
        this.turnsRemainingInLoop = 0;
        this.roundActive = false;
    }

    // --- Observer Management ---


    public void addListener(AuctionListener listener)
    {
        if (listener == null)
        {
            throw new IllegalArgumentException("Listener cannot be null.");
        }
        listeners.add(listener);
    }


    private void notifyListeners(String message)
    {
        for (AuctionListener listener : listeners)
        {
            listener.onStateChanged(message);
        }
    }

    // --- Setup Methods ---


    public void addBidder(Bidder bidder)
    {
        if (bidder == null)
        {
            throw new IllegalArgumentException("Bidder cannot be null.");
        }
        bidders.enqueue(bidder);
        allBidders.add(bidder);
    }


    public void addItem(Item item)
    {
        if (item == null)
        {
            throw new IllegalArgumentException("Item cannot be null.");
        }
        items.enqueue(item);
    }


    public boolean hasMoreItems()
    {
        return !items.isEmpty();
    }


    public int getBidderCount()
    {
        return bidders.size();
    }

    // --- Round & Bid Loop Lifecycle ---


    public Item startNextItem()
    {
        if (roundActive)
        {
            throw new IllegalStateException(
                "An auction round is already active.");
        }
        if (items.isEmpty())
        {
            throw new IllegalStateException("No items remaining to auction.");
        }
        if (bidders.isEmpty())
        {
            throw new IllegalStateException(
                "No bidders registered for the auction.");
        }

        currentItem = items.dequeue();
        currentLoop = 1;
        turnsRemainingInLoop = bidders.size();
        roundActive = true;

        notifyListeners(
            "Started auction for '" + currentItem.getName() + "' (Start: $"
                + String.format("%.2f", currentItem.getStartPrice())
                + ", Category: " + currentItem.getCategory() + ")");
        return currentItem;
    }


    public boolean isRoundActive()
    {
        return roundActive;
    }


    public Item getCurrentItem()
    {
        return currentItem;
    }


    public Bidder getCurrentBidder()
    {
        if (!roundActive)
        {
            throw new IllegalStateException("No active auction round.");
        }
        return bidders.peek();
    }


    public int getCurrentLoop()
    {
        return currentLoop;
    }


    public int getMaxLoops()
    {
        return maxLoops;
    }


    public boolean isReadyToClose()
    {
        return roundActive && currentLoop > maxLoops;
    }


    /**
     * Attempts to place a bid for the current bidder.
     *
     * @param amount
     *            proposed bid amount
     * @return true if valid and recorded; false if too low or exceeds budget
     */
    public boolean placeBid(double amount)
    {
        if (!roundActive || isReadyToClose())
        {
            throw new IllegalStateException("No active turn to place a bid.");
        }
        Bidder bidder = bidders.peek();
        if (Double.isNaN(amount) || Double.isInfinite(amount)
            || amount <= currentItem.getCurrentBid()
            || amount > bidder.getBudget())
        {
            return false;
        }

        currentItem.recordBid(bidder, amount);
        notifyListeners(
            bidder.getName() + " bid $" + String.format("%.2f", amount) + " on "
                + currentItem.getName());
        advanceTurn();
        return true;
    }


    /**
     * Passes the current bidder's turn and rotates the bidder queue.
     */
    public void passTurn()
    {
        if (!roundActive || isReadyToClose())
        {
            throw new IllegalStateException("No active turn to pass.");
        }
        Bidder bidder = bidders.peek();
        notifyListeners(bidder.getName() + " passed.");
        advanceTurn();
    }


    /**
     * Executes automatic turns for consecutive proxy bidders until either a
     * manual bidder is up or the round becomes ready to close.
     */
    public void processAutoProxyTurns()
    {
        while (roundActive && !isReadyToClose())
        {
            Bidder current = bidders.peek();
            double limit =
                current.getEffectiveProxyLimit(currentItem.getCategory());
            if (limit <= 0.0)
            {
                break; // Manual bidder's turn
            }

            // If this bidder already holds the highest bid, auto-pass to let
            // others respond
            if (currentItem.getHighestBidder() == current)
            {
                notifyListeners(
                    "[Auto-Proxy] " + current.getName()
                        + " holds high bid and passes.");
                advanceTurn();
                continue;
            }

            double nextBid = currentItem.getCurrentBid() + PROXY_BID_INCREMENT;
            if (nextBid <= limit && nextBid <= current.getBudget())
            {
                currentItem.recordBid(current, nextBid);
                notifyListeners(
                    "[Auto-Proxy] " + current.getName() + " auto-bid $"
                        + String.format("%.2f", nextBid));
                advanceTurn();
            }
            else
            {
                notifyListeners(
                    "[Auto-Proxy] " + current.getName()
                        + " reached proxy cap ($" + String.format("%.2f", limit)
                        + ") and passed.");
                advanceTurn();
            }
        }
    }


    private void advanceTurn()
    {
        Bidder finished = bidders.dequeue();
        bidders.enqueue(finished);

        turnsRemainingInLoop--;
        if (turnsRemainingInLoop <= 0)
        {
            currentLoop++;
            if (currentLoop <= maxLoops)
            {
                turnsRemainingInLoop = bidders.size();
                notifyListeners(
                    "Advancing to Bid Loop " + currentLoop + " of " + maxLoops);
            }
        }
    }


    /**
     * Closes the active item, charges the winner if any, and rotates the
     * starting bidder.
     */
    public void closeCurrentItem()
    {
        if (!roundActive)
        {
            throw new IllegalStateException("No active round to close.");
        }

        Bidder winner = currentItem.getHighestBidder();
        if (winner != null)
        {
            winner.deduct(currentItem.getCurrentBid());
            winner.addWonItem(currentItem);
            notifyListeners(
                "CLOSED: " + currentItem.getName() + " won by "
                    + winner.getName() + " for $"
                    + String.format("%.2f", currentItem.getCurrentBid()));
        }
        else
        {
            notifyListeners(
                "CLOSED: " + currentItem.getName() + " went unsold.");
        }

        // Extra rotation so a different bidder leads the next item
        if (!bidders.isEmpty())
        {
            bidders.enqueue(bidders.dequeue());
        }

        lastClosedItem = currentItem;
        closedItems.add(currentItem);
        currentItem = null;
        roundActive = false;
    }


    public Item getLastClosedItem()
    {
        return lastClosedItem;
    }


    public List<Item> getClosedItems()
    {
        return Collections.unmodifiableList(closedItems);
    }


    public List<Bidder> getAllBidders()
    {
        return Collections.unmodifiableList(allBidders);
    }


    /**
     * Exports all completed auction results and remaining bidder budgets to a
     * text file.
     *
     * @param filename
     *            destination file path
     * @throws IOException
     *             if writing fails
     */
    public void exportSummary(String filename)
        throws IOException
    {
        if (filename == null || filename.trim().isEmpty())
        {
            throw new IllegalArgumentException("Filename cannot be blank.");
        }

        try (PrintWriter out = new PrintWriter(new FileWriter(filename.trim())))
        {
            out.println("=== AUCTION SIMULATION SUMMARY ===");
            out.println("Items Auctioned: " + closedItems.size());
            out.println();

            for (Item item : closedItems)
            {
                if (item.getHighestBidder() != null)
                {
                    out.printf(
                        "- %s [%s]: Won by %s for $%.2f%n",
                        item.getName(),
                        item.getCategory(),
                        item.getHighestBidder().getName(),
                        item.getCurrentBid());
                }
                else
                {
                    out.printf(
                        "- %s [%s]: Unsold (Start: $%.2f)%n",
                        item.getName(),
                        item.getCategory(),
                        item.getStartPrice());
                }
            }

            out.println();
            out.println("=== FINAL BIDDER BALANCES ===");
            for (Bidder b : allBidders)
            {
                out.printf(
                    "- %s: $%.2f remaining (%d items won)%n",
                    b.getName(),
                    b.getBudget(),
                    b.getWonItems().size());
            }
        }
        notifyListeners("Exported auction summary to " + filename.trim());
    }
}
