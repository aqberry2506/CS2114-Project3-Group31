import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a participant in the auction with a budget, category preference,
 * optional automatic proxy bid limit, and list of won items.
 */
public class Bidder
{
    private final String name;
    private double budget;
    private final String preference;
    private double maxProxyBid;
    private final List<Item> wonItems;

    /**
     * Creates a new manual Bidder (proxy bidding disabled by default).
     *
     * @param name
     *            non-blank bidder name
     * @param budget
     *            starting budget (must be >= 0)
     * @param preference
     *            preferred item category (non-null, may be blank)
     */
    public Bidder(String name, double budget, String preference)
    {
        if (name == null || name.trim().isEmpty())
        {
            throw new IllegalArgumentException("Bidder name cannot be blank.");
        }
        if (Double.isNaN(budget) || Double.isInfinite(budget) || budget < 0)
        {
            throw new IllegalArgumentException("Budget cannot be negative.");
        }
        if (preference == null)
        {
            throw new IllegalArgumentException("Preference cannot be null.");
        }

        this.name = name.trim();
        this.budget = budget;
        this.preference = preference.trim();
        this.maxProxyBid = 0.0;
        this.wonItems = new ArrayList<>();
    }


    public String getName()
    {
        return name;
    }


    public double getBudget()
    {
        return budget;
    }


    public String getPreference()
    {
        return preference;
    }


    public double getMaxProxyBid()
    {
        return maxProxyBid;
    }


    /**
     * Sets an automatic proxy bid cap for this bidder (0 disables proxy
     * bidding).
     *
     * @param maxProxyBid
     *            maximum base proxy bid (0 <= maxProxyBid <= budget)
     */
    public void setMaxProxyBid(double maxProxyBid)
    {
        if (Double.isNaN(maxProxyBid) || Double.isInfinite(maxProxyBid)
            || maxProxyBid < 0 || maxProxyBid > budget)
        {
            throw new IllegalArgumentException(
                "Proxy bid limit must be between 0 and current budget.");
        }
        this.maxProxyBid = maxProxyBid;
    }


    /**
     * Computes the effective automatic bid ceiling for a given item category.
     * Matching preferences grant a 10% boost, capped at the bidder's budget.
     *
     * @param itemCategory
     *            category of the item being auctioned
     * @return effective proxy ceiling, or 0.0 if proxy bidding is disabled
     */
    public double getEffectiveProxyLimit(String itemCategory)
    {
        if (maxProxyBid <= 0)
        {
            return 0.0;
        }
        double limit = Math.min(budget, maxProxyBid);
        if (!preference.isEmpty() && itemCategory != null
            && preference.equalsIgnoreCase(itemCategory.trim()))
        {
            limit = Math.min(budget, maxProxyBid * 1.10);
        }
        return limit;
    }


    /**
     * Deducts a winning bid amount from the bidder's budget.
     *
     * @param amount
     *            amount to deduct
     */
    public void deduct(double amount)
    {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount < 0)
        {
            throw new IllegalArgumentException(
                "Deduction amount must be non-negative.");
        }
        if (amount > budget)
        {
            throw new IllegalArgumentException(
                "Insufficient budget for deduction.");
        }
        budget -= amount;
    }


    /**
     * Records an item won by this bidder.
     *
     * @param item
     *            the won item
     */
    public void addWonItem(Item item)
    {
        if (item == null)
        {
            throw new IllegalArgumentException("Won item cannot be null.");
        }
        wonItems.add(item);
    }


    public List<Item> getWonItems()
    {
        return Collections.unmodifiableList(wonItems);
    }
}
