package infrastructure.drivenadapters.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.StringReader;
import java.util.List;

import domain.model.exceptions.TechnicalErrorMessage;
import domain.model.exceptions.TechnicalException;
import domain.model.game.GameMap;
import domain.model.game.Placement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ContentParserTest {

    @Test
    void readsOneThingPerLineSkippingCommentsAndEmptyLines() {
        String text = """
                # The start of the world
                NPC     OLD_MAN      21 21

                monster green_slime  23 36
                """;

        List<Placement> placements = ContentParser.parse(new StringReader(text), "test");

        assertEquals(List.of(new Placement(Placement.Kind.NPC, "OLD_MAN", 21, 21),
                new Placement(Placement.Kind.MONSTER, "GREEN_SLIME", 23, 36)), placements);
    }

    @ParameterizedTest
    @ValueSource(strings = { "NPC OLD_MAN 21", "DRAGON RED 1 1", "NPC OLD_MAN a 1", "NPC OLD_MAN -1 4" })
    void aBadlyWrittenLineSaysWhereItIs(String line) {
        StringReader reader = new StringReader("# ok\n" + line);

        TechnicalException error = assertThrows(TechnicalException.class, () -> ContentParser.parse(reader, "world"));

        assertEquals(TechnicalErrorMessage.MAP_INVALID, error.error());
    }

    @Test
    void theGameMapsHaveTheirContent() {
        ResourceMapLoader maps = new ResourceMapLoader();

        List<Placement> world = maps.placements(GameMap.WORLD);

        assertEquals(18, world.stream().filter(p -> p.name().equals("GREEN_SLIME")).count());
        assertEquals(10, world.stream().filter(p -> p.kind() == Placement.Kind.TILE).count());
        assertEquals(List.of(new Placement(Placement.Kind.NPC, "MERCHANT", 12, 7)), maps.placements(GameMap.INTERIOR));
    }
}
