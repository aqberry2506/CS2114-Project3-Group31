# Team 31 — Auction Simulator

CS 2114 · Project 3: Deliverable 5 — Final Build & Presentation

A console auction simulator. Bidders with budgets take turns bidding on items across multi-round bid loops. The highest bid wins and the winner pays for the item. If everyone passes, the item will go unsold. One generic linked queue (AuctionQueue<T>) holds both items and bidders.

- **Model:** `Node`, `AuctionQueue`, `Item`, `Bidder`, `AuctionSim`, `AuctionListener`
- **View:** `AuctionConsole`
- **Controller:** `AuctionController`

---

## How to run

All files are in one folder. Java 11 or newer is needed.

**Model only (no view needed):**

```
javac Node.java AuctionQueue.java Item.java Bidder.java AuctionSim.java ModelDriver.java
java ModelDriver
```

`ModelDriver.java` builds two bidders and one item, places two bids, closes the item and prints the winner. It uses only the model classes. Expected output:

```
Bea won Shoes at 40.0
```

**Tests (JUnit 5):** Run via Eclipse (Right click on the test file -> Run as -> JUnit Test)

**Thin view:** javac Node.java AuctionQueue.java Item.java Bidder.java AuctionSim.java AuctionController.java AuctionConsole.java
java AuctionConsole

---

## Features & Deliverable 5 Updates

- Core MVP: Generic FIFO AuctionQueue<T> for bidders and items, turn rotation, winner budget deduction, unsold item handling, and an extra queue rotation between items.

- Deliverable 4 Change Feature: Multi-round Bid Loop (currentLoop up to MAX_LOOPS) encapsulated in AuctionSim.

- Deliverable 5 Additions & Stretch Goals:

  - Observer Pattern (AuctionListener): AuctionSim broadcasts state updates (onStateChanged) to listeners without polling.

  - Automatic Proxy Bidding: Bidders can configure a proxy cap (maxProxyBid) with a 10% boost when an item's category matches their preference.

  - Summary Export: Writes completed item outcomes and remaining bidder balances to auction_summary.txt.

  - Input & Turn Validation: Rejects blank/whitespace names, non-numeric or negative inputs, and invalid bids, and prints each manual turn's status box once without duplicate refreshes.

---

### Three-Minute Demo Path

1. **Setup & Initialization:** Launch `AuctionConsole`, input 3 bidders with starting budgets, and add 2 auction items.
2. **Core MVP Bidding:** Walk through standard bidding, demonstrate out of budget rejections, invalid low bids, and passing turns.
3. **Change Feature (Bid Loop):** Demonstrate the multi-round Bid Loop in action as competing bidders circle the queue across multiple loops.
4. **Results & Test Execution:** Close the auction, display final winning results, and showcase passing JUnit test execution in the terminal.

---

## Attribution

| File | Who | How |
|---|---|---|
| `Node.java`, `AuctionQueue.java`, `Item.java`, `Bidder.java`, `AuctionSim.java` | Rohan & Austin | First draft written with GenAI (Claude) from our Deliverable 2 spec; reviewed, compiled and integrated by Rohan; Revised with Bid loop added for Deliverable 4 by Austin |
| `AuctionListener.java` | Austin | Added for Deliverable 5 so AuctionSim can broadcast state changes cleanly |
| `ModelDriver.java` | Rohan | Written with GenAI (Claude); run and checked by Rohan |
| `AuctionController.java` | Poorna | Drafted with GenAI (Claude), verified and written by Poorna.|
| `AuctionConsole.java` | Zara & Austin | Revised with Bid loop display added for Deliverable 4 by Austin | 
| `AuctionQueueTest.java`, `AuctionSimTest.java`, `BidderTest.java`, `ItemTest.java`  | Austin | Written and executed using JUnit 5 based on the Deliverable 2 test plan; revised for updated coverage and bad-input cases for Deliverable 4 |
| `README.md` | Team | Drafted and revised collaboratively with GenAI (Claude) and the team from our Deliverable 1, 2, and 3 documents and model code |

**GenAI note.** We did not use GenAI for Deliverables 1 or 2. For Deliverable 3 and 4 we used Claude (Anthropic) to write the first version of the five model classes from our Deliverable 2 spec, the model driver, and the first draft of this README. We also used it to help clean up some of the code and ensure that cases were covered for submission in Deliverable 4, according to the rubric. The team reviewed and ran the code and made the design decisions listed above. For Deliverable 5 the following were added, AuctionListener observer, automatic proxy bidding and summary file export into AuctionSim and AuctionController, fix duplicate console refresh prints, and expand JUnit 5 test coverage for the new features. The code was reviewed, compiled, ran, and verified by the team and checked with Claude to verify coverage completion for the rubric.
