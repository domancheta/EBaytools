package org.allthegoodstuff.ebaytools.controller;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.concurrent.Service;
import javafx.concurrent.Task;
import javafx.concurrent.Worker;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import org.allthegoodstuff.ebaytools.EBayToolsMain;
import org.allthegoodstuff.ebaytools.api.FetchItemResult;
import org.allthegoodstuff.ebaytools.api.ShoppingItemFetcher;
import org.allthegoodstuff.ebaytools.config.ShoppingConfig;
import org.allthegoodstuff.ebaytools.db.Database;
import org.allthegoodstuff.ebaytools.model.SaleItem;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.FileInputStream;
import java.io.IOException;

public class RootLayoutController {

    private final static Logger logger = LogManager.getLogger("GLOBAL");
    private static ShoppingConfig shoppingConfig;
    private static Database db;
    private ShoppingItemFetcher shoppingItemFetcher;

    // define watchlist menu radio button view objects and control logic for switching between watchlist views
    public enum WatchlistViewType {
        DEFAULT,
        PLAIN
    }

    private final ObjectProperty<WatchlistViewType> currentWatchListView = new SimpleObjectProperty<>(WatchlistViewType.DEFAULT);
    public ObjectProperty<WatchlistViewType> currentWatchListViewProperty() {
        return currentWatchListView;
    }

    public WatchlistViewType getCurrentWatchListView() {
        return currentWatchListView.get();
    }

    public void setCurrentWatchListView(WatchlistViewType viewType) {
        currentWatchListView.set(viewType);
    }

    @FXML private ToggleGroup watchlistViewToggleGroup;
    @FXML private RadioMenuItem defaultWatchListViewItem;
    @FXML private RadioMenuItem plainWatchListViewItem;

    @FXML
    private TextField searchText;

    @FXML
    private AnchorPane SalesListPane;

    @FXML
    private SplitPane splitPane;

    @FXML
    private VBox leftSplitContainer;

    @FXML
    private AnchorPane ProductPane;

    @FXML
    private WebView browser;

    private WebEngine browserEngine;

    @FXML
    private ProgressIndicator progressCircle;

    @FXML
    private Button watchlistButton;

    @FXML
    private GridPane errorPane;

    @FXML
    private Label errorText;

    @FXML
    private ImageView logoImage;

    private FetchItemService fetchItemService;

    private SalesItemsViewController salesItemsViewController;
    private ProductPanelController productPanelController;

    // flag searched item as one addable to the watchlist
    private boolean itemAddable = false;
    private SaleItem candidateWatchlistSaleItem;

    public void setConfigurationObject(ShoppingConfig shoppingConfig) {
      this.shoppingConfig = shoppingConfig;
   }

   public void setDatabaseAccess(Database db) {
      this.db = db;
   }

    @FXML
    private void initialize() {

        try {
            String logoFilePath = "src/main/resources/" + shoppingConfig.logoImageFilename();
            FileInputStream input = new FileInputStream(logoFilePath);
            Image logo = new Image(input);
            logoImage.setImage(logo);
        } catch (IOException ie) {
            System.err.println("Error loading image:");
            logger.error(ie.getMessage());
        }

        showErrorPane();

        // todo - phasing out using a browser to load product page and piecing together one from ebay response
        browserEngine = browser.getEngine();
        shoppingItemFetcher = new ShoppingItemFetcher(shoppingConfig);
        fetchItemService = new FetchItemService();

        // todo: check if this still works - bind the error label to fetch service error message
        errorText.textProperty().bind(fetchItemService.messageProperty());


        // todo - phasing browser out - bind browser view to a progress circle animation which appears only when loading
        browserEngine.getLoadWorker().stateProperty().addListener((obs, oldState, newState) -> {
                       if (newState == Worker.State.SUCCEEDED) {
                           // hide progress indicator when page is ready
                           progressCircle.setVisible(false);
                           if (itemAddable)
                                showAddWatchlistButton();
                           else
                               hideAddWatchlistButton();
                       }
        });

        // Monitor exceptions via the LoadWorker
        browserEngine.getLoadWorker().exceptionProperty().addListener((obs, oldExc, newExc) -> {
            if (newExc != null) {
                System.err.println("WebEngine Load Exception: " + newExc.getMessage());
                newExc.printStackTrace();
            }
        });

        // Capture HTTP and network-specific errors
        browserEngine.setOnError(event -> System.err.println("Engine Error: " + event.getMessage()));

        // setup watchlist RadioMenuItemis with corresponding enum values
        defaultWatchListViewItem.setUserData(WatchlistViewType.DEFAULT);
        plainWatchListViewItem.setUserData(WatchlistViewType.PLAIN);

        watchlistViewToggleGroup.selectToggle(defaultWatchListViewItem);

        watchlistViewToggleGroup.selectedToggleProperty().addListener((obs,
                                                                       oldToggle, newToggle) -> {
            if (newToggle != null) {
                // todo: need to add exception handling for this potentially (NPE, out of bounds, etc)
                int currentSalesItemRowIndex = salesItemsViewController.getSelectedSaleItemRowIndex();
                WatchlistViewType selectedViewType = (WatchlistViewType) newToggle.getUserData();
                if(selectedViewType == WatchlistViewType.DEFAULT)
                    switchToDefaultSalesView();
                else if (selectedViewType == WatchlistViewType.PLAIN)
                    switchToPlainSalesView();
                salesItemsViewController.selectRowSilently(currentSalesItemRowIndex);
            }
        });

        //splitpane responsiveness
        splitPane.widthProperty().addListener((obs, oldWidth, newWidth) -> {
            if (oldWidth.doubleValue() == 0 && newWidth.doubleValue() > 0) {
                double initialRatio = splitPane.getDividerPositions()[0];
                leftSplitContainer.setMinWidth(newWidth.doubleValue() * initialRatio);
            }
        });

    }

