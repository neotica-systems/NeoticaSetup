package id.neotica.setup.auth;

import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class LoginResultTest {

    @Test
    public void parsesCompleteLoginJson() throws Exception {
        JSONObject obj = new JSONObject("{\"token\":\"tok123\",\"refreshToken\":\"ref456\",\"expirationTime\":1700000000}");
        LoginResult res = LoginResult.fromJson(obj);
        assertNotNull(res);
        assertEquals("tok123", res.token);
        assertEquals("ref456", res.refreshToken);
        assertEquals(1700000000L, res.expirationTime);
    }

    @Test
    public void handlesNullObjectAndMissingFields() throws Exception {
        assertNull(LoginResult.fromJson(null));
        LoginResult empty = LoginResult.fromJson(new JSONObject("{}"));
        assertNotNull(empty);
        assertNull(empty.token);
        assertNull(empty.refreshToken);
        assertEquals(0L, empty.expirationTime);
    }
}
