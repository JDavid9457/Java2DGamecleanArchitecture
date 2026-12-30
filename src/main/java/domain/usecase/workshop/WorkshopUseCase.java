package domain.usecase.workshop;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import domain.usecase.entity.gateway.PlayerSurroundings;
import domain.model.game.ItemId;
import domain.model.game.SoundId;
import domain.model.item.WeaponStat;
import domain.model.text.GameText;
import domain.model.workshop.WorkshopRow;
import domain.usecase.entity.PlayerUseCase;
import domain.usecase.item.GunUseCase;
import domain.usecase.item.ItemBagUseCase;
import domain.usecase.item.ItemCatalogUseCase;
import domain.usecase.item.ItemUseCase;
import domain.usecase.item.SilencerUseCase;
import domain.usecase.item.TuningUseCase;
import domain.usecase.item.WeaponUseCase;

/**
 * Where the weapons carried are improved, one at a time: each level of a
 * number takes a weapon kit; a silencer is put on and taken off; and the
 * bullets are chosen. It says what came of the last thing done.
 */
public final class WorkshopUseCase {

    private final PlayerSurroundings game;
    private WeaponUseCase weaponUseCase;
    private String notice = "";

    /** @param game the place, not null */
    public WorkshopUseCase(PlayerSurroundings game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /**
     * Puts a weapon on the bench.
     *
     * @param first the one to begin with; if it is not a weapon that is carried, the first of the bag. Not null
     * @return false if no weapon is carried: there is nothing to do here
     */
    public boolean open(ItemUseCase first) {
        List<WeaponUseCase> weapons = weapons();
        notice = "";
        weaponUseCase = weapons.stream().filter(carried -> carried == first).findFirst()
                .orElse(weapons.isEmpty() ? null : weapons.getFirst());
        return weaponUseCase != null;
    }

    private List<WeaponUseCase> weapons() {
        return player().inventory().items().stream().filter(WeaponUseCase.class::isInstance)
                .map(WeaponUseCase.class::cast)
                .filter(WeaponUseCase::canFight).toList();
    }

    /** @return the weapon on the bench; empty if none was carried when it was opened */
    public Optional<WeaponUseCase> weapon() {
        return Optional.ofNullable(weaponUseCase);
    }

    /** @return what came of the last thing done, or "" */
    public String notice() {
        return notice;
    }

    /** @return what can be changed in the weapon on the bench, in order */
    public List<WorkshopRow> rows() {
        return Arrays.stream(WorkshopRow.values()).filter(this::applies).toList();
    }

    private boolean applies(WorkshopRow row) {
        return weaponUseCase != null && switch (row) {
            case ROUNDS -> weaponUseCase instanceof GunUseCase gunUseCase && gunUseCase.takesSpecialRounds();
            case SILENCER -> weaponUseCase.canBeSilenced();
            default -> row.stat().filter(weaponUseCase::hasStat).isPresent();
        };
    }

    /**
     * Puts another of the weapons carried on the bench.
     *
     * @param steps how many places to go on in the bag; negative to go back
     */
    public void turnTo(int steps) {
        List<WeaponUseCase> weapons = weapons();
        if (!weapons.isEmpty()) {
            weaponUseCase = weapons.get(Math.floorMod(weapons.indexOf(weaponUseCase) + steps, weapons.size()));
            notice = "";
        }
    }

    /**
     * Does what that row is for: improves the number, changes the bullets, or puts the silencer on or off.
     *
     * @param row one of {@link #rows()}, not null
     */
    public void choose(WorkshopRow row) {
        if (!applies(row)) {
            return;
        }
        switch (row) {
            case ROUNDS -> changeRounds();
            case SILENCER -> changeSilencer();
            default -> row.stat().ifPresent(this::improve);
        }
    }

    /**
     * @param stat  not null
     * @param level 0 to {@link TuningUseCase#MOST}
     * @return that number of the weapon on the bench at that level; the damage, in the hands of the player
     */
    public double measure(WeaponStat stat, int level) {
        double value = weaponUseCase == null ? 0 : weaponUseCase.measure(stat, level);
        return stat == WeaponStat.DAMAGE
                ? game.combatRules().attackPower(player().growth().progress().stats().strength(), (int) value) : value;
    }

    /**
     * @param id what to count, not null
     * @return how many of it the player carries
     */
    public int count(ItemId id) {
        return player().inventory().items().stream().filter(item -> item.id() == id).mapToInt(ItemUseCase::amount)
                .sum();
    }

    private void improve(WeaponStat stat) {
        int level = weaponUseCase.tuning().level(stat);
        if (level >= TuningUseCase.MOST) {
            refuse(GameText.STAT_AT_ITS_BEST.text());
        } else if (count(ItemId.WEAPON_KIT) == 0) {
            refuse(GameText.KIT_NEEDED.text());
        } else if (takeOutOfItsStack()) {
            takeOne(ItemId.WEAPON_KIT);
            weaponUseCase.tuning().setLevel(stat, level + 1);
            done(SoundId.POWER_UP, GameText.STAT_IMPROVED.formatted(GameText.statName(stat).text(), level + 1));
        }
    }

    private void changeRounds() {
        GunUseCase gunUseCase = (GunUseCase) weaponUseCase;
        player().belongings().loadOthers();
        notice = player().belongings().loadedRound(gunUseCase).isSpecialRound() ? GameText.roundsLoaded(player()
                .belongings().loadedRound(gunUseCase))
                : GameText.COMMON_ROUNDS_LOADED.text();
    }

    private void changeSilencer() {
        if (weaponUseCase.tuning().isSilenced()) {
            takeSilencerOff();
        } else if (count(ItemId.SILENCER) == 0) {
            refuse(GameText.SILENCER_NEEDED.text());
        } else if (takeOutOfItsStack()) {
            takeOne(ItemId.SILENCER);
            weaponUseCase.tuning().setSilenced(true);
            done(SoundId.BLOCK, GameText.SILENCER_ON.text());
        }
    }

    private void takeSilencerOff() {
        SilencerUseCase silencerUseCase = new SilencerUseCase(game.events());
        if (!ItemBagUseCase.hasRoomFor(player().inventory(), silencerUseCase)) {
            refuse(GameText.INVENTORY_FULL.text());
        } else if (takeOutOfItsStack()) {
            ItemBagUseCase.store(player().inventory(), silencerUseCase);
            weaponUseCase.tuning().setSilenced(false);
            done(SoundId.BLOCK, GameText.SILENCER_OFF.text());
        }
    }

    // Only one of a stack is changed: the others go to a slot of their own. False if there is none
    private boolean takeOutOfItsStack() {
        if (weaponUseCase.amount() == 1) {
            return true;
        }
        if (player().inventory().isFull()) {
            refuse(GameText.INVENTORY_FULL.text());
            return false;
        }
        ItemUseCase spare = new ItemCatalogUseCase(game.events()).anotherLike(weaponUseCase);
        spare.setAmount(weaponUseCase.amount() - 1);
        weaponUseCase.setAmount(1);
        player().inventory().add(spare);
        return true;
    }

    private void takeOne(ItemId id) {
        player().inventory().items().stream().filter(item -> item.id() == id).findFirst()
                .ifPresent(item -> ItemBagUseCase.takeOne(player().inventory(), item));
    }

    // In hand again if it was: its new strength counts from now on
    private void done(SoundId sound, String words) {
        if (weaponUseCase == player().weapon()) {
            player().equip(weaponUseCase);
        }
        game.events().playSound(sound);
        notice = words;
    }

    private void refuse(String why) {
        game.events().playSound(SoundId.DRY_FIRE);
        notice = why;
    }

    private PlayerUseCase player() {
        return game.player();
    }
}
