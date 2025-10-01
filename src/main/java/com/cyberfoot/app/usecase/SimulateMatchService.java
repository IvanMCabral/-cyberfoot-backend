package com.cyberfoot.app.usecase;

import com.cyberfoot.domain.model.Fixture;
import com.cyberfoot.domain.model.Club;
import com.cyberfoot.domain.model.MatchEvent;
import com.cyberfoot.domain.ports.FixtureRepository;
import com.cyberfoot.domain.ports.ClubRepository;
import com.cyberfoot.domain.ports.SimulateMatchUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Random;
@Service
public class SimulateMatchService implements SimulateMatchUseCase {
    private final FixtureRepository fixtureRepo;
    private final ClubRepository clubRepo;
    private final Random random;

    public SimulateMatchService(FixtureRepository fixtureRepo, ClubRepository clubRepo,
                               @Value("${engine.seed:42}") long seed) {
        this.fixtureRepo = fixtureRepo;
        this.clubRepo = clubRepo;
        this.random = new Random(seed);
    }

    @Override
    public Flux<MatchEvent> simulate(String fixtureId, java.util.List<Integer> homeRatings, java.util.List<Integer> awayRatings) {
        return fixtureRepo.findById(fixtureId)
            .switchIfEmpty(Mono.error(new RuntimeException("Fixture not found")))
            .flatMapMany(fixture -> {
                Fixture liveFixture = new Fixture(
                    fixture.id(), fixture.homeClubId(), fixture.awayClubId(), fixture.scheduledAt(),
                    "LIVE", fixture.goalsHome(), fixture.goalsAway(), fixture.seasonId(), fixture.matchday()
                );
                return fixtureRepo.save(liveFixture)
                    .thenMany(this.simulateMatch(liveFixture, homeRatings, awayRatings));
            });
    }

    private Flux<MatchEvent> simulateMatch(Fixture fixture, java.util.List<Integer> homeRatings, java.util.List<Integer> awayRatings) {
        double H = homeRatings != null && !homeRatings.isEmpty() ? homeRatings.stream().mapToInt(Integer::intValue).average().orElse(70) : 70;
        double A = awayRatings != null && !awayRatings.isEmpty() ? awayRatings.stream().mapToInt(Integer::intValue).average().orElse(70) : 70;
        double exp = 2.0;
        double multiplier = 0.06;
        final double pHome = (Math.pow(H, exp) / (Math.pow(H, exp) + Math.pow(A, exp))) * multiplier;
        final double pAway = (Math.pow(A, exp) / (Math.pow(H, exp) + Math.pow(A, exp))) * multiplier;
        class State {
            int goalsHome = 0;
            int goalsAway = 0;
            int seq = 0;
        }
        State state = new State();
        Flux<MatchEvent> ticks = Flux.range(1, 90)
            .delayElements(Duration.ofMillis(55)) // ~5s total
            .map(minute -> {
                double r = random.nextDouble();
                String type = "TICK";
                String msg = "Minuto " + minute;
                if (r < pHome) {
                    state.goalsHome++;
                    type = "GOAL";
                    msg = "Gol local! " + state.goalsHome + "-" + state.goalsAway;
                } else if (r < pHome + pAway) {
                    state.goalsAway++;
                    type = "GOAL";
                    msg = "Gol visitante! " + state.goalsHome + "-" + state.goalsAway;
                }
                return new MatchEvent(++state.seq, minute, type, state.goalsHome, state.goalsAway, msg);
            });
        return ticks.concatWith(
            Mono.defer(() -> {
                // Persistir resultado final y status FT
                Fixture ftFixture = new Fixture(
                    fixture.id(), fixture.homeClubId(), fixture.awayClubId(), fixture.scheduledAt(),
                    "FT", state.goalsHome, state.goalsAway, fixture.seasonId(), fixture.matchday()
                );
                return fixtureRepo.save(ftFixture)
                    .thenReturn(new MatchEvent(++state.seq, 90, "END", state.goalsHome, state.goalsAway, "Finalizado"));
            })
        );
    }
    // TODO[M1.1]: Lesiones, tarjetas, táctica, fitness
}
