package org.allthegoodstuff.ebaytools.db;

import org.allthegoodstuff.ebaytools.config.ShoppingConfig;
import org.allthegoodstuff.ebaytools.model.SaleItem;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.inject.Inject;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

public class SQLiteDB implements Database{

    private Connection conn;
    private ShoppingConfig shoppingConfig;

    // retrieve following properties from config
    private String dbDriverName;
    private String mainTableName;
    private final static Logger logger = LogManager.getLogger("GLOBAL");

    // main table column names
    private final static String cItemID = "item_id",  cTitle = "title", cShortDescription = "short_description",
            cDescription = "description", cItemDetails = "item_details", cCondition = "condition",
            cItemUrl = "item_url", cSeller = "seller", cPrice = "price", cCurrency = "currency",
            cCurrentBidPrice = "current_bid_price", cBids = "bids", cEndTime = "end_time", cStartTime = "start_time",
            cImage = "image", cMoreImageUrls = "more_image_urls";

    private static PreparedStatement sthSelectAllSalesItems;
    private static PreparedStatement sthSelectSalesItem;
    private static PreparedStatement sthSelectSalesItemImage;
    private static PreparedStatement stInsertSalesItem;
    private static PreparedStatement sthDeleteSalesItem;

    @Inject
    public SQLiteDB () {
    }

    public void initialize(ShoppingConfig shoppingConfig) {
        this.shoppingConfig = shoppingConfig;

        dbDriverName = shoppingConfig.dbDriverName();
        mainTableName = shoppingConfig.mainTableName();
        try {
            conn = DriverManager.getConnection(dbDriverName);
        }
        catch(SQLException se) {
            // todo: handle output of all sql exceptions.  should output to log as well
            logger.error(se.getMessage());
        }
        validateMainTables();
        createPreparedStatements();
    }

    private void validateMainTables() {

        try {
            DatabaseMetaData metaData = conn.getMetaData();
            Statement createStatement = getStatement();

            logger.info("Using DB driver {} version {}", metaData.getDriverName(), metaData.getDriverVersion());

            // check existence of main table
            ResultSet rs = metaData.getTables(null, null, mainTableName, null );
            if (rs.next()) {
                do {
                    if (rs.getString(3).equals(mainTableName))
                        logger.info("Using existing table {}", mainTableName);
                } while (rs.next());
            }
            else {
                logger.info("Table {} doesn't exist.  Creating it...", mainTableName);

                String qMainTableCreate = "create table if not exists " + mainTableName + "(" + cItemID +
                        " PRIMARY KEY, " + cTitle + ", " + cShortDescription+ ", " + cDescription +  ", " +
                        cItemDetails + ", " + cCondition + ", " + cItemUrl + ", " + cSeller + ", " +
                        cPrice + " INTEGER, " + cCurrency + ", " + cCurrentBidPrice + " INTEGER, " +
                        cBids + " INTEGER, " + cEndTime + ", " + cStartTime + ", " + cImage + " BLOB, " +
                        cMoreImageUrls + ")";

                if ( createStatement.execute( qMainTableCreate ) )
                    logger.info("Table {} created successfully!", mainTableName);
            }

        } catch (SQLException se) {
            logger.error(se.getMessage());
        }
    }

    private void createPreparedStatements() {
        logger.info("Initializing DB prepared statements...");
        try {
            sthSelectAllSalesItems = conn.prepareStatement("SELECT * FROM " + mainTableName);
            sthSelectSalesItem = conn.prepareStatement("SELECT * FROM " + mainTableName + " WHERE item_id = ?");
            sthSelectSalesItemImage = conn.prepareStatement("SELECT " + cImage + " FROM " + mainTableName + " WHERE item_id = ?");
            stInsertSalesItem = conn.prepareStatement("INSERT OR REPLACE INTO " + mainTableName
                                + " VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)");
            sthDeleteSalesItem = conn.prepareStatement("DELETE FROM " + mainTableName + " WHERE item_id = ?");
            logger.info("Prepared statements created successfully...");
        } catch (SQLException se) {
            logger.error(se.getMessage());
        }
    }

    public Connection getConnection() {
        return conn;
    }

