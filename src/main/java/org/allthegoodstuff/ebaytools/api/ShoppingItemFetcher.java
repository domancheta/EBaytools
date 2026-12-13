package org.allthegoodstuff.ebaytools.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.allthegoodstuff.ebaytools.config.ShoppingConfig;
import org.allthegoodstuff.ebaytools.model.SaleItem;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.github.scribejava.core.builder.ServiceBuilder;
import com.github.scribejava.core.model.OAuth2AccessToken;
import com.github.scribejava.core.model.OAuthRequest;
import com.github.scribejava.core.model.Response;
import com.github.scribejava.core.model.Verb;
import com.github.scribejava.core.oauth.OAuth20Service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CompletableFuture;

/*TODO: More fields to be retrieved -
        - image URLs ( There's a gallery url and list of picture urls being returned in api)
        - shipping info (multiple fields)
        bid amount (one of) - in model, this is currentPrice:
        - winning bid
        - start price
        highest bidder (one of):
        - high bidder
        - winning bidder
*/

// todo: make ShoppingItemFetcher an interface and make implemented class - ebayItemFetcher
public class ShoppingItemFetcher {

    private final DateTimeFormatter dateFormatter =
                DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
    private final Logger logger = LogManager.getLogger("GLOBAL");

    private final ShoppingConfig shoppingConfig;
    private final Clock clock;
    private final Object accessTokenLock = new Object();
    private volatile OAuth20Service oauthService;
    private volatile OAuth2AccessToken accessToken;
    private volatile Instant accessTokenExpiresAt;

    public ShoppingItemFetcher(ShoppingConfig shoppingConfig) {
        this(shoppingConfig, Clock.systemUTC());
    }

    ShoppingItemFetcher(ShoppingConfig shoppingConfig, Clock clock) {
        this.shoppingConfig = shoppingConfig;
        this.clock = clock;
    }

    private OAuth20Service getOAuthService() {
        OAuth20Service service = oauthService;
        if (service == null) {
            synchronized (accessTokenLock) {
                service = oauthService;
                if (service == null) {
                    service = new ServiceBuilder(shoppingConfig.appID())
                            .apiSecret(shoppingConfig.certID())
                            .defaultScope("https://api.ebay.com/oauth/api_scope")
                            .build(EbayApi20.instance());
                    oauthService = service;
                }
            }
        }
        return service;
    }

    // get fresh oauth2 access token on initial fetch or when previous one expires
    private OAuth2AccessToken getAccessToken() throws Exception {
        Instant now = clock.instant();
        OAuth2AccessToken token = accessToken;
        if (token != null && accessTokenExpiresAt != null && now.isBefore(accessTokenExpiresAt)) {
            return token;
        }

        synchronized (accessTokenLock) {
            now = clock.instant();
            token = accessToken;
            if (token != null && accessTokenExpiresAt != null && now.isBefore(accessTokenExpiresAt)) {
                return token;
            }

            OAuth20Service service = getOAuthService();
            token = service.getAccessTokenClientCredentialsGrant();
            accessToken = token;

            Integer expiresIn = token.getExpiresIn();
            accessTokenExpiresAt = expiresIn == null
                    ? clock.instant().plusSeconds(7200)
                    : clock.instant().plusSeconds(expiresIn);
            return token;
        }
    }

    //todo: modify this a bit more (cheated and copy/pasted this from google)
    private byte[] downloadImageBytes(String imageUrl) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest imgRequest = HttpRequest.newBuilder()
                .uri(URI.create(imageUrl))
                .GET()
                .build();

