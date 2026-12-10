package LLD_CaseStudies.BookMyShowNew.models;

import lombok.Value;

import java.util.List;

/**
 * In simple words: a city and the cinema halls in it. The user picks a city first.
 */
@Value
public class City {
    String cityId;
    String name;
    List<Theatre> theatres;
}
