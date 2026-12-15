package id.neotica.setup.auth;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class Base64UrlTest {

    @Test
    public void decodesJwtPayloadWithoutPadding() throws Exception {
        // {"username":"ryo","sub":"42"}
        String encoded = "eyJ1c2VybmFtZSI6InJ5byIsInN1YiI6IjQyIn0";
        byte[] decoded = Base64Url.decode(encoded);
        assertEquals("{\"username\":\"ryo\",\"sub\":\"42\"}", new String(decoded, "UTF-8"));
    }

    @Test
    public void returnsNullForNullOrInvalidLength() {
        assertNull(Base64Url.decode(null));
        assertNull(Base64Url.decode("a"));
    }
}
