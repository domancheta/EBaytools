package org.allthegoodstuff.ebaytools;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.allthegoodstuff.ebaytools.config.DaggerShoppingConfigFactory;
import org.allthegoodstuff.ebaytools.config.ShoppingConfig;
import org.allthegoodstuff.ebaytools.controller.ProductPanelController;
import org.allthegoodstuff.ebaytools.db.Database;
import org.allthegoodstuff.ebaytools.db.DaggerDatabaseFactory;
import org.allthegoodstuff.ebaytools.controller.RootLayoutController;
import org.allthegoodstuff.ebaytools.controller.SalesItemsViewController;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.util.List;

import java.awt.Point;
import java.awt.MouseInfo;
import java.io.IOException;

public class EBayToolsMain extends Application {

    private Stage primaryStage;
    private VBox rootLayout;
    private RootLayoutController rootLayoutController;
    private SalesItemsViewController salesItemsViewController;
    private ProductPanelController productPanelController;
    //todo: consider async logging for performant logging
    private final static Logger logger = LogManager.getLogger("GLOBAL");
    final private ShoppingConfig shoppingConfig;
    final private Database db;

    //todo: probably should inject db and config as a parameter
    public EBayToolsMain() {
        shoppingConfig = DaggerShoppingConfigFactory.create().configSettings();
        db = DaggerDatabaseFactory.create().database();
        db.initialize(shoppingConfig);
        rootLayoutController = new RootLayoutController();
        //todo: put into new constructor if possible - seems fxml loading sequence disallows this?
        rootLayoutController.setConfigurationObject(shoppingConfig);
        rootLayoutController.setDatabaseAccess(db);
    }

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;

        // open window in same screen as where it was initiated (where mouse is currently located)
        Screen targetScreen = getActiveScreen();
        Rectangle2D bounds = targetScreen.getVisualBounds();

        // Set window size (e.g., 75% of that specific screen's usable area)
        double width = bounds.getWidth() * 0.75;
        double height = bounds.getHeight() * 0.75;
        primaryStage.setWidth(width);
        primaryStage.setHeight(height);

        // Center the stage inside that screen's bounds
        primaryStage.setX(bounds.getMinX() + (bounds.getWidth() - width) / 2);
        primaryStage.setY(bounds.getMinY() + (bounds.getHeight() - height) / 2);

        initRootLayout();
        showSalesItemsView();
        preloadProductPageView();

        // inject the controllers to the other ones so events triggered in one can effect components
        // in the others (e.g. click sales item row pops corresponding images in the product view)
        salesItemsViewController.setRootLayoutControllerAccess(rootLayoutController);
        salesItemsViewController.setProductPanelControllerAccess(productPanelController);
        rootLayoutController.setSalesItemsViewController(salesItemsViewController);
        rootLayoutController.setProductPanelController(productPanelController);

        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }

    private void initRootLayout() {
        try {
            // Load root layout from fxml file.
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("view/RootLayout.fxml"));
            rootLayout = fxmlLoader.load();

            // Show the scene containing the root layout.
            Scene scene = new Scene(rootLayout);
            primaryStage.setScene(scene);

            // Give the controller access to the main app.
            rootLayoutController = fxmlLoader.getController();

            rootLayoutController.setMainApp(this);
        } catch (IOException e) {
            logger.error(e.getMessage());
        }
    }

    /**
     * Shows sales item view in the root layout
     */
    private void showSalesItemsView() {
        try {
            // Load sales item view.
            FXMLLoader loader = new FXMLLoader();
            loader.setLocation(getClass().getResource("view/SalesItemsDefaultView.fxml"));
            AnchorPane salesItemsView = loader.load();

            // Set sales list view into the location of the layout
            rootLayoutController.getSalesListPane().getChildren().add(salesItemsView);

            // Give the controller access to the main app.
            salesItemsViewController = loader.getController();
            salesItemsViewController.loadSalesWatchListFromDB(db);

        } catch (IOException e) {
            logger.error(e.getMessage());
        }
    }

    /**
     * Preload the product page view
     */
    private void preloadProductPageView() {
        try {
            FXMLLoader loader = new FXMLLoader();
            loader.setLocation(getClass().getResource("view/ProductPanel.fxml"));
            ScrollPane productPageView = loader.load();

            rootLayoutController.getProductPane().getChildren().add(productPageView);
            productPanelController = loader.getController();

            rootLayoutController.getProductPane().setVisible(false); // Initially hide the product page view
        } catch (IOException e) {
            logger.error(e.getMessage());
        }
    }

    /**
     * Returns the main stage.
     * @return primaryStage
     */
    public Stage getPrimaryStage() {
        return primaryStage;
    }

    @Override
    public void stop () {
        // this is one of the last methods executed when the app exits
        // todo: find where else that the app may inadvertently exit and fail to close db connection
        db.shutdown();
        logger.info("Exited this wonderful app!  Have a nice day!");
    }

    private Screen getActiveScreen() {
        try {
            // Note: Requires java.desktop module if using module-info.java
            Point mouseLocation = MouseInfo.getPointerInfo().getLocation();
            List<Screen> screens = Screen.getScreensForRectangle(
                    mouseLocation.getX(), mouseLocation.getY(), 1, 1);
            if (!screens.isEmpty()) {
                return screens.get(0);
            }
        } catch (Exception ignored) {
            // Fallback if headless or AWT access is restricted
        }
        return Screen.getPrimary();
    }


}
