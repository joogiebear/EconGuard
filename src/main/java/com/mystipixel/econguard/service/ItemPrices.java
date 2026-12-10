package com.mystipixel.econguard.service;

import org.bukkit.Bukkit;
import org.bukkit.block.BlockState;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * Prices from the places an owner already keeps them, first answer wins: the {@code item-values} table
 * in EconGuard's config, then RoyalBazaar's current price. Enchanted gear, filled containers and custom
 * items nobody listed have no price here and are never guessed.
 */
public final class ItemPrices implements ItemValuer {

    private final JavaPlugin plugin;
    // eco's custom item lookup, when eco is installed
    private final Method ecoCustomItem;
    private final Method ecoKey;
    private boolean bazaarWarned;

    public ItemPrices(JavaPlugin plugin) {
        this.plugin = plugin;
        Method lookup = null;
        Method key = null;
        try {
            lookup = Class.forName("com.willfp.eco.core.items.Items").getMethod("getCustomItem", ItemStack.class);
            key = Class.forName("com.willfp.eco.core.items.CustomItem").getMethod("getKey");
        } catch (ReflectiveOperationException | LinkageError noEco) {
            lookup = null;
        }
        this.ecoCustomItem = key == null ? null : lookup;
        this.ecoKey = key;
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

    // A stack a material price fits: no enchantments, no custom model, nothing inside it.
    private static boolean plain(ItemStack stack) {
        if (!stack.hasItemMeta()) {
            return true;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return true;
        }
        if (meta.hasEnchants() || meta.hasCustomModelData() || meta.hasItemModel()) {
            return false;
        }
        if (meta instanceof EnchantmentStorageMeta book && book.hasStoredEnchants()) {
            return false;
        }
        if (meta instanceof BundleMeta bundle && bundle.hasItems()) {
            return false;
        }
        if (meta instanceof BlockStateMeta holder && holder.hasBlockState()) {
            BlockState state = holder.getBlockState();
            if (state instanceof InventoryHolder container && !container.getInventory().isEmpty()) {
                return false;
            }
        }
        return true;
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