    // todo: show instead the new product panel view.  Rename this after all browser fetch related linkages are removed
    public void showItemBrowserPage (String itemID) {
        String itemUrl = "https://www.ebay.com/itm/" + itemID;
        logger.info("loading item url: " + itemUrl);

        progressCircle.setVisible(true);
        browserEngine.load(itemUrl);
    }

    public void showHTMLInBrowser (String html) {
        progressCircle.setVisible(true);
        browserEngine.loadContent(html) ;
    }

    public void showAddWatchlistButton() {
        watchlistButton.setVisible(true);
    }

    public void hideAddWatchlistButton() {
        itemAddable = false;
        watchlistButton.setVisible(false);
    }

    public void showErrorPane() {
        errorPane.setVisible(true);
    }

    public void hideErrorPane() {
        errorPane.setVisible(false);
        searchText.clear();
    }

    public AnchorPane getSalesListPane() {
        return SalesListPane;
    }

    public AnchorPane getProductPane() {
        return ProductPane;
    }

    public void showProductPanel() {
        ProductPane.setVisible(true);
    }

    public void hideProductPanel() {
        ProductPane.setVisible(false);
    }

    // add fetched item info with JSON parser to the observable sales list
    private class FetchItemService extends Service<Void> {

        @Override
        protected Task<Void> createTask() {
            return new Task<>() {
                @Override
                protected Void call() throws Exception{
                    // TODO: review validity of handling search textfield in the task
                    // TODO: should asynchronous version of http call be used?
                    FetchItemResult result = shoppingItemFetcher.getSingleItem(searchText.getText());

                    if (result.fetchSucceeded()) {
                        errorPane.setVisible(false);
                        candidateWatchlistSaleItem = result.getSaleItem();

                        // flag to show watchlist button if the item entered is valid
                        itemAddable = true;
                    }
                    else {
                        // display the error stackframe (do what to browser after dismissing error?)
                        // todo: add close button somewhere near error message whose click event hides the error pane
                        updateMessage(result.getErrorMessage());
                        showErrorPane();
                        itemAddable = false;
                    }

                    return null;
                }
            };
        }
    }

    /**
     * Is called by the main application to give a reference back to itself.
     */
    private EBayToolsMain mainApp;

    public void setMainApp(EBayToolsMain mainApp) {
        this.mainApp = mainApp;
    }

    // set linkages to other controllers for interactivity with their nodes
    public void setSalesItemsViewController(SalesItemsViewController salesItemsViewController) {
       this.salesItemsViewController = salesItemsViewController;
    }

    public void setProductPanelController(ProductPanelController productPanelController) {
        this.productPanelController = productPanelController;
    }

    private void switchToDefaultSalesView() {
        try {
            FXMLLoader loader = new FXMLLoader();
            loader.setLocation(getClass().getResource("../view/SalesItemsDefaultView.fxml"));
            AnchorPane salesPaneView = loader.load();
            getSalesListPane().getChildren().add(salesPaneView);
            salesItemsViewController = loader.getController();
            salesItemsViewController.loadSalesWatchListFromDB(db);
            salesItemsViewController.setProductPanelControllerAccess(productPanelController);

            salesItemsViewController.setRootLayoutControllerAccess(this);
        } catch (IOException e) {
            logger.error(e.getMessage());
        }
    }

    private void switchToPlainSalesView() {
        try {
            FXMLLoader loader = new FXMLLoader();
            loader.setLocation(getClass().getResource("../view/SalesItemsPlainView.fxml"));
            AnchorPane salesPaneView = loader.load();
            getSalesListPane().getChildren().add(salesPaneView);
            salesItemsViewController = loader.getController();
            salesItemsViewController.loadSalesWatchListFromDB(db);
            salesItemsViewController.setProductPanelControllerAccess(productPanelController);

            salesItemsViewController.setRootLayoutControllerAccess(this);
        } catch (IOException e) {
            logger.error(e.getMessage());
        }
    }

    @FXML
    private void searchItem() {
        if (salesItemsViewController.itemExists(searchText.getText())) {
            // todo: give a feedback message to user somewhere.  short-lived bubble popup?
            return;
        }

        if (searchText.getText().trim().isBlank()) {
            searchText.clear();
            return;
        }

        try {
            fetchItemService.restart();
            // show browser page only if successful item fetch occurs
            fetchItemService.setOnSucceeded( e -> {
                if (itemAddable)
                    //    showItemBrowserPage(searchText.getText());
                {
                    productPanelController.setProductTitle(candidateWatchlistSaleItem.getTitle());
                    productPanelController.setProductDescription(candidateWatchlistSaleItem.getDescription());
                    productPanelController.setProductImageView(candidateWatchlistSaleItem.getImageBytes());
                    getProductPane().setVisible(true);
                    showAddWatchlistButton();
                    hideErrorPane();
                }
            });
        }
        catch (Exception e) {
            logger.error(e.getMessage());
        }
    }

    @FXML
    public void addToWatchlist() {
        // todo: fix up coloring on button; also add little animation once clicked
        salesItemsViewController.addItemToSalesList(candidateWatchlistSaleItem);
        salesItemsViewController.selectRowSilently(candidateWatchlistSaleItem);

        searchText.clear();
        candidateWatchlistSaleItem = null;
        hideAddWatchlistButton();
    }

    @FXML
    public void closeEventHandler(ActionEvent e) {
        //todo: bring up confirmation box that can be opted out of for future sessions
        mainApp.getPrimaryStage().close();

    }

}
