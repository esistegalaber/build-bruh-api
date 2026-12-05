package com.egalaber.buildbruh.core.service;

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
        throw new UnsupportedOperationException("not implemented");
    }
}
