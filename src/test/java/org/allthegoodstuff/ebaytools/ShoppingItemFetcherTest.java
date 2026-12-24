package org.allthegoodstuff.ebaytools;

import org.allthegoodstuff.ebaytools.api.FetchItemResult;
import org.allthegoodstuff.ebaytools.api.ShoppingItemFetcher;
import org.allthegoodstuff.ebaytools.config.DaggerShoppingConfigFactory;
import org.allthegoodstuff.ebaytools.config.ShoppingConfig;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;

class ShoppingItemFetcherTest {

    final private static ShoppingConfig shoppingConfig = DaggerShoppingConfigFactory.create().configSettings();;
    private static ShoppingItemFetcher shoppingItemFetcher;

    @BeforeAll
    static void setUp() {
       shoppingItemFetcher = new ShoppingItemFetcher(shoppingConfig) ;
    }

    @Test
    void getSingleAuctionItemTest() {
        String itemID = "315226579864";
        FetchItemResult rs;

        try {
            rs = shoppingItemFetcher.getSingleItem(itemID);

            Assertions.assertTrue(rs.fetchSucceeded());
            Assertions.assertEquals(itemID, rs.getSaleItem().getItemID());
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Test
    void getSingleAuctionItemBidsTest() {
        String itemID = "860215872710";
        FetchItemResult rs;

        try {
            rs = shoppingItemFetcher.getSingleItem(itemID);
            Assertions.assertTrue(rs.fetchSucceeded());
            Assertions.assertEquals(itemID, rs.getSaleItem().getItemID());
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Test
    void invalidItemTest() {
        String itemID = "invalid";
        FetchItemResult rs;

        try {
            rs = shoppingItemFetcher.getSingleItem(itemID);
            Assertions.assertFalse(rs.fetchSucceeded());
            Assertions.assertNull(rs.getSaleItem());
            Assertions.assertNotNull(rs.getErrorMessage());
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    // TODO: need to mock out scenario for a few non-200 responses
    //  will have to override what is set within config file
    //  page not found test
    //  server error test
    //  bad connection test

    // todo: add test for identifying expired sale items, i.e.,


/*     @Test
    // todo: convert following to follow format of synchronized format.
    //  call common code in separate private function
    //todo: not using getSingleItemAsync in product for now.  uncomment if it will be used (or remove this altogether)
   void getSingleItemAsyncTest() {
        String itemID = "315226579864";
        CompletableFuture<String> rs;

        try {
            rs = ShoppingItemFetcher.getSingleItemAsync(itemID);
            rs.join();
            Assertions.assertEquals(true, rs.get().contains("\"ItemID\":\"" + itemID + "\""));
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }*/
}