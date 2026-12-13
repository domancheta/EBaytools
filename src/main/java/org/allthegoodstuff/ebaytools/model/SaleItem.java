package org.allthegoodstuff.ebaytools.model;

import javafx.beans.property.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;


// TODO: tentative classname for item being auction or sold on ebay.  can look up naming in ebay if you want

/**
 * Model class for a sale item
 * @author domancheta
 */
public class SaleItem {
    private final StringProperty itemID;
    private final StringProperty title;
    private final StringProperty shortDescription;
    private final StringProperty description;
    private final StringProperty itemDetails;
    private final StringProperty condition;
    private final StringProperty itemUrl;
    private final StringProperty seller;
    private final ObjectProperty<BigDecimal> price;
    private final StringProperty currency;
    private final ObjectProperty<BigDecimal> currentBidPrice;
    private final IntegerProperty bids;
    private final ObjectProperty<LocalDateTime> endTime;
    private final ObjectProperty<LocalDateTime> startTime;
    private final ObjectProperty<byte[]> imageBytes;
    private final StringProperty moreImageUrls;

    // TODO: add properties for and add for db as well:
    // high/winning bidder (this will be hidden partially or completely for protection of users - maybe don't include)
    // bid count
    // shipping info
    // others?

    public SaleItem(String itemID, String title, String shortDescription, String description,
                    String itemDetails, String condition, String itemUrl, String seller, BigDecimal price,
                    String currency, BigDecimal currentBidPrice, int bids, LocalDateTime endTime,
                    LocalDateTime startTime, byte[] imageBytes, String moreImageUrls) {
        this.itemID = new SimpleStringProperty(itemID);
        this.title = new SimpleStringProperty(title);
        this.shortDescription = new SimpleStringProperty(shortDescription);
        this.description = new SimpleStringProperty( description );
        this.itemDetails = new SimpleStringProperty(itemDetails);
        this.condition = new SimpleStringProperty(condition);
        this.itemUrl = new SimpleStringProperty(itemUrl);
        this.seller = new SimpleStringProperty(seller);
        this.price = new SimpleObjectProperty<>(price);
        this.currency = new SimpleStringProperty(currency);
        this.currentBidPrice = new SimpleObjectProperty<>(currentBidPrice);
        this.bids = new SimpleIntegerProperty(bids);
        this.endTime = new SimpleObjectProperty<>(endTime);
        this.startTime = new SimpleObjectProperty<>(startTime);
        this.imageBytes = new SimpleObjectProperty<>(imageBytes);
        this.moreImageUrls = new SimpleStringProperty(moreImageUrls);
    }

    public String getItemID() {
        return itemID.get();
    }

    public void setItemID(String itemID) {
        this.itemID.set(itemID);
    }

    public StringProperty itemIDProperty() {
        return itemID;
    }

    public String getTitle() {
        return title.get();
    }

    public void setTitle(String title) {
        this.title.set(title);
    }

    public StringProperty titleProperty() { return title; }

    public String getShortDescription() {
        return shortDescription.get();
    }

    public void setShortDescription(String shortDescription) {
        this.shortDescription.set(shortDescription);
    }

    public StringProperty shortDescriptionProperty() {
        return shortDescription;
    }

    public String getDescription() {
        return description.get();
    }

    public void setDescription(String description) {
        this.description.set(description);
    }

    public StringProperty descriptionProperty() {
        return description;
    }

    public String getItemDetails() { return itemDetails.get(); }

    public void setItemDetails(String itemDetails) { this.itemDetails.set(itemDetails); }

    public StringProperty itemDetailsProperty() { return itemDetails; }

    public String getCondition() { return condition.get(); }

    public void setCondition(String condition) {
        this.condition.set(condition);
    }

    public StringProperty conditionProperty() { return condition; }

    public String getItemUrl() { return itemUrl.get(); }

    public void setItemUrl(String itemUrl) { this.itemUrl.set(itemUrl); }

    public StringProperty itemUrlProperty() { return itemUrl; }

    public String getSeller() { return seller.get(); }

    public void setSeller(String seller) { this.seller.set(seller); }

    public StringProperty sellerProperty() { return seller; }

    public BigDecimal getPrice() { return price.get(); }

    public void setPrice(BigDecimal price) { this.price.set(price); }

    public ObjectProperty<BigDecimal> priceProperty() { return price; }

    public String getCurrency() { return currency.get(); }

    public void setCurrency(String currency) { this.currency.set(currency); }

    public StringProperty currencyProperty() { return currency; }

    public BigDecimal getCurrentBidPrice() { return currentBidPrice.get(); }

    public void setCurrentBidPrice(BigDecimal currentBidPrice) { this.currentBidPrice.set(currentBidPrice); }

    public ObjectProperty<BigDecimal> currentBidPriceProperty() { return currentBidPrice; }

    public int getBids() { return bids.get(); }

    public void setBids(int bids) { this.bids.set(bids); }

    public IntegerProperty bidsProperty() { return bids; }

    public LocalDateTime getStartTime() { return startTime.get(); }

    public void setStartTime(LocalDateTime startTime) { this.startTime.set(startTime); }

    public ObjectProperty<LocalDateTime> startTimeProperty() { return startTime; }

    public LocalDateTime getEndTime() { return endTime.get(); }

    public void setEndTime(LocalDateTime endTime) { this.endTime.set(endTime); }

    public ObjectProperty<LocalDateTime> endTimeProperty() { return endTime; }

    public byte[] getImageBytes() { return imageBytes.get(); }

    public void setImageBytes(byte[] imageBytes) { this.imageBytes.set(imageBytes); }

    public ObjectProperty<byte[]> imageBytesProperty() { return imageBytes; }

    public String getMoreImageUrls() { return moreImageUrls.get(); }

    public void setMoreImageUrls(String moreImageUrls) { this.moreImageUrls.set(moreImageUrls); }

    public StringProperty moreImageUrlsProperty() { return moreImageUrls; }
}
