package yysj.ooook.cn;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.google.gson.Gson;

import io.flutter.embedding.engine.plugins.FlutterPlugin;
import io.flutter.plugin.common.MethodCall;
import io.flutter.plugin.common.MethodChannel;

import java.util.HashMap;
import java.util.Map;

/**
 * 影音视界兼容插件：实现 novel 1.0.207 新增的 fqapp/reader-characters 通道。
 *
 * <p>原版插件类位于新版 AOT 对应的编译产物中，融合工程使用的是旧版插件 jar，
 * 因此这里用相同的通道协议补上 loadMarks / saveMarks，避免阅读配置加载抛异常
 * 而回退到默认字号与背景。
 */
public final class YysjReaderCharactersPlugin implements FlutterPlugin, MethodChannel.MethodCallHandler {
    private static final String CHANNEL = "fqapp/reader-characters";
    private static final String PREFS = "yysj_novel_compat";
    private static final String KEY_READER_MARKS = "reader_character_marks";

    private Context context;
    private MethodChannel channel;

    @Override
    public void onAttachedToEngine(@NonNull FlutterPluginBinding binding) {
        context = binding.getApplicationContext();
        channel = new MethodChannel(binding.getBinaryMessenger(), CHANNEL);
        channel.setMethodCallHandler(this);
    }

    @Override
    public void onMethodCall(@NonNull MethodCall call, @NonNull MethodChannel.Result result) {
        switch (call.method) {
            case "loadMarks": {
                String raw = prefs().getString(KEY_READER_MARKS, "{}");
                try {
                    Object parsed = new Gson().fromJson(raw, Object.class);
                    if (parsed instanceof Map) {
                        result.success(parsed);
                    } else {
                        result.success(new HashMap<String, Object>());
                    }
                } catch (Throwable ignored) {
                    result.success(new HashMap<String, Object>());
                }
                break;
            }
            case "saveMarks": {
                try {
                    String json = new Gson().toJson(call.arguments);
                    prefs().edit().putString(KEY_READER_MARKS, json).commit();
                    result.success(null);
                } catch (Throwable t) {
                    result.error("SAVE_FAILED", String.valueOf(t), null);
                }
                break;
            }
            default:
                result.notImplemented();
                break;
        }
    }

    @Override
    public void onDetachedFromEngine(@NonNull FlutterPluginBinding binding) {
        if (channel != null) {
            channel.setMethodCallHandler(null);
            channel = null;
        }
        context = null;
    }

    private SharedPreferences prefs() {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
