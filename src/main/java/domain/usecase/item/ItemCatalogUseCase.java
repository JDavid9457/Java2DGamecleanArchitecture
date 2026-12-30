package domain.usecase.item;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import domain.model.game.ItemId;
import domain.model.game.Meal;
import domain.model.game.Ore;
import domain.model.game.gateway.GameEvents;
import domain.model.item.Rounds;
import domain.model.vehicle.CarPart;

/**
 * Turns the stable name of an item ({@link ItemId}) back into a new item,
 * so a saved game can rebuild the inventory and the objects of the maps.
 * Every ItemId has exactly one entry; a new kind of item is registered here.
 */
public final class ItemCatalogUseCase {

    private static final Map<ItemId, Function<GameEvents, ItemUseCase>> FACTORIES = new EnumMap<>(ItemId.class);

    static {
        FACTORIES.put(ItemId.AXE, AxeUseCase::new);
        FACTORIES.put(ItemId.BLUE_SHIELD, BlueShieldUseCase::new);
        FACTORIES.put(ItemId.BOOTS, BootsUseCase::new);
        FACTORIES.put(ItemId.BRONZE_COIN, BronzeCoinUseCase::new);
        FACTORIES.put(ItemId.CHEST, ChestUseCase::new);
        FACTORIES.put(ItemId.DOOR, DoorUseCase::new);
        FACTORIES.put(ItemId.HEART, HeartUseCase::new);
        FACTORIES.put(ItemId.KEY, KeyUseCase::new);
        FACTORIES.put(ItemId.MANA_CRYSTAL, ManaCrystalUseCase::new);
        FACTORIES.put(ItemId.NORMAL_SWORD, NormalSwordUseCase::new);
        FACTORIES.put(ItemId.RED_POTION, RedPotionUseCase::new);
        FACTORIES.put(ItemId.BLUE_POTION, BluePotionUseCase::new);
        FACTORIES.put(ItemId.SAVE_POINT, SavePointUseCase::new);
        FACTORIES.put(ItemId.WOOD_SHIELD, WoodShieldUseCase::new);
        FACTORIES.put(ItemId.PICKAXE, PickaxeUseCase::new);
        FACTORIES.put(ItemId.CHAINSAW, ChainsawUseCase::new);
        FACTORIES.put(ItemId.EMPTY_BOTTLE, EmptyBottleUseCase::new);
        FACTORIES.put(ItemId.BOTTLE_PACK, BottlePackUseCase::new);
        FACTORIES.put(ItemId.PISTOL, PistolUseCase::new);
        FACTORIES.put(ItemId.MACHINE_GUN, MachineGunUseCase::new);
        FACTORIES.put(ItemId.AMMO_BOX, AmmoBoxUseCase::new);
        FACTORIES.put(ItemId.BANKNOTE, BanknoteUseCase::new);
        FACTORIES.put(ItemId.CASH_BUNDLE, CashBundleUseCase::new);
        FACTORIES.put(ItemId.FLASHLIGHT, FlashlightUseCase::new);
        FACTORIES.put(ItemId.MEDKIT, MedkitUseCase::new);
        FACTORIES.put(ItemId.MONEY_CARD, MoneyCardUseCase::new);
        FACTORIES.put(ItemId.PHONE, PhoneUseCase::new);
        FACTORIES.put(ItemId.LASER_GUN, LaserGunUseCase::new);
        FACTORIES.put(ItemId.BATTERY, BatteryUseCase::new);
        FACTORIES.put(ItemId.VEST, BulletproofVestUseCase::new);
        FACTORIES.put(ItemId.GRENADES, GrenadePackUseCase::new);
        FACTORIES.put(ItemId.MOLOTOVS, MolotovPackUseCase::new);
        FACTORIES.put(ItemId.LAPTOP, LaptopUseCase::new);
        FACTORIES.put(ItemId.MAGIC_BOOK, MagicBookUseCase::new);
        FACTORIES.put(ItemId.SHOTGUN, ShotgunUseCase::new);
        FACTORIES.put(ItemId.WEAPON_KIT, WeaponKitUseCase::new);
        FACTORIES.put(ItemId.SILENCER, SilencerUseCase::new);
        FACTORIES.put(ItemId.LIQUOR, LiquorUseCase::new);
        FACTORIES.put(ItemId.CIGARETTE, CigaretteUseCase::new);
        FACTORIES.put(ItemId.MUSHROOM, MushroomUseCase::new);
        FACTORIES.put(ItemId.CAR_WHEEL, events -> new TruckPartUseCase(events, CarPart.WHEEL));
        FACTORIES.put(ItemId.CAR_ENGINE, events -> new TruckPartUseCase(events, CarPart.ENGINE));
        FACTORIES.put(ItemId.FUEL_CAN, events -> new TruckPartUseCase(events, CarPart.FUEL));
        FACTORIES.put(ItemId.PELT, PeltUseCase::new);
        FACTORIES.put(ItemId.WOOD, WoodUseCase::new);
        FACTORIES.put(ItemId.COPPER_WIRE, CopperWireUseCase::new);
        FACTORIES.put(ItemId.BARE_HANDS, BareHandsUseCase::new);
        FACTORIES.put(ItemId.NO_SHIELD, NoShieldUseCase::new);
        FACTORIES.put(ItemId.SOLAR_PANEL, SolarPanelUseCase::new);
        for (Meal meal : Meal.values()) {
            FACTORIES.put(meal.item(), events -> new FoodUseCase(events, meal));
        }
        for (Ore ore : Ore.values()) {
            FACTORIES.put(ore.item(), events -> new MineralUseCase(events, ore));
        }
        for (Rounds rounds : Rounds.values()) {
            FACTORIES.put(rounds.id(), events -> new RoundsBoxUseCase(events, rounds));
        }
    }

    private final GameEvents events;

    /**
     * @param events the game the new items belong to, not null
     * @throws NullPointerException if game is null
     */
    public ItemCatalogUseCase(GameEvents events) {
        this.events = Objects.requireNonNull(events, "events");
    }

    /**
     * @param id which kind of item, not null
     * @return a new item of that kind, whose {@link ItemUseCase#id()} is {@code id}
     * @throws NullPointerException if id is null
     */
    public ItemUseCase create(ItemId id) {
        Objects.requireNonNull(id, "id");
        return FACTORIES.get(id).apply(events);
    }

    /**
     * @param itemUseCase not null
     * @return a new one just like it, improved as many times
     */
    public ItemUseCase anotherLike(ItemUseCase itemUseCase) {
        ItemUseCase another = create(itemUseCase.id());
        if (another instanceof WeaponUseCase copy && itemUseCase instanceof WeaponUseCase weaponUseCase) {
            copy.tuning().copyFrom(weaponUseCase.tuning());
        }
        return another;
    }
}