    public Statement getStatement() {
        Statement newStatement = null;

        try {
            if (conn != null ) newStatement = conn.createStatement();
        } catch (SQLException se) {
            logger.error(se.getMessage());
        }
        return newStatement;
    }


    public int insertSaleItemRow (String itemID, String title, String shortDescription, String description,
                                  String itemDetails, String condition, String itemUrl, String seller, BigDecimal price,
                                  String currency, BigDecimal currentBidPrice, int bids,
                                  String endTime, String startTime, byte[] imageBytes, String moreImageUrls) {
        try {
            stInsertSalesItem.setString(1, itemID);
            stInsertSalesItem.setString(2, title);
            stInsertSalesItem.setString(3, shortDescription);
            stInsertSalesItem.setString(4, description);
            stInsertSalesItem.setString(5, itemDetails);
            stInsertSalesItem.setString(6, condition);
            stInsertSalesItem.setString(7, itemUrl);
            stInsertSalesItem.setString(8, seller);
            // convert big decimal to long
            //int pricePacked = price.scaleByPowerOfTen(4).intValue();
            long pricePacked = price.scaleByPowerOfTen(4).longValueExact();
            stInsertSalesItem.setLong(9, pricePacked);
            stInsertSalesItem.setString(10, currency);
            long currBidPricePacked = currentBidPrice.scaleByPowerOfTen(4).longValueExact();
            stInsertSalesItem.setLong(11, currBidPricePacked);
            stInsertSalesItem.setInt(12, bids);
            if (endTime != null)
                stInsertSalesItem.setString(13, endTime);
            else
                stInsertSalesItem.setNull(13, Types.VARCHAR);
            stInsertSalesItem.setString(14, startTime);
            stInsertSalesItem.setBytes(15, imageBytes);
            stInsertSalesItem.setString(16, moreImageUrls);

            return stInsertSalesItem.executeUpdate();

        } catch (SQLException se) {
            logger.error(se.getMessage());
        }

        return 0;

    }

    public int insertSaleItemRow (SaleItem saleItem) {
        try {
            stInsertSalesItem.setString(1, saleItem.getItemID());
            stInsertSalesItem.setString(2, saleItem.getTitle());
            stInsertSalesItem.setString(3, saleItem.getShortDescription());
            stInsertSalesItem.setString(4, saleItem.getDescription());
            stInsertSalesItem.setString(5, saleItem.getItemDetails());
            stInsertSalesItem.setString(6, saleItem.getCondition());
            stInsertSalesItem.setString(7, saleItem.getItemUrl());
            stInsertSalesItem.setString(8, saleItem.getSeller());
            // convert big decimal to long
            long packedLong = saleItem.getPrice().scaleByPowerOfTen(4).longValueExact();
            stInsertSalesItem.setLong(9, packedLong);
            stInsertSalesItem.setString(10, saleItem.getCurrency());
            long bidPricePacked = saleItem.getPrice().scaleByPowerOfTen(4).longValueExact();
            stInsertSalesItem.setLong(11, bidPricePacked);
            stInsertSalesItem.setInt(12, saleItem.getBids());
            LocalDateTime endTime = saleItem.getEndTime();
            if (endTime != null)
                stInsertSalesItem.setString(13, endTime.toString());
            else
                stInsertSalesItem.setNull(13, Types.VARCHAR);
            stInsertSalesItem.setString(14, saleItem.getStartTime().toString());
            stInsertSalesItem.setBytes(15, saleItem.getImageBytes());
            stInsertSalesItem.setString(16, saleItem.getMoreImageUrls());

            return stInsertSalesItem.executeUpdate();

        } catch (SQLException se) {
            logger.error(se.getMessage());
        }

        return 0;

    }

    public int deleteSaleItemRow (String itemID) {
        try {
            sthDeleteSalesItem.setString(1, itemID);
            return sthDeleteSalesItem.executeUpdate();
        } catch (SQLException se) {
            logger.error(se.getMessage());
        }

        return 0;
    }

