package wode.daodun.ruffle;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.StringTokenizer;
import java.util.TimeZone;
import java.util.Vector;

public abstract class NanoHTTPD {

    public static final String HTTP_OK = "200 OK";
    public static final String HTTP_REDIRECT = "302 Found";
    public static final String HTTP_NOTFOUND = "404 Not Found";
    public static final String HTTP_BADREQUEST = "400 Bad Request";
    public static final String HTTP_INTERNALERROR = "500 Internal Server Error";
    public static final String HTTP_UNAUTHORIZED = "401 Unauthorized";
    public static final String HTTP_FORBIDDEN = "403 Forbidden";

    public static final String MIME_HTML = "text/html";
    public static final String MIME_PLAINTEXT = "text/plain";
    public static final String MIME_DEFAULT_BINARY = "application/octet-stream";

    private final String hostname;
    private final int port;
    private ServerSocket serverSocket;
    private Thread serverThread;

    public NanoHTTPD(int port) {
        this(null, port);
    }

    public NanoHTTPD(String hostname, int port) {
        this.hostname = hostname;
        this.port = port;
        this.serverSocket = null;
        this.serverThread = null;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        serverThread = new Thread(new Runnable() {
				@Override
				public void run() {
					doLoop();
				}
			});
        serverThread.start();
    }

    public void stop() {
        try {
            serverSocket.close();
        } catch (Exception e) {
        }
    }

    private void doLoop() {
        while (!Thread.interrupted()) {
            try {
                Socket finalAccept = serverSocket.accept();
                new Thread(new Runnable() {
						@Override
						public void run() {
							handle(finalAccept);
						}
					}).start();
            } catch (IOException e) {
                break;
            }
        }
    }

    private void handle(Socket acceptSocket) {
        try {
            acceptSocket.setSoTimeout(5000);
            InputStream is = acceptSocket.getInputStream();
            OutputStream os = acceptSocket.getOutputStream();

            Vector<String> request = new Vector<>();
            BufferedReader in = new BufferedReader(new InputStreamReader(is));
            String line;
            while ((line = in.readLine()) != null && !line.isEmpty()) {
                request.add(line);
            }

            if (request.isEmpty()) {
                sendError(os, HTTP_BADREQUEST, MIME_PLAINTEXT, "Bad request");
                return;
            }

            StringTokenizer st = new StringTokenizer(request.get(0));
            String method = st.nextToken();
            String uri = st.nextToken();

            Map<String, String> parms = new HashMap<>();
            int qmi = uri.indexOf('?');
            if (qmi >= 0) {
                decodeParms(uri.substring(qmi + 1), parms);
                uri = uri.substring(0, qmi);
            }

            Map<String, String> header = new HashMap<>();
            for (int i = 1; i < request.size(); i++) {
                int colon = request.get(i).indexOf(":");
                if (colon > 0) {
                    header.put(
                        request.get(i).substring(0, colon).trim().toLowerCase(Locale.ENGLISH),
                        request.get(i).substring(colon + 1).trim()
                    );
                }
            }

            Response r = serve(uri, method, header, parms);
            sendResponse(os, r);
        } catch (Exception e) {
            try {
                sendError(acceptSocket.getOutputStream(), HTTP_INTERNALERROR, MIME_PLAINTEXT, "SERVER INTERNAL ERROR: " + e.getMessage());
            } catch (Exception ex) {
            }
        } finally {
            try {
                acceptSocket.close();
            } catch (Exception e) {
            }
        }
    }

    private void sendResponse(OutputStream os, Response r) throws IOException {
        if (r == null) {
            sendError(os, HTTP_NOTFOUND, MIME_PLAINTEXT, "Not found");
            return;
        }

        PrintWriter pw = new PrintWriter(os);
        pw.print("HTTP/1.1 " + r.status + "\r\n");
        pw.print("Content-Type: " + r.mimeType + "\r\n");
        if (r.data != null) {
            pw.print("Content-Length: " + r.data.length + "\r\n");
        }
        pw.print("Connection: close\r\n");
        pw.print("\r\n");
        pw.flush();

        if (r.data != null) {
            os.write(r.data);
            os.flush();
        }
    }

    private void sendError(OutputStream os, String status, String mime, String msg) throws IOException {
        sendResponse(os, new Response(status, mime, msg.getBytes()));
    }

    private void decodeParms(String query, Map<String, String> parms) {
        StringTokenizer st = new StringTokenizer(query, "&");
        while (st.hasMoreTokens()) {
            String e = st.nextToken();
            int sep = e.indexOf('=');
            String key = sep >= 0 ? e.substring(0, sep) : e;
            String val = sep >= 0 ? e.substring(sep + 1) : "";
            try {
                key = URLDecoder.decode(key, "UTF-8");
                val = URLDecoder.decode(val, "UTF-8");
                parms.put(key, val);
            } catch (Exception ex) {
            }
        }
    }

    public abstract Response serve(String uri, String method, Map<String, String> header, Map<String, String> parms);

    public static class Response {
        String status;
        String mimeType;
        byte[] data;

        public Response(String status, String mimeType, byte[] data) {
            this.status = status;
            this.mimeType = mimeType;
            this.data = data;
        }

        public Response(String status, String mimeType, String txt) {
            this.status = status;
            this.mimeType = mimeType;
            try {
                this.data = txt.getBytes("UTF-8");
            } catch (Exception e) {
                this.data = txt.getBytes();
            }
        }
    }
}

