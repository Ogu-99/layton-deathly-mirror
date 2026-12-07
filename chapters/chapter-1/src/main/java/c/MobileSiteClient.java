package c;

import com.nttdocomo.io.BufferedReader;
import com.nttdocomo.io.HttpConnection;
import com.nttdocomo.ui.Font;
import com.nttdocomo.ui.Graphics;
import com.nttdocomo.ui.IApplication;
import com.nttdocomo.util.Phone;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import javax.microedition.io.Connector;

/**
 * Static client for the publisher's mobile site and its web API.
 *
 * It holds the game and service identifiers sent with API requests and
 * opens the site in the phone browser. {@link BlockingDialog} holds the
 * library's modal dialog.
 *
 * Chapter 1 uses only the identifiers, the disabled startup check, the
 * site link and the input-blocking test. The request helpers have no
 * callers in this chapter's bytecode.
 */
public final class MobileSiteClient {
    // One retry follows the first HTTP attempt.
    private static final int HTTP_RETRIES = 1;
    private static final int HTTP_READ_CHUNK_BYTES = 1024;
    private static int gameId = 0;
    private static int serviceId = 0;
    // Sent as the ".uid" request parameter. Nothing in chapter 1 sets it.
    private static int userId = 0;
    // Prefix of the site link. Nothing in chapter 1 sets it.
    private static String siteUrl = "";
    // Original public field c.ac.c. No chapter reads or changes it.
    public static String field_634 = null;
    // Original public flag c.ac.d. Each chapter's StartupScene clears it.
    // No chapter reads it.
    public static boolean field_636 = false;

    static {
        // The strings suggest a ranking screen that this chapter lacks. The
        // original runs these font and color lookups during class loading.
        Font.getFont(1896874240);
        Graphics.getColorOfRGB(96, 96, 96);
        Graphics.getColorOfRGB(48, 48, 48);
        Graphics.getColorOfRGB(255, 0, 0);
        // Rough English: today's ranking, monthly ranking, all-time ranking.
        String[] rankingTitles = new String[]{
            "今日のランキング",
            "月間ランキング",
            "通算ランキング"
        };
        // Rough English: today, monthly, all-time.
        String[] rankingPeriods = new String[]{"今日", "月間", "通算"};
        // Rough English: top players, the player's own rank.
        String[] rankingViews = new String[]{"上位", "自分"};
    }

    /** Set the identifiers sent with API requests and the site link. */
    public static void setIdentifiers(int newGameId, int newServiceId) {
        gameId = newGameId;
        serviceId = newServiceId;
    }

    /**
     * Return whether a modal dialog owns the canvas.
     *
     * No chapter 1 code calls this. The original paint callback called it
     * and ignored the result.
     */
    public static boolean isPaintBlocked() {
        return BlockingDialog.isOpen();
    }

    /** Return whether a modal dialog owns the canvas and its key input. */
    public static boolean isInputBlocked() {
        return BlockingDialog.isOpen();
    }

    /**
     * Do nothing and return zero.
     *
     * The original method returns zero at once. NOP and athrow filler
     * replaces the rest of its body, so the former check is unknown.
     */
    public static int runStartupCheck() {
        return 0;
    }

    /**
     * Open the site page for this game in the phone browser.
     *
     * The link starts with {@code siteUrl}. Chapter 1 leaves that prefix
     * empty. The browser therefore receives only the relative path.
     */
    public static void openSite() {
        StringBuffer url = new StringBuffer(siteUrl);
        url.append("/_from_app?game_id=" + gameId);
        String[] arguments = new String[]{url.toString()};

        try {
            IApplication.getCurrentApp().launch(IApplication.LAUNCH_BROWSER, arguments);
        } catch (Exception ignored) {
            // The original ignores a refused browser launch.
        }
    }

    /**
     * Call a site API and return the response body, or null on failure.
     *
     * The path is {@code "-" + section + "/api/" + apiName} followed by
     * query parameters. They carry the game, service, terminal, card and
     * user identifiers. Missing phone properties and a zero user id are
     * left out. A null body selects GET. Otherwise the body is posted.
     */
    private static byte[] requestApi(String section, String apiName, String body) {
        StringBuffer path = new StringBuffer();
        path.append("-" + section + "/api/" + apiName + "?.raw=1" + "&.gid=" + gameId + "&.ver=" + serviceId);
        String terminalId = Phone.getProperty("terminal-id");
        if (terminalId != null) {
            path.append("&.ser=" + terminalId);
        }

        String cardId = Phone.getProperty("user-id");
        if (cardId != null) {
            path.append("&.icc=" + cardId);
        }

        if (userId != 0) {
            path.append("&.uid=" + userId);
        }

        return body == null ? httpGet(path.toString()) : httpPost(path.toString(), body);
    }

