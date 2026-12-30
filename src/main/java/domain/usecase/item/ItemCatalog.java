package domain.usecase.item;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import domain.model.game.ItemId;
import domain.model.game.Meal;
import domain.model.game.Ore;
import domain.model.gateways.GameEvents;
import domain.model.item.Rounds;
import domain.model.vehicle.CarPart;

/**
 * Turns the stable name of an item ({@link ItemId}) back into a new item,
 * so a saved game can rebuild the inventory and the objects of the maps.
 * Every ItemId has exactly one entry; a new kind of item is registered here.
 */
public final class ItemCatalog {

    private static final Map<ItemId, Function<GameEvents, Item>> FACTORIES = new EnumMap<>(ItemId.class);

    static {
        FACTORIES.put(ItemId.AXE, Axe::new);
        FACTORIES.put(ItemId.BLUE_SHIELD, BlueShield::new);
        FACTORIES.put(ItemId.BOOTS, Boots::new);
        FACTORIES.put(ItemId.BRONZE_COIN, BronzeCoin::new);
        FACTORIES.put(ItemId.CHEST, Chest::new);
        FACTORIES.put(ItemId.DOOR, Door::new);
        FACTORIES.put(ItemId.HEART, Heart::new);
        FACTORIES.put(ItemId.KEY, Key::new);
        FACTORIES.put(ItemId.MANA_CRYSTAL, ManaCrystal::new);
        FACTORIES.put(ItemId.NORMAL_SWORD, NormalSword::new);
        FACTORIES.put(ItemId.RED_POTION, RedPotion::new);
        FACTORIES.put(ItemId.BLUE_POTION, BluePotion::new);
        FACTORIES.put(ItemId.SAVE_POINT, SavePoint::new);
        FACTORIES.put(ItemId.WOOD_SHIELD, WoodShield::new);
        FACTORIES.put(ItemId.PICKAXE, Pickaxe::new);
        FACTORIES.put(ItemId.CHAINSAW, Chainsaw::new);
        FACTORIES.put(ItemId.EMPTY_BOTTLE, EmptyBottle::new);
        FACTORIES.put(ItemId.BOTTLE_PACK, BottlePack::new);
        FACTORIES.put(ItemId.PISTOL, Pistol::new);
        FACTORIES.put(ItemId.MACHINE_GUN, MachineGun::new);
        FACTORIES.put(ItemId.AMMO_BOX, AmmoBox::new);
        FACTORIES.put(ItemId.BANKNOTE, Banknote::new);
        FACTORIES.put(ItemId.CASH_BUNDLE, CashBundle::new);
        FACTORIES.put(ItemId.FLASHLIGHT, Flashlight::new);
        FACTORIES.put(ItemId.MEDKIT, Medkit::new);
        FACTORIES.put(ItemId.MONEY_CARD, MoneyCard::new);
        FACTORIES.put(ItemId.PHONE, Phone::new);
        FACTORIES.put(ItemId.LASER_GUN, LaserGun::new);
        FACTORIES.put(ItemId.BATTERY, Battery::new);
        FACTORIES.put(ItemId.VEST, BulletproofVest::new);
        FACTORIES.put(ItemId.GRENADES, GrenadePack::new);
        FACTORIES.put(ItemId.MOLOTOVS, MolotovPack::new);
        FACTORIES.put(ItemId.LAPTOP, Laptop::new);
        FACTORIES.put(ItemId.MAGIC_BOOK, MagicBook::new);
        FACTORIES.put(ItemId.SHOTGUN, Shotgun::new);
        FACTORIES.put(ItemId.WEAPON_KIT, WeaponKit::new);
        FACTORIES.put(ItemId.SILENCER, Silencer::new);
        FACTORIES.put(ItemId.LIQUOR, Liquor::new);
        FACTORIES.put(ItemId.CIGARETTE, Cigarette::new);
        FACTORIES.put(ItemId.MUSHROOM, Mushroom::new);
        FACTORIES.put(ItemId.CAR_WHEEL, events -> new TruckPart(events, CarPart.WHEEL));
        FACTORIES.put(ItemId.CAR_ENGINE, events -> new TruckPart(events, CarPart.ENGINE));
        FACTORIES.put(ItemId.FUEL_CAN, events -> new TruckPart(events, CarPart.FUEL));
        FACTORIES.put(ItemId.PELT, Pelt::new);
        FACTORIES.put(ItemId.WOOD, Wood::new);
        FACTORIES.put(ItemId.COPPER_WIRE, CopperWire::new);
        FACTORIES.put(ItemId.BARE_HANDS, BareHands::new);
        FACTORIES.put(ItemId.NO_SHIELD, NoShield::new);
        FACTORIES.put(ItemId.SOLAR_PANEL, SolarPanel::new);
        for (Meal meal : Meal.values()) {
            FACTORIES.put(meal.item(), events -> new Food(events, meal));
        }
        for (Ore ore : Ore.values()) {
            FACTORIES.put(ore.item(), events -> new Mineral(events, ore));
        }
        for (Rounds rounds : Rounds.values()) {
            FACTORIES.put(rounds.id(), events -> new RoundsBox(events, rounds));
        }
    }

    private final GameEvents events;

    /**
     * @param events the game the new items belong to, not null
     * @throws NullPointerException if game is null
     */
    public ItemCatalog(GameEvents events) {
        this.events = Objects.requireNonNull(events, "events");
    }

    /**
     * @param id which kind of item, not null
     * @return a new item of that kind, whose {@link Item#id()} is {@code id}
     * @throws NullPointerException if id is null
     */
    public Item create(ItemId id) {
        Objects.requireNonNull(id, "id");
        return FACTORIES.get(id).apply(events);
    }

    /**
     * @param item not null
     * @return a new one just like it, improved as many times
     */
    public Item anotherLike(Item item) {
        Item another = create(item.id());
        if (another instanceof Weapon copy && item instanceof Weapon weapon) {
            copy.tuning().copyFrom(weapon.tuning());
        }
        return another;
    }
}
