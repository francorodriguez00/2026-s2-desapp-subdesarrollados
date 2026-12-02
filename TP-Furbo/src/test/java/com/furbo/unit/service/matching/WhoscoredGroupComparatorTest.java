package com.furbo.unit.service.matching;

import com.furbo.model.Player;
import com.furbo.service.matching.MatchContext;
import com.furbo.service.matching.WhoscoredGroupComparator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class WhoscoredGroupComparatorTest {

    @Test
    void compareEntries_sortsByTeamMatchAndMinutes() {
        Player player = new Player();
        player.setId(1L);
        player.setTeam("Barcelona");

        MatchContext ctx = new MatchContext(
                Map.of("lionel messi", List.of(player)),
                null,
                Map.of(1L, player),
                null,
                null,
                null
        );

        Map<String, Object> row1 = Map.of("name", "Lionel Messi", "teamName", "Barcelona", "minsPlayed", 500);
        Map<String, Object> row2 = Map.of("name", "Lionel Messi", "teamName", "OtherTeam", "minsPlayed", 1000);

        Map.Entry<String, List<Map<String, Object>>> e1 = Map.entry("101", List.of(row1));
        Map.Entry<String, List<Map<String, Object>>> e2 = Map.entry("102", List.of(row2));

        int res = WhoscoredGroupComparator.compareEntries(e1, e2, ctx, Map.of("101", 1L, "102", 1L));
        assertTrue(res < 0);
    }

    @Test
    void compareEntries_noTeamMatch_sortsByMinutes() {
        Player player1 = new Player();
        player1.setId(1L);
        player1.setTeam("TeamA");
        Player player2 = new Player();
        player2.setId(2L);
        player2.setTeam("TeamB");

        MatchContext ctx = new MatchContext(
                Map.of("player", List.of(player1, player2)),
                null,
                Map.of(1L, player1, 2L, player2),
                null,
                null,
                null
        );

        Map<String, Object> row1 = Map.of("name", "Player", "teamName", "TeamX", "minsPlayed", 800);
        Map<String, Object> row2 = Map.of("name", "Player", "teamName", "TeamY", "minsPlayed", 200);

        Map.Entry<String, List<Map<String, Object>>> e1 = Map.entry("101", List.of(row1));
        Map.Entry<String, List<Map<String, Object>>> e2 = Map.entry("102", List.of(row2));

        int res = WhoscoredGroupComparator.compareEntries(e1, e2, ctx, Map.of("101", 1L, "102", 2L));
        assertTrue(res < 0);
    }
}
