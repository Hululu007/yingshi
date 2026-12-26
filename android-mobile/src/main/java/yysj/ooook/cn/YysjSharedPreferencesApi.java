package yysj.ooook.cn;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.flutter.plugins.sharedpreferences.SharedPreferencesApi;
import io.flutter.plugins.sharedpreferences.SharedPreferencesListEncoder;
import io.flutter.plugins.sharedpreferences.ListEncoder;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.EmptyCoroutineContext;

/**
 * 影音视界集成层：为 novel Flutter 的 shared_preferences Pigeon 原生互操作提供
 * SharedPreferencesApi 实现并注册到默认实例名。
 *
 * <p>novel 1.0.207 的 Dart AOT 使用 Pigeon 30 的 native interop：Dart 直接通过 JNI 调用
 * SharedPreferencesApiRegistrar.pigeonResolveInstance 取得实例，再调用这里的读写方法。
 * 融合壳的插件 jar 只提供 registrar 壳，没有注册默认实例，因此必须显式注册，否则
 * AppBootstrap 初始化阶段 SharedPreferences.getInstance() 会抛
 * ArgumentError/NoSuchMethodError。
 */
public final class YysjSharedPreferencesApi implements SharedPreferencesApi {
    private static final String PREFS_NAME = "FlutterSharedPreferences";
    private static final String DOUBLE_PREFIX =
            "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBEb3VibGUu";
    private static final String LIST_PREFIX =
            "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIGxpc3Qu";
    private static final String JSON_LIST_PREFIX = LIST_PREFIX + "!";

    private final Context context;
    private final SharedPreferencesListEncoder encoder = new ListEncoder();

    public YysjSharedPreferencesApi(Context context) {
        this.context = context;
    }

    private SharedPreferences prefs() {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private Object decode(Object raw) {
        if (!(raw instanceof String)) return raw;
        String value = (String) raw;
        if (value.startsWith(JSON_LIST_PREFIX)) {
            try {
                return encoder.decode(value.substring(JSON_LIST_PREFIX.length()));
            } catch (Throwable ignored) {
                return value;
            }
        }
        if (value.startsWith(LIST_PREFIX)) {
            try {
                return encoder.decode(value.substring(LIST_PREFIX.length()));
            } catch (Throwable ignored) {
                return value;
            }
        }
        if (value.startsWith(DOUBLE_PREFIX)) {
            try {
                return Double.valueOf(value.substring(DOUBLE_PREFIX.length()));
            } catch (Throwable ignored) {
                return value;
            }
        }
        return value;
    }

    private Map<String, Object> readAll(String prefix, List<String> allowList) {
        Map<String, Object> out = new HashMap<>();
        String filter = prefix == null ? "" : prefix;
        for (Map.Entry<String, ?> entry : prefs().getAll().entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith(filter)) continue;
            if (allowList != null && !allowList.isEmpty() && !allowList.contains(key)) continue;
            out.put(key, decode(entry.getValue()));
        }
        return out;
    }

    @Override
    public Object getAll(String prefix, List<String> allowList,
                         Continuation<? super Map<String, ? extends Object>> continuation) {
        return readAll(prefix, allowList);
    }

    @Override
    public Object setBool(String key, boolean value, Continuation<? super Boolean> continuation) {
        prefs().edit().putBoolean(key, value).commit();
        return Boolean.TRUE;
    }

    @Override
    public Object setString(String key, String value, Continuation<? super Boolean> continuation) {
        prefs().edit().putString(key, value).commit();
        return Boolean.TRUE;
    }

    @Override
    public Object setInt(String key, long value, Continuation<? super Boolean> continuation) {
        prefs().edit().putLong(key, value).commit();
        return Boolean.TRUE;
    }

    @Override
    public Object setDouble(String key, double value, Continuation<? super Boolean> continuation) {
        prefs().edit().putString(key, DOUBLE_PREFIX + value).commit();
        return Boolean.TRUE;
    }

    @Override
    public Object setEncodedStringList(String key, String value,
                                       Continuation<? super Boolean> continuation) {
        prefs().edit().putString(key, value).commit();
        return Boolean.TRUE;
    }

    @Override
    public Object setDeprecatedStringList(String key, List<String> value,
                                          Continuation<? super Boolean> continuation) {
        List<String> items = value == null ? new ArrayList<String>() : value;
        prefs().edit().putString(key, JSON_LIST_PREFIX + encoder.encode(items)).commit();
        return Boolean.TRUE;
    }

    @Override
    public Object remove(String key, Continuation<? super Boolean> continuation) {
        prefs().edit().remove(key).commit();
        return Boolean.TRUE;
    }

    @Override
    public Object clear(String prefix, List<String> allowList,
                        Continuation<? super Boolean> continuation) {
        SharedPreferences.Editor editor = prefs().edit();
        String filter = prefix == null ? "" : prefix;
        for (String key : prefs().getAll().keySet()) {
            if (!key.startsWith(filter)) continue;
            if (allowList != null && !allowList.isEmpty() && !allowList.contains(key)) continue;
            editor.remove(key);
        }
        editor.commit();
        return Boolean.TRUE;
    }

    /** Continuation 构造器占位，防止 R8 裁剪 Kotlin 互操作签名。 */
    @SuppressWarnings("unused")
    private static Continuation<Object> noopContinuation() {
        return new Continuation<Object>() {
            @Override
            public kotlin.coroutines.CoroutineContext getContext() {
                return EmptyCoroutineContext.INSTANCE;
            }

            @Override
            public void resumeWith(Object result) {
                // no-op
            }
        };
    }
}