        HttpResponse<byte[]> imgResponse = client.send(imgRequest, HttpResponse.BodyHandlers.ofByteArray());
        if (imgResponse.statusCode() == 200) {
            return imgResponse.body(); // Ready to store in DB or render to UI
        }
        throw new RuntimeException("Failed to fetch image: HTTP " + imgResponse.statusCode());
    }

    public FetchItemResult getSingleItem(String itemID) throws Exception {

        String uri = ShoppingAPIUriBuilder.getSingleItemURI(itemID);

        OAuth20Service service = getOAuthService();
        OAuth2AccessToken accessToken = getAccessToken();
        OAuthRequest request = new OAuthRequest(Verb.GET, uri);
        request.addHeader("X-EBAY-API-IAF-TOKEN", accessToken.getAccessToken());
        service.signRequest(accessToken, request);

        String responseBody;
        String responseHeaders;
        String errorMessage = "";

        try (Response response = service.execute(request)) {
            int httpStatus = response.getCode();
            responseHeaders = response.getHeaders().toString();
            if (httpStatus != 200) {
                errorMessage = "HTTP status error " +  httpStatus + ": " + switch ( httpStatus ) {
                    case 400 -> "Bad Request — Client sent an invalid request";
                    case 401 -> "Unauthorized — Client failed to authenticate with the server";
                    case 403 -> "Forbidden — Client doesn't access to the requested resource";
                    case 404 -> "Not Found — The requested resource does not exist";
                    case 412 -> "Precondition Failed — Condition(s) in the request header fields evaluated to false";
                    case 500 -> "Internal Server Error — An error occurred on the server";
                    case 503 -> "Service Unavailable — The requested service is not available";
                    default -> "Unexpected HTTP response occurred";
                };

                logger.error(errorMessage);
                logger.error("response status code: {}\n", httpStatus);
                logger.error("response headers: {}\n", responseHeaders);

                return new FetchItemResult(FetchItemResult.Status.FAILED, errorMessage, null);
            }
            else
                responseBody = response.getBody();

        }
        catch (Exception e) {
            errorMessage = "Error executing request: " + e.getMessage();
            logger.error(errorMessage);
            logger.error("ebay api fetch request: {}", uri);
            return new FetchItemResult(FetchItemResult.Status.FAILED, errorMessage, null);
        }

        // jackson json parser
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(responseBody);

        //  TODO: should expired sales item be checked for failure or warning before adding?
        if (!root.path("errors").isEmpty()) {
            JsonNode errorArray = root.path("errors");
            for (JsonNode errorNode : errorArray) {
                //TODO: is just the long message sufficient troubleshooting feedback ? add errorID
                errorMessage = errorNode.path("longMessage") + "\n" + errorMessage;
            }

            logger.error(errorMessage);
            logger.error("response request: {}", uri);
            logger.error("response body: {}\n", responseBody);

            return new FetchItemResult(FetchItemResult.Status.FAILED, errorMessage, null);
        }

        // handle item that is not an auction item (no bid information)
        int bidCount = (!root.path("bidCount").isEmpty()) ? root.path("bidcount").asInt() : 0;

        BigDecimal currentBidPrice =  (!root.path("currentBidPrice").path("value").isEmpty()) ?
                new BigDecimal(root.path("currentBidPrice").path("value").asText()) :
                new BigDecimal(0);

        // set item end date value to null if item is not an auction item
        LocalDateTime formattedEndDate = null;
        if(root.path("itemEndDate").isEmpty())
            formattedEndDate = null;
        else
            formattedEndDate = LocalDateTime.parse(root.path("itemEndDate").asText(), dateFormatter);

        String imageUrl = root.path("image").path("imageUrl").asText();
        byte[] imageBytes = null;

        if (imageUrl != null && !imageUrl.isBlank()) {
            try {
                imageBytes = downloadImageBytes(imageUrl);
            } catch (Exception e) {
                logger.warn("Unable to download image for item {}", itemID, e);
            }
        }

        // read in the additional images
        JsonNode moreImagesArray = root.path("additionalImages");
        StringBuilder moreImagesUrlList = new StringBuilder();
        if (moreImagesArray.isArray()) {
            for (JsonNode currentImageUrl : moreImagesArray) {
                //todo - see if the width and height properties are needed
                moreImagesUrlList.append(currentImageUrl.path("imageUrl").asText()).append(";");
            }
        }
        if (!moreImagesUrlList.isEmpty()) {
            moreImagesUrlList.setLength(moreImagesUrlList.length() - 1); // Remove the last semicolon
        }

        // read in item details
        JsonNode itemDetailsArray = root.path("localizedAspects");
        StringBuilder itemDetailsList = new StringBuilder();
        if (itemDetailsArray.isArray()) {
            for (JsonNode currentDetail : itemDetailsArray){
                itemDetailsList.append(currentDetail.path("name").asText()).append(":")
                        .append(currentDetail.path("value").asText()).append(";");
            }
        }
        if (!itemDetailsList.isEmpty()) {
            itemDetailsList.setLength(itemDetailsList.length() - 1); // Remove the last semicolon
        }


        SaleItem saleitem = new SaleItem(
                itemID, root.path("title").asText(),
                root.path("shortDescription").asText(),
                root.path("description").asText(),
                itemDetailsList.toString(),
                root.path("condition").asText(),
                root.path("itemWebUrl").asText(),
                root.path("seller").path("username").asText(),
                new BigDecimal(root.path("price").path("value").asText()),
                root.path("price").path("currency").asText(),
                currentBidPrice,
                bidCount,
                formattedEndDate,
                LocalDateTime.parse(root.path("itemCreationDate").asText(), dateFormatter),
                imageBytes,
                moreImagesUrlList.toString()
                );

        logger.trace("SaleItem created: " + itemID);
        logger.trace("bid count: " + root.path("bidCount").asInt() + "\n");
        logger.trace("creation date: " + root.path("itemCreationDate").asText() + "\n");
        logger.trace("end date: " + root.path("itemEndDate").asText() + "\n");
        logger.trace("response headers: " + responseHeaders + "\n");
        logger.trace("response body: " + responseBody + "\n");
        logger.trace("request url: " + uri + "\n");

        return new FetchItemResult(FetchItemResult.Status.SUCCEEDED, null, saleitem);

    }

    //todo: convert following async call to conform to above synchronous call
    public static CompletableFuture<String> getSingleItemAsync(String itemID) {
        String uri = ShoppingAPIUriBuilder.getSingleItemURI(itemID);

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(uri))
                .build();

        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(HttpResponse::body);
    }

}
