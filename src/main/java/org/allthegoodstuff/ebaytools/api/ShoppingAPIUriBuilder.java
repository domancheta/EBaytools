package org.allthegoodstuff.ebaytools.api;

import org.allthegoodstuff.ebaytools.config.DaggerShoppingConfigFactory;
import org.allthegoodstuff.ebaytools.config.ShoppingConfig;

public class ShoppingAPIUriBuilder {

    private static ShoppingConfig shoppingConfig;

    //todo: have the injected shopping config object from main class be passed into constructor here
    static {
        shoppingConfig = DaggerShoppingConfigFactory.create().configSettings();
    }

    public static String getSingleItemURI (String itemID) {
        StringBuilder builtFetchUri = new StringBuilder();

        String fetchUri = builtFetchUri.append(shoppingConfig.baseApiUri())
                .append(shoppingConfig.callname())
                //todo - look into a another way than hardcoding the items.  '|' and '0' force into a single item
                //  model/type.  how can we handle more generalized item(s) if it makes sense to do so for a sale item?
                .append("|").append(itemID)
                .append("|0").toString();

        return fetchUri;
    }

    public static String getItemStatusUri (String itemID) {
        StringBuilder builtFetchStatusUri = new StringBuilder();

        //todo: fix this to current format.  feature to retrieve item bid status is not implemented yet
        String fetchStatusUri =  builtFetchStatusUri.append(shoppingConfig.baseApiUri()).append("?")
                .append(shoppingConfig.itemStatusCallname()).append("&")
                .append(shoppingConfig.appID()).append("&")
                .append("ItemID=").append(itemID)
                .append("&").append(shoppingConfig.includeSelector()).toString();

        return fetchStatusUri;

    }

}
