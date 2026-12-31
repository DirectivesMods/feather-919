package net.minecraft.util;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.ListeningExecutorService;
import com.google.common.util.concurrent.MoreExecutors;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.ServerSocket;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.server.MinecraftServer;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class HttpUtil {
    public static final ListeningExecutorService DOWNLOAD_THREAD_FACTORY = MoreExecutors.listeningDecorator(
        Executors.newCachedThreadPool(new ThreadFactoryBuilder().setDaemon(true).setNameFormat("Downloader %d").build())
    );
    private static final AtomicInteger downloadThreadCounter = new AtomicInteger(0);
    private static final Logger LOGGER = LogManager.getLogger();

    public static String buildString(Map<String, Object> data) {
        StringBuilder stringBuilder = new StringBuilder();

        for (Entry<String, Object> entry : data.entrySet()) {
            if (stringBuilder.length() > 0) {
                stringBuilder.append('&');
            }

            try {
                stringBuilder.append(URLEncoder.encode(entry.getKey(), "UTF-8"));
            } catch (UnsupportedEncodingException unsupportedEncodingException) {
                unsupportedEncodingException.printStackTrace();
            }

            if (entry.getValue() != null) {
                stringBuilder.append('=');

                try {
                    stringBuilder.append(URLEncoder.encode(entry.getValue().toString(), "UTF-8"));
                } catch (UnsupportedEncodingException unsupportedEncodingException2) {
                    unsupportedEncodingException2.printStackTrace();
                }
            }
        }

        return stringBuilder.toString();
    }

    public static String post(URL url, Map<String, Object> data, boolean silent) {
        return post(url, buildString(data), silent);
    }

    private static String post(URL url, String data, boolean silent) {
        try {
            Proxy proxy = MinecraftServer.getInstance() == null ? null : MinecraftServer.getInstance().getProxy();
            if (proxy == null) {
                proxy = Proxy.NO_PROXY;
            }

            HttpURLConnection httpURLConnection = (HttpURLConnection)url.openConnection(proxy);
            httpURLConnection.setRequestMethod("POST");
            httpURLConnection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            httpURLConnection.setRequestProperty("Content-Length", "" + data.getBytes().length);
            httpURLConnection.setRequestProperty("Content-Language", "en-US");
            httpURLConnection.setUseCaches(false);
            httpURLConnection.setDoInput(true);
            httpURLConnection.setDoOutput(true);
            DataOutputStream dataOutputStream = new DataOutputStream(httpURLConnection.getOutputStream());
            dataOutputStream.writeBytes(data);
            dataOutputStream.flush();
            dataOutputStream.close();
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(httpURLConnection.getInputStream()));
            StringBuffer stringBuffer = new StringBuffer();

            String string;
            while ((string = bufferedReader.readLine()) != null) {
                stringBuffer.append(string);
                stringBuffer.append('\r');
            }

            bufferedReader.close();
            return stringBuffer.toString();
        } catch (Exception exception) {
            if (!silent) {
                LOGGER.error("Could not post to " + url, exception);
            }

            return "";
        }
    }

    public static ListenableFuture<Object> downloadServerResourcePack(
        File file, String url, Map<String, String> data, int maxFileSize, ProgressListener listener, Proxy proxy
    ) {
        return (ListenableFuture<Object>)DOWNLOAD_THREAD_FACTORY.submit(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection httpURLConnection = null;
                InputStream inputStream = null;
                OutputStream outputStream = null;
                if (listener != null) {
                    listener.updateTitle("Downloading Resource Pack");
                    listener.progressStage("Making Request...");
                }

                try {
                    byte[] bs = new byte[4096];
                    URL uRL = new URL(url);
                    httpURLConnection = (HttpURLConnection)uRL.openConnection(proxy);
                    float f = 0.0F;
                    float g = data.entrySet().size();

                    for (Entry<String, String> entry : data.entrySet()) {
                        httpURLConnection.setRequestProperty(entry.getKey(), entry.getValue());
                        if (listener != null) {
                            listener.progressStagePercentage((int)(++f / g * 100.0F));
                        }
                    }

                    inputStream = httpURLConnection.getInputStream();
                    g = httpURLConnection.getContentLength();
                    int i = httpURLConnection.getContentLength();
                    if (listener != null) {
                        listener.progressStage(String.format("Downloading file (%.2f MB)...", g / 1000.0F / 1000.0F));
                    }

                    if (file.exists()) {
                        long l = file.length();
                        if (l == i) {
                            if (listener != null) {
                                listener.setDone();
                            }

                            return;
                        }

                        HttpUtil.LOGGER.warn("Deleting " + file + " as it does not match what we currently have (" + i + " vs our " + l + ").");
                        FileUtils.deleteQuietly(file);
                    } else if (file.getParentFile() != null) {
                        file.getParentFile().mkdirs();
                    }

                    outputStream = new DataOutputStream(new FileOutputStream(file));
                    if (maxFileSize > 0 && g > maxFileSize) {
                        if (listener != null) {
                            listener.setDone();
                        }

                        throw new IOException("Filesize is bigger than maximum allowed (file is " + f + ", limit is " + maxFileSize + ")");
                    }

                    int j = 0;

                    while (true) {
                        if ((j = inputStream.read(bs)) < 0) {
                            if (listener != null) {
                                listener.setDone();
                            }

                            return;
                        }

                        f += j;
                        if (listener != null) {
                            listener.progressStagePercentage((int)(f / g * 100.0F));
                        }

                        if (maxFileSize > 0 && f > maxFileSize) {
                            if (listener != null) {
                                listener.setDone();
                            }

                            throw new IOException("Filesize was bigger than maximum allowed (got >= " + f + ", limit was " + maxFileSize + ")");
                        }

                        if (Thread.interrupted()) {
                            HttpUtil.LOGGER.error("INTERRUPTED");
                            if (listener != null) {
                                listener.setDone();
                            }
                            break;
                        }

                        outputStream.write(bs, 0, j);
                    }
                } catch (Throwable throwable) {
                    throwable.printStackTrace();
                    if (httpURLConnection != null) {
                        InputStream inputStream2 = httpURLConnection.getErrorStream();

                        try {
                            HttpUtil.LOGGER.error(IOUtils.toString(inputStream2));
                        } catch (IOException iOException) {
                            iOException.printStackTrace();
                        }
                    }

                    if (listener != null) {
                        listener.setDone();
                    }

                    return;
                } finally {
                    IOUtils.closeQuietly(inputStream);
                    IOUtils.closeQuietly(outputStream);
                }
            }
        });
    }

    public static int getLocalPort() throws IOException {
        ServerSocket serverSocket = null;
        int i = -1;

        try {
            serverSocket = new ServerSocket(0);
            i = serverSocket.getLocalPort();
        } finally {
            try {
                if (serverSocket != null) {
                    serverSocket.close();
                }
            } catch (IOException var8) {
            }
        }

        return i;
    }

    public static String getUrlContents(URL url) throws IOException {
        HttpURLConnection httpURLConnection = (HttpURLConnection)url.openConnection();
        httpURLConnection.setRequestMethod("GET");
        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(httpURLConnection.getInputStream()));
        StringBuilder stringBuilder = new StringBuilder();

        String string;
        while ((string = bufferedReader.readLine()) != null) {
            stringBuilder.append(string);
            stringBuilder.append('\r');
        }

        bufferedReader.close();
        return stringBuilder.toString();
    }
}
