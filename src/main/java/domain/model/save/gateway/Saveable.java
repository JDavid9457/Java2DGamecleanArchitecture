package domain.model.save.gateway;

import domain.model.save.SaveSection;

/**
 * A part of the game that keeps its own data in saved games (the player,
 * the world...). Each part writes and reads only its own section, so adding
 * a mechanic means adding a Saveable, without touching the save code, and
 * adding a value means one line in writeTo and one in readFrom.
 */
public interface Saveable {

    /**
     * @return the name of this part's section in the save, never changed
     *         once games are saved with it; unique among the parts
     */
    String key();

    /**
     * Writes this part's current state.
     *
     * @param out where to write, empty, not null
     */
    void writeTo(SaveSection out);

    /**
     * Puts this part back in the saved state. Values missing from the
     * section (a save from an older version) must get a sensible default.
     *
     * @param in this part's saved section; empty if the save has none. Not null
     */
    void readFrom(SaveSection in);
}
