package yysj.ooook.cn;

import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
/* loaded from: classes3.dex */
public final class Parse {
    public JSONObject ext;
    public int type;
    public String name = "";
    public String url = "";
    public final Map<String, String> headers = new LinkedHashMap();
    public final List<String> flags = new ArrayList();

    public Map<String, String> getHeader() {
        return this.headers;
    }

    public String identity() {
        return identityOf(this.name, this.url);
    }

    public static String identityOf(String str, String str2) {
        StringBuilder sb = new StringBuilder();
        if (str == null) {
            str = "";
        }
        sb.append(str);
        sb.append("\n");
        if (str2 == null) {
            str2 = "";
        }
        sb.append(str2);
        return sb.toString();
    }

    public String extUrl() {
        JSONObject jSONObject = this.ext;
        if (jSONObject == null || jSONObject.length() == 0) {
            return this.url;
        }
        String str = this.url;
        int indexOf = str == null ? -1 : str.indexOf("?");
        if (indexOf == -1) {
            return this.url;
        }
        StringBuilder sb = new StringBuilder();
        int i = indexOf + 1;
        sb.append(this.url.substring(0, i));
        sb.append("cat_ext=");
        sb.append(base64UrlNoPad(toUtf8(this.ext.toString())));
        sb.append("&");
        sb.append(this.url.substring(i));
        return sb.toString();
    }

    public static String base64UrlNoPad(byte[] bArr) {
        if (bArr == null || bArr.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder(((bArr.length + 2) / 3) * 4);
        for (int i = 0; i < bArr.length; i += 3) {
            byte b = bArr[i];
            int i2 = b & 255;
            int i3 = i + 1;
            int i4 = i3 < bArr.length ? bArr[i3] & 255 : 0;
            int i5 = i + 2;
            int i6 = i5 < bArr.length ? bArr[i5] & 255 : 0;
            sb.append("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".charAt(i2 >> 2));
            sb.append("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".charAt(((b & 3) << 4) | (i4 >> 4)));
            if (i3 < bArr.length) {
                sb.append("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".charAt(((i4 & 15) << 2) | (i6 >> 6)));
            }
            if (i5 < bArr.length) {
                sb.append("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_".charAt(i6 & 63));
            }
        }
        return sb.toString();
    }

    static byte[] toUtf8(String str) {
        if (str == null) {
            return new byte[0];
        }
        try {
            return str.getBytes("UTF-8");
        } catch (UnsupportedEncodingException unused) {
            return str.getBytes();
        }
    }
}
