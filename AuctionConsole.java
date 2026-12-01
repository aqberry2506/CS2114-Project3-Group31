import java.util.Scanner;

/**
 * Console view for the Auction Simulator. Handles user input, displays
 * auction information, and receives automatic state updates from AuctionSim.
 */
public class AuctionConsole
    implements AuctionController.AuctionView, AuctionListener
{
    private final Scanner scanner;
    private final AuctionController controller;
    private final AuctionSim sim;
    private boolean inputError;

    public AuctionConsole(AuctionSim sim)
    {
        this.sim = sim;
        this.scanner = new Scanner(System.in);
        this.controller = new AuctionController(sim, this);
        this.controller.registerListener(this);
        this.inputError = false;
    }

    @Override
    public void onStateChanged(String eventMessage)
    {
        System.out.println("  [Update] " + eventMessage);
    }

    @Override
    public void showError(String message)
    {
        System.out.println("Error: " + message);
        inputError = true;
    }

    @Override
    public void showMessage(String message)
    {
        System.out.println(message);
    }

    @Override
    public void refresh()
    {
        Item item = sim.getCurrentItem();

        if (item == null || sim.isReadyToClose())
        {
            return;
        }

        System.out.println("\n-------------------------");
        System.out.println("Current Item: " + item.getName());
        System.out.println("Category: " + item.getCategory());
        System.out.printf("Starting Price: $%.2f%n", item.getStartPrice());
        System.out.printf("Current Bid: $%.2f%n", item.getCurrentBid());
        System.out.println("Bid Loop: " + sim.getCurrentLoop() + " / " + sim.getMaxLoops());

        Bidder highest = item.getHighestBidder();

        if (highest != null)
        {
            System.out.println("Highest Bidder: " + highest.getName());
        }
        else
        {
            System.out.println("No bids yet.");
        }

        Bidder current = sim.getCurrentBidder();

        if (current != null)
        {
            System.out.println("\nCurrent Turn: " + current.getName());
            System.out.printf("Remaining Budget: $%.2f%n", current.getBudget());
        }
        else
        {
            System.out.println("\nAll bidders have taken their turns for this round.");
        }

        System.out.println("-------------------------");
    }

    @Override
    public void promptBid()
    {
        System.out.println("Please enter a valid bid.");
    }

    @Override
    public void promptBidderDetails()
    {
        System.out.println("Please enter the bidder details again.");
    }

    @Override
    public void promptItemDetails()
    {
        System.out.println("Please enter the item details again.");
    }

    @Override
    public void showResultsText(String text)
    {
        System.out.println("\n===== AUCTION RESULTS =====");
        System.out.println(text);
        System.out.println("===========================");
    }

    public String readLine()
    {
        return scanner.nextLine().trim();
    }

    private String readNonBlank(String prompt)
    {
        while (true)
        {
            System.out.print(prompt);
            String value = readLine();
            if (!value.isEmpty())
            {
                return value;
            }
            System.out.println("Error: Value cannot be blank. Please try again.");
        }
    }

    private int readCount(String message)
    {
        while (true)
        {
            System.out.print(message);

            try
            {
                int count = Integer.parseInt(readLine());

                if (count >= 0)
                {
                    return count;
                }
            }
            catch (NumberFormatException e)
            {
                // Ask again for valid input.
            }

            System.out.println("Please enter a non-negative whole number.");
        }
    }

    private double readAmount(String message)
    {
        while (true)
        {
            System.out.print(message);

            try
            {
                double amount = Double.parseDouble(readLine());

                if (Double.isFinite(amount) && amount >= 0)
                {
                    return amount;
                }
            }
            catch (NumberFormatException e)
            {
                // Ask again for valid input.
            }

            System.out.println("Please enter a valid amount.");
        }
    }

    private double readOptionalProxyCap(double budget)
    {
        while (true)
        {
            System.out.print("Auto-proxy max bid (0 or Enter for manual): ");
            String raw = readLine();
            if (raw.isEmpty())
            {
                return 0.0;
            }
            try
            {
                double cap = Double.parseDouble(raw);
                if (Double.isFinite(cap) && cap >= 0 && cap <= budget)
                {
                    return cap;
                }
            }
            catch (NumberFormatException e)
            {
                // Ask again for valid input.
            }
            System.out.println("Enter a number between 0 and " + String.format("%.2f", budget) + ".");
        }
    }

    private void addBidders()
    {
        int count = readCount("How many bidders? ");

        for (int i = 0; i < count; i++)
        {
            do
            {
                inputError = false;

                System.out.println("\nBidder " + (i + 1));

                String name = readNonBlank("Name: ");

                double budget = readAmount("Budget: $");

                System.out.print("Preferred Category (optional): ");
                String preference = readLine();

                double proxyCap = readOptionalProxyCap(budget);

                controller.createBidder(name, budget, preference, proxyCap);
            }
            while (inputError);
        }
    }

    private void addItems()
    {
        int count = readCount("\nHow many items? ");

        for (int i = 0; i < count; i++)
        {
            do
            {
                inputError = false;

                System.out.println("\nItem " + (i + 1));

                String name = readNonBlank("Name: ");

                double price = readAmount("Starting Price: $");

                String category = readNonBlank("Category: ");

                controller.createItem(name, price, category);
            }
            while (inputError);
        }
    }

    private void runAuction()
    {
        while (sim.hasMoreItems())
        {
            controller.startAuction();

            if (sim.getCurrentItem() == null)
            {
                return;
            }

            while (sim.getCurrentItem() != null)
            {
                controller.runAutoProxyTurns();

                if (sim.getCurrentItem() == null || sim.isReadyToClose())
                {
                    controller.finishRound();
                    break;
                }

                Bidder bidder = sim.getCurrentBidder();
                if (bidder == null)
                {
                    controller.finishRound();
                    break;
                }

                refresh();

                System.out.print("\nEnter bid amount or 'pass': ");
                String input = readLine();

                if (input.equalsIgnoreCase("pass"))
                {
                    controller.pass();
                }
                else
                {
                    controller.submitBid(input);
                }

                if (sim.isReadyToClose() && sim.getCurrentItem() != null)
                {
                    controller.finishRound();
                    break;
                }
            }
        }

        controller.showResults();
        controller.exportSummary("auction_summary.txt");
    }

    public void run()
    {
        System.out.println("Welcome to the Auction Simulator!");

        addBidders();
        addItems();

        if (!sim.hasMoreItems())
        {
            System.out.println("No items were added. Auction ended.");
            return;
        }

        System.out.println("\nStarting the auction...");

        runAuction();

        System.out.println("\nThank you for participating!");
    }

    public static void main(String[] args)
    {
        AuctionSim sim = new AuctionSim();
        AuctionConsole console = new AuctionConsole(sim);
        console.run();
    }
}