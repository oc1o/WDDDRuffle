package wode.daodun.ruffle;

import android.app.Activity;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.*;


public class MainActivity extends Activity {

    private MyHttpServer server;
    private WebView webView;
    private ValueCallback<Uri[]> uploadMessage;
    private static final int REQUEST_SELECT_FILE = 100;
    private static final int REQUEST_STORAGE = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {	
        super.onCreate(savedInstanceState);	
        setContentView(R.layout.main);

        // 申请存储权限（必须，否则不能选文件）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQUEST_STORAGE);
            }
        }

        webView = findViewById(R.id.webview);
        WebSettings ws = webView.getSettings();

        // 核心：开启JS、文件访问、DOM存储
        ws.setJavaScriptEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setDomStorageEnabled(true);
        ws.setAllowUniversalAccessFromFileURLs(true);

        // 不跳外部浏览器
        webView.setWebViewClient(new WebViewClient());

        // 关键：支持文件选择
        webView.setWebChromeClient(new WebChromeClient() {
				// 选择文件回调
				@Override
				public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback, FileChooserParams fileChooserParams) {
					uploadMessage = filePathCallback;
					Intent intent = fileChooserParams.createIntent();
					try {
						startActivityForResult(intent, REQUEST_SELECT_FILE);
					} catch (Exception e) {
						uploadMessage = null;
						return false;
					}
					return true;
				}
			});

        // 启动服务器
        try {
            server = new MyHttpServer(this, 8080);
            server.start();
        } catch (Exception e) {}

        // 加载页面
        webView.loadUrl("http://127.0.0.1:8080/index.html");
    }

    // 接收文件选择结果
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_SELECT_FILE) {
            if (uploadMessage == null) return;
            Uri[] result = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            uploadMessage.onReceiveValue(result);
            uploadMessage = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (server != null) server.stop();
    }
}

