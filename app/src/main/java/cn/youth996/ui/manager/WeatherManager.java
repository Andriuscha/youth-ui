package cn.youth996.ui.manager;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

import cn.youth996.ui.R;

/**
 * 桌面天气组件数据管理
 *
 * 数据来源：
 *   1. IP 定位取当前城市：myip.ipip.net（中文地名），失败回退 ipwho.is
 *   2. 天气数据：wttr.in（按城市名查询，免费无需 Key，国内可访问）
 *
 * 结果会缓存到本地，断网时继续显示上次数据。
 */
public class WeatherManager {

    private static final String TAG = "WeatherManager";

    /** 天气信息 */
    public static class WeatherInfo {
        public String city;
        public int temp;
        public int tempMax;
        public int tempMin;
        public int code;
        public String text;
        public int iconRes;
    }

    public interface Callback {
        void onWeather(WeatherInfo info);
    }

    private static final String PREFS_NAME = "weather_prefs";
    private static final String KEY_TIME = "weather_time";
    private static final String KEY_TEMP = "weather_temp";
    private static final String KEY_MAX = "weather_max";
    private static final String KEY_MIN = "weather_min";
    private static final String KEY_CODE = "weather_code";
    private static final String KEY_CITY = "weather_city";
    private static final String KEY_GEO_TIME = "weather_geo_time";

    /** 默认城市（IP 定位失败时使用） */
    private static final String DEFAULT_CITY = "北京";

    /** IP 定位结果缓存有效期 */
    private static final long GEO_TTL = 24 * 60 * 60 * 1000L;

    /** 获取失败后的重试间隔与次数 */
    private static final long RETRY_DELAY_MS = 30 * 1000L;
    private static final int MAX_RETRY = 3;

    private final Context context;
    private final SharedPreferences prefs;
    private final Handler main = new Handler(Looper.getMainLooper());

    /** 是否有网络请求正在进行，避免重复请求 */
    private boolean fetching;
    private int retryCount;

    public WeatherManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * 读取上次缓存的天气
     *
     * @return 无缓存时返回 null
     */
    public WeatherInfo loadCached() {
        if (!prefs.contains(KEY_TEMP)) {
            return null;
        }
        WeatherInfo info = new WeatherInfo();
        info.code = prefs.getInt(KEY_CODE, 113);
        info.city = prefs.getString(KEY_CITY, DEFAULT_CITY);
        info.temp = prefs.getInt(KEY_TEMP, 0);
        info.tempMax = prefs.getInt(KEY_MAX, 0);
        info.tempMin = prefs.getInt(KEY_MIN, 0);
        info.text = weatherText(info.code);
        info.iconRes = weatherIcon(info.code);
        return info;
    }

    /**
     * 数据超过指定时长（或从未获取过）时联网刷新
     *
     * @param maxAgeMillis 缓存有效期
     * @param callback     刷新成功后回调（主线程），可能为 null
     */
    public void fetchIfStale(long maxAgeMillis, Callback callback) {
        WeatherInfo cached = loadCached();
        long age = System.currentTimeMillis() - prefs.getLong(KEY_TIME, 0L);
        if (cached != null && age < maxAgeMillis) {
            if (callback != null) {
                callback.onWeather(cached);
            }
            return;
        }
        fetch(maxAgeMillis, callback);
    }

    private void fetch(long maxAgeMillis, Callback callback) {
        if (fetching) {
            return;
        }
        fetching = true;
        new Thread(() -> {
            WeatherInfo info = fetchFromNetwork();
            fetching = false;
            if (info != null) {
                retryCount = 0;
                saveCache(info);
                if (callback != null) {
                    main.post(() -> callback.onWeather(info));
                }
            } else if (retryCount < MAX_RETRY) {
                // 车机刚启动时网络可能还没准备好，稍后自动重试
                retryCount++;
                Log.w(TAG, "天气获取失败，" + RETRY_DELAY_MS / 1000 + " 秒后第 " + retryCount + " 次重试");
                main.postDelayed(() -> fetch(maxAgeMillis, callback), RETRY_DELAY_MS);
            }
        }).start();
    }

    private void saveCache(WeatherInfo info) {
        prefs.edit()
                .putLong(KEY_TIME, System.currentTimeMillis())
                .putString(KEY_CITY, info.city)
                .putInt(KEY_TEMP, info.temp)
                .putInt(KEY_MAX, info.tempMax)
                .putInt(KEY_MIN, info.tempMin)
                .putInt(KEY_CODE, info.code)
                .apply();
    }

    /** 联网获取天气，失败返回 null（保留旧缓存） */
    private WeatherInfo fetchFromNetwork() {
        String city = resolveCity();
        try {
            String url = "https://wttr.in/" + URLEncoder.encode(city, "UTF-8") + "?format=j1&lang=zh";
            JSONObject json = new JSONObject(httpGet(url));
            JSONObject current = json.getJSONArray("current_condition").getJSONObject(0);
            JSONObject today = json.getJSONArray("weather").getJSONObject(0);

            WeatherInfo info = new WeatherInfo();
            info.city = city;
            info.temp = current.getInt("temp_C");
            info.code = current.getInt("weatherCode");
            info.tempMax = today.getInt("maxtempC");
            info.tempMin = today.getInt("mintempC");
            info.text = weatherText(info.code);
            info.iconRes = weatherIcon(info.code);
            Log.i(TAG, "天气获取成功: " + city + " " + info.text + " " + info.temp + "°");
            return info;
        } catch (Exception e) {
            Log.w(TAG, "请求天气接口失败: " + e.getMessage());
            return null;
        }
    }

