import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class AuctionController
{
    public interface AuctionView
    {
        void showError(String message);     // bad input, wrong state
        void showMessage(String message);   // neutral info
        void refresh();                     // redraw current item, bidder, bid
        void promptBid();                   // re-prompt for a bid
        void promptBidderDetails();         // re-prompt for bidder fields
        void promptItemDetails();           // re-prompt for item fields
        void showResultsText(String text);  // final results screen
    }

    private final AuctionSim sim;
    private final AuctionView view;
    private final List<String> results = new ArrayList<>();

    public AuctionController(AuctionSim sim, AuctionView view)
    {
        this.sim = sim;
        this.view = view;
    }

    public void registerListener(AuctionListener listener)
    {
        sim.addListener(listener);
    }

    public void createBidder(String name, double budget, String preference)
    {
        createBidder(name, budget, preference, 0.0);
    }

    public void createBidder(String name, double budget, String preference, double maxProxyBid)
    {
        if (name == null || name.trim().isEmpty())
        {
            view.showError("Bidder name cannot be blank.");
            view.promptBidderDetails();
            return;
        }

        try
        {
            Bidder bidder = new Bidder(name.trim(), budget, preference);
            if (maxProxyBid > 0)
            {
                bidder.setMaxProxyBid(maxProxyBid);
            }
            sim.addBidder(bidder);
            view.showMessage("New Bidder added: " + bidder.getName() + "!");
        }
        catch (IllegalArgumentException e)
        {
            view.showError(e.getMessage());
            view.promptBidderDetails();
        }
    }

    public void createItem(String name, double startPrice, String category)
    {
        if (name == null || name.trim().isEmpty())
        {
            view.showError("Item name cannot be blank.");
            view.promptItemDetails();
            return;
        }

        try
        {
            sim.addItem(new Item(name.trim(), startPrice, category));
            view.showMessage("Added item " + name.trim() + ".");
        }
        catch (IllegalArgumentException e)
        {
            view.showError(e.getMessage());
            view.promptItemDetails();
        }
    }

    public void startAuction()
    {
        try
        {
            sim.startNextItem();
        }
        catch (IllegalStateException e)
        {
            view.showMessage(e.getMessage());
        }
    }

    public void submitBid(String input)
    {
        if (input == null || input.trim().isEmpty())
        {
            view.showError("Please enter a bid amount.");
            view.promptBid();
            return;
        }

        double amount;
        try
        {
            amount = Double.parseDouble(input.trim());
        }
        catch (NumberFormatException e)
        {
            view.showError("\"" + input.trim() + "\" is not a number.");
            view.promptBid();
            return;
        }

        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0)
        {
            view.showError("Bid must be a positive, finite number.");
            view.promptBid();
            return;
        }

        try
        {
            if (!sim.placeBid(amount))
            {
                view.showError("Bid is too low or exceeds your budget.");
                view.promptBid();
            }
        }
        catch (IllegalStateException e)
        {
            view.showError(e.getMessage());
        }
    }

    public void pass()
    {
        try
        {
            sim.passTurn();
        }
        catch (IllegalStateException e)
        {
            view.showError(e.getMessage());
        }
    }

    public void runAutoProxyTurns()
    {
        try
        {
            sim.processAutoProxyTurns();
        }
        catch (IllegalStateException e)
        {
            view.showError(e.getMessage());
        }
    }

    public void finishRound()
    {
        try
        {
            Item item = sim.getCurrentItem();
            if (item == null)
            {
                return;
            }
            String itemName = item.getName();
            Bidder winner = item.getHighestBidder();
            double price = item.getCurrentBid();

            sim.closeCurrentItem();

            String line = (winner == null)
                ? itemName + ": unsold (no bids)."
                : itemName + ": won by " + winner.getName() + " for $"
                    + String.format("%.2f", price) + ".";
            results.add(line);
            view.showMessage(line);
        }
        catch (IllegalStateException e)
        {
            view.showError("Round can't be closed yet: " + e.getMessage());
        }
    }
    
    public void showResults()
    {
        if (results.isEmpty())
        {
            view.showMessage("No results yet. Finish at least one round first.");
            return;
        }
        view.showResultsText(String.join("\n", results));
    }

    public void exportSummary(String filename)
    {
        try
        {
            sim.exportSummary(filename);
            view.showMessage("Saved auction summary to " + filename);
        }
        catch (IOException | IllegalArgumentException e)
        {
            view.showError("Could not export summary: " + e.getMessage());
        }
    }
}