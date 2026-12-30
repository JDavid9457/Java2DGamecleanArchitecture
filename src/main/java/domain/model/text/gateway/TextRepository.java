package domain.model.text.gateway;

import domain.model.text.Language;
import domain.model.text.Phrasebook;

/** Contract for reading the words of each language. */
public interface TextRepository {

    /**
     * @param language not null
     * @return everything that is read in the game, in that language; never null
     * @throws domain.model.exceptions.TechnicalException TEXTS_NOT_FOUND or TEXTS_NOT_READABLE
     */
    Phrasebook load(Language language);
}
