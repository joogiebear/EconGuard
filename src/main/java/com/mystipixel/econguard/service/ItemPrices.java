package com.mystipixel.econguard.service;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * Prices from the places an owner already keeps them, first answer wins: the {@code item-values} table
 * in EconGuard's config, then RoyalBazaar's current price. Enchanted, renamed or damaged gear, filled
 * containers and custom items nobody listed have no price here and are never guessed. Main thread only.
 */
public final class ItemPrices implements ItemValuer {

    private final JavaPlugin plugin;
    // eco's custom item lookup, found the first time an item is valued so eco has finished enabling
    private Method ecoCustomItem;
    private Method ecoKey;
    private boolean ecoLooked;
    // RoyalItems' dressing of a plain item (name and lore), which leaves it the vanilla item
    private Object royalItems;
    private Method dress;
    private boolean royalItemsFailed;
    private boolean bazaarWarned;

    public ItemPrices(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public double unitValue(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return Double.NaN;
        }
        ConfigurationSection table = plugin.getConfig().getConfigurationSection("item-values");
        String custom = customId(stack);
        if (custom != null) {
            // a custom item is worth what its own id says, never what its base material is
            double listed = listed(table, custom);
            return Double.isFinite(listed) ? listed : bazaar(stack);
        }
        if (!plain(stack)) {
            return bazaar(stack);
        }
        double listed = listed(table, stack.getType().name());
        return Double.isFinite(listed) ? listed : bazaar(stack);
    }

    // keys are matched without regard to case or a minecraft: prefix
    private static double listed(ConfigurationSection table, String id) {
        if (table == null) {
            return Double.NaN;
        }
        for (String key : table.getKeys(false)) {
            if (normal(key).equals(normal(id))) {
                double value = table.getDouble(key, Double.NaN);
                return value >= 0 ? value : Double.NaN;
            }
        }
        return Double.NaN;
    }

    static String normal(String id) {
        String lower = id.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("minecraft:") ? lower.substring("minecraft:".length()) : lower;
    }

    private String customId(ItemStack stack) {
        if (!ecoLooked && Bukkit.getPluginManager().isPluginEnabled("eco")) {
            ecoLooked = true;
            try {
                Method lookup = Class.forName("com.willfp.eco.core.items.Items").getMethod("getCustomItem", ItemStack.class);
                ecoKey = Class.forName("com.willfp.eco.core.items.CustomItem").getMethod("getKey");
                ecoCustomItem = lookup;
            } catch (ReflectiveOperationException | LinkageError noEco) {
                ecoCustomItem = null;
            }
        }
        if (ecoCustomItem == null) {
            return null;
        }
        try {
            Object item = ecoCustomItem.invoke(null, stack);
            return item == null ? null : String.valueOf(ecoKey.invoke(item));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failed) {
            return null;
        }
    }

    // A stack a material price fits: exactly the plain item, or exactly RoyalItems' dressing of it. Anything
    // renamed, enchanted, damaged, trimmed, filled or tagged by another plugin is a different thing.
    private boolean plain(ItemStack stack) {
        ItemStack bare = new ItemStack(stack.getType());
        if (stack.isSimilar(bare)) {
            return true;
        }
        ItemStack dressed = dressed(bare);
        return dressed != null && stack.isSimilar(dressed);
    }

    private ItemStack dressed(ItemStack bare) {
        if (royalItemsFailed || !Bukkit.getPluginManager().isPluginEnabled("RoyalItems")) {
            return null;
        }
        try {
            if (royalItems == null) {
                Class<?> type = Class.forName("com.mystipixel.royalitems.FormattedItemService");
                RegisteredServiceProvider<?> provider = Bukkit.getServicesManager().getRegistration(type);
                if (provider == null || provider.getProvider() == null) {
                    return null; // not registered yet
                }
                dress = type.getMethod("formatIfSupported", ItemStack.class);
                royalItems = provider.getProvider();
            }
            return dress.invoke(royalItems, bare) instanceof ItemStack out && out.hasItemMeta() ? out : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failed) {
            royalItemsFailed = true;
            return null;
        }
    }

    // RoyalBazaar's mid price for the listing that sells this exact item. It matches the way its own
    // sell does, so an enchanted or renamed item is not mistaken for the plain one.
    private double bazaar(ItemStack stack) {
        if (!plugin.getConfig().getBoolean("detection.item-transfers.bazaar-prices", true)
                || !Bukkit.isPrimaryThread()) {
            return Double.NaN;
        }
        try {
            Object api = service("com.mystipixel.royalbazaar.api.BazaarApi");
            Object market = service("com.mystipixel.royalbazaar.api.BazaarMarket");
            if (api == null || market == null) {
                return Double.NaN;
            }
            Object id = api.getClass().getMethod("listing", ItemStack.class).invoke(api, stack);
            if (id == null) {
                return Double.NaN;
            }
            Class<?> marketType = Class.forName("com.mystipixel.royalbazaar.api.BazaarMarket", false,
                    market.getClass().getClassLoader());
            Object listing = marketType.getMethod("listing", String.class).invoke(market, id);
            if (listing == null) {
                return Double.NaN;
            }
            double price = ((Number) listing.getClass().getMethod("price").invoke(listing)).doubleValue();
            return price > 0 && Double.isFinite(price) ? price : Double.NaN;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failed) {
            if (!bazaarWarned) {
                bazaarWarned = true;
                plugin.getLogger().warning("Could not read RoyalBazaar prices for item values: " + failed);
            }
            return Double.NaN;
        }
    }

    private static Object service(String className) {
        for (Class<?> known : Bukkit.getServicesManager().getKnownServices()) {
            if (known.getName().equals(className)) {
                RegisteredServiceProvider<?> provider = Bukkit.getServicesManager().getRegistration(known);
                return provider == null ? null : provider.getProvider();
            }
        }
        return null;
    }
}