    /** 获取当前城市：优先使用 24 小时内的缓存，其次 IP 定位，最后默认城市 */
    private String resolveCity() {
        long geoAge = System.currentTimeMillis() - prefs.getLong(KEY_GEO_TIME, 0L);
        String cachedCity = prefs.getString(KEY_CITY, null);
        if (cachedCity != null && geoAge < GEO_TTL) {
            return cachedCity;
        }

        // 1. ipip.net 返回中文地名（中国 省 市 运营商）
        try {
            String text = httpGet("https://myip.ipip.net");
            String city = parseIpipCity(text);
            if (!city.isEmpty()) {
                return saveCity(city);
            }
        } catch (Exception e) {
            Log.w(TAG, "ipip 定位失败: " + e.getMessage());
        }

        // 2. ipwho.is 返回城市名（英文）
        try {
            JSONObject json = new JSONObject(httpGet("https://ipwho.is/"));
            String city = json.optString("city", "");
            if (city.isEmpty()) {
                city = json.optString("region", "");
            }
            if (!city.isEmpty()) {
                return saveCity(city);
            }
        } catch (Exception e) {
            Log.w(TAG, "ipwho 定位失败: " + e.getMessage());
        }

        return cachedCity != null ? cachedCity : DEFAULT_CITY;
    }

    private String saveCity(String city) {
        prefs.edit()
                .putString(KEY_CITY, city)
                .putLong(KEY_GEO_TIME, System.currentTimeMillis())
                .apply();
        Log.i(TAG, "当前定位城市: " + city);
        return city;
    }

    /**
     * 解析 ipip.net 返回文本，例如：
     * “当前 IP：1.2.3.4  来自于：中国 广东 深圳  电信” → 深圳
     */
    private static String parseIpipCity(String text) {
        if (text == null) {
            return "";
        }
        int index = text.indexOf("来自于：");
        if (index < 0) {
            index = text.indexOf("来自于:");
        }
        if (index < 0) {
            return "";
        }
        String location = text.substring(index + 4).trim();
        String[] parts = location.split("\\s+");
        if (parts.length >= 3) {
            String province = parts[1];
            String city = parts[2];
            // 直辖市省份与城市同名，只显示一次
            return city.equals(province) ? province : city;
        }
        if (parts.length >= 2) {
            return parts[1];
        }
        return parts.length > 0 ? parts[0] : "";
    }

    private static String httpGet(String url) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(12000);
        connection.setRequestProperty("User-Agent", "Mozilla/5.0");
        try {
            if (connection.getResponseCode() != 200) {
                throw new IllegalStateException("HTTP " + connection.getResponseCode());
            }
            try (InputStream in = connection.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int len;
                while ((len = in.read(buffer)) > 0) {
                    out.write(buffer, 0, len);
                }
                return out.toString("UTF-8");
            }
        } finally {
            connection.disconnect();
        }
    }

    /** WWO 天气代码（wttr.in）转中文描述 */
    public static String weatherText(int code) {
        switch (code) {
            case 113: return "晴";
            case 116: return "晴间多云";
            case 119: return "多云";
            case 122: return "阴";
            case 143:
            case 248:
            case 260: return "雾";
            case 149: return "霾";
            case 227:
            case 230: return "暴雪";
            case 200:
            case 386:
            case 389:
            case 392:
            case 395: return "雷阵雨";
            case 179:
            case 323:
            case 326:
            case 368: return "阵雪";
            case 329:
            case 332:
            case 371: return "中雪";
            case 335:
            case 338: return "大雪";
            case 182:
            case 185:
            case 281:
            case 284:
            case 311:
            case 314: return "冻雨";
            case 317:
            case 320:
            case 362:
            case 365: return "雨夹雪";
            case 350:
            case 374:
            case 377: return "冰粒";
            case 176:
            case 263:
            case 266:
            case 293:
            case 296:
            case 353: return "小雨";
            case 299:
            case 302:
            case 356: return "中雨";
            case 305:
            case 308:
            case 359: return "大雨";
            default: return "多云";
        }
    }

    /** WWO 天气代码（wttr.in）转图标 */
    public static int weatherIcon(int code) {
        switch (code) {
            case 113: return R.drawable.ic_weather_sunny;
            case 116: return R.drawable.ic_weather_partly_cloudy;
            case 119:
            case 122:
            case 143:
            case 149:
            case 248:
            case 260: return R.drawable.ic_weather_cloudy;
            case 179:
            case 227:
            case 230:
            case 323:
            case 326:
            case 329:
            case 332:
            case 335:
            case 338:
            case 368:
            case 371: return R.drawable.ic_weather_snow;
            case 176:
            case 182:
            case 185:
            case 200:
            case 263:
            case 266:
            case 281:
            case 284:
            case 293:
            case 296:
            case 299:
            case 302:
            case 305:
            case 308:
            case 311:
            case 314:
            case 317:
            case 320:
            case 350:
            case 353:
            case 356:
            case 359:
            case 362:
            case 365:
            case 374:
            case 377:
            case 386:
            case 389:
            case 392:
            case 395: return R.drawable.ic_weather_rain;
            default: return R.drawable.ic_weather_cloudy;
        }
    }
}
