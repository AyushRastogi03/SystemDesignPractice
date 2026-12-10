package LLD_CaseStudies.BookMyShowNew.Service;

import LLD_CaseStudies.BookMyShowNew.Enums.SeatCategory;
import LLD_CaseStudies.BookMyShowNew.models.City;
import LLD_CaseStudies.BookMyShowNew.models.Movie;
import LLD_CaseStudies.BookMyShowNew.models.Screen;
import LLD_CaseStudies.BookMyShowNew.models.Show;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * In simple words: the listings board: which movies run where and when.
 * Browsing is the read heavy side, kept apart from booking.
 */
public class CatalogService {
    private final Map<String, City> cities = new ConcurrentHashMap<>();
    private final Map<String, List<Show>> showsByScreen = new ConcurrentHashMap<>();

    /**
     * What: adds a city (with its theatres and screens) to the system.
     * Why:  users search by city, so it must be registered first.
     */
    public void addCity(City city) {
        cities.put(city.getCityId(), city);
    }

    /**
     * What: puts a new show on a screen.
     * Why:  one hall cannot play two films at once, so overlapping times are rejected.
     * compute() makes "check for overlap, then add" atomic per screen: two admins
     * cannot both pass the check at the same moment.
     * "existing" is the list of shows already on that screen, or null if none.
     */
    public Show scheduleShow(Movie movie, Screen screen, LocalDateTime startTime,
                             Map<SeatCategory, BigDecimal> prices) {
        Show show = new Show(UUID.randomUUID().toString(), movie, screen, startTime, prices);
        showsByScreen.compute(screen.getScreenId(), (screenId, existing) -> {
            List<Show> shows = existing == null ? new ArrayList<>() : new ArrayList<>(existing);
            // Two shows clash if each one starts before the other ends.
            boolean overlaps = shows.stream().anyMatch(other ->
                    show.getStartTime().isBefore(other.getEndTime())
                            && other.getStartTime().isBefore(show.getEndTime()));
            if (overlaps) {
                throw new IllegalStateException("Screen already has a show at that time");
            }
            shows.add(show);
            return shows;
        });
        return show;
    }

    /**
     * What: the movies currently scheduled in a city, each listed once.
     * Why:  the first screen the user sees after choosing a city.
     */
    public List<Movie> moviesIn(String cityId) {
        return showsIn(cityId).map(Show::getMovie).distinct().collect(Collectors.toList());
    }

    /**
     * What: all show timings of one movie in a city, earliest first.
     * Why:  the user picks a time after picking the movie.
     */
    public List<Show> showsFor(String cityId, String movieId) {
        return showsIn(cityId)
                .filter(show -> show.getMovie().getMovieId().equals(movieId))
                .sorted(Comparator.comparing(Show::getStartTime))
                .collect(Collectors.toList());
    }

    /**
     * What: walks city -> theatres -> screens -> shows.
     * Why:  both search methods above need this, so it is written once.
     */
    private Stream<Show> showsIn(String cityId) {
        City city = cities.get(cityId);
        if (city == null) {
            return Stream.empty();
        }
        return city.getTheatres().stream()
                .flatMap(theatre -> theatre.getScreens().stream())
                .flatMap(screen -> showsByScreen.getOrDefault(screen.getScreenId(), List.of()).stream());
    }
}
