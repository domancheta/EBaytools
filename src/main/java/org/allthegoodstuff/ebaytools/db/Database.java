package org.allthegoodstuff.ebaytools.db;

import org.allthegoodstuff.ebaytools.config.ShoppingConfig;
import org.allthegoodstuff.ebaytools.model.SaleItem;

import javax.inject.Singleton;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;

@Singleton
public interface Database {

    public void initialize(ShoppingConfig shoppingConfig);
    public Connection getConnection();
    public Statement getStatement();
    public boolean executeStatement(Statement mS, String statement);
    public void commit();
    public void shutdown();

    public int insertSaleItemRow (SaleItem saleItem);
    public int insertSaleItemRow (String itemID, String title, String shortDescription, String description,
                                  String itemDetails,  String condition, String itemUrl, String seller, BigDecimal price,
                                  String currency, BigDecimal currentBidPrice, int bids, String endTime,
                                  String startTime, byte[] imageBytes, String moreImageUrls);
    public int deleteSaleItemRow (String itemID);

    public ArrayList<SaleItem> getAllSalesItemRows ();
    public byte[] getSaleItemImage(String itemID);

}
