package wode.daodun.ruffle;

import android.content.Context;
import android.content.res.AssetManager;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

public class MyHttpServer extends NanoHTTPD {

    private final Context mContext;

    public MyHttpServer(Context context, int port) {
        super(port);
        mContext = context.getApplicationContext();
    }

    @Override
    public Response serve(String uri, String method, Map<String, String> header, Map<String, String> parms) {
        String path = uri;
        if (path.equals("/")) {
            path = "/index.html"; // 访问根自动去 index.html
        }

        // 去掉开头的 /
        if (path.startsWith("/")) {
            path = path.substring(1);
        }

        AssetManager assets = mContext.getAssets();
        try {
            InputStream is = assets.open(path);
            byte[] data = inputStreamToBytes(is);
            is.close();

            String mimeType = getMimeType(path);
            return new Response(HTTP_OK, mimeType, data);

        } catch (IOException e) {
            return new Response(HTTP_NOTFOUND, MIME_PLAINTEXT, "File not found in assets: " + path);
        }
    }

    // 流转字节数组
    private byte[] inputStreamToBytes(InputStream is) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }

    // 简单 MIME 类型
    private String getMimeType(String path) {
        if (path.endsWith(".html")) return "text/html";
        if (path.endsWith(".css")) return "text/css";
        if (path.endsWith(".js")) return "application/javascript";
		if (path.endsWith(".js.map")) return "application/json"; // 对应 .js.map
		if (path.endsWith(".wasm")) return "application/wasm";  // 对应 .wasm
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        if (path.endsWith(".gif")) return "image/gif";
        if (path.endsWith(".svg")) return "image/svg+xml";
        if (path.endsWith(".ico")) return "image/x-icon";
        return "application/octet-stream";
    }
}

