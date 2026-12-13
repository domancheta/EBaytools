package org.allthegoodstuff.ebaytools.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebView;
import org.allthegoodstuff.ebaytools.model.SaleItem;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.DecimalFormat;
import java.time.Duration;
import java.util.List;

public class ProductPanelController {

    @FXML
    private TextArea productTitle;
    @FXML
    private VBox thumbnailGalleryBox;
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
    private Label shortDescription;

    private StackPane activeThumbnailWrapper;
    private Image mainProductImage;

    @FXML
    private void initialize() {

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

    public void setBids(int bids) {
        productBids.setText("Bids: " + bids);
    }

    public void setProductCondition(String condition) {
        productCondition.setText("Condition: " + condition);
    }

    public void setMainProductImage(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            productImageView.setImage(null);
            return;
        }

        ByteArrayInputStream  inputStream = new ByteArrayInputStream(imageBytes);
        mainProductImage  = new Image(inputStream);
        //mainProductImage  = new Image(inputStream, 300, 300, true, true);
    }

    // Reuse a single HttpClient instance across all requests
    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private void loadGallery(List<String> imageUrls) {
        thumbnailGalleryBox.getChildren().clear();

        ImageView thumbView1 = new ImageView(mainProductImage);
        thumbView1.setFitWidth(70);
        thumbView1.setFitHeight(70);
        thumbView1.setPreserveRatio(true);
        thumbView1.setSmooth(true);

        // Wrap ImageView in a StackPane so CSS borders & padding apply cleanly
        StackPane thumbWrapper1 = new StackPane(thumbView1);
        thumbWrapper1.getStyleClass().add("thumbnail-item");
        thumbWrapper1.setOnMouseClicked(event -> selectThumbnail(thumbWrapper1, mainProductImage));
        thumbnailGalleryBox.getChildren().add(thumbWrapper1);
        selectThumbnail(thumbWrapper1, mainProductImage);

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

                                thumbWrapper.setOnMouseClicked(event -> selectThumbnail(thumbWrapper, image));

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

    private void selectThumbnail(StackPane wrapper, Image image) {
        if (activeThumbnailWrapper != null) {
            activeThumbnailWrapper.getStyleClass().remove("selected");
        }
        wrapper.getStyleClass().add("selected");
        activeThumbnailWrapper = wrapper;

        productImageView.setImage(image);
    }

    public void setProductViewElementsInfo (SaleItem saleItem) {
        setTitle(saleItem.getTitle());
        shortDescription.setText(saleItem.getShortDescription());
        setDescription(saleItem.getDescription());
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
    }



}
