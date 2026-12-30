package infrastructure.drivenadapters.render;

import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import domain.model.game.GameMap;
import domain.model.geometry.Direction;
import domain.model.time.Daylight;
import domain.usecase.view.gateway.WorldView;

/**
 * The light of the time of day over the world map: a colored veil that is
 * clear by day, orange in the evening and dark blue at night, with a circle
 * of light around the player only if they carry a flashlight: then a big
 * circle reaches ahead, the way they face. Without one the night is dark. Inside houses there is no
 * veil.
 */
public class LightingRenderer {

    private static final int OPAQUE = 255;
    // The mine is as dark by day as by night; the houses have their lights on
    private static final Daylight UNDERGROUND = new Daylight(0.8f, 0x08060A);
    // The emergency lights still work: gloomy, but not dark
    private static final Daylight EMERGENCY_LIGHTS = new Daylight(0.32f, 0x1A0A12);
    private static final Daylight INDOORS = new Daylight(0f, 0);
    // The flashlight's circle: its radius in tiles, and how far ahead of the player it reaches
    private static final float FLASHLIGHT_RADIUS_TILES = 7f;
    private static final float FLASHLIGHT_AHEAD_TILES = 1.5f;
    // Inside this part of the radius the light is full, then it fades
    private static final float FULL_LIGHT = 0.35f;
    // At the middle of the circle a little of the night is still seen
    private static final float FLASHLIGHT_KEEPS_DARK = 0.05f;

    private static final int SHADES = 256;
    private static final double HALF_PIXEL = 0.5;

    private final WorldView game;
    // How far from the light each pixel is, from 0 (full light) to 255 (none); it only depends on where the player looks
    private final Map<Direction, byte[]> fades = new EnumMap<>(Direction.class);

    /** @throws NullPointerException if game is null */
    public LightingRenderer(WorldView game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /**
     * Darkens what was drawn before with the veil of the current time.
     *
     * @param picture the world, as big as the screen and of TYPE_INT_RGB, not null
     */
    public void draw(BufferedImage picture) {
        Daylight daylight = daylightHere();
        if (daylight.darkness() == 0f) {
            return;
        }
        if (daylight.playerLightShows() && game.isFlashlightOn()) {
            byte[] fade = fades.computeIfAbsent(game.player().direction(), this::fadeAhead);
            Veil.cover(picture, daylight.rgb(), fade, alphasOf(daylight));
        } else {
            Veil.cover(picture, daylight.rgb(), Math.round(daylight.darkness() * OPAQUE));
        }
    }

    private Daylight daylightHere() {
        int map = game.world().currentMap();
        if (map == GameMap.GOLD_MINE.ordinal()) {
            return UNDERGROUND;
        }
        if (map == GameMap.LEAK_LAB.ordinal()) {
            return EMERGENCY_LIGHTS;
        }
        return map == GameMap.WORLD.ordinal() ? game.clock().daylight() : INDOORS;
    }

    // From the middle of the light to the whole darkness
    private static int[] alphasOf(Daylight daylight) {
        int[] alphas = new int[SHADES];
        for (int shade = 0; shade < SHADES; shade++) {
            float dark = FLASHLIGHT_KEEPS_DARK + (1f - FLASHLIGHT_KEEPS_DARK) * shade / OPAQUE;
            alphas[shade] = Math.round(daylight.darkness() * dark * OPAQUE);
        }
        return alphas;
    }

    // The camera keeps the player in the middle of the screen; the light goes ahead of them
    private byte[] fadeAhead(Direction facing) {
        int width = game.dimensions().screenWidth();
        int tile = game.dimensions().tileSize();
        float ahead = FLASHLIGHT_AHEAD_TILES * tile;
        float centerX = game.player().screenX + tile / 2f + facing.dx() * ahead;
        float centerY = game.player().screenY + tile / 2f + facing.dy() * ahead;
        byte[] fade = new byte[width * game.dimensions().screenHeight()];
        for (int i = 0; i < fade.length; i++) {
            double away = Math.hypot(i % width + HALF_PIXEL - centerX, i / width + HALF_PIXEL - centerY)
                    / (FLASHLIGHT_RADIUS_TILES * tile);
            fade[i] = (byte) Math.round(OPAQUE * Math.clamp((away - FULL_LIGHT) / (1 - FULL_LIGHT), 0.0, 1.0));
        }
        return fade;
    }
}
