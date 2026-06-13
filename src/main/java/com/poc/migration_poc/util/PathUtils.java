package com.poc.migration_poc.util;
import org.springframework.util.StringUtils;
public final class PathUtils {
    private PathUtils() {}


    public static String getRelativePath(String key, String prefix) {
        if (!StringUtils.hasText(prefix) || !key.startsWith(prefix)) {
            return key;
        }
        return key.substring(prefix.length());
    }


    public static String extractFileName(String path) {
        if (!StringUtils.hasText(path)) return "";
        int lastSlash = path.lastIndexOf('/');
        return lastSlash >= 0 ? path.substring(lastSlash + 1) : path;
    }


    public static String buildS3Key(String prefix, String relativePath) {
        if (!StringUtils.hasText(prefix)) return relativePath;
        String cleanPrefix = prefix.endsWith("/") ? prefix : prefix + "/";
        String cleanRelative = relativePath.startsWith("/")
                ? relativePath.substring(1) : relativePath;
        return cleanPrefix + cleanRelative;
    }


    public static String extractFolderPath(String key) {
        if (!StringUtils.hasText(key)) return "";
        int lastSlash = key.lastIndexOf('/');
        return lastSlash >= 0 ? key.substring(0, lastSlash) : "";
    }


    public static boolean isFolderKey(String key) {
        return key != null && key.endsWith("/");
    }
}
