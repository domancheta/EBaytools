package org.allthegoodstuff.ebaytools.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.web.WebView;
import org.allthegoodstuff.ebaytools.model.SaleItem;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.DecimalFormat;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ProductPanelController {

    private final static Logger logger = LogManager.getLogger("GLOBAL");

    @FXML
    private TextArea productTitle;
    @FXML
    private VBox thumbnailGalleryBox;
    @FXML
    Hyperlink linkItemId;
    @FXML
    private ImageView productImageView;
    @FXML
    private StackPane imageContainer;
    @FXML
    private WebView productDescription;
    @FXML
    private Label productPrice;
    @FXML
    private Label productBids;
    @FXML
    private Label productCondition;
    @FXML
    private Label labelSeller;
    @FXML
    private Label labelEndTime;
    @FXML
    private Label shortDescription;
    @FXML
    private GridPane itemDetailsGrid;


    @FXML
    private void initialize() {
        // Bind the ImageView's bounds to the container
/*        productImageView.fitHeightProperty().bind(imageContainer.heightProperty());
        productImageView.fitWidthProperty().bind(imageContainer.widthProperty());*/
    }

    public void setTitle(String title) {
        productTitle.setText(title);
    }

    public void setDescription(String htmlDescription) {
        productDescription.getEngine().loadContent(htmlDescription);
    }

    public void setPrice(BigDecimal price) {
        DecimalFormat df = new DecimalFormat("#,##0.00");
        df.setRoundingMode(RoundingMode.HALF_UP);
        productPrice.setText("$" + df.format(price));
    }

    private void setBids(int bids) {
        final String textPrefix = "Bids: ";
        productBids.setText(textPrefix + bids);
    }

    private void setProductCondition(String condition) {
        final String textPrefix = "Condition: ";
        productCondition.setText(textPrefix + condition);
    }

    private void setSeller(String seller) {
        final String textPrefix = "Seller: ";
        labelSeller.setText(textPrefix + seller);
    }

    private void setEndTime(String endTime) {
        final String textPrefix = "Auction ends: ";
        if (endTime != null && !endTime.isEmpty()) {
            labelEndTime.setText(textPrefix + endTime);
        }
        else labelEndTime.setText(textPrefix + "None (non-auction item)");
    }

    // Reuse a single HttpClient instance across all requests
    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private StackPane activeThumbnailWrapper;
    private Image mainProductImage;
    private Image selectedImage;

    private void selectThumbnail(StackPane wrapper, Image image) {
        if (activeThumbnailWrapper != null) {
            activeThumbnailWrapper.getStyleClass().remove("selected");
        }
        wrapper.getStyleClass().add("selected");
        activeThumbnailWrapper = wrapper;
        productImageView.setImage(image);
    }

    public void setMainProductImage(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            productImageView.setImage(null);
            return;
        }

        ByteArrayInputStream  inputStream = new ByteArrayInputStream(imageBytes);
        mainProductImage  = new Image(inputStream);
        // uncomment this and replace above for smaller but blurrier images - doing this, I think, is less value to buyers
        //mainProductImage  = new Image(inputStream, 300, 300, true, true);
    }

    private void loadGallery(List<String> imageUrls) {
        thumbnailGalleryBox.getChildren().clear();

        ImageView thumbView1 = new ImageView(mainProductImage);
        selectedImage = mainProductImage;
        thumbView1.setFitWidth(70);
        thumbView1.setFitHeight(70);
        thumbView1.setPreserveRatio(true);
        thumbView1.setSmooth(true);

        // Wrap ImageView in a StackPane so CSS borders & padding apply cleanly
        StackPane thumbWrapper1 = new StackPane(thumbView1);
        thumbWrapper1.getStyleClass().add("thumbnail-item");
        thumbWrapper1.setOnMouseClicked(event -> {
            selectedImage = mainProductImage;
            selectThumbnail(thumbWrapper1, mainProductImage);
        });
        thumbWrapper1.setOnMouseEntered(event -> productImageView.setImage(mainProductImage));
        thumbWrapper1.setOnMouseExited(event -> productImageView.setImage(selectedImage));

        thumbnailGalleryBox.getChildren().add(thumbWrapper1);
        selectThumbnail(thumbWrapper1, mainProductImage);

        //todo: ai suggests the http requests be called out in a separate service for proper MVC and SOLID architecture
        // add rest of images by asynchronously downloading via list of image URLs
        for (int i = 0; i < imageUrls.size(); i++) {
            // Load image in background (true) for smooth UI performance
            String currentImageUrl = imageUrls.get(i);
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(currentImageUrl))
                        // Many servers reject requests without a browser-like User-Agent
                        .header("User-Agent", "Mozilla/5.0")
                        .GET()
                        .build();

                client.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray())
                        .thenAccept(response -> {
                            if (response.statusCode() != 200) {
                                System.err.println("Image request failed: "
                                        + response.statusCode() + " " + currentImageUrl);
                                return;
                            }

                            Image image = new Image(
                                    new ByteArrayInputStream(response.body()));
                                    //, 300, 300, true, true);

                            if (image.isError()) {
                                System.err.println("Invalid image data: " + currentImageUrl);
                                return;
                            }
                            Platform.runLater(() -> {
                                ImageView thumbView = new ImageView(image);
                                thumbView.setFitWidth(70);
                                thumbView.setFitHeight(70);
                                thumbView.setPreserveRatio(true);
                                thumbView.setSmooth(true);

                                // Wrap ImageView in a StackPane so CSS borders & padding apply cleanly
                                StackPane thumbWrapper = new StackPane(thumbView);
                                thumbWrapper.getStyleClass().add("thumbnail-item");

                                thumbWrapper.setOnMouseClicked(event -> {
                                    selectedImage = image;
                                    selectThumbnail(thumbWrapper, image);
                                });
                                thumbWrapper.setOnMouseEntered(event -> productImageView.setImage(image));
                                thumbWrapper.setOnMouseExited(event -> productImageView.setImage(selectedImage));

                                thumbnailGalleryBox.getChildren().add(thumbWrapper);
                            });
                        })
                        .exceptionally(ex -> {
                            System.err.println("Failed to load " + currentImageUrl + ": " + ex.getMessage());
                            return null;
                        });

            } catch (IllegalArgumentException ex) {
                System.err.println("Invalid image URL: " + currentImageUrl);
            }
        }
    }

    private void configureColumns(int numCols) {
        itemDetailsGrid.getColumnConstraints().clear();
        for (int i = 0; i < numCols; i++) {
            ColumnConstraints colConst = new ColumnConstraints();
            colConst.setPercentWidth(100.0 / numCols); // Equal width columns
            colConst.setHgrow(Priority.ALWAYS);
            itemDetailsGrid.getColumnConstraints().add(colConst);
        }
    }

    public void populateGrid(JsonNode itemDetailsArray) {
        itemDetailsGrid.getChildren().clear();

        // Loop with a step of 2 to grab two name-value objects per row
        if (itemDetailsArray.isArray()) {
            for (int i = 0; i < itemDetailsArray.size(); i += 2) {

                JsonNode firstItem = itemDetailsArray.get(i);
                String col1Name = firstItem.path("name").asText("");
                Label label1 = new Label(col1Name);
                itemDetailsGrid.add(label1, 0, i);
                String col2Name = firstItem.path("value").asText("");
                Label label2 = new Label(col2Name);
                itemDetailsGrid.add(label2, 1, i);

                // Second pair (Columns 3 & 4) - check bounds in case of an odd number of elements
                String col3Name = "";
                String col4Value = "";
                if (i + 1 < itemDetailsArray.size()) {
                    JsonNode secondItem = itemDetailsArray.get(i + 1);
                    col3Name = secondItem.path("name").asText("");
                    Label label3 = new Label(col3Name);
                    itemDetailsGrid.add(label3, 2, i);
                    col4Value = secondItem.path("value").asText("");
                    Label label4 = new Label(col4Value);
                    itemDetailsGrid.add(label4, 3, i);
                }
            }
        }

    }

    private void setItemDetails(String itemDetailsJsonArr) {
        if (itemDetailsJsonArr == null || itemDetailsJsonArr.isBlank()) {
            return;
        }
        JsonNode itemDetailsArray;
        ObjectMapper detailsMapper = new ObjectMapper();
        try {
            itemDetailsArray = detailsMapper.readTree(itemDetailsJsonArr);
        } catch (JsonProcessingException e) {
            logger.warn("Unable to parse item details: ", e);
            return;
        }

        configureColumns(4);
        populateGrid(itemDetailsArray);
    }

    // main method to populate the product panel after sale item selected or item is searched
    public void setProductViewElementsInfo (SaleItem saleItem) {
        linkItemId.setText(saleItem.getItemID());
        linkItemId.setOnAction(e -> {
            try {
                java.awt.Desktop.getDesktop().browse( new java.net.URI(saleItem.getItemUrl()));
            } catch (Exception ex) {
                logger.error("Error occurred while trying to open URL in default browser", ex);
            }
        });
        setTitle(saleItem.getTitle());
        shortDescription.setText(saleItem.getShortDescription());
        setDescription(saleItem.getDescription());

        // populate thumbnail gallery and main product image
        setMainProductImage(saleItem.getImageBytes());
        String moreImageUrls = saleItem.getMoreImageUrls();
        if (moreImageUrls == null || moreImageUrls.isBlank()) {
           loadGallery(List.of());
        } else {
            loadGallery(List.of(moreImageUrls.split(";")));
        }

        setPrice(saleItem.getPrice());
        setBids(saleItem.getBids());
        setProductCondition(saleItem.getCondition());
        setSeller(saleItem.getSeller());
        String sAuctionEndTime = saleItem.getEndTime() != null ? saleItem.getEndTime().format(DateTimeFormatter.ISO_DATE_TIME) : "";
        setEndTime(sAuctionEndTime);

        setItemDetails(saleItem.getItemDetails());

    }

}
