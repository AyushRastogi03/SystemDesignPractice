package LLD_CaseStudies.BookMyShowNew.models;

import lombok.Value;

import java.util.List;

/**
 * In simple words: one cinema building, e.g. "PVR Forum". It contains screens.
 * Composition: a Screen does not exist without its Theatre.
 */
@Value
public class Theatre {
    String theatreId;
    String name;
    List<Screen> screens;
}
