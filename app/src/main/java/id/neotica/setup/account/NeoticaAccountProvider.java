package id.neotica.setup.account;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/**
 * Exposes the signed-in NeoticaOS account to privileged Neotica ecosystem apps
 * (protected by id.neotica.permission.READ_NEOTICA_ACCOUNT in AndroidManifest.xml).
 *
 * URIs:
 *   - content://id.neotica.setup.account/profile  -> (signed_in, username)
 *   - content://id.neotica.setup.account/session  -> (signed_in, username, token, refresh_token, expiration_time)
 */
public class NeoticaAccountProvider extends ContentProvider {

    public static final String AUTHORITY = "id.neotica.setup.account";
    public static final Uri PROFILE_URI = Uri.parse("content://" + AUTHORITY + "/profile");
    public static final Uri SESSION_URI = Uri.parse("content://" + AUTHORITY + "/session");

    private static final int CODE_PROFILE = 1;
    private static final int CODE_SESSION = 2;

    private static final UriMatcher URI_MATCHER = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        URI_MATCHER.addURI(AUTHORITY, "profile", CODE_PROFILE);
        URI_MATCHER.addURI(AUTHORITY, "session", CODE_SESSION);
    }

    private AccountSessionStore store;

    @Override
    public boolean onCreate() {
        store = new AccountSessionStore(getContext());
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        if (store == null) {
            store = new AccountSessionStore(getContext());
        }
        int match = URI_MATCHER.match(uri);
        if (match == CODE_PROFILE) {
            MatrixCursor cursor = new MatrixCursor(new String[]{"signed_in", "username"});
            cursor.addRow(new Object[]{
                    store.isSignedIn() ? 1 : 0,
                    store.resolveDisplayUsername()
            });
            return cursor;
        }
        if (match == CODE_SESSION) {
            MatrixCursor cursor = new MatrixCursor(new String[]{
                    "signed_in", "username", "token", "refresh_token", "expiration_time"
            });
            cursor.addRow(new Object[]{
                    store.isSignedIn() ? 1 : 0,
                    store.resolveDisplayUsername(),
                    store.getToken(),
                    store.getRefreshToken(),
                    store.getExpirationTime()
            });
            return cursor;
        }
        return null;
    }

    @Override
    public String getType(Uri uri) {
        int match = URI_MATCHER.match(uri);
        if (match == CODE_PROFILE) {
            return "vnd.android.cursor.item/vnd.neotica.account.profile";
        }
        if (match == CODE_SESSION) {
            return "vnd.android.cursor.item/vnd.neotica.account.session";
        }
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