    private static byte[] httpGet(String path) {
        return httpGetOrPost(false, path, null);
    }

    private static byte[] httpPost(String path, String body) {
        return httpGetOrPost(true, path, body);
    }

    /**
     * Send a request relative to the application's server root.
     *
     * Return the response body for status 200. Try once more after any
     * other status or an exception. Return null when both attempts fail.
     * The response must carry a Content-Length header. A missing header
     * counts as a failed attempt.
     */
    private static synchronized byte[] httpGetOrPost(boolean post, String path, String body) {
        for (int attempt = 0; attempt <= HTTP_RETRIES; attempt++) {
            HttpConnection connection = null;
            InputStream input = null;
            OutputStream output = null;

            try {
                if (post) {
                    connection = (HttpConnection)Connector.open(getServerRoot() + path, Connector.READ_WRITE, true);
                    connection.setRequestMethod("POST");
                    output = connection.openOutputStream();
                    output.write(body.getBytes());
                    output.close();
                    output = null;
                } else {
                    connection = (HttpConnection)Connector.open(getServerRoot() + path, Connector.READ, true);
                    connection.setRequestMethod("GET");
                }

                connection.connect();
                if (connection.getResponseCode() == 200) {
                    input = connection.openInputStream();
                    byte[] response = readResponse(input, connection.getHeaderField("Content-Length"));
                    input.close();
                    input = null;
                    connection.close();
                    connection = null;
                    return response;
                }

                connection.close();
                connection = null;
            } catch (Exception failure) {
                System.err.println("httpGetOrPost:" + failure.toString());
            } finally {
                closeQuietly(output, input, connection);
            }
        }

        return null;
    }

    /**
     * Read up to the declared byte count in 1024-byte chunks.
     *
     * A stream that ends early leaves the rest of the array zero.
     */
    private static byte[] readResponse(InputStream input, String contentLength) throws IOException {
        int length = Integer.parseInt(contentLength);
        byte[] response = new byte[length];
        int remaining = length;
        while (remaining > 0) {
            int chunkBytes = remaining < HTTP_READ_CHUNK_BYTES ? remaining : HTTP_READ_CHUNK_BYTES;
            int count = input.read(response, length - remaining, chunkBytes);
            if (count == -1) {
                break;
            }

            remaining -= count;
        }

        return response;
    }

    /** Close whichever request resources are still open. Ignore failures. */
    private static void closeQuietly(OutputStream output, InputStream input, HttpConnection connection) {
        try {
            if (output != null) {
                output.close();
            }
        } catch (Exception ignored) {
            // A failed close cannot change the request result.
        }

        try {
            if (input != null) {
                input.close();
            }
        } catch (Exception ignored) {
            // A failed close cannot change the request result.
        }

        try {
            if (connection != null) {
                connection.close();
            }
        } catch (Exception ignored) {
            // A failed close cannot change the request result.
        }
    }

    /**
     * Return the application's source URL up to the first slash after the
     * host, for example "http://example.jp/".
     *
     * The search starts at index 7 and assumes an "http://" prefix. A URL
     * without a slash after the host gives an empty string.
     */
    private static String getServerRoot() {
        String sourceUrl = IApplication.getCurrentApp().getSourceURL();
        int hostEnd = sourceUrl.indexOf("/", 7);
        return sourceUrl.substring(0, hostEnd + 1);
    }

    /**
     * Split text that ends each field with a separator character.
     *
     * Text after the last separator is dropped. For example "a,b," and
     * "a,b,c" both return {"a", "b"}.
     */
    private static String[] splitTerminated(String text, int separator) {
        int fieldCount = 0;
        int position = -1;
        while ((position = text.indexOf(separator, position + 1)) != -1) {
            fieldCount++;
        }

        String[] fields = new String[fieldCount];
        int fieldStart = 0;
        for (int index = 0; (position = text.indexOf(separator, fieldStart)) != -1; index++) {
            fields[index] = text.substring(fieldStart, position);
            fieldStart = position + 1;
        }

        return fields;
    }

    /** Wrap a response body in a reader using the platform charset. */
    private static BufferedReader openReader(byte[] bytes) {
        return new BufferedReader(new InputStreamReader(new ByteArrayInputStream(bytes)));
    }
}
