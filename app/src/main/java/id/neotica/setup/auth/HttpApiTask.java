package id.neotica.setup.auth;

import android.os.AsyncTask;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

/**
 * Lightweight API-3-compatible HTTP request task using HttpURLConnection.
 */
public class HttpApiTask extends AsyncTask<Void, Void, String> {

    private static final String PREFIX_HTTP_ERROR = "HTTP_ERROR_";
    private static final String PREFIX_NETWORK_ERROR = "NETWORK_ERROR_";

    private final String method;
    private final String urlString;
    private final Map<String, String> headers;
    private final ApiCallback callback;

    public HttpApiTask(String method, String urlString, Map<String, String> headers, ApiCallback callback) {
        this.method = method;
        this.urlString = urlString;
        this.headers = headers;
        this.callback = callback;
    }

    @Override
    protected String doInBackground(Void... voids) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);

            if (headers != null) {
                for (Map.Entry<String, String> entry : headers.entrySet()) {
                    conn.setRequestProperty(entry.getKey(), entry.getValue());
                }
            }

            int code = conn.getResponseCode();
            if (code >= 200 && code <= 299) {
                return readStream(conn.getInputStream());
            } else {
                String errBody = readStream(conn.getErrorStream());
                if (errBody != null && errBody.length() > 0) {
                    return PREFIX_HTTP_ERROR + code + "|" + errBody;
                }
                return PREFIX_HTTP_ERROR + code;
            }
        } catch (Throwable e) {
            return PREFIX_NETWORK_ERROR + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
        } finally {
            if (conn != null) {
                try {
                    conn.disconnect();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static String readStream(InputStream stream) {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"));
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        } catch (Throwable ignored) {
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Throwable ignored) {
                }
            }
        }
        return sb.toString();
    }

    @Override
    protected void onPostExecute(String result) {
        if (callback == null) {
            return;
        }
        if (result == null) {
            callback.onError("Unknown error occurred.");
        } else if (result.startsWith(PREFIX_HTTP_ERROR)) {
            callback.onError(result);
        } else if (result.startsWith(PREFIX_NETWORK_ERROR)) {
            callback.onError(result);
        } else {
            callback.onSuccess(result);
        }
    }
}
