package com.egalaber.buildbruh.core.service;

import com.egalaber.buildbruh.api.fault.DataTooLargeException;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

/** The size limit of the JSON {@code data} that CI stores on a build, a deployment or a build template. */
final class DataLimit {
    /** The most bytes of serialized JSON one {@code data} may take: 64 KiB. */
    static final int MAX_BYTES = 64 * 1024;

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private DataLimit() {}

    /**
     * Refuses {@code data} whose compact JSON is over {@link #MAX_BYTES}.
     *
     * @param data the data of the item, may be null
     * @param owner what carries the data, for the message, e.g. "build"
     * @throws DataTooLargeException if the data is over the limit
     */
    static void check(Map<String, Object> data, String owner) {
        if (data == null || data.isEmpty()) {
            return;
        }
        if (JSON.writeValueAsBytes(data).length > MAX_BYTES) {
            throw new DataTooLargeException("The data of a " + owner + " may take at most 64 KiB of JSON.");
        }
    }
}
