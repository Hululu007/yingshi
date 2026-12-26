package yysj.ooook.cn;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
/* loaded from: classes3.dex */
public final class ParseSources {
    public static final String GENERIC_NAME = "解析";
    public static final int MAX_PARSES = 100;
    static final int MAX_SUBSCRIPTIONS = 60;
    static final int MAX_SUBSCRIPTION_CHARS = 8388608;
    private static final Object SUB_CACHE = new Object();
    private static List<Cms.Parse> subCache = Collections.emptyList();
    private static String subCacheKey = "";

    private ParseSources() {
    }

    /* loaded from: classes3.dex */
    public static final class Collected {
        public final List<Cms.Parse> parses;
        public final Set<String> userIdentities;

        Collected(List<Cms.Parse> list, Set<String> set) {
            this.parses = list;
            this.userIdentities = set;
        }

        public boolean isUserAdded(Cms.Parse parse) {
            if (parse == null) {
                return false;
            }
            return this.userIdentities.contains(ParseSources.identityOf(parse));
        }
    }

    public static Collected collect(List<Cms.Parse> list, File file, String str, String str2) {
        return collect(list, file, str, ExternalParserResolver.parseRemovedParsesJson(str2));
    }

    public static Collected collect(List<Cms.Parse> list, File file, String str, Set<String> set) {
        if (set == null) {
            set = Collections.emptySet();
        }
        ArrayList arrayList = new ArrayList();
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        LinkedHashSet linkedHashSet2 = new LinkedHashSet();
        append(arrayList, linkedHashSet, set, list, null);
        append(arrayList, linkedHashSet, set, subscriptionParses(file), null);
        append(arrayList, linkedHashSet, set, ExternalParserResolver.parseUserParses(str), linkedHashSet2);
        return new Collected(arrayList, linkedHashSet2);
    }

    public static List<Cms.Parse> aggregate(List<Cms.Parse> list, File file, String str, String str2) {
        return collect(list, file, str, str2).parses;
    }

    public static List<Cms.Parse> subscriptionParses(File file) {
        if (file == null) {
            return Collections.emptyList();
        }
        try {
            ConfigLibrary configLibrary = new ConfigLibrary(file);
            List<ConfigLibrary.Entry> entries = configLibrary.entries();
            if (entries == null || entries.isEmpty()) {
                synchronized (SUB_CACHE) {
                    subCacheKey = "";
                    subCache = Collections.emptyList();
                }
                return Collections.emptyList();
            }
            StringBuilder sb = new StringBuilder(file.getAbsolutePath());
            for (ConfigLibrary.Entry entry : entries) {
                if (entry != null) {
                    sb.append('|');
                    sb.append(entry.id);
                    sb.append(':');
                    sb.append(entry.updated);
                    sb.append(':');
                    sb.append(entry.digest);
                }
            }
            String sb2 = sb.toString();
            synchronized (SUB_CACHE) {
                if (sb2.equals(subCacheKey)) {
                    return subCache;
                }
                ArrayList arrayList = new ArrayList();
                int i = 0;
                long j = 0;
                for (ConfigLibrary.Entry entry2 : entries) {
                    if (entry2 != null) {
                        if (i >= 60) {
                            break;
                        }
                        i++;
                        try {
                            String raw = configLibrary.raw(entry2);
                            if (raw != null && !raw.trim().isEmpty()) {
                                j += raw.length();
                                if (j > 8388608 && !arrayList.isEmpty()) {
                                    break;
                                }
                                Cms.Config parseConfig = Cms.parseConfig(raw, entry2.origin == null ? "" : entry2.origin);
                                if (parseConfig != null && parseConfig.parses != null && !parseConfig.parses.isEmpty()) {
                                    arrayList.addAll(parseConfig.parses);
                                }
                            }
                        } catch (Throwable unused) {
                            continue;
                        }
                    }
                }
                List<Cms.Parse> unmodifiableList = Collections.unmodifiableList(arrayList);
                synchronized (SUB_CACHE) {
                    subCacheKey = sb2;
                    subCache = unmodifiableList;
                }
                return unmodifiableList;
            }
        } catch (Throwable unused2) {
            return Collections.emptyList();
        }
    }

    public static String nameOf(Cms.Parse parse) {
        if (parse == null) {
            return GENERIC_NAME;
        }
        String trim = parse.name == null ? "" : parse.name.trim();
        return trim.isEmpty() ? GENERIC_NAME : trim;
    }

    public static String identityOf(Cms.Parse parse) {
        if (parse == null) {
            return "\n";
        }
        String trim = parse.url == null ? "" : parse.url.trim();
        return nameOf(parse) + "\n" + trim;
    }

    private static void append(List<Cms.Parse> list, Set<String> set, Set<String> set2, List<Cms.Parse> list2, Set<String> set3) {
        if (list2 == null) {
            return;
        }
        for (Cms.Parse parse : list2) {
            if (list.size() >= 100) {
                return;
            }
            if (parse != null) {
                String trim = parse.url == null ? "" : parse.url.trim();
                if (!trim.isEmpty() && Cms.isHttp(trim)) {
                    String identityOf = identityOf(parse);
                    if (!set2.contains(identityOf) && set.add(trim)) {
                        list.add(parse);
                        if (set3 != null) {
                            set3.add(identityOf);
                        }
                    }
                }
            }
        }
    }
}
