package id.neotica.setup.auth;

/**
 * Pure-Java Base64URL decoder compatible with Android API 3+
 * (android.util.Base64 was not introduced until API 8).
 */
public final class Base64Url {

    private static final int[] DECODE_TABLE = new int[128];

    static {
        for (int i = 0; i < DECODE_TABLE.length; i++) {
            DECODE_TABLE[i] = -1;
        }
        for (int i = 'A'; i <= 'Z'; i++) DECODE_TABLE[i] = i - 'A';
        for (int i = 'a'; i <= 'z'; i++) DECODE_TABLE[i] = i - 'a' + 26;
        for (int i = '0'; i <= '9'; i++) DECODE_TABLE[i] = i - '0' + 52;
        DECODE_TABLE['+'] = 62;
        DECODE_TABLE['-'] = 62;
        DECODE_TABLE['/'] = 63;
        DECODE_TABLE['_'] = 63;
    }

    private Base64Url() {
    }

    public static byte[] decode(String input) {
        if (input == null) {
            return null;
        }
        String s = input.trim();
        int len = s.length();
        while (len > 0 && s.charAt(len - 1) == '=') {
            len--;
        }
        if (len == 0) {
            return new byte[0];
        }
        if ((len & 3) == 1) {
            return null;
        }

        int outLen = (len * 3) / 4;
        byte[] out = new byte[outLen];
        int outPos = 0;
        int i = 0;
        while (i < len) {
            int c0 = val(s, i++);
            int c1 = val(s, i++);
            int c2 = (i < len) ? val(s, i++) : 0;
            int c3 = (i < len) ? val(s, i++) : 0;
            if (c0 < 0 || c1 < 0 || c2 < 0 || c3 < 0) {
                return null;
            }
            int triple = (c0 << 18) | (c1 << 12) | (c2 << 6) | c3;
            out[outPos++] = (byte) ((triple >> 16) & 0xFF);
            if (outPos < outLen) {
                out[outPos++] = (byte) ((triple >> 8) & 0xFF);
            }
            if (outPos < outLen) {
                out[outPos++] = (byte) (triple & 0xFF);
            }
        }
        return out;
    }

    private static int val(String s, int index) {
        char ch = s.charAt(index);
        if (ch >= DECODE_TABLE.length) {
            return -1;
        }
        return DECODE_TABLE[ch];
    }
}
