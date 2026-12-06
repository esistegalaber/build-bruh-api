package com.egalaber.buildbruh.core.service;

import java.util.LinkedHashMap;
import java.util.Map;

/** The deep merge of JSON {@code data} sent to merge-data into the data of a build. */
final class DataMerge {
    private DataMerge() {}

    /**
     * Merges {@code patch} into {@code base}: keys of the patch overwrite, nested objects merge, other keys stay.
     * A {@code null} is stored as {@code null}; an array or a value of another type replaces what was there.
     *
     * @param base the data there is, may be null
     * @param patch the data to merge in, may be null
     * @return the merged data
     */
    static Map<String, Object> merge(Map<String, Object> base, Map<String, Object> patch) {
        Map<String, Object> merged = copyOf(base);
        if (patch != null) {
            patch.forEach((key, value) -> merged.put(key, mergeValue(merged.get(key), value)));
        }
        return merged;
    }

    /** Objects merge into objects; anything else (null, an array, another type) replaces what was there. */
    @SuppressWarnings("unchecked")
    private static Object mergeValue(Object existing, Object sent) {
        if (existing instanceof Map<?, ?> existingMap && sent instanceof Map<?, ?> sentMap) {
            return merge((Map<String, Object>) existingMap, (Map<String, Object>) sentMap);
        }
        return sent instanceof Map<?, ?> sentMap ? copyOf((Map<String, Object>) sentMap) : sent;
    }

    /** A copy of the map and its nested objects, so a merge never changes the data it reads. */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> copyOf(Map<String, Object> source) {
        Map<String, Object> copy = new LinkedHashMap<>();
        if (source != null) {
            source.forEach((key, value) ->
                    copy.put(key, value instanceof Map<?, ?> nested ? copyOf((Map<String, Object>) nested) : value));
        }
        return copy;
    }
}
