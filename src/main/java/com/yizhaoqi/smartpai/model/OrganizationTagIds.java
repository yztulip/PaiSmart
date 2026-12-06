package com.yizhaoqi.smartpai.model;

import java.util.ArrayList;
import java.util.List;

public final class OrganizationTagIds {
    public static final String DEFAULT = "DEFAULT";
    public static final String LEGACY_DEFAULT = "default";

    private OrganizationTagIds() {
    }

    public static String canonical(String tagId) {
        return LEGACY_DEFAULT.equals(tagId) ? DEFAULT : tagId;
    }

    /** Include both stored values only when the caller already has the default organization. */
    public static List<String> forResourceLookup(List<String> tags) {
        if (tags == null || (!tags.contains(DEFAULT) && !tags.contains(LEGACY_DEFAULT))) {
            return tags == null ? List.of() : tags;
        }
        List<String> aliases = new ArrayList<>(tags);
        if (!aliases.contains(DEFAULT)) {
            aliases.add(DEFAULT);
        }
        if (!aliases.contains(LEGACY_DEFAULT)) {
            aliases.add(LEGACY_DEFAULT);
        }
        return aliases;
    }
}
