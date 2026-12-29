package testing;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

import domain.model.text.Language;
import domain.model.text.Phrasebook;
import infrastructure.drivenadapters.text.ResourceTextRepository;

/** The tests read the game in English, as it is the first time it runs. */
public class EnglishWords implements LauncherSessionListener {

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        Phrasebook.use(new ResourceTextRepository().load(Language.ENGLISH));
    }
}
