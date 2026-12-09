package org.allthegoodstuff.ebaytools.config;

import javax.inject.Singleton;

@Singleton
public interface ShoppingConfig {

    // property strings to be used to build out fetch API URIs
    String mainTableName();

    String dbDriverName();

    String logoImageFilename();

    // property strings to be used to build out fetch API URIs
    String baseApiUri();

    String apiVersion();

    String appID();

    String certID();

    // call to retrieve info on single item
    String callname();

    // call to retrieve status info on one or more item - use for quick retrieval of bidding info
    String itemStatusCallname();

    String rsEncoding();

    String siteid();

    String includeSelector();

    // generic method to retrieve specified property from the config files
    String getProperty(String key);
}