    public SaleItem getSaleItemRow (String itemID) {
        SaleItem saleItem = null;

        try {
            sthSelectSalesItem.setString(1, itemID);
            ResultSet rs = sthSelectSalesItem.executeQuery();

            if (rs.next()) {
                String title = rs.getString(cTitle);
                String shortDescription = rs.getString(cShortDescription);
                String description = rs.getString(cDescription);
                String itemDetails = rs.getString(cItemDetails);
                String condition = rs.getString(cCondition);
                String itemUrl = rs.getString(cItemUrl);
                String seller = rs.getString(cSeller);
                BigDecimal price = new BigDecimal(rs.getLong(cPrice)).scaleByPowerOfTen(-4);
                String currency = rs.getString(cCurrency);
                BigDecimal currentBidPrice = new BigDecimal(rs.getLong(cCurrentBidPrice)).scaleByPowerOfTen(-4);
                int bids = rs.getInt(cBids);
                LocalDateTime endTime = rs.getString(cEndTime) != null ?
                            LocalDateTime.parse(rs.getString(cEndTime), DateTimeFormatter.ISO_DATE_TIME) : null;
                LocalDateTime startTime = LocalDateTime.parse(rs.getString(cStartTime), DateTimeFormatter.ISO_DATE_TIME);
                String moreImageUrls = rs.getString(cMoreImageUrls);

                saleItem = new SaleItem(itemID, title, shortDescription, description,  itemDetails, condition,
                        itemUrl, seller, price, currency, currentBidPrice, bids, endTime, startTime,
                        null, moreImageUrls );
            }
        } catch (SQLException se) {
            logger.error(se.getMessage());
        }

        return saleItem;
    }

    public ArrayList<SaleItem> getAllSalesItemRows () {
        ArrayList<SaleItem> saleItems = new ArrayList<SaleItem>();

        String itemID, title, shortDescription, description, itemDetails, condition, itemUrl, seller,
                currency, moreImageUrls;
        BigDecimal price, currentBidPrice;
        int bids;
        LocalDateTime endTime, startTime;

        try {
            ResultSet rs = sthSelectAllSalesItems.executeQuery();

            while (rs.next()) {
                itemID = rs.getString(cItemID);
                title = rs.getString(cTitle);
                shortDescription = rs.getString(cShortDescription);
                description = rs.getString(cDescription);
                itemDetails = rs.getString(cItemDetails);
                condition = rs.getString(cCondition);
                itemUrl = rs.getString(cItemUrl);
                seller = rs.getString(cSeller);
                price = new BigDecimal(rs.getLong(cPrice)).scaleByPowerOfTen(-4);
                currency = rs.getString(cCurrency);
                currentBidPrice = new BigDecimal(rs.getLong(cCurrentBidPrice)).scaleByPowerOfTen(-4);
                bids = rs.getInt(cBids);
                endTime = rs.getString(cEndTime) != null ?
                        LocalDateTime.parse(rs.getString(cEndTime), DateTimeFormatter.ISO_DATE_TIME) : null;
                startTime = LocalDateTime.parse(rs.getString(cStartTime), DateTimeFormatter.ISO_DATE_TIME);
                moreImageUrls = rs.getString(cMoreImageUrls);

                //todo: image blob value null - maybe not good to store image in the array due to memory usage
                saleItems.add ( new SaleItem(itemID, title, shortDescription, description,  itemDetails, condition,
                                itemUrl, seller, price, currency, currentBidPrice, bids, endTime, startTime,
                        null, moreImageUrls ));
            }
        } catch (SQLException se) {
            logger.error(se.getMessage());
        }

        return saleItems;
    }

    public byte[] getSaleItemImage(String itemID) {
        byte[] imageBytes = null;
        try {
            sthSelectSalesItemImage.setString(1, itemID);
            ResultSet rs = sthSelectSalesItemImage.executeQuery();
            if (rs.next()) {
                imageBytes = rs.getBytes(cImage);
            }
        } catch (SQLException se) {
            logger.error(se.getMessage());
        }
        return imageBytes;
    }

    public boolean executeStatement(Statement mS, String statement) {
        try {
            return mS.execute(statement);
        } catch (SQLException se) {
            logger.error(se.getMessage());
            return false;
        }
    }

    public void commit() {
        try {
            conn.commit();
        } catch (SQLException se) {
            logger.error(se.getMessage());
        }
    }
    public void shutdown() {
        try {
            conn.close();
            logger.info("Successfully shutdown DB connection");
        } catch (SQLException se) {
            logger.error(se.getMessage());
        }
    }

}
