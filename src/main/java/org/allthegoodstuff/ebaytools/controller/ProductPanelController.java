package org.allthegoodstuff.ebaytools.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import javafx.scene.web.WebView;

import java.io.ByteArrayInputStream;

public class ProductPanelController {

    @FXML
    private TextArea productTitle;
    //private Label productTitle;
    @FXML
    private ImageView productImageView;
    @FXML
    private WebView productDescription;
    @FXML
    private StackPane imageContainer;

    @FXML
    private void initialize() {

    }

    public void setProductTitle(String title) {
        productTitle.setText(title);
    }

    public void setProductDescription(String htmlDescription) {
        productDescription.getEngine().loadContent(htmlDescription);
    }

    public void setProductImageView(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            productImageView.setImage(null);
            return;
        }

        ByteArrayInputStream  inputStream = new ByteArrayInputStream(imageBytes);
        Image image = new Image(inputStream);
        productImageView.setImage(image);
    }


}
