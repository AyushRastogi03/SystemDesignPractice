package LLD_CaseStudies.BookMyShowNew.models;

import LLD_CaseStudies.BookMyShowNew.Enums.Genre;
import LLD_CaseStudies.BookMyShowNew.Enums.Language;
import lombok.Value;

import java.time.Duration;

/**
 * In simple words: the film itself. Its duration tells us when a show ends.
 */
@Value
public class Movie {
    String movieId;
    String name;
    Language language;
    Genre genre;
    Duration duration;
}
