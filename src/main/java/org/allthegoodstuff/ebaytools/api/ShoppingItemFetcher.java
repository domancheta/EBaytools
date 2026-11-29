package org.allthegoodstuff.ebaytools.api;

import com.jsoniter.JsonIterator;
import com.jsoniter.any.Any;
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
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Iterator;
import java.util.concurrent.CompletableFuture;

/*TODO: More fields to be retrieved - using perl app as reference:
        - image URLs ( There's a gallery url and list of picture urls being returned in api)
        - shipping info (multiple fields)
        bid amount (one of) - in model, this is currentPrice:
        - current bid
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
            return imgResponse.body(); // Ready to store in a SQLite BLOB or JavaFX Image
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
                logger.error("response status code: " + httpStatus + "\n");
                logger.error("response headers: " + responseHeaders + "\n");

                return new FetchItemResult(FetchItemResult.Status.FAILED, errorMessage, null);
            }
            else
                responseBody = response.getBody();

        }
        catch (Exception e) {
            errorMessage = "Error executing request: " + e.getMessage();
            logger.error(errorMessage);
            logger.error("ebay api fetch request: " + uri);
            return new FetchItemResult(FetchItemResult.Status.FAILED, errorMessage, null);
        }

        //TODO!:  switch to Jackson JSON parser - jsoniter is not being maintained, has some security vulnerabilities, and documentation by Chinese person is bad
        Any any = JsonIterator.deserialize(responseBody);

        //  handle non-existent content - i.e. item id doesn't exists
        //  TODO: should expired sales item be checked for failure or warning before adding?
        if (any.toString("Ack").equals("Failure")) {
            Any errorList = any.get("Errors");
            Iterator<Any> errIter = errorList.iterator();
            while (errIter.hasNext()) {
                Any errMap = errIter.next();
                //TODO: is just the long message sufficient troubleshooting feedback ?
                errorMessage = errMap.toString("LongMessage") + "\n" + errorMessage;
            }

            logger.error(errorMessage);
            logger.error("response request: " + uri);
            logger.error("response body: " + responseBody + "\n");

            return new FetchItemResult(FetchItemResult.Status.FAILED, errorMessage, null);
        }

        // set item end date value to null if item is not an auction item
        LocalDateTime formattedEndDate = null;
        if(any.toString("itemEndDate").isEmpty())
            formattedEndDate = null;
        else
            formattedEndDate = LocalDateTime.parse(any.toString("itemEndDate"), dateFormatter);

        String imageUrl = any.toString("image", "imageUrl");

        byte[] imageBytes = downloadImageBytes(imageUrl);

        SaleItem saleitem = new SaleItem(
                itemID, any.toString("title"),
                any.toString("shortDescription"),
                any.toString("seller", "username"),
                any.toBigDecimal("price", "value"),
                any.toInt("bidCount"),
                formattedEndDate,
                LocalDateTime.parse(any.toString("itemCreationDate"), dateFormatter),
                imageBytes
                );

        logger.trace("SaleItem created: " + itemID);
        logger.trace("bid count: " + any.toInt("bidCount") + "\n");
        logger.trace("creation date: " + any.toString("itemCreationDate") + "\n");
        logger.trace("end date: " + any.toString("itemEndDate") + "\n");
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
