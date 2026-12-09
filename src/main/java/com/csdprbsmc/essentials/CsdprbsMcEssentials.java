
package com.csdprbsmc.essentials;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.dialog.DialogResponseView;
import net.kyori.adventure.key.Key;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.util.concurrent.ThreadLocalRandom;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CsdprbsMcEssentials extends JavaPlugin
        implements Listener, CommandExecutor {

    private final Map<UUID, UUID> tpa = new HashMap<>();
    private final Map<UUID, Boolean> tpaHere = new HashMap<>();
    private final Map<UUID, Boolean> tpaMode = new HashMap<>();
    private final Map<UUID, Long> tpaCreated = new HashMap<>();
    private final Map<UUID, String> tagCache = new ConcurrentHashMap<>();
    private final Map<UUID, String> selectedHomes = new HashMap<>();
    private final Map<UUID, ItemStack> pendingSale = new HashMap<>();
    private final Map<UUID, Integer> pendingSaleSlot = new HashMap<>();
    private final Map<UUID, Map<Integer, SaleSelection>> saleMenuSelections = new HashMap<>();
    private final Map<UUID, String> pendingClanApplication = new HashMap<>();
    private final Map<UUID, String> pendingBountyTarget = new ConcurrentHashMap<>();
    private final Map<UUID, String> selectedClanMember = new HashMap<>();
    private final Map<UUID, String> pendingClanColorPart = new HashMap<>();
    private final Set<UUID> pendingClanRename = ConcurrentHashMap.newKeySet();
    private final Set<UUID> pendingAdminEventName = ConcurrentHashMap.newKeySet();
    private final Map<UUID, String> pendingFormText = new ConcurrentHashMap<>();
    private static final String FORM_TEXT_ACTION = "csdprbsmc:form_text_submit";
    private static final String SELL_SELECT = "§8§lSELECIONE O ITEM PARA VENDER";
    private static final String SELL_CONFIRM = "§8§lCONFIRMAR VENDA";
    private static final String SELL_QUANTITY = "§8§lESCOLHA A QUANTIDADE";
    private static final String CLAN_COLORS = "§8§lCORES DO CLAN";
    private static final String MISSIONS = "§8§lMISSÕES E RECOMPENSAS";
    private static final String WEEKLY_MISSIONS = "§8§lMISSÕES SEMANAIS DE GEMAS";
    private static final String WEEKLY_MONEY_MISSIONS = "§8§lMISSÕES SEMANAIS DE DINHEIRO";
    private static final String SPECIFIC_MISSIONS = "§8§lMISSÕES ESPECÍFICAS";
    private static final String CLAN_INVITE_MENU = "§8§lCONVIDAR JOGADORES";
    private static final String CLAN_BROWSER_MENU = "§8§lCLANS DISPONÍVEIS";
    private static final String CLAN_REQUESTS_MENU = "§8§lSOLICITAÇÕES DE CLAN";
    private static final String CLAN_MANAGE_MENU = "§8§lGERENCIAR CLAN";
    private static final String CLAN_MEMBER_ACTION_MENU = "§8§lAÇÕES DO MEMBRO";
    private static final String CLAN_DISSOLVE_MENU = "§4§lDISSOLVER CLAN?";
    private static final String CLAN_INFO_MENU = "§8§lINFORMAÇÕES DO CLAN";
    private static final String CLAN_INVITES_MENU = "§8§lCONVITES DE CLAN";
    private static final String BOUNTY_MENU = "§8§lJOGADORES PROCURADOS";
    private static final String BOUNTY_TARGET_MENU = "§8§lESCOLHA O ALVO";
    private static final String BOUNTY_AMOUNT_MENU = "§8§lVALOR DA RECOMPENSA";
    private static final String CONTRACT_MENU = "§8§lCONTRATOS";
    private static final String TREASURE_MENU = "§8§lTESOUROS";
    private Location activeTreasure;
    private final Map<UUID, Integer> killStreaks = new ConcurrentHashMap<>();

    private record FormMenuSession(Inventory inventory, String title, int page, List<Integer> slots) {}
    private final Map<UUID, FormMenuSession> formMenuSessions = new ConcurrentHashMap<>();
    private final Map<Inventory, String> inventoryTitles = Collections.synchronizedMap(new IdentityHashMap<>());

    private NamespacedKey compassKey;
    private NamespacedKey adminCompassKey;
    private NamespacedKey npcTypeKey;
    private NamespacedKey customToolKey;
    private final Set<UUID> backUsedOnce = ConcurrentHashMap.newKeySet();
    private final Map<UUID, org.bukkit.scheduler.BukkitTask> pendingBackTasks = new ConcurrentHashMap<>();
    private final Map<UUID, List<String>> sidebarEntries = new ConcurrentHashMap<>();
    private final Map<UUID, Map<Integer, SpecialPurchase>> specialPurchaseSlots = new ConcurrentHashMap<>();
    private final Set<UUID> areaBreakGuard = ConcurrentHashMap.newKeySet();
    private record SpecialPurchase(String kind, String key, int price, String label) {}
    private record GemMission(int index, String id, String name, Material icon, String action, int target, int reward, String description) {}

    private List<GemMission> gemMissionPool() {
        String[] actions = {"stone", "diamonds", "debris", "obsidian", "wheat", "zombies", "skeletons", "creepers", "endermen", "playerkills"};
        String[] names = {"Minerador incansável", "Caçador de diamantes", "Relíquia do Nether", "Mestre da obsidiana",
                "Agricultor lendário", "Exterminador de zumbis", "Quebra-ossos", "Caçador de creepers", "Olhos do End", "Dominador do PvP"};
        String[] desc = {"minere blocos de pedra", "minere minérios de diamante", "minere detritos ancestrais", "quebre obsidiana",
                "colha trigo maduro", "derrote zumbis", "derrote esqueletos", "derrote creepers", "derrote endermen", "vença jogadores em combate"};
        Material[] icons = {Material.STONE, Material.DIAMOND, Material.ANCIENT_DEBRIS, Material.OBSIDIAN, Material.WHEAT,
                Material.IRON_SWORD, Material.BOW, Material.GUNPOWDER, Material.ENDER_PEARL, Material.DIAMOND_SWORD};
        int[] bases = {2000, 32, 8, 512, 1024, 100, 100, 50, 50, 10};
        List<GemMission> pool = new ArrayList<>();
        for (int tier = 0; tier < 10; tier++) for (int a = 0; a < actions.length; a++) {
            int index = tier * 10 + a;
            int target = bases[a] * (tier + 1);
            int reward = tier + 1;
            pool.add(new GemMission(index, "gem_" + index, names[a] + " " + (tier + 1), icons[a],
                    actions[a], target, reward, "Você precisa " + desc[a] + " " + target + " vezes."));
        }
        return pool;
    }

    private GemMission gemMission(int index) {
        return gemMissionPool().get(Math.floorMod(index, 100));
    }

    private String gemMissionPath(Player p, boolean weekly, int slot) {
        return "players." + id(p) + ".gemMissions." + (weekly ? "weekly" : "daily") + ".slots." + slot;
    }

    private void ensureGemMissions(Player p, boolean weekly) {
        String base = "players." + id(p) + ".gemMissions." + (weekly ? "weekly" : "daily");
        LocalDate date = LocalDate.now(java.time.ZoneId.of("America/Fortaleza"));
        String period = weekly ? date.with(DayOfWeek.MONDAY).toString() : date.toString();
        if (period.equals(getConfig().getString(base + ".period", ""))) return;
        getConfig().set(base, null);
        getConfig().set(base + ".period", period);
        int count = weekly ? 3 : 5;
        long seed = (weekly ? date.with(DayOfWeek.MONDAY) : date).toEpochDay();
        int start = Math.floorMod((int) (seed + p.getUniqueId().hashCode()), 100);
        for (int slot = 0; slot < count; slot++) {
            String path = gemMissionPath(p, weekly, slot);
            getConfig().set(path + ".id", Math.floorMod(start + slot * (weekly ? 13 : 7), 100));
            getConfig().set(path + ".progress", 0);
        }
        saveConfig();
    }

    private void progressGemMissions(Player p, String action, int amount) {
        progressGemMissionSet(p, false, action, amount);
        progressGemMissionSet(p, true, action, amount);
    }

    private void progressGemMissionSet(Player p, boolean weekly, String action, int amount) {
        ensureGemMissions(p, weekly);
        int count = weekly ? 3 : 5;
        for (int slot = 0; slot < count; slot++) {
            String path = gemMissionPath(p, weekly, slot);
            int index = getConfig().getInt(path + ".id", 0);
            GemMission mission = gemMission(index);
            if (!mission.action().equals(action)) continue;
            int target = mission.target() * (weekly ? 5 : 1);
            int progress = Math.min(target, getConfig().getInt(path + ".progress", 0) + amount);
            getConfig().set(path + ".progress", progress);
            if (progress >= target) {
                addGems(p, mission.reward());
                msg(p, "§b§lMISSÃO CONCLUÍDA! §fVocê recebeu §b" + mission.reward() + " gemas§f. Uma nova missão apareceu!");
                getConfig().set(path + ".id", Math.floorMod(index + (weekly ? 17 : 11), 100));
                getConfig().set(path + ".progress", 0);
            }
        }
        saveConfig();
    }

    private void openGemMissionMenu(Player p, boolean weekly) {
        ensureGemMissions(p, weekly);
        int count = weekly ? 3 : 5;
        Inventory inv = createMenuInventory( 36, weekly ? WEEKLY_MISSIONS : MISSIONS);
        int[] slots = {10, 12, 14, 16, 22};
        for (int slot = 0; slot < count; slot++) {
            String path = gemMissionPath(p, weekly, slot);
            GemMission mission = gemMission(getConfig().getInt(path + ".id", 0));
            int progress = getConfig().getInt(path + ".progress", 0);
            int target = mission.target() * (weekly ? 5 : 1);
            ItemStack icon = button(mission.icon(), "§b§l" + mission.name());
            ItemMeta meta = icon.getItemMeta();
            meta.setLore(List.of("§7" + mission.description(), "§7Progresso: §f" + progress + "/" + target,
                    "§7Recompensa: §b" + mission.reward() + " gemas",
                    "§8" + (weekly ? "Reinicia toda segunda-feira" : "Muda diariamente; ao concluir, outra missão surge")));
            icon.setItemMeta(meta);
            inv.setItem(slots[slot], icon);
        }
        if (!weekly) inv.setItem(30, button(Material.CLOCK, "§e§lMISSÕES SEMANAIS"));
        inv.setItem(31, gemIcon("§bSaldo: " + gems(p) + " gemas"));
        inv.setItem(35, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }


    private static final String MENU = "§6§lCSDPRBSMC";
    private static final String SHOP = "§e§lLOJA";
    private static final String CLANS = "§e§lCLANS";
    private static final String TPA_MENU = "§6§lTPA - JOGADORES";
    private static final String HOME_MENU = "§6§lMINHAS HOMES";
    private static final String HOME_ACTION_MENU = "§6§lGERENCIAR HOME";
    private static final String TPA_REQUEST_MENU = "§6§lPEDIDOS TPA";
    private static final String SHOP_SELL_HAND = "§a§lVENDER ITEM NA MÃO";
    private static final String SHOP_SELL_ALL = "§a§lVENDER ITENS DO INVENTÁRIO";
    private static final String WARP_MENU = "§6§lWARPS";
    private static final String SHOP_CATEGORIES = "§e§lLOJA - CATEGORIAS";
    private static final String SHOP_MAIN_MENU = "§b§lLOJA CSDPRBS";
    private static final String SHOP_SPECIAL_MENU = "§9§lITENS ESPECIAIS";
    private static final String SHOP_EXCLUSIVE_MENU = "§6§lITENS EXCLUSIVOS";
    private static final String SHOP_CATEGORY_PREFIX = "§e§lLOJA: ";
    private final Map<UUID, Integer> shopPages = new HashMap<>();
    private final Map<UUID, Long> combatUntil = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> combatOpponent = new ConcurrentHashMap<>();
    private final Map<UUID, TradeSession> tradeByPlayer = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> tradeRequests = new ConcurrentHashMap<>();
    private final Map<UUID, Map<Integer, String>> auctionSlots = new ConcurrentHashMap<>();
    private final Map<UUID, Map<Integer, Integer>> auctionItemSlots = new ConcurrentHashMap<>();
    private final Map<UUID, AuctionSelection> pendingAuction = new ConcurrentHashMap<>();
    private static final String TRADE_MENU = "§6§lTROCA SEGURA";
    private static final String AUCTION_MENU = "§e§lLEILÃO DOS JOGADORES";
    private static final String TRADE_TARGET_MENU = "§6§lESCOLHA QUEM TROCAR";
    private static final String TRADE_REQUEST_MENU = "§6§lPEDIDOS DE TROCA";
    private static final String BANK_MENU = "§e§lBANCO";
    private static final String PROFILE_MENU = "§6§lMEU PERFIL";
    private static final String TAG_ADMIN_MENU = "§6§lADMINISTRAR TAGS";
    private static final String TAG_EDIT_MENU = "§e§lCONFIGURAR TAG DO JOGADOR";
    private static final String RANKINGS_MENU = "§e§lRANKINGS TOP 10";
    private static final String PAY_TARGET_MENU = "§6§lESCOLHA O JOGADOR";
    private static final String PAY_AMOUNT_MENU = "§6§lVALOR DA TRANSFERÊNCIA";
    private final Map<UUID, UUID> pendingPayTarget = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> selectedTagTarget = new ConcurrentHashMap<>();
    private final Map<UUID, Map<Integer, UUID>> tagAdminTargets = new ConcurrentHashMap<>();
    private final Map<UUID, Map<Integer, UUID>> adminStatMenuTargets = new ConcurrentHashMap<>();

    private final Map<UUID, UUID> adminInventoryTargets = new ConcurrentHashMap<>();
    private final Map<UUID, Map<Integer, UUID>> adminInventoryTargetSlots = new ConcurrentHashMap<>();
    private final Map<UUID, Map<Integer, String>> adminUnbanTargets = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> adminUnbanPages = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> adminStatTargets = new ConcurrentHashMap<>();
    private static final String AUCTION_ITEM_MENU = "§e§lESCOLHA O ITEM";
    private static final String AUCTION_PRICE_MENU = "§e§lDEFINIR PREÇO";
    private record AuctionSelection(int sourceSlot, ItemStack item) {}
    private static final class TradeSession {
        final UUID a, b; final Map<UUID, List<ItemStack>> offers = new HashMap<>(); final Set<UUID> accepted = new HashSet<>();
        TradeSession(UUID a, UUID b) { this.a=a; this.b=b; offers.put(a,new ArrayList<>()); offers.put(b,new ArrayList<>()); }
        UUID other(UUID id) { return id.equals(a) ? b : a; }
    }
    private static final String SHOP_SEARCH_MENU = "§e§lCATÁLOGO DA LOJA";
    private static final String BACK_BUTTON = "§c§lVOLTAR";
    private record ShopProduct(Material material, String name, double price, String category, boolean limited) {}
    private record SaleSelection(int sourceSlot, ItemStack item) {}
    private static final List<String> SHOP_CATEGORIES_LIST = List.of("Minérios", "Construção", "Madeiras", "Agricultura", "Alimentos", "Redstone", "Equipamentos", "Nether e End", "Decoração", "Utilidades", "Especiais", "Diversos");
    private static final List<ShopProduct> BASE_SHOP_PRODUCTS = List.of(
        new ShopProduct(Material.COAL,"Carvão",8,"Minérios",false), new ShopProduct(Material.RAW_IRON,"Ferro bruto",16,"Minérios",false),
        new ShopProduct(Material.IRON_INGOT,"Ferro",20,"Minérios",false), new ShopProduct(Material.RAW_GOLD,"Ouro bruto",28,"Minérios",false),
        new ShopProduct(Material.GOLD_INGOT,"Ouro",35,"Minérios",false), new ShopProduct(Material.COPPER_INGOT,"Cobre",12,"Minérios",false),
        new ShopProduct(Material.REDSTONE,"Redstone",12,"Minérios",false), new ShopProduct(Material.LAPIS_LAZULI,"Lápis-lazúli",15,"Minérios",false),
        new ShopProduct(Material.EMERALD,"Esmeralda",100,"Minérios",false), new ShopProduct(Material.DIAMOND,"Diamante",150,"Minérios",false),
        new ShopProduct(Material.COBBLESTONE,"Pedregulho",2,"Construção",false), new ShopProduct(Material.STONE,"Pedra",4,"Construção",false),
        new ShopProduct(Material.OAK_LOG,"Tronco de carvalho",10,"Construção",false), new ShopProduct(Material.GLASS,"Vidro",6,"Construção",false),
        new ShopProduct(Material.BRICKS,"Tijolos",20,"Construção",false), new ShopProduct(Material.SAND,"Areia",4,"Construção",false),
        new ShopProduct(Material.GRAVEL,"Cascalho",4,"Construção",false), new ShopProduct(Material.OBSIDIAN,"Obsidiana",80,"Construção",false),
        new ShopProduct(Material.WHEAT_SEEDS,"Sementes",2,"Agricultura",false), new ShopProduct(Material.WHEAT,"Trigo",5,"Agricultura",false),
        new ShopProduct(Material.CARROT,"Cenoura",4,"Agricultura",false), new ShopProduct(Material.POTATO,"Batata",4,"Agricultura",false),
        new ShopProduct(Material.BEETROOT_SEEDS,"Sementes de beterraba",3,"Agricultura",false), new ShopProduct(Material.SUGAR_CANE,"Cana-de-açúcar",6,"Agricultura",false),
        new ShopProduct(Material.PUMPKIN,"Abóbora",12,"Agricultura",false), new ShopProduct(Material.BREAD,"Pão",8,"Alimentos",false),
        new ShopProduct(Material.COOKED_BEEF,"Carne assada",18,"Alimentos",false), new ShopProduct(Material.COOKED_CHICKEN,"Frango assado",14,"Alimentos",false),
        new ShopProduct(Material.BAKED_POTATO,"Batata assada",7,"Alimentos",false), new ShopProduct(Material.APPLE,"Maçã",6,"Alimentos",false),
        new ShopProduct(Material.GOLDEN_CARROT,"Cenoura dourada",35,"Alimentos",false), new ShopProduct(Material.TORCH,"Tocha",2,"Utilidades",false),
        new ShopProduct(Material.CHEST,"Baú",15,"Utilidades",false), new ShopProduct(Material.CRAFTING_TABLE,"Bancada",10,"Utilidades",false),
        new ShopProduct(Material.FURNACE,"Fornalha",15,"Utilidades",false), new ShopProduct(Material.BUCKET,"Balde",40,"Utilidades",false),
        new ShopProduct(Material.WATER_BUCKET,"Balde de água",55,"Utilidades",false), new ShopProduct(Material.ANVIL,"Bigorna",180,"Utilidades",false),
        new ShopProduct(Material.ENDER_PEARL,"Pérola do Ender",60,"Especiais",true), new ShopProduct(Material.NAME_TAG,"Etiqueta",120,"Especiais",true),
        new ShopProduct(Material.SADDLE,"Sela",150,"Especiais",true), new ShopProduct(Material.EXPERIENCE_BOTTLE,"Frasco de experiência",100,"Especiais",true),
        new ShopProduct(Material.QUARTZ, "Quartzo", 18, "Minérios", false),
        new ShopProduct(Material.AMETHYST_SHARD, "Fragmento de ametista", 22, "Minérios", false),
        new ShopProduct(Material.RAW_COPPER, "Cobre bruto", 8, "Minérios", false),
        new ShopProduct(Material.COPPER_BLOCK, "Bloco de cobre", 75, "Minérios", false),
        new ShopProduct(Material.IRON_BLOCK, "Bloco de ferro", 175, "Minérios", false),
        new ShopProduct(Material.GOLD_BLOCK, "Bloco de ouro", 300, "Minérios", false),
        new ShopProduct(Material.DIAMOND_BLOCK, "Bloco de diamante", 1350, "Minérios", false),
        new ShopProduct(Material.EMERALD_BLOCK, "Bloco de esmeralda", 900, "Minérios", false),
        new ShopProduct(Material.NETHERITE_SCRAP, "Fragmento de netherita", 900, "Minérios", true),
        new ShopProduct(Material.NETHERITE_INGOT, "Barra de netherita", 3600, "Minérios", true),
        new ShopProduct(Material.OAK_PLANKS, "Tábuas de carvalho", 3, "Construção", false),
        new ShopProduct(Material.SPRUCE_LOG, "Tronco de pinheiro", 10, "Construção", false),
        new ShopProduct(Material.SPRUCE_PLANKS, "Tábuas de pinheiro", 3, "Construção", false),
        new ShopProduct(Material.BIRCH_LOG, "Tronco de bétula", 10, "Construção", false),
        new ShopProduct(Material.BIRCH_PLANKS, "Tábuas de bétula", 3, "Construção", false),
        new ShopProduct(Material.STONE_BRICKS, "Tijolos de pedra", 8, "Construção", false),
        new ShopProduct(Material.DEEPSLATE, "Ardósia", 5, "Construção", false),
        new ShopProduct(Material.DEEPSLATE_BRICKS, "Tijolos de ardósia", 9, "Construção", false),
        new ShopProduct(Material.ANDESITE, "Andesito", 4, "Construção", false),
        new ShopProduct(Material.DIORITE, "Diorito", 4, "Construção", false),
        new ShopProduct(Material.GRANITE, "Granito", 4, "Construção", false),
        new ShopProduct(Material.MOSS_BLOCK, "Bloco de musgo", 15, "Construção", false),
        new ShopProduct(Material.GLASS_PANE, "Painel de vidro", 3, "Construção", false),
        new ShopProduct(Material.WHITE_WOOL, "Lã branca", 12, "Construção", false),
        new ShopProduct(Material.TERRACOTTA, "Terracota", 10, "Construção", false),
        new ShopProduct(Material.MELON, "Melancia", 8, "Agricultura", false),
        new ShopProduct(Material.MELON_SLICE, "Fatia de melancia", 2, "Agricultura", false),
        new ShopProduct(Material.COCOA_BEANS, "Sementes de cacau", 5, "Agricultura", false),
        new ShopProduct(Material.BAMBOO, "Bambu", 3, "Agricultura", false),
        new ShopProduct(Material.CACTUS, "Cacto", 5, "Agricultura", false),
        new ShopProduct(Material.KELP, "Alga", 3, "Agricultura", false),
        new ShopProduct(Material.NETHER_WART, "Fungo do Nether", 14, "Agricultura", false),
        new ShopProduct(Material.BROWN_MUSHROOM, "Cogumelo marrom", 4, "Agricultura", false),
        new ShopProduct(Material.RED_MUSHROOM, "Cogumelo vermelho", 4, "Agricultura", false),
        new ShopProduct(Material.HONEYCOMB, "Favo de mel", 18, "Agricultura", false),
        new ShopProduct(Material.COOKED_PORKCHOP, "Costeleta assada", 16, "Alimentos", false),
        new ShopProduct(Material.COOKED_MUTTON, "Carneiro assado", 15, "Alimentos", false),
        new ShopProduct(Material.COOKED_RABBIT, "Coelho assado", 14, "Alimentos", false),
        new ShopProduct(Material.COOKIE, "Biscoito", 3, "Alimentos", false),
        new ShopProduct(Material.CAKE, "Bolo", 45, "Alimentos", false),
        new ShopProduct(Material.PUMPKIN_PIE, "Torta de abóbora", 18, "Alimentos", false),
        new ShopProduct(Material.GOLDEN_APPLE, "Maçã dourada", 180, "Alimentos", true),
        new ShopProduct(Material.DRIED_KELP, "Alga seca", 3, "Alimentos", false),
        new ShopProduct(Material.ARROW, "Flecha", 4, "Utilidades", false),
        new ShopProduct(Material.SHIELD, "Escudo", 90, "Utilidades", false),
        new ShopProduct(Material.FISHING_ROD, "Vara de pesca", 35, "Utilidades", false),
        new ShopProduct(Material.SHEARS, "Tesoura", 35, "Utilidades", false),
        new ShopProduct(Material.FLINT_AND_STEEL, "Pederneira", 40, "Utilidades", false),
        new ShopProduct(Material.COMPASS, "Bússola", 50, "Utilidades", false),
        new ShopProduct(Material.CLOCK, "Relógio", 65, "Utilidades", false),
        new ShopProduct(Material.LEAD, "Laço", 30, "Utilidades", false),
        new ShopProduct(Material.ITEM_FRAME, "Moldura", 20, "Utilidades", false),
        new ShopProduct(Material.ENDER_CHEST, "Baú do Ender", 500, "Utilidades", true),
        new ShopProduct(Material.TOTEM_OF_UNDYING, "Totem da imortalidade", 1800, "Especiais", true),
        new ShopProduct(Material.ELYTRA, "Élitros", 5000, "Especiais", true),
        new ShopProduct(Material.SHULKER_SHELL, "Casco de shulker", 650, "Especiais", true),
        new ShopProduct(Material.TRIDENT, "Tridente", 2400, "Especiais", true),
        new ShopProduct(Material.HEART_OF_THE_SEA, "Coração do mar", 1200, "Especiais", true)
    );

    private static final List<ShopProduct> SHOP_PRODUCTS = buildShopProducts();

    private static boolean isNetheriteGear(Material material) {
        return material.name().startsWith("NETHERITE_")
                && !material.name().equals("NETHERITE_UPGRADE_SMITHING_TEMPLATE");
    }

    private static List<ShopProduct> buildShopProducts() {
        List<ShopProduct> products = new ArrayList<>(BASE_SHOP_PRODUCTS);
        products.removeIf(product -> isNetheriteGear(product.material()));
        Set<Material> used = new HashSet<>();
        for (ShopProduct product : products) used.add(product.material());
        for (Material material : Material.values()) {
            if (products.size() >= 500) break;
            String key = material.name();
            if (!material.isItem() || material.isAir() || isNetheriteGear(material) || key.endsWith("_SPAWN_EGG")
                    || Set.of("RECOVERY_COMPASS", "ENCHANTED_GOLDEN_APPLE", "BEDROCK", "BARRIER", "COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK", "REPEATING_COMMAND_BLOCK", "STRUCTURE_BLOCK", "STRUCTURE_VOID", "JIGSAW", "SPAWNER", "END_PORTAL_FRAME", "DEBUG_STICK", "KNOWLEDGE_BOOK", "LIGHT", "REINFORCED_DEEPSLATE").contains(key)
                    || used.contains(material)) continue;
            String category = shopCategory(material);
            double price = shopPrice(material, category);
            boolean limited = price >= 1200 || key.contains("NETHERITE") || key.contains("TOTEM") || key.equals("ELYTRA") || key.equals("END_CRYSTAL");
            products.add(new ShopProduct(material, prettyMaterialName(material), price, category, limited));
            used.add(material);
        }
        return List.copyOf(products.subList(0, Math.min(500, products.size())));
    }

    private static String prettyMaterialName(Material material) {
        String[] parts = material.name().toLowerCase(Locale.ROOT).split("_");
        StringJoiner name = new StringJoiner(" ");
        for (String part : parts) name.add(part.isEmpty() ? part : Character.toUpperCase(part.charAt(0)) + part.substring(1));
        return name.toString();
    }

    private static String shopCategory(Material material) {
        String n = material.name();
        if (n.contains("SWORD") || n.contains("PICKAXE") || n.contains("AXE") || n.contains("SHOVEL") || n.contains("HOE") || n.contains("HELMET") || n.contains("CHESTPLATE") || n.contains("LEGGINGS") || n.contains("BOOTS") || n.contains("BOW") || n.contains("CROSSBOW") || n.contains("TRIDENT") || n.contains("SHIELD") || n.contains("ARMOR") || n.contains("MACE")) return "Equipamentos";
        if (n.contains("NETHERITE") || n.contains("NETHER") || n.contains("END_STONE") || n.contains("PURPUR") || n.contains("CHORUS") || n.contains("SHULKER") || n.contains("ENDER")) return "Nether e End";
        if (n.contains("CRAFTER")) return "Redstone";
        if (n.contains("ORE") || n.contains("INGOT") || n.contains("NUGGET") || n.startsWith("RAW_") || n.contains("DIAMOND") || n.contains("EMERALD") || n.contains("LAPIS") || n.contains("REDSTONE") || n.contains("QUARTZ") || n.contains("AMETHYST") || n.contains("COPPER")) return "Minérios";
        if (material.isEdible()) return "Alimentos";
        if (n.contains("LOG") || n.contains("WOOD") || n.contains("PLANK") || n.contains("FENCE") || n.contains("DOOR") || n.contains("TRAPDOOR") || n.contains("SIGN") || n.contains("BOAT") || n.contains("CHEST_BOAT")) return "Madeiras";
        if (n.contains("SEED") || n.contains("WHEAT") || n.contains("CARROT") || n.contains("POTATO") || n.contains("BEETROOT") || n.contains("SUGAR_CANE") || n.contains("PUMPKIN") || n.contains("MELON") || n.contains("CROP") || n.contains("SAPLING") || n.contains("FUNGUS") || n.contains("MUSHROOM") || n.contains("BAMBOO") || n.contains("CACTUS") || n.contains("KELP") || n.contains("WART")) return "Agricultura";
        if (n.contains("REDSTONE") || n.contains("REPEATER") || n.contains("COMPARATOR") || n.contains("PISTON") || n.contains("OBSERVER") || n.contains("HOPPER") || n.contains("DISPENSER") || n.contains("DROPPER") || n.contains("RAIL") || n.contains("LEVER") || n.contains("BUTTON") || n.contains("PRESSURE_PLATE") || n.contains("DAYLIGHT")) return "Redstone";
        if (n.contains("SWORD") || n.contains("PICKAXE") || n.contains("AXE") || n.contains("SHOVEL") || n.contains("HOE") || n.contains("HELMET") || n.contains("CHESTPLATE") || n.contains("LEGGINGS") || n.contains("BOOTS") || n.contains("BOW") || n.contains("CROSSBOW") || n.contains("TRIDENT") || n.contains("SHIELD") || n.contains("ARMOR") || n.contains("MACE")) return "Equipamentos";
        if (n.contains("WOOL") || n.contains("CARPET") || n.contains("GLASS") || n.contains("BANNER") || n.contains("PANE") || n.contains("CANDLE") || n.contains("FLOWER") || n.contains("POT") || n.contains("PAINTING") || n.contains("FRAME") || n.contains("HEAD") || n.contains("SKULL") || n.contains("CORAL") || n.contains("DECOR")) return "Decoração";
        if (n.contains("STONE") || n.contains("BRICK") || n.contains("SAND") || n.contains("DIRT") || n.contains("GRAVEL") || n.contains("CONCRETE") || n.contains("TERRACOTTA") || n.contains("SLAB") || n.contains("STAIRS") || n.contains("WALL") || n.contains("OBSIDIAN") || n.contains("ICE") || n.contains("SNOW")) return "Construção";
        if (n.contains("FISH") || n.contains("BOAT") || n.contains("MINECART") || n.contains("SADDLE") || n.contains("RAIL") || n.contains("LEAD")) return "Utilidades";
        if (n.contains("TOTEM") || n.contains("ELYTRA") || n.contains("BEACON") || n.contains("DRAGON") || n.contains("NETHER_STAR")) return "Especiais";
        return "Diversos";
    }

    private static double shopPrice(Material material, String category) {
        String n = material.name();
        if (n.contains("NETHERITE")) return 3200;
        if (n.contains("TOTEM")) return 1800;
        if (n.equals("ELYTRA")) return 5000;
        if (n.equals("MACE")) return 2500;
        if (category.equals("Equipamentos")) return n.contains("NETHERITE") ? 3200 : n.contains("DIAMOND") ? 900 : n.contains("IRON") ? 180 : 45;
        if (n.equals("BEACON") || n.equals("NETHER_STAR")) return 1500;
        if (n.equals("END_CRYSTAL")) return 800;
        if (n.equals("SHULKER_BOX")) return 1200;
        if (n.equals("RESPAWN_ANCHOR")) return 250;
        if (n.equals("TNT")) return 35;
        if (n.contains("DIAMOND")) return 150;
        if (n.contains("EMERALD")) return 100;
        if (n.contains("GOLD")) return 35;
        if (n.contains("IRON")) return 20;
        if (n.contains("ANCIENT_DEBRIS")) return 900;
        if (category.equals("Alimentos") || category.equals("Agricultura")) return 5;
        if (category.equals("Especiais")) return 350;
        if (category.equals("Minérios")) return 18;
        if (category.equals("Decoração")) return 12;
        if (category.equals("Redstone")) return 16;
        return 6;
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        ResourcePackInstaller.install(this);
        Bukkit.getScheduler().runTaskLater(this, () -> ResourcePackInstaller.install(this), 40L);
        if (!getConfig().contains("shop.daily-sell-limit")) {
            getConfig().set("shop.daily-sell-limit", 25000.0);
            saveConfig();
        }

        compassKey = new NamespacedKey(this, "main_compass");
        adminCompassKey = new NamespacedKey(this, "admin_compass");
        npcTypeKey = new NamespacedKey(this, "ess_npc_type");
        customToolKey = new NamespacedKey(this, "exclusive_tool");

        Bukkit.getPluginManager().registerEvents(this, this);
        checkForWorldReset();
        Bukkit.getScheduler().runTask(this, () -> {
            for (Player online : Bukkit.getOnlinePlayers()) { giveCompass(online); giveAdminCompass(online); }
            refreshAllNameplates();
        });

        String[] commands = {
                "ess", "essformclick", "tpa", "tpahere", "tpaccept", "tpdeny", "procurados", "contratos", "tesouro", "givegemas",
                "sethome", "home", "delhome",
                "setwarp", "warp", "delwarp",
                "clan", "bal", "pay", "shop",
                "topmoney", "topkills", "setmoney", "tagadmin", "reputacao", "bank", "trade", "auction", "shopadmin"
        };

        for (String name : commands) {
            PluginCommand command = getCommand(name);
            if (command != null) {
                command.setExecutor(this);
            }
        }

        getServer().getScheduler().runTaskTimer(this, this::updateCombatTimers, 20L, 20L);
        getServer().getScheduler().runTaskTimer(this, this::refreshSidebarAll, 40L, 40L);
        getServer().getScheduler().runTaskTimer(this, this::refreshNpcHolograms, 20L * 30, 20L * 30);
        getServer().getScheduler().runTaskTimer(this, this::saveConfig, 20L * 60 * 5, 20L * 60 * 5);
        getLogger().info("CsdprbsMc Essentials iniciado! Loja carregada com " + SHOP_PRODUCTS.size() + " itens.");
    }

    @Override
    public void onDisable() {
        for (Player online : Bukkit.getOnlinePlayers()) {
            getConfig().set("players." + id(online) + ".playedHours", online.getStatistic(org.bukkit.Statistic.PLAY_ONE_MINUTE) / 72000.0);
        }
        saveConfig();
    }

    private void handleMainMenuChoice(Player p, int choice) {
        switch (choice) {
            case 0 -> openTpaMenu(p);
            case 1 -> openHomeMenu(p);
            case 2 -> openWarpMenu(p);
            case 3 -> openClanMenu(p);
            case 4 -> msg(p, "Consulte os hologramas Top Kills e Top Money.");
            case 5 -> openShop(p);
            case 6 -> openMissions(p);
            case 7 -> openBountyMenu(p);
            case 8 -> openContractMenu(p);
            case 9 -> openShop(p);
            case 10 -> teleportBack(p);
            default -> { }
        }
    }

    private void msg(Player p, String text) {
        p.sendMessage("§6[CsdprbsMc] §f" + text);
    }

    private String id(Player p) {
        return p.getUniqueId().toString();
    }

    private double gems(Player p) {
        return getConfig().getDouble("players." + id(p) + ".gems", 0.0);
    }

    private void setGems(Player p, double amount) {
        getConfig().set("players." + id(p) + ".gems", Math.max(0.0, amount));
        saveConfig();
        refreshPlayerTags();
        refreshSidebarAll();
    }

    private void addGems(Player p, double amount) {
        if (amount <= 0 || !Double.isFinite(amount)) return;
        setGems(p, gems(p) + amount);
    }

    private double money(Player p) {
        return getConfig().getDouble("players." + id(p) + ".money", 100);
    }

    private void money(Player p, double amount) {
        getConfig().set("players." + id(p) + ".money", amount);
        saveConfig();
        refreshPlayerTags();
        refreshNpcHolograms();
    }

    private void addMoney(Player p, double amount) {
        money(p, money(p) + amount);
    }

    private void giveCompass(Player p) {
        for (ItemStack item : p.getInventory().getContents()) {
            if (isCompass(item)) {
                return;
            }
        }

        ItemStack compass = new ItemStack(Material.RECOVERY_COMPASS);
        ItemMeta meta = compass.getItemMeta();

        meta.setDisplayName("§e§lCSDPRBSMC MENU");
        meta.setLore(List.of("§7Clique para abrir o menu"));
        meta.getPersistentDataContainer().set(
                compassKey, PersistentDataType.BYTE, (byte) 1
        );

        org.bukkit.enchantments.Enchantment glow = org.bukkit.enchantments.Enchantment.getByKey(NamespacedKey.minecraft("unbreaking"));
        if (glow != null) meta.addEnchant(glow, 1, true);
        compass.setItemMeta(meta);
        int slot = p.getInventory().firstEmpty();
        if (slot == -1) {
            msg(p, "Seu inventário está cheio. Libere um espaço para receber a bússola do menu.");
            return;
        }
        p.getInventory().setItem(slot, compass);
    }

    private boolean isCompass(ItemStack item) {
        if (item == null || item.getType() != Material.RECOVERY_COMPASS) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();

        if (meta == null) return false;
        // Geyser pode não preservar o PDC no caminho de interação Bedrock;
        // o nome exclusivo da bússola funciona como identificação secundária.
        return meta.getPersistentDataContainer().has(compassKey, PersistentDataType.BYTE)
                || (meta.hasDisplayName()
                    && org.bukkit.ChatColor.stripColor(meta.getDisplayName())
                            .equalsIgnoreCase("CSDPRBSMC MENU"));
    }

    @EventHandler
    public void quit(PlayerQuitEvent event) {
        Player leavingPlayer = event.getPlayer();
        event.quitMessage(LegacyComponentSerializer.legacySection().deserialize(playerTag(leavingPlayer) + " §f§l" + leavingPlayer.getName() + clanTag(leavingPlayer) + " §esaiu do servidor."));
        UUID leaving = leavingPlayer.getUniqueId();
        formMenuSessions.remove(leaving);
        pendingClanRename.remove(leaving);
        pendingAdminEventName.remove(leaving);
        selectedTagTarget.remove(leaving);
        adminStatTargets.remove(leaving);
        adminInventoryTargets.remove(leaving);
        adminUnbanPages.remove(leaving);
        adminUnbanTargets.remove(leaving);
        adminInventoryTargetSlots.remove(leaving);
        adminStatMenuTargets.remove(leaving);
        tagAdminTargets.remove(leaving);
        pendingPayTarget.remove(leaving);
        pendingAuction.remove(leaving);
        tagCache.remove(leaving);
        sidebarEntries.remove(leaving);
        Bukkit.getScheduler().runTaskLater(this, this::refreshAllNameplates, 1L);
        cancelTrade(event.getPlayer(), "Um jogador saiu do servidor.");
        org.bukkit.scheduler.BukkitTask backTask = pendingBackTasks.remove(leaving);
        if (backTask != null) backTask.cancel();
        applyCombatLog(event.getPlayer());
        combatUntil.remove(leaving); combatOpponent.remove(leaving);
        selectedHomes.remove(leaving);
        pendingSale.remove(leaving);
        pendingSaleSlot.remove(leaving);
        saleMenuSelections.remove(leaving);
        tpaHere.remove(leaving);
        tpaMode.remove(leaving);
        tradeRequests.remove(leaving); tradeRequests.values().removeIf(value -> value.equals(leaving));
        auctionSlots.remove(leaving);
        shopPages.remove(leaving);
        pendingClanApplication.remove(leaving);
        pendingBountyTarget.remove(leaving);
        selectedClanMember.remove(leaving);
        pendingClanColorPart.remove(leaving);
        getConfig().set("players." + leaving + ".playedHours", leavingPlayer.getStatistic(org.bukkit.Statistic.PLAY_ONE_MINUTE) / 72000.0);
        saveConfig();
        event.getPlayer().setCustomName(null);
        event.getPlayer().setCustomNameVisible(false);
        tpa.entrySet().removeIf(entry -> entry.getKey().equals(leaving) || entry.getValue().equals(leaving));
        tpaCreated.keySet().removeIf(target -> !tpa.containsKey(target));
        tpaHere.keySet().removeIf(target -> !tpa.containsKey(target));
    }

    @EventHandler
    public void join(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        event.joinMessage(LegacyComponentSerializer.legacySection().deserialize(playerTag(p) + " §f§l" + p.getName() + clanTag(p) + " §eentrou no servidor."));

        Bukkit.getScheduler().runTask(this, () -> {
            giveCompass(p);
            giveAdminCompass(p);
            killStreaks.put(p.getUniqueId(), getConfig().getInt("players." + id(p) + ".killStreak", 0));
            if (getConfig().getBoolean("players." + id(p) + ".backUsedOnce", false)) backUsedOnce.add(p.getUniqueId());
            updatePlayerTag(p);
            Bukkit.getScheduler().runTaskLater(this, this::refreshAllNameplates, 20L);
            Bukkit.getScheduler().runTaskLater(this, this::refreshAllNameplates, 60L);

            getConfig().set(
                    "players." + id(p) + ".name",
                    p.getName()
            );

            if (!getConfig().contains("players." + id(p) + ".money")) {
                money(p, 100);
            }

            saveConfig();
            refreshAllNameplates();
        });
    }

    @EventHandler
    public void respawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTask(this, () -> giveCompass(event.getPlayer()));
    }

    @EventHandler
    public void interact(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL) return;
        Player player = event.getPlayer();
        ItemStack used = event.getItem();
        boolean menuCompass = isCompass(used)
                || isCompass(player.getInventory().getItemInMainHand())
                || isCompass(player.getInventory().getItemInOffHand());
        if (!menuCompass) return;
        event.setCancelled(true);
        openMenu(player);
    }

    @EventHandler
    public void drop(PlayerDropItemEvent event) {
        if (isCompass(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void clickCompass(InventoryClickEvent event) {
        if (isCompass(event.getCurrentItem()) || isCompass(event.getCursor()) ||
                (event.getHotbarButton() >= 0 && isCompass(event.getWhoClicked().getInventory().getItem(event.getHotbarButton())))) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void dragCompass(InventoryDragEvent event) {
        if (isCompass(event.getOldCursor())) {
            event.setCancelled(true);
            return;
        }
        if (isAdminCompass(event.getOldCursor())) {
            int topSize = event.getView().getTopInventory().getSize();
            if (event.getRawSlots().stream().anyMatch(slot -> slot < topSize)) event.setCancelled(true);
        }
    }

    @EventHandler
    public void protectAdminCompassInventory(InventoryClickEvent event) {
        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();
        ItemStack hotbar = event.getHotbarButton() >= 0
                ? event.getWhoClicked().getInventory().getItem(event.getHotbarButton()) : null;
        boolean involvesAdminCompass = isAdminCompass(current) || isAdminCompass(cursor) || isAdminCompass(hotbar);
        if (!involvesAdminCompass) return;

        boolean clickingOwnInventory = event.getClickedInventory() == event.getWhoClicked().getInventory();
        boolean shiftTransfer = event.isShiftClick();
        boolean movingIntoContainer = event.getClickedInventory() != null
                && event.getClickedInventory() != event.getWhoClicked().getInventory();
        boolean hotbarSwapIntoContainer = event.getClickedInventory() != null
                && event.getClickedInventory() != event.getWhoClicked().getInventory()
                && event.getHotbarButton() >= 0 && isAdminCompass(hotbar);

        if (!clickingOwnInventory || shiftTransfer || movingIntoContainer || hotbarSwapIntoContainer) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void protectAdminCompassDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(this::isAdminCompass);
    }

    @EventHandler
    public void restoreAdminCompassRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTask(this, () -> giveAdminCompass(event.getPlayer()));
    }

    @EventHandler
    public void death(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        org.bukkit.scheduler.BukkitTask pendingBack = pendingBackTasks.remove(victim.getUniqueId());
        if (pendingBack != null) pendingBack.cancel();
        Player killer = victim.getKiller();

        if (killer != null && !killer.equals(victim)) {
            progressGemMissions(killer, "playerkills", 1);
            String path = "players." + id(killer) + ".kills";

            getConfig().set(path, getConfig().getInt(path) + 1);
            saveConfig();
            double reward = 100.0;
            addMoney(killer, reward);
            refreshPlayerTags();
            msg(killer, "Você ganhou §a$100 §fpor uma kill!");
            addReputation(killer, 1); addReputation(victim, -1);
            // A vítima morreu, mas o vencedor continua em combate até o cronômetro zerar.
            combatUntil.remove(victim.getUniqueId());
            combatOpponent.remove(victim.getUniqueId());
            combatOpponent.remove(killer.getUniqueId());
        }

        combatUntil.remove(victim.getUniqueId());
        combatOpponent.remove(victim.getUniqueId());
        // Não remove o CombatLog do assassino: a contagem dele termina pelo timer.

        if (killer != null && !killer.equals(victim)) {
            String bountyPath = "bounties." + victim.getUniqueId();
            double bounty = getConfig().getDouble(bountyPath + ".reward", 0);
            if (bounty > 0) {
                addMoney(killer, bounty);
                getConfig().set(bountyPath, null); saveConfig();
                msg(killer, "§6Você recebeu $" + bounty + " pela recompensa de " + victim.getName() + "!");
                msg(victim, "Sua recompensa foi reclamada por " + killer.getName() + ".");
            }
        }
        Location deathLocation = victim.getLocation();
        String backPath = "death-back." + id(victim);
        getConfig().set(backPath + ".world", deathLocation.getWorld().getName());
        getConfig().set(backPath + ".x", deathLocation.getX());
        getConfig().set(backPath + ".y", deathLocation.getY());
        getConfig().set(backPath + ".z", deathLocation.getZ());
        getConfig().set(backPath + ".yaw", deathLocation.getYaw());
        getConfig().set(backPath + ".pitch", deathLocation.getPitch());
        getConfig().set(backPath + ".time", System.currentTimeMillis());
        saveConfig();
        msg(victim, "§eSeu local de morte foi salvo! Use §aBACK §ena bússola para voltar em até 30 minutos.");
        event.getDrops().removeIf(this::isCompass);
        Bukkit.getScheduler().runTaskLater(this, this::refreshAllNameplates, 1L);
        Bukkit.getScheduler().runTaskLater(this, this::refreshSidebarAll, 1L);
    }

    private String memberTag() {
        return "§8[§e§lMEMBRO§8]";
    }

    private void addReputation(Player player, int amount) {
        String path = "players." + id(player) + ".reputation";
        getConfig().set(path, getConfig().getInt(path) + amount); saveConfig();
    }
    private boolean inCombat(Player player) {
        Long until = combatUntil.get(player.getUniqueId()); return until != null && until > System.currentTimeMillis();
    }
    private void startCombat(Player a, Player b) {
        long expiry = System.currentTimeMillis() + 15_000L;
        boolean newA = !inCombat(a), newB = !inCombat(b);
        combatUntil.put(a.getUniqueId(), expiry); combatUntil.put(b.getUniqueId(), expiry);
        combatOpponent.put(a.getUniqueId(), b.getUniqueId()); combatOpponent.put(b.getUniqueId(), a.getUniqueId());
        if (newA) { msg(a, "§c§lVocê está em PvP! Fugir resultará em derrota e perda dos itens."); a.sendTitle("§c§lEM COMBATE", "§fNão fuja!", 5, 35, 10); }
        if (newB) { msg(b, "§c§lVocê está em PvP! Fugir resultará em derrota e perda dos itens."); b.sendTitle("§c§lEM COMBATE", "§fNão fuja!", 5, 35, 10); }
    }
    private void updateCombatTimers() {
        long now = System.currentTimeMillis();
        for (UUID uuid : new HashSet<>(combatUntil.keySet())) {
            Long until = combatUntil.get(uuid); if (until == null) continue;
            if (until <= now) { combatUntil.remove(uuid); combatOpponent.remove(uuid); Player p = Bukkit.getPlayer(uuid); if (p != null) msg(p, "§aVocê saiu de combate."); }
            else { Player p = Bukkit.getPlayer(uuid); if (p != null) p.sendActionBar(LegacyComponentSerializer.legacySection().deserialize("§cEm combate: §f" + Math.max(1, (until-now+999)/1000) + "s")); }
        }
    }
    private void applyCombatLog(Player quitter) {
        if (!inCombat(quitter)) return;
        UUID opponentId = combatOpponent.get(quitter.getUniqueId());
        Player opponent = opponentId == null ? null : Bukkit.getPlayer(opponentId);
        Location at = quitter.getLocation();
        for (ItemStack item : quitter.getInventory().getStorageContents()) if (item != null && !item.getType().isAir() && !isCompass(item) && !isAdminCompass(item)) at.getWorld().dropItemNaturally(at, item.clone());
        for (ItemStack item : quitter.getInventory().getArmorContents()) if (item != null && !item.getType().isAir()) at.getWorld().dropItemNaturally(at, item.clone());
        ItemStack offhand = quitter.getInventory().getItemInOffHand();
        if (offhand != null && !offhand.getType().isAir() && !isCompass(offhand) && !isAdminCompass(offhand)) at.getWorld().dropItemNaturally(at, offhand.clone());
        quitter.getInventory().clear();
        quitter.getInventory().setArmorContents(null);
        quitter.getInventory().setItemInOffHand(null);
        if (opponent != null) {
            String kp = "players." + id(opponent) + ".kills";
            getConfig().set(kp, getConfig().getInt(kp) + 1);
            int streak = getConfig().getInt("players." + id(opponent) + ".killStreak", 0) + 1;
            getConfig().set("players." + id(opponent) + ".killStreak", streak);
            killStreaks.put(opponent.getUniqueId(), streak);
            double reward = 100.0 + Math.max(0, streak - 1) * 25.0;
            addMoney(opponent, reward);
            addReputation(opponent, 1);
            addReputation(quitter, -1);
            msg(opponent, "§aVocê venceu o CombatLog e recebeu $" + String.format(Locale.US, "%.0f", reward) + "! Sequência: " + streak + ".");
            for (int milestone : new int[]{10, 20, 35, 50, 75, 100}) if (streak == milestone) Bukkit.broadcastMessage("§c§l[SEQUÊNCIA] §e" + opponent.getName() + " alcançou " + milestone + " kills consecutivas!");
        }
        int lost = getConfig().getInt("players." + id(quitter) + ".killStreak", 0);
        if (lost > 0) Bukkit.broadcastMessage("§c" + (opponent == null ? "O CombatLog" : opponent.getName()) + " encerrou a sequência de " + quitter.getName() + " com " + lost + " kills!");
        getConfig().set("players." + id(quitter) + ".killStreak", 0);
        killStreaks.put(quitter.getUniqueId(), 0);
        saveConfig();
        refreshPlayerTags();
        Bukkit.broadcastMessage("§c" + quitter.getName() + " abandonou um combate e perdeu os itens!");
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void trackCombat(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Player attacker = null;
        if (event.getDamager() instanceof Player direct) attacker = direct;
        else if (event.getDamager() instanceof org.bukkit.entity.Projectile projectile && projectile.getShooter() instanceof Player shooter) attacker = shooter;
        if (attacker != null && !attacker.equals(victim)) startCombat(attacker, victim);
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void blockCombatTeleports(PlayerTeleportEvent event) {
        if (!inCombat(event.getPlayer())) return;
        event.setCancelled(true);
        msg(event.getPlayer(), "§cVocê não pode fugir por teleporte enquanto estiver em combate!");
    }

    private String playerTag(Player player) {
        String custom = getConfig().getString("players." + id(player) + ".customTag");
        // A tag personalizada substitui MEMBRO; nunca são exibidas as duas juntas.
        if (custom != null && !custom.isBlank()) {
            return org.bukkit.ChatColor.translateAlternateColorCodes('&', custom) + "§r";
        }
        return memberTag();
    }

    private boolean hasValidClan(Player player) {
        String clan = getConfig().getString("players." + id(player) + ".clan");
        if (clan == null || !getConfig().contains("clans." + clan)) { if (clan != null) getConfig().set("players." + id(player) + ".clan", null); return false; }
        if (!getConfig().getStringList("clans." + clan + ".members").contains(id(player))) { getConfig().set("players." + id(player) + ".clan", null); return false; }
        return true;
    }

    private String clanTag(Player player) {
        String clan = getConfig().getString("players." + id(player) + ".clan");
        if (clan == null || clan.isBlank()) return "";
        String first = getConfig().getString("clans." + clan + ".color1", "§e");
        String second = getConfig().getString("clans." + clan + ".color2", "§6");
        StringBuilder styled = new StringBuilder(" §8[");
        for (int i = 0; i < clan.length(); i++) {
            styled.append(i % 2 == 0 ? first : second).append(clan.charAt(i));
        }
        return styled.append("§8]").toString();
    }

    private String compactMoney(double amount) {
        double abs = Math.abs(amount);
        if (abs >= 1_000_000_000) return String.format(Locale.US, "$%.2fB", amount / 1_000_000_000);
        if (abs >= 1_000_000) return String.format(Locale.US, "$%.2fM", amount / 1_000_000);
        if (abs >= 1_000) return String.format(Locale.US, "$%.2fk", amount / 1_000);
        return String.format(Locale.US, "$%.2f", amount);
    }

    private int rankOf(Player player, String stat) {
        ConfigurationSection players = getConfig().getConfigurationSection("players");
        if (players == null) return -1;
        List<Map.Entry<String, Double>> sorted = new ArrayList<>();
        for (String uuid : players.getKeys(false)) {
            double value = getConfig().getDouble("players." + uuid + "." + stat);
            if (value > 0) sorted.add(Map.entry(uuid, value));
        }
        sorted.sort(Map.Entry.<String, Double>comparingByValue().reversed());
        for (int i = 0; i < sorted.size(); i++) if (sorted.get(i).getKey().equals(id(player))) return i + 1;
        return -1;
    }

    // Calcula os rankings uma única vez por atualização, não uma vez por jogador/visualizador.
    // Isso evita o custo cúbico que existia ao reconstruir todas as placas de nome.
    private Map<String, Integer> buildRanks(String stat) {
        ConfigurationSection players = getConfig().getConfigurationSection("players");
        if (players == null) return Map.of();
        List<Map.Entry<String, Double>> sorted = new ArrayList<>();
        for (String uuid : players.getKeys(false)) {
            double value = getConfig().getDouble("players." + uuid + "." + stat, 0.0);
            if (value > 0) sorted.add(Map.entry(uuid, value));
        }
        sorted.sort(Map.Entry.<String, Double>comparingByValue().reversed()
                .thenComparing(Map.Entry::getKey));
        Map<String, Integer> ranks = new HashMap<>();
        for (int i = 0; i < sorted.size(); i++) ranks.put(sorted.get(i).getKey(), i + 1);
        return ranks;
    }

    private final Map<UUID, Scoreboard> nameplateBoards = new ConcurrentHashMap<>();

    private void updatePlayerTag(Player ignored) {
        refreshAllNameplates();
    }

    private String safeTeamText(String text) {
        if (text == null) return "";
        String value = text;
        if (value.length() > 64) value = value.substring(0, 64);
        if (!value.isEmpty() && value.charAt(value.length() - 1) == '§') value = value.substring(0, value.length() - 1);
        return value;
    }

    private void refreshAllNameplates() {
        if (Bukkit.getScoreboardManager() == null) return;
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (online.isEmpty()) return;

        // Snapshot por UUID: cada jogador recebe seus próprios dados, sem reutilizar
        // prefixos/sufixos de outro jogador e sem recalcular rankings dentro dos loops.
        Map<String, Integer> moneyRanks = buildRanks("money");
        Map<String, Integer> killRanks = buildRanks("kills");
        Map<UUID, String> prefixes = new HashMap<>();
        Map<UUID, Component> suffixes = new HashMap<>();
        Set<String> activeTeams = new HashSet<>();
        for (Player target : online) {
            String teamName = "cx" + target.getUniqueId().toString().replace("-", "").substring(0, 14);
            activeTeams.add(teamName);
            prefixes.put(target.getUniqueId(), safeTeamText(playerTag(target)));
            Component suffix = LegacyComponentSerializer.legacySection().deserialize(
                    clanTag(target) + " §7| §a" + compactMoney(money(target)));
            suffixes.put(target.getUniqueId(), suffix);
        }

        for (Player viewer : online) {
            Scoreboard board = nameplateBoards.computeIfAbsent(viewer.getUniqueId(),
                    key -> Bukkit.getScoreboardManager().getNewScoreboard());

            org.bukkit.scoreboard.Objective health = board.getObjective("csd_health");
            if (health == null) {
                health = board.registerNewObjective("csd_health", org.bukkit.scoreboard.Criteria.HEALTH,
                        LegacyComponentSerializer.legacySection().deserialize("§c❤"));
            } else {
                health.displayName(LegacyComponentSerializer.legacySection().deserialize("§c❤"));
            }
            health.setDisplaySlot(org.bukkit.scoreboard.DisplaySlot.BELOW_NAME);

            for (Player target : online) {
                String teamName = "cx" + target.getUniqueId().toString().replace("-", "").substring(0, 14);
                Team team = board.getTeam(teamName);
                if (team == null) team = board.registerNewTeam(teamName);
                team.prefix(LegacyComponentSerializer.legacySection().deserialize(prefixes.get(target.getUniqueId())));
                team.suffix(suffixes.get(target.getUniqueId()));
                team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
                team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.ALWAYS);
                Team previous = board.getEntryTeam(target.getName());
                if (previous != null && previous != team) previous.removeEntry(target.getName());
                if (!team.hasEntry(target.getName())) team.addEntry(target.getName());
            }

            for (Team old : new ArrayList<>(board.getTeams())) {
                if (old.getName().startsWith("cx") && !activeTeams.contains(old.getName())) old.unregister();
            }
            if (viewer.getScoreboard() != board) viewer.setScoreboard(board);
        }

        for (UUID uuid : new HashSet<>(nameplateBoards.keySet())) {
            if (Bukkit.getPlayer(uuid) == null) nameplateBoards.remove(uuid);
        }
        for (Player target : online) {
            target.setPlayerListName(prefixes.get(target.getUniqueId()) + " §f§l"
                    + target.getName() + clanTag(target) + "§r");
            target.setCustomName(null);
            target.setCustomNameVisible(false);
        }
    }

    private void refreshPlayerTags() {
        refreshAllNameplates();
    }

    private void refreshSidebarAll() {
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (online.isEmpty()) return;
        Map<String, Integer> moneyRanks = buildRanks("money");
        Map<String, Integer> killRanks = buildRanks("kills");
        for (Player player : online) refreshSidebar(player, moneyRanks, killRanks);
    }

    private void refreshSidebar(Player player, Map<String, Integer> moneyRanks,
                                Map<String, Integer> killRanks) {
        Scoreboard board = nameplateBoards.get(player.getUniqueId());
        if (board == null) return;
        org.bukkit.scoreboard.Objective objective = board.getObjective("csd_sidebar");
        if (objective == null) objective = board.registerNewObjective("csd_sidebar",
                org.bukkit.scoreboard.Criteria.DUMMY,
                LegacyComponentSerializer.legacySection().deserialize("§e§lCSDPBRS MC"));
        objective.displayName(LegacyComponentSerializer.legacySection().deserialize("§e§lCSDPBRS MC"));
        objective.setDisplaySlot(org.bukkit.scoreboard.DisplaySlot.SIDEBAR);
        List<String> previousEntries = sidebarEntries.getOrDefault(player.getUniqueId(), List.of());
        List<String> lines = new ArrayList<>();
        lines.add("§c§lSEMI-ANARQUIA");
        lines.add("§7 ");
        lines.add("§eAbates: §f" + getConfig().getInt("players." + id(player) + ".kills", 0));
        long playedTicks = player.getStatistic(org.bukkit.Statistic.PLAY_ONE_MINUTE);
        lines.add("§bHoras jogadas: §f" + String.format(Locale.US, "%.1f", playedTicks / 72000.0));
        lines.add("§aDinheiro: §f" + compactMoney(money(player)));
        int mr = moneyRanks.getOrDefault(id(player), -1);
        int kr = killRanks.getOrDefault(id(player), -1);
        lines.add("§dSeu ranking: §f$" + (mr > 0 ? mr : "-") + " §7/ §c⚔" + (kr > 0 ? kr : "-"));
        lines.add("§cMortes: §f" + player.getStatistic(org.bukkit.Statistic.DEATHS));
        lines.add("§6Seu clan: §f" + getConfig().getString("players." + id(player) + ".clan", "Nenhum"));
        List<String> rendered = new ArrayList<>();
        int score = lines.size();
        for (int i = 0; i < lines.size(); i++) {
            String entry = lines.get(i) + "§" + "0123456789abcdef".charAt(i);
            rendered.add(entry);
        }
        for (String old : previousEntries) if (!rendered.contains(old)) board.resetScores(old);
        for (String entry : rendered) objective.getScore(entry).setScore(score--);
        sidebarEntries.put(player.getUniqueId(), rendered);
    }

    @EventHandler
    public void refreshTagsAfterRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTask(this, () -> updatePlayerTag(event.getPlayer()));
    }

    @EventHandler
    public void refreshTagsAfterWorldChange(PlayerChangedWorldEvent event) {
        Bukkit.getScheduler().runTask(this, () -> updatePlayerTag(event.getPlayer()));
    }

    @EventHandler
    public void formatChat(AsyncChatEvent event) {
        Player source = event.getPlayer();
        if (pendingAdminEventName.contains(source.getUniqueId())) {
            event.setCancelled(true);
            String eventName = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
            Bukkit.getScheduler().runTask(this, () -> {
                if (!pendingAdminEventName.remove(source.getUniqueId())) return;
                if (!source.isOp() && !source.hasPermission("csdprbsmc.admin")) return;
                if (eventName.equalsIgnoreCase("cancelar")) {
                    msg(source, "§7Criação do evento cancelada.");
                    openAdminEventsMenu(source);
                    return;
                }
                if (eventName.isBlank() || eventName.length() > 32) {
                    msg(source, "§cNome inválido. Use de 1 a 32 caracteres.");
                    openAdminEventsMenu(source);
                    return;
                }
                getConfig().set("admin-event.name", eventName);
                getConfig().set("admin-event.active", false);
                getConfig().set("admin-event.mode", "CUSTOM");
                saveConfig();
                msg(source, "§aEvento §f" + eventName + " §acriado. Abra Configurar eventos para iniciar e ajustar.");
                openAdminEventsMenu(source);
            });
            return;
        }
        if (pendingClanRename.contains(source.getUniqueId())) {
            event.setCancelled(true);
            String newName = PlainTextComponentSerializer.plainText().serialize(event.message()).trim().toLowerCase(Locale.ROOT);
            Bukkit.getScheduler().runTask(this, () -> {
                if (!pendingClanRename.remove(source.getUniqueId())) return;
                String oldClan = getConfig().getString("players." + id(source) + ".clan");
                if (oldClan == null || !id(source).equals(getConfig().getString("clans." + oldClan + ".leader"))) { msg(source, "Você não é mais líder desse clan."); return; }
                if (!newName.matches("[a-z0-9_]{3,16}")) { msg(source, "Nome inválido. Use 3 a 16 letras, números e _."); return; }
                if (getConfig().contains("clans." + newName)) { msg(source, "Já existe um clan com esse nome."); return; }
                ConfigurationSection section = getConfig().getConfigurationSection("clans." + oldClan);
                if (section == null) { msg(source, "Clan não encontrado."); return; }
                Map<String, Object> data = new HashMap<>(section.getValues(true));
                getConfig().set("clans." + oldClan, null);
                for (Map.Entry<String, Object> entry : data.entrySet()) getConfig().set("clans." + newName + "." + entry.getKey(), entry.getValue());
                for (String member : getConfig().getStringList("clans." + newName + ".members")) getConfig().set("players." + member + ".clan", newName);
                saveConfig(); refreshPlayerTags(); msg(source, "Clan renomeado para " + newName + "."); openClanMenu(source);
            });
            return;
        }
        // Captura os dados do autor no evento e não usa cache compartilhado/stale.
        String prefix = playerTag(source);
        String authorName = source.getName();
        String authorClan = clanTag(source);
        event.renderer((player, displayName, message, viewer) ->
                LegacyComponentSerializer.legacySection()
                        .deserialize(prefix + " §f§l" + authorName + authorClan + "§r: ")
                        .append(message));
    }

    private Inventory createMenuInventory(int size, String title) {
        Inventory inventory = Bukkit.createInventory(null, size, title);
        inventoryTitles.put(inventory, title);
        return inventory;
    }

    private boolean isFormMenu(String title) {
        String t = plain(title);
        return !(t.equals(plain(SHOP)) || t.equals(plain(SHOP_MAIN_MENU)) ||
                t.equals(plain(SHOP_CATEGORIES)) || t.equals(plain(SHOP_SPECIAL_MENU)) ||
                t.equals(plain(SHOP_EXCLUSIVE_MENU)) || t.equals(plain(SHOP_SEARCH_MENU)) ||
                t.startsWith(plain(SHOP_CATEGORY_PREFIX)) || t.equals(plain(SELL_SELECT)) ||
                t.equals(plain(SELL_CONFIRM)) || t.equals(plain(SELL_QUANTITY)) ||
                t.equals(plain(TRADE_MENU)) || t.equals(plain(TRADE_TARGET_MENU)) ||
                t.equals(plain(TRADE_REQUEST_MENU)) || t.equals(plain(AUCTION_ITEM_MENU)) ||
                t.equals(plain(AUCTION_MENU)) || t.equals(plain(AUCTION_PRICE_MENU)));
    }

    private void openMenuInventory(Player player, Inventory inventory) {
        String title = inventoryTitles.remove(inventory);
        if (title == null || !isFormMenu(title)) {
            player.openInventory(inventory);
            return;
        }
        FormMenuSession session = new FormMenuSession(inventory, title, 0, List.of());
        formMenuSessions.put(player.getUniqueId(), session);
        player.closeInventory();
        showFormMenuPage(player, session, 0);
    }

    private void showFormMenuPage(Player player, FormMenuSession original, int page) {
        List<Integer> available = new ArrayList<>();
        for (int slot = 0; slot < original.inventory().getSize(); slot++) {
            ItemStack item = original.inventory().getItem(slot);
            if (item == null || item.getType().isAir() || !item.hasItemMeta()) continue;
            if (!item.getItemMeta().hasDisplayName()) continue;
            available.add(slot);
        }
        final int pageSize = 3;
        int pages = Math.max(1, (int) Math.ceil(available.size() / (double) pageSize));
        int safePage = Math.max(0, Math.min(page, pages - 1));
        int from = safePage * pageSize;
        List<Integer> visible = new ArrayList<>(available.subList(from, Math.min(from + pageSize, available.size())));
        FormMenuSession session = new FormMenuSession(original.inventory(), original.title(), safePage, visible);
        formMenuSessions.put(player.getUniqueId(), session);
        if (isFloodgatePlayer(player)) {
            boolean sent = showBedrockForm(player, session,
                    available.size() > (safePage + 1) * pageSize, safePage > 0);
            if (sent) return;
            msg(player, "§cNão foi possível enviar o formulário Bedrock. Verifique se Floodgate está ativo e atualizado.");
            getLogger().severe("Falha ao enviar formulário Bedrock para " + player.getName()
                    + ". Confira se floodgate está carregado e se a API Cumulus está disponível.");
            return;
        }
        try {
            showJavaDialog(player, session, available.size() > (safePage + 1) * pageSize, safePage > 0);
        } catch (Throwable ex) {
            formMenuSessions.remove(player.getUniqueId());
            msg(player, "§cNão foi possível abrir o formulário Java. Avise a administração e confira o console.");
            getLogger().severe("Falha ao abrir formulário Java para " + player.getName() + ": " + ex);
            ex.printStackTrace();
        }
    }

    private void openTextPrompt(Player player, String kind, String title, String label, int maxLength) {
        pendingFormText.put(player.getUniqueId(), kind);
        if (isFloodgatePlayer(player) && showBedrockTextPrompt(player, title, label, maxLength)) return;
        try {
            Dialog dialog = Dialog.create(builder -> builder.empty()
                    .base(DialogBase.builder(Component.text(title))
                            .inputs(List.of(DialogInput.text("value", Component.text(label))
                                    .width(300).maxLength(maxLength).build()))
                            .build())
                    .type(DialogType.confirmation(
                            ActionButton.create(Component.text("Confirmar"), Component.text("Salvar"), 150,
                                    DialogAction.customClick(Key.key(FORM_TEXT_ACTION), null)),
                            ActionButton.create(Component.text("Cancelar"), Component.text("Fechar sem salvar"), 150, null))));
            player.showDialog(dialog);
        } catch (Throwable ex) {
            pendingFormText.remove(player.getUniqueId());
            msg(player, "§cNão foi possível abrir o formulário. Atualize o Paper para 26.3.");
            getLogger().warning("Falha ao abrir formulário de texto: " + ex.getMessage());
        }
    }

    private boolean showBedrockTextPrompt(Player player, String title, String label, int maxLength) {
        try {
            Class<?> formClass = Class.forName("org.geysermc.cumulus.form.CustomForm");
            Class<?> builderType = Class.forName("org.geysermc.cumulus.form.CustomForm$Builder");
            Object builder = formClass.getMethod("builder").invoke(null);
            builder = builderType.getMethod("title", String.class).invoke(builder, title);
            builder = builderType.getMethod("input", String.class, String.class, String.class)
                    .invoke(builder, label, "Digite aqui", "");
            java.util.function.Consumer<Object> handler = response -> {
                try {
                    Class<?> responseType = Class.forName("org.geysermc.cumulus.response.CustomFormResponse");
                    String value = (String) responseType.getMethod("asInput").invoke(response);
                    Bukkit.getScheduler().runTask(this, () -> handleTextPrompt(player, value));
                } catch (Throwable ex) {
                    getLogger().severe("Falha ao ler formulário de texto Bedrock: " + ex);
                    ex.printStackTrace();
                }
            };
            builder = builderType.getMethod("validResultHandler", java.util.function.Consumer.class).invoke(builder, handler);
            Object form = builderType.getMethod("build").invoke(builder);
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            java.lang.reflect.Method send = apiClass.getMethod("sendForm", UUID.class,
                    Class.forName("org.geysermc.cumulus.form.Form"));
            Object result = send.invoke(api, player.getUniqueId(), form);
            return !(result instanceof Boolean sent) || sent;
        } catch (Throwable ex) {
            getLogger().warning("Floodgate CustomForm indisponível: " + ex.getMessage());
            return false;
        }
    }

    @EventHandler
    public void handlePaperTextForm(PlayerCustomClickEvent event) {
        if (!event.getIdentifier().equals(Key.key(FORM_TEXT_ACTION))) return;
        if (!(event.getCommonConnection() instanceof PlayerGameConnection connection)) return;
        DialogResponseView response = event.getDialogResponseView();
        if (response == null) return;
        Player player = connection.getPlayer();
        String value = response.getText("value");
        if (value == null) return;
        handleTextPrompt(player, value);
    }

    private void handleTextPrompt(Player player, String rawValue) {
        String kind = pendingFormText.remove(player.getUniqueId());
        if (kind == null || !player.isOnline()) return;
        String value = rawValue == null ? "" : rawValue.trim();
        if (value.equalsIgnoreCase("cancelar") || value.isBlank()) {
            msg(player, "§7Operação cancelada.");
            if (kind.equals("event")) openAdminEventsMenu(player);
            else openClanMenu(player);
            return;
        }
        if (kind.equals("clan")) {
            String newName = value.toLowerCase(Locale.ROOT);
            String oldClan = getConfig().getString("players." + id(player) + ".clan");
            if (oldClan == null || !id(player).equals(getConfig().getString("clans." + oldClan + ".leader"))) {
                msg(player, "Você não é mais líder desse clan."); return;
            }
            if (!newName.matches("[a-z0-9_]{3,16}")) {
                msg(player, "Nome inválido. Use 3 a 16 letras, números e _."); openClanMenu(player); return;
            }
            if (getConfig().contains("clans." + newName)) {
                msg(player, "Já existe um clan com esse nome."); openClanMenu(player); return;
            }
            ConfigurationSection section = getConfig().getConfigurationSection("clans." + oldClan);
            if (section == null) { msg(player, "Clan não encontrado."); return; }
            Map<String, Object> data = new HashMap<>(section.getValues(true));
            getConfig().set("clans." + oldClan, null);
            for (Map.Entry<String, Object> entry : data.entrySet()) getConfig().set("clans." + newName + "." + entry.getKey(), entry.getValue());
            for (String member : getConfig().getStringList("clans." + newName + ".members"))
                getConfig().set("players." + member + ".clan", newName);
            saveConfig(); refreshPlayerTags(); msg(player, "Clan renomeado para " + newName + "."); openClanMenu(player);
            return;
        }
        if (kind.equals("event")) {
            if (!player.isOp() && !player.hasPermission("csdprbsmc.admin")) {
                msg(player, "Você não tem permissão."); return;
            }
            if (value.length() > 32) { msg(player, "Nome inválido. Use até 32 caracteres."); openAdminEventsMenu(player); return; }
            getConfig().set("admin-event.name", value);
            getConfig().set("admin-event.active", false);
            getConfig().set("admin-event.mode", "CUSTOM");
            saveConfig();
            msg(player, "§aEvento §f" + value + " §acriado. Abra Configurar eventos para ajustar.");
            openAdminEventsMenu(player);
        }
    }

    private boolean isFloodgatePlayer(Player player) {
        try {
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            return (boolean) apiClass.getMethod("isFloodgatePlayer", UUID.class).invoke(api, player.getUniqueId());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean showBedrockForm(Player player, FormMenuSession session, boolean hasNext, boolean hasPrevious) {
        try {
            Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            Class<?> formClass = Class.forName("org.geysermc.cumulus.form.SimpleForm");
            Class<?> builderType = Class.forName("org.geysermc.cumulus.form.SimpleForm$Builder");
            Object builder = formClass.getMethod("builder").invoke(null);
            builder = builderType.getMethod("title", String.class).invoke(builder, plain(session.title()));
            builder = builderType.getMethod("content", String.class)
                    .invoke(builder, "Página " + (session.page() + 1) + " • Escolha uma opção");
            List<Integer> actions = new ArrayList<>();
            for (int slot : session.slots()) {
                ItemStack item = session.inventory().getItem(slot);
                if (item == null || item.getType().isAir() || !item.hasItemMeta()
                        || !item.getItemMeta().hasDisplayName()) continue;
                String label = plain(item.getItemMeta().getDisplayName());
                if (item.getAmount() > 1) label += " x" + item.getAmount();
                builder = builderType.getMethod("button", String.class).invoke(builder, label);
                actions.add(slot);
            }
            if (hasPrevious) {
                builder = builderType.getMethod("button", String.class).invoke(builder, "« Página anterior");
                actions.add(-2);
            }
            if (hasNext) {
                builder = builderType.getMethod("button", String.class).invoke(builder, "Próxima página »");
                actions.add(-1);
            }
            builder = builderType.getMethod("button", String.class).invoke(builder, "Fechar");
            actions.add(-3);
            final List<Integer> responseActions = List.copyOf(actions);
            java.util.function.Consumer<Object> handler = response -> {
                try {
                    Class<?> responseType = Class.forName("org.geysermc.cumulus.response.SimpleFormResponse");
                    int button = ((Number) responseType.getMethod("clickedButtonId").invoke(response)).intValue();
                    if (button >= 0 && button < responseActions.size()) {
                        int action = responseActions.get(button);
                        Bukkit.getScheduler().runTask(this, () -> {
                            if (player.isOnline()) dispatchFormMenuAction(player, session, action);
                        });
                    }
                } catch (Throwable ex) {
                    getLogger().severe("Falha ao processar resposta SimpleForm: " + ex);
                    ex.printStackTrace();
                }
            };
            builder = builderType.getMethod("validResultHandler", java.util.function.Consumer.class)
                    .invoke(builder, handler);
            Object form = builderType.getMethod("build").invoke(builder);
            java.lang.reflect.Method send = apiClass.getMethod("sendForm", UUID.class,
                    Class.forName("org.geysermc.cumulus.form.Form"));
            Object result = send.invoke(api, player.getUniqueId(), form);
            if (result instanceof Boolean sent && !sent) {
                getLogger().severe("Floodgate recusou o formulário Bedrock para " + player.getName());
                return false;
            }
            getLogger().info("Formulário Bedrock enviado para " + player.getName()
                    + " (" + plain(session.title()) + ").");
            return true;
        } catch (Throwable ex) {
            getLogger().severe("Falha ao montar/enviar formulário Bedrock para " + player.getName() + ": " + ex);
            ex.printStackTrace();
            return false;
        }
    }

    private void showJavaDialog(Player player, FormMenuSession session, boolean hasNext, boolean hasPrevious) {
        List<io.papermc.paper.registry.data.dialog.ActionButton> buttons = new ArrayList<>();
        for (int slot : session.slots()) {
            ItemStack item = session.inventory().getItem(slot);
            String label = plain(item.getItemMeta().getDisplayName());
            String tooltip = item.getItemMeta().hasLore() ? String.join(" • ", item.getItemMeta().getLore().stream().map(this::plain).toList()) : label;
            buttons.add(io.papermc.paper.registry.data.dialog.ActionButton.create(
                    Component.text(label), Component.text(tooltip), 150,
                    io.papermc.paper.registry.data.dialog.action.DialogAction.commandTemplate("/essformclick " + slot)));
        }
        if (hasPrevious) buttons.add(io.papermc.paper.registry.data.dialog.ActionButton.create(
                Component.text("« Página anterior"), Component.text("Voltar uma página"), 150,
                io.papermc.paper.registry.data.dialog.action.DialogAction.commandTemplate("/essformclick -2")));
        if (hasNext) buttons.add(io.papermc.paper.registry.data.dialog.ActionButton.create(
                Component.text("Próxima página »"), Component.text("Avançar uma página"), 150,
                io.papermc.paper.registry.data.dialog.action.DialogAction.commandTemplate("/essformclick -1")));
        buttons.add(io.papermc.paper.registry.data.dialog.ActionButton.create(
                Component.text("Fechar"), Component.text("Fechar formulário"), 150,
                io.papermc.paper.registry.data.dialog.action.DialogAction.commandTemplate("/essformclick -3")));
        io.papermc.paper.dialog.Dialog dialog =
                io.papermc.paper.dialog.Dialog.create(builder -> builder.empty()
                        .base(io.papermc.paper.registry.data.dialog.DialogBase.builder(Component.text(plain(session.title())))
                                .body(List.of(io.papermc.paper.registry.data.dialog.body.DialogBody.plainMessage(
                                        Component.text("Página " + (session.page() + 1) + " • Escolha uma opção"))))
                                .build())
                        .type(io.papermc.paper.registry.data.dialog.type.DialogType.multiAction(buttons).build()));
        player.showDialog(dialog);
        getLogger().info("Formulário Java aberto para " + player.getName() + " (" + plain(session.title()) + ").");
    }

    private void dispatchFormMenuAction(Player player, FormMenuSession session, int action) {
        if (action == -3) {
            formMenuSessions.remove(player.getUniqueId());
            player.closeInventory();
            return;
        }
        if (action == -1 || action == -2) {
            showFormMenuPage(player, session, session.page() + (action == -1 ? 1 : -1));
            return;
        }
        if (!session.slots().contains(action)) return;
        ItemStack selected = session.inventory().getItem(action);
        if (selected == null || selected.getType().isAir()) return;
        formMenuSessions.remove(player.getUniqueId(), session);
        handleMenuClick(player, session.title(), selected, action, false, false);
    }

    private void handleFormClickCommand(Player player, String[] args) {
        if (player == null || !player.isOnline() || args.length != 1) return;
        FormMenuSession session = formMenuSessions.get(player.getUniqueId());
        if (session == null) return;
        int action;
        try { action = Integer.parseInt(args[0]); } catch (NumberFormatException ignored) { return; }
        if (action == -1 || action == -2 || action == -3) {
            if (action == -1 && session.page() >= 1000) return;
            dispatchFormMenuAction(player, session, action);
            return;
        }
        if (!session.slots().contains(action)) return;
        dispatchFormMenuAction(player, session, action);
    }

    private void openMenu(Player p) {
        if (inCombat(p)) { msg(p, "§cVocê não pode usar a bússola durante o combate!"); return; }
        openInventoryMainMenu(p);
    }

    private void openInventoryMainMenu(Player p) {
        Inventory inv = createMenuInventory( 36, MENU);

        inv.setItem(10, button(Material.ENDER_PEARL, "§f§6§lTPA"));
        inv.setItem(11, button(Material.RED_BED, "§f§e§lHOME"));
        inv.setItem(12, button(Material.ENDER_EYE, "§f§6§lWARPS"));
        String backPath = "death-back." + id(p);
        boolean hasBack = getConfig().contains(backPath + ".world") && getConfig().getLong(backPath + ".time") > System.currentTimeMillis() - 30L * 60 * 1000;
        inv.setItem(13, button(Material.RECOVERY_COMPASS, hasBack ? "§a§lBACK - VOLTAR" : "§7§lBACK - INDISPONÍVEL"));
        inv.setItem(14, button(Material.GOLD_INGOT, "§f§6§lLEILÃO"));
        inv.setItem(15, button(Material.EMERALD, "§f§e§lTROCAS"));
        inv.setItem(16, button(Material.CHEST, "§f§6§lLOJA"));
        inv.setItem(19, button(Material.SHIELD, "§e§lCLANS"));
        inv.setItem(20, button(Material.EXPERIENCE_BOTTLE, "§b§lMISSÕES DE GEMAS"));
        inv.setItem(21, button(Material.CLOCK, "§a§lMISSÕES SEMANAIS DE DINHEIRO"));
        inv.setItem(22, button(Material.DIAMOND, "§b§lMISSÕES SEMANAIS DE GEMAS"));

        openMenuInventory(p, inv);
    }

    private ItemStack gemIcon(String name) {
        ItemStack item = button(Material.DIAMOND, name);
        ItemMeta meta = item.getItemMeta();
        NamespacedKey model = NamespacedKey.fromString("csdprbsmc:gem");
        if (model != null) meta.setItemModel(model);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack button(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack playerHead(Player owner, String displayName) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        org.bukkit.inventory.meta.SkullMeta meta = (org.bukkit.inventory.meta.SkullMeta) head.getItemMeta();
        meta.setOwningPlayer(owner);
        meta.setDisplayName(displayName);
        head.setItemMeta(meta);
        return head;
    }

    private ItemStack offlineHead(UUID ownerId, String displayName) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        org.bukkit.inventory.meta.SkullMeta meta = (org.bukkit.inventory.meta.SkullMeta) head.getItemMeta();
        meta.setOwningPlayer(Bukkit.getOfflinePlayer(ownerId));
        meta.setDisplayName(displayName);
        head.setItemMeta(meta);
        return head;
    }

    private String plain(String value) {
        return value == null ? "" : org.bukkit.ChatColor.stripColor(value);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void menuClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) return;
        event.setCancelled(true);
        handleMenuClick(p, event.getView().getTitle(), event.getCurrentItem(), event.getSlot(),
                event.isRightClick(), event.isShiftClick());
    }

    private void handleMenuClick(Player p, String rawTitle, ItemStack item, int slot,
                                 boolean rightClick, boolean shiftClick) {
        String title = plain(rawTitle);
        if (isAdminPanelTitle(title)) {
            handleAdminPanelAction(p, title, item, slot);
            return;
        }
        boolean managed = title.equals(plain(AUCTION_MENU)) || title.equals(plain(SHOP_SEARCH_MENU)) || title.equals(plain(SELL_SELECT)) || title.equals(plain(SELL_CONFIRM)) || title.equals(plain(SELL_QUANTITY))
                || title.equals(plain(CLAN_COLORS)) || title.equals(plain(MISSIONS)) || title.equals(plain(WEEKLY_MISSIONS)) || title.equals(plain(SPECIFIC_MISSIONS))
                || title.equals(plain(MENU)) || title.equals(plain(TRADE_TARGET_MENU)) || title.equals(plain(TRADE_REQUEST_MENU))
                || title.equals(plain(BANK_MENU)) || title.equals(plain(PROFILE_MENU)) || title.equals(plain(RANKINGS_MENU)) || title.equals(plain(PAY_TARGET_MENU)) || title.equals(plain(PAY_AMOUNT_MENU)) || title.equals(plain(TAG_ADMIN_MENU)) || title.equals(plain(TAG_EDIT_MENU))
                || title.equals(plain(AUCTION_ITEM_MENU)) || title.equals(plain(AUCTION_PRICE_MENU)) || title.equals(plain(TPA_MENU))
                || title.equals(plain(TPA_REQUEST_MENU)) || title.equals(plain(HOME_MENU))
                || title.equals(plain(HOME_ACTION_MENU)) || title.equals(plain(WARP_MENU))
                || title.equals(plain(CLANS)) || title.equals(plain(CLAN_INVITE_MENU)) || title.equals(plain(CLAN_BROWSER_MENU))
                || title.equals(plain(CLAN_REQUESTS_MENU)) || title.equals(plain(CLAN_INVITES_MENU)) || title.equals(plain(CLAN_MANAGE_MENU))
                || title.equals(plain(CLAN_MEMBER_ACTION_MENU)) || title.equals(plain(CLAN_DISSOLVE_MENU)) || title.equals(plain(CLAN_INFO_MENU))
                || title.equals(plain(WEEKLY_MONEY_MISSIONS))
                || title.equals(plain(BOUNTY_MENU)) || title.equals(plain(BOUNTY_TARGET_MENU)) || title.equals(plain(BOUNTY_AMOUNT_MENU)) || title.equals(plain(CONTRACT_MENU)) || title.equals(plain(TREASURE_MENU)) || title.equals(plain(SHOP))
                || title.equals(plain(SHOP_MAIN_MENU)) || title.equals(plain(SHOP_SPECIAL_MENU)) || title.equals(plain(SHOP_EXCLUSIVE_MENU))
                || title.equals(plain(SHOP_MAIN_MENU)) || title.equals(plain(SHOP_SPECIAL_MENU)) || title.equals(plain(SHOP_EXCLUSIVE_MENU))
                || title.equals(plain(SHOP_CATEGORIES))
                || title.startsWith(plain(SHOP_CATEGORY_PREFIX));
        if (!managed) return;

        if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return;
        String name = plain(item.getItemMeta().getDisplayName());

        if (name.equals(plain(BACK_BUTTON))) {
            if (title.equals(plain(TAG_ADMIN_MENU))) { openMenu(p); return; }
            if (title.equals(plain(TAG_EDIT_MENU))) { openTagAdminTargetMenu(p); return; }
            if (title.equals(plain(TRADE_MENU))) { cancelTrade(p, "Troca cancelada."); return; }
            if (title.equals(plain(TRADE_REQUEST_MENU))) { openTradeTargetMenu(p); return; }
            if (title.equals(plain(BANK_MENU)) || title.equals(plain(AUCTION_MENU)) || title.equals(plain(PROFILE_MENU)) || title.equals(plain(RANKINGS_MENU))) { openMenu(p); return; }
            if (title.equals(plain(SHOP_MAIN_MENU))) { openMenu(p); return; }
            if (title.equals(plain(SHOP_SPECIAL_MENU)) || title.equals(plain(SHOP_EXCLUSIVE_MENU))) { openShop(p); return; }
            if (title.equals(plain(PAY_TARGET_MENU))) { openBankMenu(p); return; }
            if (title.equals(plain(PAY_AMOUNT_MENU))) { openPayTargetMenu(p); return; }
            if (title.equals(plain(AUCTION_ITEM_MENU))) { openAuction(p); return; }
            if (title.equals(plain(AUCTION_PRICE_MENU))) { openAuctionItemMenu(p); return; }
            if (title.equals(plain(SELL_SELECT)) || title.equals(plain(SELL_CONFIRM)) || title.equals(plain(SELL_QUANTITY))) { pendingSale.remove(p.getUniqueId()); pendingSaleSlot.remove(p.getUniqueId()); saleMenuSelections.remove(p.getUniqueId()); openShop(p); }
            else if (title.equals(plain(BOUNTY_TARGET_MENU))) openBountyMenu(p);
            else if (title.equals(plain(BOUNTY_AMOUNT_MENU))) openBountyTargetMenu(p);
            else if (title.equals(plain(SHOP_SEARCH_MENU))) openNormalShop(p);
            else if (title.equals(plain(CLAN_INVITE_MENU)) || title.equals(plain(CLAN_BROWSER_MENU)) || title.equals(plain(CLAN_REQUESTS_MENU)) || title.equals(plain(CLAN_INVITES_MENU))) openClanMenu(p);
            else if (title.equals(plain(WEEKLY_MISSIONS))) openGemMissionMenu(p, false);
            else if (title.equals(plain(WEEKLY_MONEY_MISSIONS)) || title.equals(plain(SPECIFIC_MISSIONS))) openMenu(p);
            else if (title.equals(plain(CLAN_COLORS)) || title.equals(plain(MISSIONS)) || title.equals(plain(CONTRACT_MENU)) || title.equals(plain(TREASURE_MENU))) openMenu(p);
            else if (title.equals(plain(SHOP_CATEGORIES))) openShop(p);
            else if (title.startsWith(plain(SHOP_CATEGORY_PREFIX))) openNormalShop(p);
            else if (title.equals(plain(HOME_ACTION_MENU))) openHomeMenu(p);
            else if (title.equals(plain(TPA_REQUEST_MENU))) openTpaMenu(p);
            else if (title.equals(plain(CLAN_MANAGE_MENU)) || title.equals(plain(CLAN_INFO_MENU))) openClanMenu(p);
            else if (title.equals(plain(CLAN_MEMBER_ACTION_MENU)) || title.equals(plain(CLAN_DISSOLVE_MENU))) openClanManageMenu(p);
            else openMenu(p);
            return;
        }

        if (title.equals(plain(SHOP_MAIN_MENU))) {
            switch (name) {
                case "LOJA NORMAL" -> openNormalShop(p);
                case "ITENS ESPECIAIS (GEMAS)" -> openSpecialShop(p);
                case "ITENS EXCLUSIVOS (GEMAS)" -> openExclusiveShop(p);
                default -> { }
            }
        } else if (title.equals(plain(SHOP_SPECIAL_MENU)) || title.equals(plain(SHOP_EXCLUSIVE_MENU))) {
            SpecialPurchase purchase = specialPurchaseSlots.getOrDefault(p.getUniqueId(), Map.of()).get(slot);
            if (purchase != null) buyGemPurchase(p, purchase);
        } else if (title.equals(plain(SHOP_CATEGORIES))) {
            if (name.equals("TODOS OS ITENS")) openAllShopProducts(p, 0);
            else if (name.equals("VENDER ITEM DO INVENTÁRIO")) openSellSelection(p);
            else if (name.equals("VENDER TUDO")) sellAll(p);
            else openShopCategory(p, name);
        } else if (title.equals(plain(MENU))) {
            switch (name) {
                case "TPA" -> openTpaMenu(p);
                case "HOME" -> openHomeMenu(p);
                case "WARPS" -> openWarpMenu(p);
                case "BACK - VOLTAR" -> teleportBack(p);
                case "BACK - INDISPONÍVEL" -> msg(p, "Você não tem um local de morte disponível.");
                case "LEILÃO" -> openAuction(p);
                case "TROCAS" -> openTradeTargetMenu(p);
                case "LOJA" -> openShop(p);
                case "CLANS" -> openClanMenu(p);
                case "MISSÕES DE GEMAS" -> openMissions(p);
                case "MISSÕES SEMANAIS DE DINHEIRO" -> openChallengeMenu(p, true);
                case "MISSÕES SEMANAIS DE GEMAS" -> openGemMissionMenu(p, true);
                default -> { }
            }
        } else if (title.equals(plain(SELL_SELECT))) {
            SaleSelection selection = saleMenuSelections.getOrDefault(p.getUniqueId(), Map.of()).get(slot);
            if (selection != null) openSellQuantity(p, selection);
        } else if (title.equals(plain(SELL_QUANTITY))) {
            ItemStack selected = pendingSale.get(p.getUniqueId());
            if (selected != null) {
                int amount = selected.getAmount();
                if (name.startsWith("QUANTIDADE: ")) {
                    try { amount = Math.min(Integer.parseInt(name.substring(12)), selected.getAmount()); } catch (NumberFormatException ignored) { }
                } else if (name.startsWith("TUDO: ")) amount = selected.getAmount();
                else { openSellSelection(p); return; }
                selected.setAmount(amount);
                pendingSale.put(p.getUniqueId(), selected);
                openSellConfirmation(p, selected);
            }
        } else if (title.equals(plain(SELL_CONFIRM))) {
            if (name.equals("CONFIRMAR VENDA")) confirmSale(p);
            else if (name.equals("CANCELAR")) { pendingSale.remove(p.getUniqueId()); pendingSaleSlot.remove(p.getUniqueId()); openSellSelection(p); }
        } else if (title.equals(plain(CLAN_COLORS))) {
            if (name.startsWith("COR: ")) {
                String code = colorCode(name.substring(5));
                String clan = getConfig().getString("players." + id(p) + ".clan");
                if (clan == null || !id(p).equals(getConfig().getString("clans." + clan + ".leader"))) { msg(p, "Somente o líder pode alterar as cores."); openClanMenu(p); return; }
                String part = pendingClanColorPart.getOrDefault(p.getUniqueId(), "color1");
                getConfig().set("clans." + clan + "." + part, code);
                if (part.equals("color1")) { pendingClanColorPart.put(p.getUniqueId(), "color2"); msg(p, "Primeira cor salva. Escolha a segunda."); openClanColorMenu(p); }
                else { pendingClanColorPart.remove(p.getUniqueId()); saveConfig(); refreshPlayerTags(); msg(p, "Gradiente do clan atualizado!"); openClanMenu(p); }
                saveConfig();
            }
        } else if (title.equals(plain(MISSIONS))) {
            if (name.equals("MISSÕES SEMANAIS")) openGemMissionMenu(p, true);
        } else if (title.equals(plain(WEEKLY_MISSIONS))) {
            // Missões semanais de gemas: painel de acompanhamento de progresso.
        } else if (title.equals(plain(WEEKLY_MONEY_MISSIONS))) {
            if (name.startsWith("DESAFIO: ") || name.startsWith("RESGATADA: ")) claimChallenge(p, name.substring(name.indexOf(": ") + 2), true);
        } else if (title.equals(plain(SPECIFIC_MISSIONS))) {
            if (name.startsWith("DESAFIO: ") || name.startsWith("RESGATADA: ")) claimChallenge(p, name.substring(name.indexOf(": ") + 2), false);
        } else if (title.equals(plain(TPA_MENU))) {
            if (name.equals("EU IR ATÉ ELE")) { tpaMode.put(p.getUniqueId(), false); msg(p, "Modo selecionado: você irá até o jogador."); openTpaMenu(p); }
            else if (name.equals("ELE VIR ATÉ MIM")) { tpaMode.put(p.getUniqueId(), true); msg(p, "Modo selecionado: o jogador virá até você."); openTpaMenu(p); }
            else if (name.equals("PEDIDOS RECEBIDOS")) openTpaRequests(p);
            else if (name.equals("MEUS PEDIDOS")) { cancelOutgoingTpa(p); openTpaMenu(p); }
            else {
                Player target = Bukkit.getPlayerExact(name);
                if (target == null || target.equals(p)) { msg(p, "Esse jogador não está mais online."); openTpaMenu(p); return; }
                sendTpa(p, target, tpaMode.getOrDefault(p.getUniqueId(), false));
                p.closeInventory();
            }
        } else if (title.equals(plain(TPA_REQUEST_MENU))) {
            if (name.equals("ACEITAR PEDIDO")) respondTpa(p, true);
            else if (name.equals("RECUSAR PEDIDO")) respondTpa(p, false);
        } else if (title.equals(plain(HOME_MENU))) {
            if (name.equals("CRIAR HOME")) { createNextHome(p); openHomeMenu(p); }
            else if (name.startsWith("HOME: ")) openHomeActions(p, name.substring("HOME: ".length()));
        } else if (title.equals(plain(HOME_ACTION_MENU))) {
            String home = selectedHomes.get(p.getUniqueId());
            if (home == null) { openHomeMenu(p); return; }
            if (name.equals("TELEPORTAR")) teleportHome(p, home);
            else if (name.equals("EDITAR LOCAL")) {
                getConfig().set("players." + id(p) + ".homes." + home, p.getLocation());
                saveConfig(); msg(p, "Local da home " + home + " atualizado."); openHomeMenu(p);
            } else if (name.equals("APAGAR HOME")) {
                deleteHome(p, home); selectedHomes.remove(p.getUniqueId()); openHomeMenu(p);
            }
        } else if (title.equals(plain(WARP_MENU))) {
            teleportWarp(p, name);
        } else if (title.equals(plain(TAG_ADMIN_MENU))) {
            if (!p.isOp() && !p.hasPermission("csdprbsmc.admin")) { msg(p, "Você não tem permissão."); openMenu(p); return; }
            UUID targetId = tagAdminTargets.getOrDefault(p.getUniqueId(), Map.of()).get(slot);
            Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
            if (target != null) { selectedTagTarget.put(p.getUniqueId(), targetId); openTagAdminEditMenu(p, target); }
        } else if (title.equals(plain(TAG_EDIT_MENU))) {
            if (!p.isOp() && !p.hasPermission("csdprbsmc.admin")) { msg(p, "Você não tem permissão."); openMenu(p); return; }
            UUID targetId = selectedTagTarget.get(p.getUniqueId());
            Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
            if (target == null) { msg(p, "O jogador saiu do servidor."); openTagAdminTargetMenu(p); return; }
            String customTag = switch (slot) {
                case 10 -> null;
                case 12 -> "&6&l[&e&lVIP&6&l]";
                case 14 -> "&6&l[&e&lAJUDANTE&6&l]";
                case 16 -> "&6&l[&e&lMOD&6&l]";
                case 18 -> "&6&l[&e&lADMIN&6&l]";
                default -> "__INVALID__";
            };
            if (!"__INVALID__".equals(customTag)) {
                getConfig().set("players." + id(target) + ".customTag", customTag);
                saveConfig(); refreshPlayerTags();
                msg(p, customTag == null ? "Tag personalizada removida de " + target.getName() + "." : "Tag de " + target.getName() + " atualizada.");
                openTagAdminEditMenu(p, target);
            }
        } else if (title.equals(plain(PROFILE_MENU)) || title.equals(plain(RANKINGS_MENU))) {
            // Perfil e rankings são somente leitura; o botão de voltar é tratado acima.
        } else if (title.equals(plain(PAY_TARGET_MENU))) {
            if (name.startsWith("JOGADOR: ")) {
                Player target = Bukkit.getPlayerExact(name.substring("JOGADOR: ".length()));
                if (target == null || target.equals(p)) { msg(p, "Esse jogador não está mais disponível."); openPayTargetMenu(p); return; }
                pendingPayTarget.put(p.getUniqueId(), target.getUniqueId());
                openPayAmountMenu(p);
            }
        } else if (title.equals(plain(PAY_AMOUNT_MENU))) {
            if (name.startsWith("VALOR: ")) {
                UUID targetId = pendingPayTarget.remove(p.getUniqueId());
                Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
                if (target == null || target.equals(p)) { msg(p, "O jogador não está mais online."); openPayTargetMenu(p); return; }
                String amountText = name.substring("VALOR: ".length());
                double amount = amountText.equals("TUDO") ? money(p) : Double.parseDouble(amountText);
                if (!Double.isFinite(amount) || amount <= 0 || money(p) < amount) { msg(p, "Saldo insuficiente."); openPayTargetMenu(p); return; }
                money(p, money(p) - amount); addMoney(target, amount);
                msg(p, "§aVocê enviou $" + amount + " para " + target.getName() + ".");
                msg(target, "§aVocê recebeu $" + amount + " de " + p.getName() + ".");
                openBankMenu(p);
            }
        } else if (title.equals(plain(BANK_MENU))) {
            if (name.equals("TRANSFERIR DINHEIRO")) { openPayTargetMenu(p); return; }
            if (name.startsWith("DEPOSITAR: ")) {
                String amountText = name.substring("DEPOSITAR: ".length());
                double amount = amountText.equals("TUDO") ? money(p) : Double.parseDouble(amountText);
                transferBank(p, true, amount); openBankMenu(p);
            } else if (name.startsWith("SACAR: ")) {
                String amountText = name.substring("SACAR: ".length());
                double amount = amountText.equals("TUDO") ? getConfig().getDouble("players." + id(p) + ".bank") : Double.parseDouble(amountText);
                transferBank(p, false, amount); openBankMenu(p);
            }
        } else if (title.equals(plain(TRADE_TARGET_MENU))) {
            if (name.equals("PEDIDOS RECEBIDOS")) openTradeRequestsMenu(p);
            else if (name.startsWith("JOGADOR: ")) handleTradeCommand(p, new String[]{name.substring(9)});
        } else if (title.equals(plain(SHOP_SEARCH_MENU))) {
            if (name.equals("PÁGINA ANTERIOR")) openAllShopProducts(p, shopPages.getOrDefault(p.getUniqueId(), 0) - 1);
            else if (name.equals("PRÓXIMA PÁGINA")) openAllShopProducts(p, shopPages.getOrDefault(p.getUniqueId(), 0) + 1);
            else { ShopProduct product = findProduct(name); if (product != null) buyProduct(p, product, shiftClick ? 16 : 1); }
        } else if (title.equals(plain(SHOP_CATEGORIES))) {
            if (name.equals("TODOS OS ITENS")) openAllShopProducts(p, 0);
            else if (name.equals("VENDER ITEM DO INVENTÁRIO")) openSellSelection(p);
            else if (name.equals("VENDER TUDO")) sellAll(p);
            else openShopCategory(p, name);
        } else if (title.startsWith(plain(SHOP_CATEGORY_PREFIX))) {
            String categoryPage = title.substring(plain(SHOP_CATEGORY_PREFIX).length());
            int marker = categoryPage.lastIndexOf(" #");
            String category = marker < 0 ? categoryPage : categoryPage.substring(0, marker);
            int page = 0;
            if (marker >= 0) { try { page = Integer.parseInt(categoryPage.substring(marker + 2)) - 1; } catch (NumberFormatException ignored) { } }
            if (name.equals("TODOS OS ITENS")) openAllShopProducts(p, 0);
            else if (name.equals("PÁGINA ANTERIOR")) openShopCategory(p, category, page - 1);
            else if (name.equals("PRÓXIMA PÁGINA")) openShopCategory(p, category, page + 1);
            else if (name.equals("VENDER ITEM DO INVENTÁRIO")) openSellSelection(p);
            else if (name.equals(plain(SHOP_SELL_ALL))) sellAll(p);
            else {
                ShopProduct product = findProduct(name);
                if (product != null) buyProduct(p, product, shiftClick ? 16 : 1);
            }
        } else if (title.equals(plain(CLAN_INVITE_MENU))) {
            String targetName = name.startsWith("JOGADOR: ") ? name.substring(9) : "";
            Player target = Bukkit.getPlayerExact(targetName);
            if (target != null) { clanCommand(p, new String[]{"convidar", target.getName()}); openClanInviteMenu(p); }
        } else if (title.equals(plain(CLAN_BROWSER_MENU))) {
            String clan = name.startsWith("CLAN: ") ? name.substring(6) : "";
            if (!clan.isBlank()) applyToClan(p, clan);
        } else if (title.equals(plain(CLAN_REQUESTS_MENU))) {
            if (name.startsWith("SOLICITANTE: ")) { String applicant = name.substring(13); handleClanApplication(p, applicant, rightClick); }
        } else if (title.equals(plain(CLAN_MANAGE_MENU))) {
            if (name.equals("DISSOLVER CLAN")) openClanDissolveMenu(p);
            else if (name.startsWith("MEMBRO: ")) { selectedClanMember.put(p.getUniqueId(), name.substring(8)); openClanMemberActionMenu(p); }
        } else if (title.equals(plain(CLAN_MEMBER_ACTION_MENU))) {
            String memberId = selectedClanMember.get(p.getUniqueId());
            String clan = getConfig().getString("players." + id(p) + ".clan");
            if (memberId == null || clan == null || !id(p).equals(getConfig().getString("clans." + clan + ".leader"))) { msg(p, "Ação indisponível."); openClanMenu(p); return; }
            if (name.equals("TRANSFERIR LIDERANÇA")) {
                List<String> members = getConfig().getStringList("clans." + clan + ".members");
                if (!members.contains(memberId)) { msg(p, "Esse membro não está mais no clan."); openClanManageMenu(p); return; }
                getConfig().set("clans." + clan + ".leader", memberId); saveConfig(); refreshPlayerTags();
                Player target = null; try { target = Bukkit.getPlayer(UUID.fromString(memberId)); } catch (Exception ignored) { }
                msg(p, "Liderança transferida."); if (target != null) msg(target, "Você agora é líder do clan.");
                selectedClanMember.remove(p.getUniqueId()); openClanMenu(p);
            } else if (name.equals("EXPULSAR MEMBRO")) {
                List<String> members = getConfig().getStringList("clans." + clan + ".members");
                if (!members.remove(memberId)) { msg(p, "Esse membro não está mais no clan."); openClanManageMenu(p); return; }
                getConfig().set("clans." + clan + ".members", members); getConfig().set("players." + memberId + ".clan", null);
                saveConfig(); refreshPlayerTags();
                Player target = null; try { target = Bukkit.getPlayer(UUID.fromString(memberId)); } catch (Exception ignored) { }
                if (target != null) msg(target, "Você foi removido do clan " + clan + ".");
                msg(p, "Membro removido do clan."); selectedClanMember.remove(p.getUniqueId()); openClanManageMenu(p);
            }
        } else if (title.equals(plain(CLAN_DISSOLVE_MENU))) {
            if (name.equals("CONFIRMAR DISSOLUÇÃO")) {
                String clan = getConfig().getString("players." + id(p) + ".clan");
                if (clan == null || !id(p).equals(getConfig().getString("clans." + clan + ".leader"))) { msg(p, "Somente o líder pode dissolver o clan."); openClanMenu(p); return; }
                for (String member : getConfig().getStringList("clans." + clan + ".members")) getConfig().set("players." + member + ".clan", null);
                getConfig().set("clans." + clan, null); getConfig().set("clan-applications." + clan, null);
                saveConfig(); refreshPlayerTags(); msg(p, "Clan dissolvido."); openMenu(p);
            }
        } else if (title.equals(plain(CLAN_INFO_MENU))) {
            // Informações somente leitura.
        } else if (title.equals(plain(TRADE_REQUEST_MENU))) {
            if (name.equals("ACEITAR TROCA")) {
                handleTradeCommand(p, new String[]{"aceitar"});
            } else if (name.equals("RECUSAR TROCA")) {
                handleTradeCommand(p, new String[]{"recusar"});
                openTradeTargetMenu(p);
            }
        } else if (title.equals(plain(CLAN_INVITES_MENU))) {
            if (name.startsWith("CONVITE: ")) { if (rightClick) { getConfig().set("clan-invites." + id(p), null); saveConfig(); msg(p, "Convite recusado."); openClanInvitesMenu(p); } else { clanCommand(p, new String[]{"aceitar"}); openClanMenu(p); } }
        } else if (title.equals(plain(BOUNTY_MENU))) {
            if (name.equals("CRIAR RECOMPENSA")) openBountyTargetMenu(p);
        } else if (title.equals(plain(BOUNTY_TARGET_MENU))) {
            if (name.startsWith("ALVO: ")) {
                Player target = Bukkit.getPlayerExact(name.substring(6));
                if (target != null && !target.equals(p)) {
                    pendingBountyTarget.put(p.getUniqueId(), target.getUniqueId().toString());
                    openBountyAmountMenu(p);
                }
            }
        } else if (title.equals(plain(BOUNTY_AMOUNT_MENU))) {
            if (name.startsWith("VALOR: ")) {
                String targetId = pendingBountyTarget.remove(p.getUniqueId());
                if (targetId == null) { msg(p, "Seleção expirada."); openBountyTargetMenu(p); return; }
                Player target;
                try { target = Bukkit.getPlayer(UUID.fromString(targetId)); } catch (Exception ex) { target = null; }
                if (target == null || target.equals(p)) { msg(p, "O alvo não está mais disponível."); openBountyTargetMenu(p); return; }
                double amount;
                try { amount = Double.parseDouble(name.substring(7)); } catch (NumberFormatException ex) { return; }
                setBounty(p, target, amount);
                openBountyMenu(p);
            }
        } else if (title.equals(plain(CONTRACT_MENU))) {
            if (name.startsWith("CONTRATO: ")) claimContract(p, name.substring(10));
        } else if (title.equals(plain(TREASURE_MENU))) {
            if (name.equals("ATUALIZAR")) openTreasureMenu(p);
        } else if (title.equals(plain(CLANS))) {
            p.closeInventory();
            if (name.equals("CRIAR CLAN")) {
                createClanFromCompass(p);
            } else if (name.equals("CONVIDAR JOGADOR")) {
                openClanInviteMenu(p);
            } else if (name.equals("CLANS DISPONÍVEIS")) {
                openClanBrowserMenu(p);
            } else if (name.equals("SOLICITAÇÕES")) {
                openClanRequestsMenu(p);
            } else if (name.equals("PERSONALIZAR CORES")) {
                String clan = getConfig().getString("players." + id(p) + ".clan");
                if (clan == null || !id(p).equals(getConfig().getString("clans." + clan + ".leader"))) { msg(p, "Somente o líder do clan pode personalizar as cores."); openClanMenu(p); return; }
                pendingClanColorPart.put(p.getUniqueId(), "color1"); openClanColorMenu(p);
            } else if (name.equals("ACEITAR CONVITE")) openClanInvitesMenu(p);
            else if (name.equals("INFORMAÇÕES DO CLAN")) openClanInfoMenu(p);
            else if (name.equals("GERENCIAR CLAN")) openClanManageMenu(p);
            else if (name.equals("SAIR DO CLAN")) clanCommand(p, new String[]{"sair"});
            else if (name.equals("EDITAR CLAN")) {
                String clan = getConfig().getString("players." + id(p) + ".clan");
                if (clan == null || !id(p).equals(getConfig().getString("clans." + clan + ".leader"))) { msg(p, "Somente o líder pode editar o clan."); return; }
                openTextPrompt(p, "clan", "Editar clan", "Novo nome (3 a 16 caracteres)", 16);
            }
        }
    }

    @EventHandler
    public void menuDrag(InventoryDragEvent event) {
        String title = event.getView().getTitle();
        if (plain(title).equals("PAINEL ADMIN") || plain(title).equals("BANIR JOGADOR") || plain(title).equals("ADMIN EVENTOS") || plain(title).equals("MODELOS DE EVENTO") || plain(title).equals("CONFIRMAR RESET")
                || plain(title).equals("JOGADORES BANIDOS") || plain(title).equals("GERENCIAR INVENTÁRIOS")
                || plain(title).equals("AÇÕES DE INVENTÁRIO") || plain(title).equals("OTIMIZADOR DO SERVIDOR")
                || title.equals(MENU) || title.equals(TAG_ADMIN_MENU) || title.equals(TAG_EDIT_MENU) || title.equals(TRADE_TARGET_MENU) || title.equals(TRADE_REQUEST_MENU) || title.equals(BANK_MENU) || title.equals(PROFILE_MENU) || title.equals(RANKINGS_MENU) || title.equals(PAY_TARGET_MENU) || title.equals(PAY_AMOUNT_MENU) || title.equals(AUCTION_ITEM_MENU) || title.equals(AUCTION_PRICE_MENU) || title.equals(TRADE_MENU) || title.equals(AUCTION_MENU) || title.equals(SHOP_SEARCH_MENU) || title.equals(SHOP) || title.equals(CLANS) || title.equals(CLAN_INVITE_MENU) || title.equals(CLAN_BROWSER_MENU) || title.equals(CLAN_REQUESTS_MENU) || title.equals(CLAN_INVITES_MENU) || title.equals(CLAN_MANAGE_MENU) || title.equals(CLAN_MEMBER_ACTION_MENU) || title.equals(CLAN_DISSOLVE_MENU) || title.equals(CLAN_INFO_MENU) || title.equals(BOUNTY_MENU) || title.equals(BOUNTY_TARGET_MENU) || title.equals(BOUNTY_AMOUNT_MENU) || title.equals(CONTRACT_MENU) || title.equals(TREASURE_MENU) || title.equals(SELL_SELECT) || title.equals(SELL_CONFIRM) || title.equals(SELL_QUANTITY) || title.equals(CLAN_COLORS) || title.equals(MISSIONS) || title.equals(WEEKLY_MISSIONS) || title.equals(WEEKLY_MONEY_MISSIONS) || title.equals(SPECIFIC_MISSIONS)
                || title.equals(TPA_MENU) || title.equals(TPA_REQUEST_MENU)
                || title.equals(HOME_MENU) || title.equals(HOME_ACTION_MENU)
                || title.equals(WARP_MENU) || title.equals(SHOP_MAIN_MENU) || title.equals(SHOP_SPECIAL_MENU) || title.equals(SHOP_EXCLUSIVE_MENU) || title.equals(SHOP_CATEGORIES)
                || title.startsWith(SHOP_CATEGORY_PREFIX)) {
            event.setCancelled(true);
        }
    }

    private void openTpaMenu(Player p) {
        List<? extends Player> targets = Bukkit.getOnlinePlayers().stream().filter(target -> !target.equals(p))
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER)).toList();
        Inventory inv = createMenuInventory( 54, TPA_MENU);
        int slot = 0;
        for (Player target : targets) { if (slot >= 45) break; inv.setItem(slot++, playerHead(target, "§a" + target.getName())); }
        boolean here = tpaMode.getOrDefault(p.getUniqueId(), false);
        inv.setItem(45, button(Material.ENDER_PEARL, here ? "§7EU IR ATÉ ELE" : "§a§lEU IR ATÉ ELE"));
        inv.setItem(46, button(Material.PLAYER_HEAD, here ? "§a§lELE VIR ATÉ MIM" : "§7ELE VIR ATÉ MIM"));
        inv.setItem(47, button(Material.WRITABLE_BOOK, "§e§lPEDIDOS RECEBIDOS"));
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        inv.setItem(53, button(Material.PAPER, "§e§lMEUS PEDIDOS"));
        openMenuInventory(p, inv);
    }

    private void openHomeMenu(Player p) {
        String path = "players." + id(p) + ".homes";
        ConfigurationSection homes = getConfig().getConfigurationSection(path);
        List<String> names = homes == null ? new ArrayList<>() : new ArrayList<>(homes.getKeys(false));
        names.sort(String.CASE_INSENSITIVE_ORDER);
        Inventory inv = createMenuInventory( 27, HOME_MENU);
        inv.setItem(10, button(Material.EMERALD, "§a§lCRIAR HOME"));
        int[] slots = {12,13,14,15,16};
        for (int i=0; i<Math.min(names.size(), slots.length); i++) {
            ItemStack item=button(Material.RED_BED, "§aHOME: "+names.get(i));
            ItemMeta meta=item.getItemMeta(); meta.setLore(List.of("§7Clique para abrir opções:","§aTeleportar","§eEditar localização","§cApagar home")); item.setItemMeta(meta);
            inv.setItem(slots[i], item);
        }
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON)); openMenuInventory(p, inv);
    }

    private void openHomeActions(Player p, String home) {
        if (!getConfig().contains("players." + id(p) + ".homes." + home)) { msg(p, "Home não encontrada."); openHomeMenu(p); return; }
        selectedHomes.put(p.getUniqueId(), home);
        Inventory inv = createMenuInventory( 27, HOME_ACTION_MENU);
        inv.setItem(10, button(Material.ENDER_PEARL, "§a§lTELEPORTAR"));
        inv.setItem(13, button(Material.COMPASS, "§e§lEDITAR LOCAL"));
        inv.setItem(16, button(Material.BARRIER, "§c§lAPAGAR HOME"));
        inv.setItem(22, button(Material.PAPER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openTpaRequests(Player p) {
        Inventory inv = createMenuInventory( 27, TPA_REQUEST_MENU);
        UUID requesterId = tpa.get(p.getUniqueId());
        Player requester = requesterId == null ? null : Bukkit.getPlayer(requesterId);
        if (requester != null) {
            inv.setItem(11, button(Material.LIME_WOOL, "§a§lACEITAR PEDIDO"));
            inv.setItem(15, button(Material.RED_WOOL, "§c§lRECUSAR PEDIDO"));
            inv.setItem(13, button(Material.PLAYER_HEAD, "§fPedido de: " + requester.getName()));
        } else inv.setItem(13, button(Material.BARRIER, "§cNenhum pedido pendente"));
        inv.setItem(22, button(Material.PAPER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void createNextHome(Player p) {
        String path="players."+id(p)+".homes"; ConfigurationSection homes=getConfig().getConfigurationSection(path);
        int count=homes==null?0:homes.getKeys(false).size();
        if(count>=5){msg(p,"Você já tem 5 homes. Apague uma para criar outra.");return;}
        int index=1; while(getConfig().contains(path+".home"+index)) index++;
        getConfig().set(path+".home"+index,p.getLocation()); saveConfig(); msg(p,"Home home"+index+" criada!");
    }

    private void deleteHome(Player p, String home) {
        String path = "players." + id(p) + ".homes." + home;
        if (!getConfig().contains(path)) { msg(p, "Home não encontrada."); return; }
        getConfig().set(path, null); saveConfig(); msg(p, "Home " + home + " apagada.");
    }

    private void teleportHome(Player p,String home) {
        if (inCombat(p)) { msg(p, "§cVocê não pode usar HOME durante o combate!"); return; }
        Location loc=getConfig().getLocation("players."+id(p)+".homes."+home);
        if(loc==null){msg(p,"Home não encontrada.");return;}
        p.teleport(loc); msg(p,"Teleportado para "+home+"."); p.closeInventory();
    }

    private void openWarpMenu(Player p) {
        ConfigurationSection section=getConfig().getConfigurationSection("warps");
        List<String> names=section==null?new ArrayList<>():new ArrayList<>(section.getKeys(false)); names.sort(String.CASE_INSENSITIVE_ORDER);
        Inventory inv=createMenuInventory(54,WARP_MENU); int slot=0;
        for(String name:names){if(slot>=45)break;inv.setItem(slot++,button(Material.ENDER_EYE,"§b"+name));}
        inv.setItem(49,button(Material.BARRIER,BACK_BUTTON));openMenuInventory(p, inv);
    }

    private void teleportWarp(Player p,String warp) {
        if (inCombat(p)) { msg(p, "§cVocê não pode usar WARPS durante o combate!"); return; }
        Location loc=getConfig().getLocation("warps."+warp); if(loc==null){msg(p,"Warp não encontrada.");return;}
        p.teleport(loc);msg(p,"Teleportado para "+warp+".");p.closeInventory();
    }

    private void openShop(Player p) {
        Inventory inv = createMenuInventory( 36, SHOP_MAIN_MENU);
        inv.setItem(11, button(Material.CHEST, "§e§lLOJA NORMAL"));
        inv.setItem(13, gemIcon("§b§lITENS ESPECIAIS (GEMAS)"));
        inv.setItem(15, button(Material.NETHER_STAR, "§6§lITENS EXCLUSIVOS (GEMAS)"));
        inv.setItem(31, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openNormalShop(Player p) {
        Inventory inv = createMenuInventory( 36, SHOP_CATEGORIES);
        Material[] icons = {Material.DIAMOND, Material.BRICKS, Material.OAK_LOG, Material.WHEAT, Material.COOKED_BEEF, Material.REDSTONE,
                Material.IRON_SWORD, Material.NETHERRACK, Material.PAINTING, Material.CHEST, Material.NETHER_STAR, Material.BARREL};
        int[] slots = {10,11,12,13,14,15,16,19,20,21,22,23};
        for (int i = 0; i < SHOP_CATEGORIES_LIST.size(); i++) inv.setItem(slots[i], button(icons[i], "§e§l" + SHOP_CATEGORIES_LIST.get(i)));
        inv.setItem(25, button(Material.CHEST, "§e§lTODOS OS ITENS"));
        inv.setItem(29, button(Material.GOLD_INGOT, "§a§lVENDER ITEM DO INVENTÁRIO"));
        inv.setItem(30, button(Material.CHEST, "§a§lVENDER TUDO"));
        inv.setItem(31, button(Material.BARRIER, BACK_BUTTON)); openMenuInventory(p, inv);
    }

    private void openShopCategory(Player p, String category) { openShopCategory(p, category, 0); }

    private void openShopCategory(Player p, String category, int requestedPage) {
        List<ShopProduct> products = SHOP_PRODUCTS.stream().filter(product -> product.category().equals(category)).toList();
        int pages = Math.max(1, (products.size() + 44) / 45);
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        shopPages.put(p.getUniqueId(), page);
        Inventory inv = createMenuInventory( 54, SHOP_CATEGORY_PREFIX + category + " #" + (page + 1));
        int start = page * 45;
        for (int i = start; i < Math.min(start + 45, products.size()); i++) {
            ShopProduct product = products.get(i); ItemStack item = new ItemStack(product.material()); ItemMeta meta = item.getItemMeta();
            meta.setDisplayName("§f§l" + product.name() + "§f");
            meta.setLore(List.of("§7Preço: §a$" + shopPrice(product), "§eClique: 1 unidade", "§eShift + clique: 16 unidades", shopLimited(product) ? "§cItem especial limitado" : "§7Categoria: " + category));
            item.setItemMeta(meta); inv.setItem(i - start, item);
        }
        inv.setItem(45, button(Material.ARROW, "§e§lPÁGINA ANTERIOR"));
        inv.setItem(46, button(Material.ARROW, "§e§lPRÓXIMA PÁGINA"));
        inv.setItem(47, button(Material.GOLD_INGOT, "§a§lVENDER ITEM DO INVENTÁRIO"));
        inv.setItem(48, button(Material.CHEST, SHOP_SELL_ALL));
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        inv.setItem(50, button(Material.PAPER, "§fPágina " + (page + 1) + "/" + pages + " • " + products.size() + " itens"));
        inv.setItem(51, button(Material.CHEST, "§e§lTODOS OS ITENS"));
        openMenuInventory(p, inv);
    }

    private double shopPrice(ShopProduct product) { return getConfig().getDouble("shop.prices." + product.material().name(), product.price()); }
    private boolean shopLimited(ShopProduct product) { return getConfig().getBoolean("shop.limited." + product.material().name(), product.limited()); }

    // Recompra conservadora: redstone vale apenas 1% do preço de catálogo; demais itens, 25%.
    // O limite diário impede qualquer farm automática de inflar a economia sem controle.
    private double sellUnitPrice(ShopProduct product) {
        double multiplier = product.category().equalsIgnoreCase("Redstone") ? 0.01 : 0.25;
        return Math.max(0.01, Math.floor(shopPrice(product) * multiplier * 100.0) / 100.0);
    }

    private double dailySellLimit(Player player) {
        return Math.max(0.0, getConfig().getDouble("shop.daily-sell-limit", 25000.0));
    }

    private double dailySellRemaining(Player player) {
        String base = "players." + id(player);
        String today = LocalDate.now().toString();
        if (!today.equals(getConfig().getString(base + ".shopSellDate", ""))) {
            getConfig().set(base + ".shopSellDate", today);
            getConfig().set(base + ".shopSellTotal", 0.0);
        }
        return Math.max(0.0, dailySellLimit(player) - getConfig().getDouble(base + ".shopSellTotal", 0.0));
    }

    private void creditSale(Player player, double amount) {
        if (amount <= 0 || !Double.isFinite(amount)) return;
        String base = "players." + id(player);
        getConfig().set(base + ".shopSellTotal", getConfig().getDouble(base + ".shopSellTotal", 0.0) + amount);
        addMoney(player, amount);
    }

    private ShopProduct findProduct(String name){return SHOP_PRODUCTS.stream().filter(product->product.name().equalsIgnoreCase(name)).findFirst().orElse(null);}
    private void openAllShopProducts(Player p, int requestedPage) {
        List<ShopProduct> products = SHOP_PRODUCTS.stream().sorted(Comparator.comparing(ShopProduct::name, String.CASE_INSENSITIVE_ORDER)).toList();
        int pages = Math.max(1, (products.size() + 44) / 45);
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        Inventory inv = createMenuInventory( 54, SHOP_SEARCH_MENU);
        int start = page * 45;
        for (int i = start; i < Math.min(start + 45, products.size()); i++) {
            ShopProduct product = products.get(i);
            ItemStack item = new ItemStack(product.material());
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName("§f§l" + product.name());
            meta.setLore(List.of("§7Preço: §a$" + shopPrice(product), "§eClique: 1 unidade", "§eShift + clique: 16 unidades"));
            item.setItemMeta(meta);
            inv.setItem(i - start, item);
        }
        inv.setItem(45, button(Material.ARROW, "§e§lPÁGINA ANTERIOR"));
        inv.setItem(46, button(Material.ARROW, "§e§lPRÓXIMA PÁGINA"));
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        inv.setItem(50, button(Material.PAPER, "§fPágina " + (page + 1) + "/" + pages + " • " + products.size() + " itens"));
        shopPages.put(p.getUniqueId(), page);
        openMenuInventory(p, inv);
    }

    private void openSpecialShop(Player p) {
        Inventory inv = createMenuInventory( 54, SHOP_SPECIAL_MENU);
        Map<Integer, SpecialPurchase> slots = new HashMap<>();
        int slot = 10;
        addGemShopItem(inv, slots, slot++, Material.ENCHANTED_BOOK, "§bLivro: Queda Suave IV", "enchant", "feather_falling:4", 10);
        addGemShopItem(inv, slots, slot++, Material.ENCHANTED_BOOK, "§bLivro: Proteção III", "enchant", "protection:3", 10);
        addGemShopItem(inv, slots, slot++, Material.ENCHANTED_BOOK, "§bLivro: Eficiência IV", "enchant", "efficiency:4", 12);
        addGemShopItem(inv, slots, slot++, Material.ENCHANTED_BOOK, "§bLivro: Inquebrável III", "enchant", "unbreaking:3", 15);
        addGemShopItem(inv, slots, slot++, Material.ENCHANTED_BOOK, "§bLivro: Fortuna III", "enchant", "fortune:3", 18);
        addGemShopItem(inv, slots, slot++, Material.ENCHANTED_BOOK, "§bLivro: Toque Suave I", "enchant", "silk_touch:1", 20);
        addGemShopItem(inv, slots, slot++, Material.ENCHANTED_BOOK, "§dLivro: Remendo", "enchant", "mending:1", 25);
        slot = 19;
        addGemShopItem(inv, slots, slot++, Material.NETHERITE_HELMET, "§bCapacete de Netherite", "gear", "NETHERITE_HELMET", 10);
        addGemShopItem(inv, slots, slot++, Material.NETHERITE_CHESTPLATE, "§bPeitoral de Netherite", "gear", "NETHERITE_CHESTPLATE", 15);
        addGemShopItem(inv, slots, slot++, Material.NETHERITE_LEGGINGS, "§bCalças de Netherite", "gear", "NETHERITE_LEGGINGS", 15);
        addGemShopItem(inv, slots, slot++, Material.NETHERITE_BOOTS, "§bBotas de Netherite", "gear", "NETHERITE_BOOTS", 10);
        addGemShopItem(inv, slots, slot++, Material.NETHERITE_PICKAXE, "§bPicareta de Netherite", "gear", "NETHERITE_PICKAXE", 15);
        addGemShopItem(inv, slots, slot++, Material.NETHERITE_AXE, "§bMachado de Netherite", "gear", "NETHERITE_AXE", 15);
        addGemShopItem(inv, slots, slot++, Material.NETHERITE_SHOVEL, "§bPá de Netherite", "gear", "NETHERITE_SHOVEL", 10);
        addGemShopItem(inv, slots, slot++, Material.NETHERITE_HOE, "§bEnxada de Netherite", "gear", "NETHERITE_HOE", 5);
        slot = 37;
        addGemShopItem(inv, slots, slot++, Material.POTION, "§dPoção: Força II", "potion", "strength", 15);
        addGemShopItem(inv, slots, slot++, Material.POTION, "§dPoção: Regeneração II", "potion", "regeneration", 12);
        addGemShopItem(inv, slots, slot++, Material.POTION, "§dPoção: Velocidade II", "potion", "speed", 10);
        addGemShopItem(inv, slots, slot++, Material.POTION, "§dPoção: Resistência ao Fogo", "potion", "fire_resistance", 7);
        addGemShopItem(inv, slots, slot++, Material.POTION, "§dPoção: Mestre Tartaruga", "potion", "turtle_master", 5);
        inv.setItem(49, gemIcon("§bSaldo: " + gems(p) + " gemas"));
        inv.setItem(53, button(Material.BARRIER, BACK_BUTTON));
        specialPurchaseSlots.put(p.getUniqueId(), slots);
        openMenuInventory(p, inv);
    }

    private void openExclusiveShop(Player p) {
        Inventory inv = createMenuInventory( 27, SHOP_EXCLUSIVE_MENU);
        Map<Integer, SpecialPurchase> slots = new HashMap<>();
        addGemShopItem(inv, slots, 11, Material.NETHERITE_PICKAXE, "§b§lPICARETA 3x3", "exclusive", "3x3", 25);
        addGemShopItem(inv, slots, 13, Material.NETHERITE_SHOVEL, "§b§lPÁ NIVELADORA 3x3", "exclusive", "shovel3x3", 20);
        addGemShopItem(inv, slots, 15, Material.NETHERITE_HOE, "§a§lENXADA DE COLHEITA 3x3", "exclusive", "hoe3x3", 35);
        inv.setItem(22, gemIcon("§bSaldo: " + gems(p) + " gemas"));
        inv.setItem(26, button(Material.BARRIER, BACK_BUTTON));
        specialPurchaseSlots.put(p.getUniqueId(), slots);
        openMenuInventory(p, inv);
    }

    private void addGemShopItem(Inventory inv, Map<Integer, SpecialPurchase> slots, int slot,
                                Material icon, String name, String kind, String key, int price) {
        ItemStack item = button(icon, name);
        ItemMeta meta = item.getItemMeta();
        meta.setLore(List.of("§7Preço: §b" + price + " gemas", "§eClique para comprar"));
        item.setItemMeta(meta);
        inv.setItem(slot, item);
        slots.put(slot, new SpecialPurchase(kind, key, price, name));
    }

    private void buyGemPurchase(Player p, SpecialPurchase purchase) {
        if (gems(p) < purchase.price()) {
            msg(p, "§cGemas insuficientes. Você precisa de " + purchase.price() + ".");
            return;
        }
        ItemStack item;
        if (purchase.kind().equals("gear")) {
            Material material = Material.matchMaterial(purchase.key());
            if (material == null) return;
            item = new ItemStack(material);
        } else if (purchase.kind().equals("enchant")) {
            String[] parts = purchase.key().split(":");
            org.bukkit.enchantments.Enchantment enchant = org.bukkit.enchantments.Enchantment.getByKey(NamespacedKey.minecraft(parts[0]));
            if (enchant == null) { msg(p, "§cEncantamento indisponível nesta versão."); return; }
            item = new ItemStack(Material.ENCHANTED_BOOK);
            if (item.getItemMeta() instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta meta) {
                meta.addStoredEnchant(enchant, Integer.parseInt(parts[1]), true);
                item.setItemMeta(meta);
            }
        } else if (purchase.kind().equals("potion")) {
            item = new ItemStack(Material.POTION);
            if (item.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta meta) {
                String key = purchase.key();
                if (key.equals("turtle_master")) {
                    org.bukkit.potion.PotionEffectType resistance = org.bukkit.potion.PotionEffectType.getByName("RESISTANCE");
                    org.bukkit.potion.PotionEffectType slowness = org.bukkit.potion.PotionEffectType.getByName("SLOWNESS");
                    if (resistance != null) meta.addCustomEffect(new org.bukkit.potion.PotionEffect(resistance, 20 * 20, 3), true);
                    if (slowness != null) meta.addCustomEffect(new org.bukkit.potion.PotionEffect(slowness, 20 * 20, 3), true);
                } else {
                    String typeName = key.equals("fire_resistance") ? "FIRE_RESISTANCE" : key.toUpperCase(Locale.ROOT);
                    org.bukkit.potion.PotionEffectType type = org.bukkit.potion.PotionEffectType.getByName(typeName);
                    int duration = key.equals("fire_resistance") ? 20 * 300 : 20 * 90;
                    int amplifier = key.equals("strength") || key.equals("regeneration") || key.equals("speed") ? 1 : 0;
                    if (type != null) meta.addCustomEffect(new org.bukkit.potion.PotionEffect(type, duration, amplifier), true);
                }
                meta.setDisplayName(purchase.label());
                item.setItemMeta(meta);
            }
        } else if (purchase.kind().equals("exclusive")) {
            item = createExclusiveItem(purchase.key());
            if (item == null) return;
        } else return;

        if (p.getInventory().firstEmpty() == -1) {
            msg(p, "§cInventário cheio. Libere espaço para comprar.");
            return;
        }
        p.getInventory().addItem(item);
        setGems(p, gems(p) - purchase.price());
        msg(p, "§aCompra realizada: " + purchase.label() + " §7(-" + purchase.price() + " gemas).");
    }

    private ItemStack createExclusiveItem(String key) {
        Material material;
        String display;
        if (key.equals("3x3")) {
            material = Material.NETHERITE_PICKAXE; display = "§b§lPICARETA 3x3";
        } else if (key.equals("shovel3x3")) {
            material = Material.NETHERITE_SHOVEL; display = "§b§lPÁ NIVELADORA 3x3";
        } else if (key.equals("hoe3x3")) {
            material = Material.NETHERITE_HOE; display = "§a§lENXADA DE COLHEITA 3x3";
        } else return null;
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(display);
        meta.getPersistentDataContainer().set(customToolKey, PersistentDataType.STRING, "3x3");
        item.setItemMeta(meta);
        org.bukkit.enchantments.Enchantment efficiency = org.bukkit.enchantments.Enchantment.getByKey(NamespacedKey.minecraft("efficiency"));
        org.bukkit.enchantments.Enchantment unbreaking = org.bukkit.enchantments.Enchantment.getByKey(NamespacedKey.minecraft("unbreaking"));
        if (efficiency != null) item.addUnsafeEnchantment(efficiency, 5);
        if (unbreaking != null) item.addUnsafeEnchantment(unbreaking, 3);
        return item;
    }

    private void buyProduct(Player p, ShopProduct product, int amount) {
        if (product == null || amount < 1) return;
        if (shopLimited(product)) amount = 1;

        int maxStack = product.material().getMaxStackSize();
        if (amount > maxStack) {
            msg(p, "Quantidade acima do limite por compra.");
            return;
        }

        double total = shopPrice(product) * amount;
        double balance = money(p);
        if (!Double.isFinite(total) || total <= 0 || balance < total) {
            msg(p, "Saldo insuficiente. Preço: $" + total);
            return;
        }

        // Confere o espaço antes de inserir qualquer item para evitar compras parciais grátis.
        int capacity = 0;
        ItemStack sample = new ItemStack(product.material());
        for (ItemStack content : p.getInventory().getStorageContents()) {
            if (content == null || content.getType().isAir()) {
                capacity += maxStack;
            } else if (content.isSimilar(sample)) {
                capacity += Math.max(0, content.getMaxStackSize() - content.getAmount());
            }
            if (capacity >= amount) break;
        }
        if (capacity < amount) {
            msg(p, "Espaço insuficiente no inventário. Nenhum valor foi cobrado.");
            return;
        }

        ItemStack[] inventoryBefore = p.getInventory().getStorageContents();
        for (int i = 0; i < inventoryBefore.length; i++) {
            if (inventoryBefore[i] != null) inventoryBefore[i] = inventoryBefore[i].clone();
        }
        Map<Integer, ItemStack> leftovers = p.getInventory().addItem(new ItemStack(product.material(), amount));
        if (!leftovers.isEmpty()) {
            p.getInventory().setStorageContents(inventoryBefore);
            msg(p, "A compra foi cancelada por falta de espaço. Nenhum valor foi cobrado.");
            return;
        }

        money(p, balance - total);
        msg(p, "Compra realizada: " + amount + "x " + product.name() + " por $" + total + ".");
    }

    private void respondTpa(Player target, boolean accept) {
        UUID targetId = target.getUniqueId();
        UUID requesterId = tpa.get(targetId);
        Long created = tpaCreated.get(targetId);
        boolean targetComesToRequester = tpaHere.getOrDefault(targetId, false);
        if (requesterId == null || created == null) { msg(target, "Você não tem pedidos."); openTpaRequests(target); return; }
        Player requester = Bukkit.getPlayer(requesterId);
        if (System.currentTimeMillis() - created > 60_000L || requester == null) {
            tpa.remove(targetId); tpaCreated.remove(targetId); tpaHere.remove(targetId);
            msg(target, "Pedido expirado ou jogador offline."); openTpaMenu(target); return;
        }
        if (accept && (inCombat(target) || inCombat(requester))) {
            msg(target, "§cO pedido não pode ser aceito enquanto um dos jogadores estiver em combate.");
            openTpaRequests(target);
            return;
        }
        tpa.remove(targetId); tpaCreated.remove(targetId); tpaHere.remove(targetId);
        if (accept) { if (targetComesToRequester) target.teleport(requester.getLocation()); else requester.teleport(target.getLocation()); msg(target, "Pedido aceito."); msg(requester, "Seu pedido foi aceito."); }
        else { msg(target, "Pedido recusado."); msg(requester, "Seu pedido foi recusado."); }
        openTpaMenu(target);
    }

    private void cancelOutgoingTpa(Player requester) {
        UUID targetId = tpa.entrySet().stream().filter(entry -> entry.getValue().equals(requester.getUniqueId()))
                .map(Map.Entry::getKey).findFirst().orElse(null);
        if (targetId == null) { msg(requester, "Você não tem pedido enviado pendente."); return; }
        tpa.remove(targetId); tpaCreated.remove(targetId); tpaHere.remove(targetId); msg(requester, "Pedido cancelado.");
    }

    private void openSellSelection(Player p) {
        Inventory inv = createMenuInventory( 54, SELL_SELECT);
        Map<Integer, SaleSelection> selections = new HashMap<>();
        int slot = 0;
        ItemStack[] contents = p.getInventory().getStorageContents();
        for (int sourceSlot = 0; sourceSlot < contents.length; sourceSlot++) {
            ItemStack stack = contents[sourceSlot];
            if (stack == null || stack.getType().isAir() || isCompass(stack)) continue;
            ShopProduct product = SHOP_PRODUCTS.stream().filter(x -> x.material() == stack.getType()).findFirst().orElse(null);
            if (product == null || slot >= 45) continue;
            ItemStack original = stack.clone();
            ItemStack display = stack.clone();
            ItemMeta meta = display.getItemMeta();
            meta.setLore(List.of("§7Quantidade: §f" + stack.getAmount(), "§7Valor total: §a$" + (Math.floor(sellUnitPrice(product) * stack.getAmount() * 100) / 100), "§eClique para selecionar"));
            display.setItemMeta(meta);
            inv.setItem(slot, display);
            selections.put(slot, new SaleSelection(sourceSlot, original));
            slot++;
        }
        saleMenuSelections.put(p.getUniqueId(), selections);
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        if (slot == 0) msg(p, "Você não possui itens aceitos pela loja.");
        openMenuInventory(p, inv);
    }

    private void openSellQuantity(Player p, SaleSelection selection) {
        ItemStack chosen = selection.item().clone();
        pendingSale.put(p.getUniqueId(), chosen.clone());
        pendingSaleSlot.put(p.getUniqueId(), selection.sourceSlot());
        Inventory inv = createMenuInventory( 27, SELL_QUANTITY);
        int[] amounts = {1, 16, 32, 64};
        int[] slots = {10, 12, 14, 16};
        for (int i = 0; i < amounts.length; i++) {
            int amount = Math.min(amounts[i], chosen.getAmount());
            inv.setItem(slots[i], button(Material.PAPER, "§e§lQUANTIDADE: " + amount));
        }
        inv.setItem(22, button(Material.EMERALD, "§a§lTUDO: " + chosen.getAmount()));
        inv.setItem(26, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openSellConfirmation(Player p, ItemStack chosen) {
        pendingSale.put(p.getUniqueId(), chosen.clone());
        ShopProduct product = SHOP_PRODUCTS.stream().filter(x -> x.material() == chosen.getType()).findFirst().orElse(null);
        if (product == null) return;
        double total = Math.floor(sellUnitPrice(product) * chosen.getAmount() * 100) / 100;
        Inventory inv = createMenuInventory( 27, SELL_CONFIRM);
        inv.setItem(11, button(Material.LIME_WOOL, "§a§lCONFIRMAR VENDA"));
        inv.setItem(13, chosen.clone());
        inv.setItem(15, button(Material.RED_WOOL, "§c§lCANCELAR"));
        openMenuInventory(p, inv);
        msg(p, "Confirme a venda de " + chosen.getAmount() + "x " + product.name() + " por $" + total + ".");
    }

    private void confirmSale(Player p) {
        ItemStack selected = pendingSale.remove(p.getUniqueId());
        Integer sourceSlot = pendingSaleSlot.remove(p.getUniqueId());
        saleMenuSelections.remove(p.getUniqueId());
        if (selected == null || sourceSlot == null) { openSellSelection(p); return; }
        ItemStack current = p.getInventory().getItem(sourceSlot);
        int actualSlot = sourceSlot;
        if (current == null || !current.isSimilar(selected) || current.getAmount() < selected.getAmount()) {
            actualSlot = -1;
            ItemStack[] contents = p.getInventory().getStorageContents();
            for (int slot = 0; slot < contents.length; slot++) {
                ItemStack candidate = contents[slot];
                if (candidate != null && candidate.isSimilar(selected) && candidate.getAmount() >= selected.getAmount()) {
                    current = candidate;
                    actualSlot = slot;
                    break;
                }
            }
        }
        if (actualSlot < 0 || current == null || current.getAmount() < selected.getAmount()) {
            msg(p, "§cO item selecionado não está mais no inventário. Nenhum item ou dinheiro foi alterado.");
            openSellSelection(p);
            return;
        }
        ShopProduct product = SHOP_PRODUCTS.stream().filter(x -> x.material() == selected.getType()).findFirst().orElse(null);
        if (product == null) { msg(p, "§cEste item não é aceito pela loja."); openSellSelection(p); return; }
        int quantity = Math.min(selected.getAmount(), current.getAmount());
        double unitPrice = sellUnitPrice(product);
        double remaining = dailySellRemaining(p);
        int allowed = Math.min(quantity, (int) Math.floor((remaining + 0.000001) / unitPrice));
        if (allowed <= 0) {
            msg(p, "§cLimite diário de vendas atingido ($" + String.format(Locale.US, "%.2f", dailySellLimit(p)) + ").");
            openSellSelection(p);
            return;
        }
        double total = Math.floor(unitPrice * allowed * 100.0) / 100.0;
        current.setAmount(current.getAmount() - allowed);
        if (current.getAmount() <= 0) p.getInventory().setItem(actualSlot, null);
        else p.getInventory().setItem(actualSlot, current);
        creditSale(p, total);
        p.updateInventory();
        msg(p, "§aVocê vendeu " + allowed + "x " + product.name() + " por $" + total + ".");
        openSellSelection(p);
    }

    private void sellAll(Player p) {
        int sold = 0;
        double total = 0.0;
        double remaining = dailySellRemaining(p);
        for (int slot = 0; slot < 36 && remaining >= 0.01; slot++) {
            ItemStack item = p.getInventory().getItem(slot);
            if (item == null || item.getType().isAir() || isCompass(item)) continue;
            ShopProduct product = SHOP_PRODUCTS.stream().filter(entry -> entry.material() == item.getType()).findFirst().orElse(null);
            if (product == null) continue;
            double unitPrice = sellUnitPrice(product);
            int allowed = Math.min(item.getAmount(), (int) Math.floor((remaining + 0.000001) / unitPrice));
            if (allowed <= 0) continue;
            sold += allowed;
            double lineTotal = Math.floor(unitPrice * allowed * 100.0) / 100.0;
            total += lineTotal;
            remaining -= lineTotal;
            if (allowed >= item.getAmount()) p.getInventory().setItem(slot, null);
            else item.setAmount(item.getAmount() - allowed);
        }
        total = Math.floor(total * 100.0) / 100.0;
        if (sold == 0) {
            msg(p, "Você não possui itens aceitos ou atingiu o limite diário de vendas.");
            return;
        }
        creditSale(p, total);
        p.updateInventory();
        msg(p, "Você vendeu " + sold + " itens por $" + total + ". Limite diário: $" + String.format(Locale.US, "%.2f", dailySellLimit(p)) + ".");
    }

    private void sendTpa(Player p, Player target, boolean targetComesToRequester) {
        if (inCombat(p) || (target != null && inCombat(target))) { msg(p, "§cNão é possível solicitar TPA durante um combate."); return; }
        if (target == null || target.equals(p) || !target.isOnline()) { msg(p, "Jogador inválido."); return; }
        tpa.put(target.getUniqueId(), p.getUniqueId());
        tpaCreated.put(target.getUniqueId(), System.currentTimeMillis());
        tpaHere.put(target.getUniqueId(), targetComesToRequester);
        msg(p, "Pedido enviado para " + target.getName() + ". Expira em 60 segundos.");
        msg(target, targetComesToRequester ? p.getName() + " pediu para você ir até ele. Abra a bússola > TPA > Pedidos recebidos." : p.getName() + " pediu para ir até você. Abra a bússola > TPA > Pedidos recebidos.");
    }

    private void openClanColorMenu(Player p) {
        Inventory inv = createMenuInventory( 27, CLAN_COLORS);
        String[] labels = {"BRANCO","AMARELO","VERMELHO","AZUL","VERDE","ROSA","CIANO","LARANJA","ROXO","AZUL ESCURO","VERDE ESCURO","VERMELHO ESCURO"};
        String[] codes = {"§f","§e","§c","§9","§a","§d","§b","§6","§5","§3","§2","§4"};
        for (int i = 0; i < labels.length; i++) inv.setItem(i, button(Material.WHITE_WOOL, "§fCOR: " + labels[i]));
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private String colorCode(String label) {
        return switch (label) {
            case "BRANCO" -> "§f"; case "AMARELO" -> "§e"; case "VERMELHO" -> "§c";
            case "AZUL" -> "§9"; case "VERDE" -> "§a"; case "ROSA" -> "§d";
            case "CIANO" -> "§b"; case "LARANJA" -> "§6"; case "ROXO" -> "§5";
            case "AZUL ESCURO" -> "§3"; case "VERDE ESCURO" -> "§2"; case "VERMELHO ESCURO" -> "§4";
            default -> "§f";
        };
    }

    private void createClanFromCompass(Player p) {
        String ownClan = getConfig().getString("players." + id(p) + ".clan");
        if (hasValidClan(p)) { msg(p, "Você já está em um clan."); openClanMenu(p); return; }
        if (ownClan != null) getConfig().set("players." + id(p) + ".clan", null);
        String base = p.getName().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
        if (base.length() < 3) base = "clan" + base;
        if (base.length() > 12) base = base.substring(0, 12);
        String clan = base;
        int suffix = 2;
        while (getConfig().contains("clans." + clan)) {
            String tail = Integer.toString(suffix++);
            clan = base.substring(0, Math.min(base.length(), 16 - tail.length())) + tail;
        }
        getConfig().set("clans." + clan + ".leader", id(p));
        getConfig().set("clans." + clan + ".members", List.of(id(p)));
        getConfig().set("players." + id(p) + ".clan", clan);
        saveConfig(); refreshPlayerTags();
        msg(p, "§aClan criado pela bússola: " + clan + "!");
        openClanMenu(p);
    }

    private void openClanManageMenu(Player p) {
        String clan = getConfig().getString("players." + id(p) + ".clan");
        if (clan == null || !id(p).equals(getConfig().getString("clans." + clan + ".leader"))) { msg(p, "Somente o líder pode gerenciar o clan."); openClanMenu(p); return; }
        Inventory inv = createMenuInventory( 54, CLAN_MANAGE_MENU);
        int slot = 0;
        for (String member : getConfig().getStringList("clans." + clan + ".members")) {
            if (member.equals(id(p)) || slot >= 45) continue;
            try {
                UUID uuid = UUID.fromString(member);
                String memberName = getConfig().getString("players." + member + ".name", Bukkit.getOfflinePlayer(uuid).getName());
                ItemStack head = offlineHead(uuid, "§eMEMBRO: " + member);
                ItemMeta meta = head.getItemMeta();
                meta.setLore(List.of("§7Jogador: §f" + (memberName == null ? "Desconhecido" : memberName), "§aClique para gerenciar"));
                head.setItemMeta(meta); inv.setItem(slot++, head);
            } catch (Exception ignored) { }
        }
        inv.setItem(51, button(Material.TNT, "§c§lDISSOLVER CLAN"));
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON)); openMenuInventory(p, inv);
    }

    private void openClanMemberActionMenu(Player p) {
        String member = selectedClanMember.get(p.getUniqueId());
        Inventory inv = createMenuInventory( 27, CLAN_MEMBER_ACTION_MENU);
        if (member != null) {
            UUID uuid = null; try { uuid = UUID.fromString(member); } catch (Exception ignored) { }
            if (uuid != null) inv.setItem(13, offlineHead(uuid, "§eMEMBRO SELECIONADO"));
            inv.setItem(11, button(Material.GOLDEN_HELMET, "§e§lTRANSFERIR LIDERANÇA"));
            inv.setItem(15, button(Material.RED_WOOL, "§c§lEXPULSAR MEMBRO"));
        }
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON)); openMenuInventory(p, inv);
    }

    private void openClanDissolveMenu(Player p) {
        Inventory inv = createMenuInventory( 27, CLAN_DISSOLVE_MENU);
        inv.setItem(11, button(Material.RED_WOOL, "§c§lCONFIRMAR DISSOLUÇÃO"));
        inv.setItem(15, button(Material.LIME_WOOL, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openClanInfoMenu(Player p) {
        String clan = getConfig().getString("players." + id(p) + ".clan");
        if (clan == null || !getConfig().contains("clans." + clan)) { msg(p, "Você não está em um clan."); openClanMenu(p); return; }
        Inventory inv = createMenuInventory( 54, CLAN_INFO_MENU);
        String leader = getConfig().getString("clans." + clan + ".leader");
        inv.setItem(4, button(Material.NAME_TAG, "§e§lCLAN: " + clan));
        try {
            UUID leaderId = UUID.fromString(leader);
            String leaderName = getConfig().getString("players." + leader + ".name", Bukkit.getOfflinePlayer(leaderId).getName());
            inv.setItem(13, offlineHead(leaderId, "§6LÍDER: " + (leaderName == null ? "Desconhecido" : leaderName)));
        } catch (Exception ignored) { }
        int slot = 27;
        for (String member : getConfig().getStringList("clans." + clan + ".members")) {
            if (slot >= 45) break;
            try {
                UUID uuid = UUID.fromString(member);
                String memberName = getConfig().getString("players." + member + ".name", Bukkit.getOfflinePlayer(uuid).getName());
                inv.setItem(slot++, offlineHead(uuid, "§f" + (memberName == null ? "Desconhecido" : memberName)));
            } catch (Exception ignored) { }
        }
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON)); openMenuInventory(p, inv);
    }

    private void openClanMenu(Player p) {
        Inventory inv = createMenuInventory( 27, CLANS);
        String ownClan = hasValidClan(p) ? getConfig().getString("players." + id(p) + ".clan") : null;
        inv.setItem(10, button(Material.NAME_TAG, "§e§lCRIAR CLAN"));
        inv.setItem(11, button(Material.PLAYER_HEAD, "§a§lCONVIDAR JOGADOR"));
        inv.setItem(12, button(Material.BOOKSHELF, "§b§lCLANS DISPONÍVEIS"));
        inv.setItem(13, button(Material.EMERALD, "§a§lACEITAR CONVITE"));
        inv.setItem(14, button(Material.PAINTING, "§e§lPERSONALIZAR CORES"));
        inv.setItem(15, button(Material.BOOK, "§e§lINFORMAÇÕES DO CLAN"));
        inv.setItem(16, button(Material.OAK_DOOR, "§c§lSAIR DO CLAN"));
        if (ownClan != null && id(p).equals(getConfig().getString("clans." + ownClan + ".leader"))) inv.setItem(19, button(Material.ANVIL, "§6§lEDITAR CLAN"));
        if (ownClan != null && id(p).equals(getConfig().getString("clans." + ownClan + ".leader"))) {
            inv.setItem(20, button(Material.CHEST, "§6§lGERENCIAR CLAN"));
            inv.setItem(21, button(Material.WRITABLE_BOOK, "§6§lSOLICITAÇÕES"));
        }
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openClanInviteMenu(Player p) {
        String clan = getConfig().getString("players." + id(p) + ".clan");
        if (clan == null || !id(p).equals(getConfig().getString("clans." + clan + ".leader"))) { msg(p, "Somente o líder de um clan pode convidar jogadores."); openClanMenu(p); return; }
        List<? extends Player> candidates = Bukkit.getOnlinePlayers().stream().filter(target -> !target.equals(p)
                && !hasValidClan(target))
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER)).toList();
        Inventory inv = createMenuInventory( 54, CLAN_INVITE_MENU);
        int slot = 0;
        for (Player target : candidates) {
            if (slot >= 45) break;
            ItemStack head = playerHead(target, "§aJOGADOR: " + target.getName());
            ItemMeta meta = head.getItemMeta(); meta.setLore(List.of("§7Clique para enviar convite ao jogador.")); head.setItemMeta(meta);
            inv.setItem(slot++, head);
        }
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        if (slot == 0) msg(p, "Não há jogadores online disponíveis para convidar.");
        openMenuInventory(p, inv);
    }

    private void openClanBrowserMenu(Player p) {
        ConfigurationSection clans = getConfig().getConfigurationSection("clans");
        Inventory inv = createMenuInventory( 54, CLAN_BROWSER_MENU);
        if (clans != null) {
            List<String> names = new ArrayList<>(clans.getKeys(false)); names.sort(String.CASE_INSENSITIVE_ORDER);
            int slot = 0;
            for (String clan : names) {
                if (slot >= 45) break;
                String leader = getConfig().getString("clans." + clan + ".leader");
                UUID leaderId;
                try { leaderId = UUID.fromString(leader); } catch (Exception ex) { continue; }
                ItemStack head = offlineHead(leaderId, "§eCLAN: " + clan);
                ItemMeta meta = head.getItemMeta();
                meta.setLore(List.of("§7Líder: §f" + getConfig().getString("players." + leader + ".name", "Desconhecido"),
                        "§7Membros: §f" + getConfig().getStringList("clans." + clan + ".members").size() + "/8",
                        "§aClique para solicitar entrada"));
                head.setItemMeta(meta); inv.setItem(slot++, head);
            }
        }
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void applyToClan(Player p, String clan) {
        if (getConfig().getString("players." + id(p) + ".clan") != null) { msg(p, "Você já está em um clan."); return; }
        if (!getConfig().contains("clans." + clan)) { msg(p, "Esse clan não existe mais."); openClanBrowserMenu(p); return; }
        if (getConfig().getStringList("clans." + clan + ".members").size() >= 8) { msg(p, "Esse clan está cheio."); openClanBrowserMenu(p); return; }
        String path = "clan-applications." + clan + "." + id(p);
        if (getConfig().contains(path)) { msg(p, "Você já solicitou entrada nesse clan."); return; }
        getConfig().set(path, p.getName()); saveConfig();
        String leaderId = getConfig().getString("clans." + clan + ".leader");
        Player leader = null; try { leader = Bukkit.getPlayer(UUID.fromString(leaderId)); } catch (Exception ignored) { }
        if (leader != null) msg(leader, "§e" + p.getName() + " solicitou entrar no seu clan. Veja as solicitações na bússola.");
        msg(p, "Solicitação enviada ao líder do clan " + clan + "."); p.closeInventory();
    }

    private void openClanRequestsMenu(Player p) {
        String clan = getConfig().getString("players." + id(p) + ".clan");
        if (clan == null || !id(p).equals(getConfig().getString("clans." + clan + ".leader"))) { msg(p, "Somente o líder pode ver as solicitações."); openClanMenu(p); return; }
        Inventory inv = createMenuInventory( 54, CLAN_REQUESTS_MENU);
        ConfigurationSection requests = getConfig().getConfigurationSection("clan-applications." + clan);
        int slot = 0;
        if (requests != null) for (String applicant : requests.getKeys(false)) {
            if (slot >= 45) break;
            try {
                UUID applicantId = UUID.fromString(applicant);
                String playerName = requests.getString(applicant, "Desconhecido");
                ItemStack head = offlineHead(applicantId, "§eSOLICITANTE: " + applicant);
                ItemMeta meta = head.getItemMeta(); meta.setLore(List.of("§7Jogador: §f" + playerName, "§aClique esquerdo: aprovar", "§cClique direito: recusar")); head.setItemMeta(meta);
                inv.setItem(slot++, head);
            } catch (Exception ignored) { }
        }
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        if (slot == 0) msg(p, "Seu clan não tem solicitações pendentes.");
        openMenuInventory(p, inv);
    }

    private void handleClanApplication(Player leader, String applicant, boolean reject) {
        String clan = getConfig().getString("players." + id(leader) + ".clan");
        if (clan == null || !id(leader).equals(getConfig().getString("clans." + clan + ".leader"))) { msg(leader, "Somente o líder pode administrar solicitações."); return; }
        String path = "clan-applications." + clan + "." + applicant;
        if (!getConfig().contains(path)) { msg(leader, "Essa solicitação não está mais disponível."); openClanRequestsMenu(leader); return; }
        if (reject) { getConfig().set(path, null); saveConfig(); msg(leader, "Solicitação recusada."); openClanRequestsMenu(leader); return; }
        List<String> members = getConfig().getStringList("clans." + clan + ".members");
        if (members.size() >= 8) { msg(leader, "Seu clan já tem 8 membros."); return; }
        if (getConfig().getString("players." + applicant + ".clan") != null) { getConfig().set(path, null); saveConfig(); msg(leader, "Esse jogador já entrou em outro clan."); openClanRequestsMenu(leader); return; }
        members.add(applicant); getConfig().set("clans." + clan + ".members", members);
        getConfig().set("players." + applicant + ".clan", clan); getConfig().set(path, null); saveConfig(); refreshPlayerTags();
        Player joined = null; try { joined = Bukkit.getPlayer(UUID.fromString(applicant)); } catch (Exception ignored) { }
        if (joined != null) msg(joined, "Sua solicitação foi aceita! Você entrou no clan " + clan + ".");
        msg(leader, "Jogador adicionado ao clan."); openClanRequestsMenu(leader);
    }

    private void openClanInvitesMenu(Player p) {
        Inventory inv = createMenuInventory( 27, CLAN_INVITES_MENU);
        String clan = getConfig().getString("clan-invites." + id(p));
        if (clan != null && getConfig().contains("clans." + clan)) {
            String leader = getConfig().getString("clans." + clan + ".leader");
            try {
                ItemStack head = offlineHead(UUID.fromString(leader), "§eCONVITE: " + clan);
                ItemMeta meta = head.getItemMeta(); meta.setLore(List.of("§aClique esquerdo para aceitar", "§cClique direito para recusar")); head.setItemMeta(meta); inv.setItem(13, head);
            } catch (Exception ignored) { }
        } else inv.setItem(13, button(Material.BARRIER, "§cNenhum convite pendente"));
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON)); openMenuInventory(p, inv);
    }

    private void buy(Player p, String name) {
        String clean = name.replaceFirst("^§.", "");
        ShopProduct product = findProduct(clean);
        if (product != null) buyProduct(p, product, 1);
    }

    private void openTagAdminTargetMenu(Player admin) {
        if (!admin.isOp() && !admin.hasPermission("csdprbsmc.admin")) { msg(admin, "Você não tem permissão."); return; }
        Inventory inv = createMenuInventory( 54, TAG_ADMIN_MENU);
        Map<Integer, UUID> targets = new HashMap<>();
        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers().stream()
                .filter(player -> !player.equals(admin))
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER)).toList()) {
            if (slot >= 45) break;
            inv.setItem(slot, playerHead(target, "§e§l" + target.getName()));
            targets.put(slot, target.getUniqueId());
            slot++;
        }
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        tagAdminTargets.put(admin.getUniqueId(), targets);
        openMenuInventory(admin, inv);
    }

    private void openTagAdminEditMenu(Player admin, Player target) {
        if (!admin.isOp() && !admin.hasPermission("csdprbsmc.admin")) { msg(admin, "Você não tem permissão."); return; }
        Inventory inv = createMenuInventory( 27, TAG_EDIT_MENU);
        inv.setItem(4, playerHead(target, "§e§lJOGADOR: " + target.getName()));
        inv.setItem(10, button(Material.NAME_TAG, "§e§lMEMBRO PADRÃO"));
        inv.setItem(12, button(Material.GOLD_INGOT, "§6§lTAG VIP"));
        inv.setItem(14, button(Material.IRON_HELMET, "§e§lTAG AJUDANTE"));
        inv.setItem(16, button(Material.SHIELD, "§6§lTAG MOD"));
        inv.setItem(18, button(Material.NETHER_STAR, "§e§lTAG ADMIN"));
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(admin, inv);
    }

    private void openProfileMenu(Player p) {
        String path = "players." + id(p);
        Inventory inv = createMenuInventory( 27, PROFILE_MENU);
        inv.setItem(10, button(Material.GOLD_INGOT, "§eCARTEIRA: §a$" + money(p)));
        inv.setItem(12, button(Material.BARREL, "§6BANCO: §a$" + getConfig().getDouble(path + ".bank")));
        inv.setItem(14, button(Material.NETHER_STAR, "§eREPUTAÇÃO: §f" + getConfig().getInt(path + ".reputation")));
        inv.setItem(16, button(Material.IRON_SWORD, "§cKILLS: §f" + getConfig().getInt(path + ".kills")));
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openPayTargetMenu(Player p) {
        Inventory inv = createMenuInventory( 54, PAY_TARGET_MENU);
        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers().stream().filter(other -> !other.equals(p)).sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER)).toList()) {
            if (slot >= 45) break;
            inv.setItem(slot++, playerHead(target, "§eJOGADOR: " + target.getName()));
        }
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openPayAmountMenu(Player p) {
        Inventory inv = createMenuInventory( 27, PAY_AMOUNT_MENU);
        double[] amounts = {10, 50, 100, 500, 1000};
        int[] slots = {10, 11, 12, 13, 14};
        for (int i=0;i<amounts.length;i++) inv.setItem(slots[i], button(Material.GOLD_INGOT, "§eVALOR: " + (long)amounts[i]));
        inv.setItem(16, button(Material.EMERALD_BLOCK, "§a§lVALOR: TUDO"));
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openBankMenu(Player p) {
        String path = "players." + id(p) + ".bank";
        Inventory inv = createMenuInventory( 54, BANK_MENU);
        inv.setItem(4, button(Material.BARREL, "§6§lSALDO DO BANCO: §a$" + getConfig().getDouble(path)));
        inv.setItem(22, button(Material.GOLD_INGOT, "§e§lCARTEIRA: §a$" + money(p)));
        double[] values = {10, 50, 100, 500, 1000};
        int[] deposits = {10, 11, 12, 13, 14}, withdrawals = {28, 29, 30, 31, 32};
        for (int i=0;i<values.length;i++) {
            inv.setItem(deposits[i], button(Material.LIME_DYE, "§aDEPOSITAR: " + (long)values[i]));
            inv.setItem(withdrawals[i], button(Material.YELLOW_DYE, "§eSACAR: " + (long)values[i]));
        }
        inv.setItem(16, button(Material.EMERALD_BLOCK, "§a§lDEPOSITAR: TUDO"));
        inv.setItem(34, button(Material.GOLD_BLOCK, "§e§lSACAR: TUDO"));
        inv.setItem(40, button(Material.EMERALD, "§a§lTRANSFERIR DINHEIRO"));
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void transferBank(Player p, boolean deposit, double amount) {
        if (!Double.isFinite(amount) || amount <= 0) { msg(p, "Valor inválido."); return; }
        String path = "players." + id(p) + ".bank";
        double bank = getConfig().getDouble(path);
        if (deposit) {
            if (money(p) + 0.000001 < amount) { msg(p, "Saldo da carteira insuficiente."); return; }
            money(p, money(p) - amount); getConfig().set(path, bank + amount);
        } else {
            if (bank + 0.000001 < amount) { msg(p, "Saldo bancário insuficiente."); return; }
            getConfig().set(path, bank - amount); addMoney(p, amount);
        }
        saveConfig();
        msg(p, deposit ? "§aDepósito realizado: $" + amount : "§aSaque realizado: $" + amount);
    }

    private void handleBankCommand(Player p, String[] args) {
        String path = "players." + id(p) + ".bank";
        if (args.length == 0) { msg(p, "Saldo em banco: §a$" + getConfig().getDouble(path) + " §f| Use /bank depositar <valor> ou /bank sacar <valor>."); return; }
        if (args.length != 2) { msg(p, "Use /bank depositar <valor> ou /bank sacar <valor>."); return; }
        try {
            double amount = Double.parseDouble(args[1].replace(",", "."));
            if (!Double.isFinite(amount) || amount <= 0) { msg(p, "Valor inválido."); return; }
            double bank = getConfig().getDouble(path);
            if (args[0].equalsIgnoreCase("depositar")) {
                if (money(p) < amount) { msg(p, "Saldo em mãos insuficiente."); return; }
                money(p, money(p)-amount); getConfig().set(path, bank+amount);
            } else if (args[0].equalsIgnoreCase("sacar")) {
                if (bank < amount) { msg(p, "Saldo bancário insuficiente."); return; }
                getConfig().set(path, bank-amount); addMoney(p, amount);
            } else { msg(p, "Use depositar ou sacar."); return; }
            saveConfig(); msg(p, "Operação concluída. Banco: §a$" + getConfig().getDouble(path));
        } catch (NumberFormatException ex) { msg(p, "Valor inválido."); }
    }

    private void openTradeTargetMenu(Player p) {
        if (inCombat(p)) { msg(p, "§cVocê não pode iniciar uma troca durante o combate."); return; }
        Inventory inv = createMenuInventory( 54, TRADE_TARGET_MENU);
        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers().stream().filter(other -> !other.equals(p) && !inCombat(other)).sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER)).toList()) {
            if (slot >= 45) break;
            ItemStack head = playerHead(target, "§eJOGADOR: " + target.getName());
            ItemMeta meta = head.getItemMeta(); meta.setLore(List.of("§7Clique para enviar uma solicitação de troca.")); head.setItemMeta(meta);
            inv.setItem(slot++, head);
        }
        inv.setItem(45, button(Material.WRITABLE_BOOK, "§e§lPEDIDOS RECEBIDOS"));
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        if (slot == 0) msg(p, "Não há jogadores disponíveis para trocar agora.");
        openMenuInventory(p, inv);
    }

    private void openTradeRequestsMenu(Player p) {
        UUID requesterId = tradeRequests.get(p.getUniqueId());
        Player requester = requesterId == null ? null : Bukkit.getPlayer(requesterId);
        Inventory inv = createMenuInventory( 27, TRADE_REQUEST_MENU);
        if (requester != null) {
            ItemStack head = playerHead(requester, "§ePEDIDO DE: " + requester.getName());
            ItemMeta meta = head.getItemMeta();
            meta.setLore(List.of("§7Esse jogador quer negociar itens com você."));
            head.setItemMeta(meta);
            inv.setItem(13, head);
            inv.setItem(11, button(Material.LIME_WOOL, "§a§lACEITAR TROCA"));
            inv.setItem(15, button(Material.RED_WOOL, "§c§lRECUSAR TROCA"));
        } else {
            tradeRequests.remove(p.getUniqueId());
            inv.setItem(13, button(Material.BARRIER, "§cNENHUM PEDIDO PENDENTE"));
        }
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void handleTradeCommand(Player p, String[] args) {
        if (args.length == 0) { msg(p, "Use /trade <jogador>, /trade aceitar ou /trade recusar."); return; }
        if (args[0].equalsIgnoreCase("aceitar")) {
            UUID requesterId = tradeRequests.remove(p.getUniqueId());
            Player requester = requesterId == null ? null : Bukkit.getPlayer(requesterId);
            if (requester == null || inCombat(p) || (requester != null && inCombat(requester)) || tradeByPlayer.containsKey(p.getUniqueId()) || tradeByPlayer.containsKey(requester.getUniqueId())) { msg(p, "Solicitação expirada ou um jogador está indisponível para trocar."); return; }
            TradeSession session = new TradeSession(requester.getUniqueId(), p.getUniqueId());
            tradeByPlayer.put(session.a, session); tradeByPlayer.put(session.b, session);
            openTradeMenu(requester); openTradeMenu(p); msg(requester, p.getName() + " aceitou sua solicitação de troca.");
        } else if (args[0].equalsIgnoreCase("recusar")) {
            UUID requesterId = tradeRequests.remove(p.getUniqueId()); Player requester = requesterId == null ? null : Bukkit.getPlayer(requesterId);
            msg(p, "Solicitação recusada."); if (requester != null) msg(requester, p.getName() + " recusou a troca.");
        } else {
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null || target.equals(p) || tradeByPlayer.containsKey(p.getUniqueId()) || tradeByPlayer.containsKey(target.getUniqueId()) || inCombat(p) || inCombat(target)) { msg(p, "Jogador indisponível para troca."); return; }
            tradeRequests.put(target.getUniqueId(), p.getUniqueId()); msg(p, "Solicitação enviada para " + target.getName() + ".");
            msg(target, p.getName() + " quer trocar itens com você. Abra a bússola > Trocas > Pedidos recebidos.");
        }
    }

    private void openTradeMenu(Player p) {
        TradeSession session = tradeByPlayer.get(p.getUniqueId()); if (session == null) return;
        UUID own = p.getUniqueId(), other = session.other(own); Player partner = Bukkit.getPlayer(other);
        Inventory inv = createMenuInventory( 54, TRADE_MENU);
        List<ItemStack> ownOffer = session.offers.get(own), otherOffer = session.offers.get(other);
        for (int i=0;i<Math.min(18,ownOffer.size());i++) inv.setItem(i, ownOffer.get(i).clone());
        for (int i=0;i<Math.min(18,otherOffer.size());i++) inv.setItem(27+i, otherOffer.get(i).clone());
        inv.setItem(45, button(Material.PAPER, "§e§lSEUS ITENS"));
        inv.setItem(47, button(Material.GOLD_INGOT, "§6§lPEDIR MAIS"));
        inv.setItem(49, button(session.accepted.contains(own) ? Material.LIME_WOOL : Material.GREEN_WOOL, session.accepted.contains(own) ? "§a§lACEITE REGISTRADO" : "§a§lACEITAR TROCA"));
        inv.setItem(51, button(Material.PAPER, "§e§lOFERTA DE " + (partner == null ? "JOGADOR" : partner.getName())));
        inv.setItem(53, button(Material.RED_WOOL, "§c§lRECUSAR TROCA"));
        openMenuInventory(p, inv);
    }

    private void giveTradeItems(Player player, List<ItemStack> items) {
        if (player == null) return;
        for (ItemStack item : items) {
            Map<Integer, ItemStack> left = player.getInventory().addItem(item.clone());
            left.values().forEach(extra -> player.getWorld().dropItemNaturally(player.getLocation(), extra));
        }
    }

    private void cancelTrade(Player player, String reason) {
        TradeSession session = tradeByPlayer.get(player.getUniqueId()); if (session == null) return;
        Player a = Bukkit.getPlayer(session.a), b = Bukkit.getPlayer(session.b);
        giveTradeItems(a, session.offers.get(session.a)); giveTradeItems(b, session.offers.get(session.b));
        tradeByPlayer.remove(session.a); tradeByPlayer.remove(session.b);
        if (a != null) { a.closeInventory(); msg(a, reason); }
        if (b != null) { b.closeInventory(); msg(b, reason); }
    }

    private void finishTrade(TradeSession session) {
        Player a = Bukkit.getPlayer(session.a), b = Bukkit.getPlayer(session.b);
        if (a == null || b == null) { if (a != null) cancelTrade(a, "Troca cancelada: jogador desconectou."); else if (b != null) cancelTrade(b, "Troca cancelada: jogador desconectou."); return; }
        giveTradeItems(a, session.offers.get(session.b)); giveTradeItems(b, session.offers.get(session.a));
        tradeByPlayer.remove(session.a); tradeByPlayer.remove(session.b);
        a.closeInventory(); b.closeInventory(); msg(a, "§aTroca concluída!"); msg(b, "§aTroca concluída!");
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void tradeInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p) || !plain(event.getView().getTitle()).equals(plain(TRADE_MENU))) return;
        TradeSession session = tradeByPlayer.get(p.getUniqueId()); if (session == null) { event.setCancelled(true); return; }
        event.setCancelled(true);
        if (event.getClickedInventory() == null) return;
        if (event.getClickedInventory() == event.getView().getBottomInventory()) {
            int slot = event.getSlot(); if (slot < 0 || slot >= 36) return;
            ItemStack clicked = p.getInventory().getItem(slot); if (clicked == null || clicked.getType().isAir()) return;
            if (session.offers.get(p.getUniqueId()).size() >= 18) { msg(p, "Limite de 18 espaços de oferta por jogador."); return; }
            session.offers.get(p.getUniqueId()).add(clicked.clone()); p.getInventory().setItem(slot, null);
            session.accepted.clear(); Player other = Bukkit.getPlayer(session.other(p.getUniqueId())); if (other != null) openTradeMenu(other); openTradeMenu(p); return;
        }
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        int slot = event.getSlot();
        if (slot >= 0 && slot < 18) {
            List<ItemStack> offer = session.offers.get(p.getUniqueId());
            if (slot < offer.size()) { giveTradeItems(p, List.of(offer.remove(slot))); session.accepted.clear(); Player other=Bukkit.getPlayer(session.other(p.getUniqueId())); if(other!=null)openTradeMenu(other);openTradeMenu(p); }
            return;
        }
        String name = event.getCurrentItem() == null || !event.getCurrentItem().hasItemMeta() ? "" : plain(event.getCurrentItem().getItemMeta().getDisplayName());
        if (name.equals("PEDIR MAIS")) {
            Player other = Bukkit.getPlayer(session.other(p.getUniqueId())); session.accepted.clear();
            if (other != null) msg(other, "§e" + p.getName() + " pediu mais itens em troca dessa oferta!");
            openTradeMenu(p); if (other != null) openTradeMenu(other);
        } else if (name.equals("ACEITAR TROCA")) {
            session.accepted.add(p.getUniqueId()); Player other=Bukkit.getPlayer(session.other(p.getUniqueId()));
            if (other != null) msg(other, "§a" + p.getName() + " aceitou a oferta.");
            if (session.accepted.size() == 2) finishTrade(session); else openTradeMenu(p);
        } else if (name.equals("RECUSAR TROCA")) cancelTrade(p, "Troca recusada.");
    }

    @EventHandler
    public void tradeInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player p) || !plain(event.getView().getTitle()).equals(plain(TRADE_MENU))) return;
        Bukkit.getScheduler().runTask(this, () -> {
            if (tradeByPlayer.containsKey(p.getUniqueId()) && !plain(p.getOpenInventory().getTitle()).equals(plain(TRADE_MENU))) cancelTrade(p, "Troca cancelada porque um jogador fechou o menu.");
        });
    }

    private void handleAuctionCommand(Player p, String[] args) {
        if (args.length == 2 && args[0].equalsIgnoreCase("vender")) {
            ItemStack hand = p.getInventory().getItemInMainHand();
            if (hand == null || hand.getType().isAir() || isCompass(hand)) { msg(p, "Segure o item que deseja anunciar."); return; }
            try {
                double price = Double.parseDouble(args[1].replace(",", "."));
                if (!Double.isFinite(price) || price <= 0) { msg(p, "Preço inválido."); return; }
                String key = UUID.randomUUID().toString(); String path = "auction.listings." + key;
                getConfig().set(path + ".owner", id(p)); getConfig().set(path + ".name", p.getName()); getConfig().set(path + ".price", price); getConfig().set(path + ".item", hand.clone());
                p.getInventory().setItemInMainHand(null); saveConfig(); msg(p, "Item anunciado por $" + price + ". Código: " + key.substring(0,8)); openAuction(p);
            } catch (NumberFormatException ex) { msg(p, "Use /auction vender <preço>."); }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("cancelar")) {
            String key = findAuctionKey(args[1]); if (key == null) { msg(p, "Anúncio não encontrado."); return; }
            String path = "auction.listings." + key;
            if (!id(p).equals(getConfig().getString(path + ".owner"))) { msg(p, "Você só pode cancelar seus próprios anúncios."); return; }
            ItemStack item = getConfig().getItemStack(path + ".item"); if (item != null) giveTradeItems(p, List.of(item));
            getConfig().set(path, null); saveConfig(); msg(p, "Anúncio cancelado.");
        } else openAuction(p);
    }

    private String findAuctionKey(String prefix) {
        ConfigurationSection section = getConfig().getConfigurationSection("auction.listings"); if (section == null) return null;
        for (String key : section.getKeys(false)) if (key.startsWith(prefix)) return key;
        return null;
    }

    private void openAuction(Player p) {
        Inventory inv = createMenuInventory( 54, AUCTION_MENU); Map<Integer,String> slots = new HashMap<>();
        ConfigurationSection section = getConfig().getConfigurationSection("auction.listings"); int slot=0;
        if (section != null) for (String key : section.getKeys(false)) {
            if (slot >= 45) break; String path="auction.listings."+key; ItemStack item=getConfig().getItemStack(path+".item");
            if (item == null) continue; ItemStack display=item.clone(); ItemMeta meta=display.getItemMeta();
            List<String> lore=meta.hasLore()?new ArrayList<>(meta.getLore()):new ArrayList<>();
            lore.add("§7Vendedor: §f"+getConfig().getString(path+".name","Desconhecido")); lore.add("§7Preço: §a$"+getConfig().getDouble(path+".price")); lore.add("§8ID: "+key.substring(0,8)); lore.add("§eClique para comprar");
            meta.setLore(lore); display.setItemMeta(meta); inv.setItem(slot,display); slots.put(slot,key); slot++;
        }
        auctionSlots.put(p.getUniqueId(),slots);
        inv.setItem(45,button(Material.GOLD_INGOT,"§a§lANUNCIAR ITEM"));
        inv.setItem(49,button(Material.BARRIER,BACK_BUTTON)); openMenuInventory(p, inv);
    }

    private void openAuctionItemMenu(Player p) {
        Inventory inv = createMenuInventory( 54, AUCTION_ITEM_MENU);
        Map<Integer,Integer> slots = new HashMap<>();
        for (int source=0; source<36; source++) {
            ItemStack item = p.getInventory().getItem(source);
            if (item == null || item.getType().isAir() || isCompass(item)) continue;
            ItemStack display = item.clone();
            ItemMeta meta = display.getItemMeta();
            List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            lore.add("§aClique para anunciar esta pilha");
            meta.setLore(lore); display.setItemMeta(meta);
            int target=slots.size(); if(target>=45) break;
            inv.setItem(target,display); slots.put(target,source);
        }
        auctionItemSlots.put(p.getUniqueId(),slots);
        inv.setItem(49,button(Material.BARRIER,BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openAuctionPriceMenu(Player p) {
        Inventory inv = createMenuInventory( 27, AUCTION_PRICE_MENU);
        double[] prices={10,50,100,250,500,1000,5000}; int[] slots={10,11,12,13,14,15,16};
        for(int i=0;i<prices.length;i++) inv.setItem(slots[i],button(Material.GOLD_INGOT,"§ePREÇO: "+(long)prices[i]));
        inv.setItem(22,button(Material.BARRIER,BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void auctionItemSelectionClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        String title=plain(event.getView().getTitle());
        if(title.equals(plain(AUCTION_ITEM_MENU))) {
            event.setCancelled(true);
            if(event.getClickedInventory()!=event.getView().getTopInventory()) return;
            Integer source=auctionItemSlots.getOrDefault(p.getUniqueId(),Map.of()).get(event.getSlot());
            if(source==null) return;
            ItemStack original=p.getInventory().getItem(source);
            if(original==null||original.getType().isAir()||isCompass(original)){msg(p,"Esse item não está mais disponível.");openAuctionItemMenu(p);return;}
            pendingAuction.put(p.getUniqueId(),new AuctionSelection(source,original.clone()));
            openAuctionPriceMenu(p);
        } else if(title.equals(plain(AUCTION_PRICE_MENU))) {
            event.setCancelled(true);
            if(event.getClickedInventory()!=event.getView().getTopInventory()) return;
            ItemStack clicked=event.getCurrentItem();
            if(clicked==null||!clicked.hasItemMeta()||!clicked.getItemMeta().hasDisplayName()) return;
            String label=plain(clicked.getItemMeta().getDisplayName()); if(!label.startsWith("PREÇO: ")) return;
            double price; try{price=Double.parseDouble(label.substring(7));}catch(NumberFormatException ex){return;}
            AuctionSelection selection=pendingAuction.remove(p.getUniqueId());
            if(selection==null){msg(p,"Seleção expirada. Escolha o item novamente.");openAuctionItemMenu(p);return;}
            ItemStack current=p.getInventory().getItem(selection.sourceSlot());
            if(current==null||!current.isSimilar(selection.item())||current.getAmount()<selection.item().getAmount()){
                msg(p,"Seu inventário mudou. O anúncio foi cancelado.");openAuctionItemMenu(p);return;
            }
            p.getInventory().setItem(selection.sourceSlot(),null);
            String key=UUID.randomUUID().toString(), listingPath="auction.listings."+key;
            getConfig().set(listingPath+".owner",id(p)); getConfig().set(listingPath+".name",p.getName());
            getConfig().set(listingPath+".price",price); getConfig().set(listingPath+".item",selection.item().clone());
            saveConfig(); msg(p,"§aAnúncio criado por $"+price+"!"); openAuction(p);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void auctionInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p) || !plain(event.getView().getTitle()).equals(plain(AUCTION_MENU))) return;
        event.setCancelled(true); if (event.getClickedInventory()!=event.getView().getTopInventory()) return;
        if (event.getSlot()==45) { openAuctionItemMenu(p); return; }
        String key=auctionSlots.getOrDefault(p.getUniqueId(),Map.of()).get(event.getSlot()); if(key==null)return;
        String path="auction.listings."+key; String owner=getConfig().getString(path+".owner");
        if (owner==null) { openAuction(p); return; }
        if (owner.equals(id(p))) {
            ItemStack ownItem=getConfig().getItemStack(path+".item");
            if(ownItem!=null) giveTradeItems(p,List.of(ownItem));
            getConfig().set(path,null); saveConfig();
            msg(p,"§eSeu anúncio foi cancelado e o item foi devolvido."); openAuction(p); return;
        }
        double price=getConfig().getDouble(path+".price"); if(money(p)<price){msg(p,"Saldo insuficiente.");return;}
        ItemStack item=getConfig().getItemStack(path+".item"); if(item==null){getConfig().set(path,null);saveConfig();openAuction(p);return;}
        if(p.getInventory().firstEmpty()==-1){msg(p,"Libere espaço no inventário antes de comprar.");return;}
        money(p,money(p)-price); getConfig().set("players."+owner+".money",getConfig().getDouble("players."+owner+".money",100)+price); refreshPlayerTags();
        Player seller=Bukkit.getPlayer(UUID.fromString(owner)); if(seller!=null)msg(seller,"§aSeu anúncio foi vendido por $"+price+".");
        p.getInventory().addItem(item); getConfig().set(path,null); saveConfig(); msg(p,"§aCompra realizada!"); openAuction(p);
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        Player p = (sender instanceof Player player) ? player : null;

        if (p == null && !command.getName().equalsIgnoreCase("setmoney")) {
            sender.sendMessage("Este comando é para jogadores.");
            return true;
        }

        String cmd = command.getName().toLowerCase();

        switch (cmd) {
            case "essformclick" -> {
                handleFormClickCommand(p, args);
                return true;
            }

            case "ess" -> {
                if (args.length >= 1 && args[0].equalsIgnoreCase("npc")) {
                    if (!p.isOp() && !p.hasPermission("csdprbsmc.admin")) { msg(p, "Sem permissão."); return true; }
                    handleNpcCommand(p, args);
                } else if (args.length >= 1 && args[0].equalsIgnoreCase("reset")) {
                    if (!p.isOp() && !p.hasPermission("csdprbsmc.admin")) { msg(p, "Sem permissão."); return true; }
                    if (args.length < 2 || !args[1].equalsIgnoreCase("confirmar")) msg(p, "§cATENÇÃO: /ess reset confirmar apaga dados do plugin, inventários, armaduras, Ender Chests, estatísticas e avanços de jogadores offline e online. Faça backup antes.");
                    else resetPlayerData(p);
                } else if (args.length == 2 && args[0].equalsIgnoreCase("menu")) {
                    try { handleMainMenuChoice(p, Integer.parseInt(args[1])); }
                    catch (NumberFormatException ex) { msg(p, "Opção inválida."); }
                } else openMenu(p);
            }

            case "bal" -> msg(p, "Seu saldo: §a$" + money(p) + " §f| Reputação: §e" + getConfig().getInt("players." + id(p) + ".reputation"));
            case "reputacao" -> msg(p, "Sua reputação: §e" + getConfig().getInt("players." + id(p) + ".reputation"));

            case "tpa" -> {
                if (args.length != 1) {
                    msg(p, "Use /tpa <jogador>");
                    return true;
                }

                Player target = Bukkit.getPlayerExact(args[0]);

                if (target == null || target.equals(p)) {
                    msg(p, "Jogador inválido.");
                    return true;
                }

                sendTpa(p, target, false);
            }

            case "tpahere" -> {
                if (args.length != 1) { msg(p, "Use /tpahere <jogador>"); return true; }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null || target.equals(p)) { msg(p, "Jogador inválido."); return true; }
                sendTpa(p, target, true);
            }

            case "tpaccept" -> {
                if (inCombat(p)) { msg(p, "§cVocê não pode aceitar TPA durante um combate."); return true; }
                UUID requesterId = tpa.remove(p.getUniqueId());
                Long created = tpaCreated.remove(p.getUniqueId());
                boolean targetComesToRequester = tpaHere.getOrDefault(p.getUniqueId(), false);
                tpaHere.remove(p.getUniqueId());

                if (requesterId == null || created == null) {
                    msg(p, "Você não tem pedidos.");
                    return true;
                }

                if (System.currentTimeMillis() - created > 60_000L) {
                    msg(p, "Esse pedido de teleporte expirou.");
                    return true;
                }

                Player requester = Bukkit.getPlayer(requesterId);

                if (requester == null) {
                    msg(p, "O jogador saiu do servidor.");
                    return true;
                }
                if (inCombat(requester)) { msg(p, "§cO outro jogador está em combate. O teleporte foi cancelado."); return true; }

                if (targetComesToRequester) p.teleport(requester.getLocation()); else requester.teleport(p.getLocation());
                msg(p, "Pedido aceito.");
                msg(requester, "Seu pedido foi aceito.");
            }

            case "tpdeny" -> {
                tpa.remove(p.getUniqueId());
                tpaCreated.remove(p.getUniqueId());
                tpaHere.remove(p.getUniqueId());
                msg(p, "Pedido recusado.");
            }

            case "sethome" -> {
                if (args.length != 1) {
                    msg(p, "Use /sethome <nome>");
                    return true;
                }

                if (!args[0].matches("[a-zA-Z0-9_-]{1,16}")) {
                    msg(p, "Nome inválido. Use até 16 letras, números, _ ou -.");
                    return true;
                }
                String path = "players." + id(p) + ".homes";
                ConfigurationSection homes =
                        getConfig().getConfigurationSection(path);

                if (homes == null) {
                    homes = getConfig().createSection(path);
                }

                if (!homes.contains(args[0]) &&
                        homes.getKeys(false).size() >= 5) {
                    msg(p, "Você já tem 5 homes.");
                    return true;
                }

                getConfig().set(path + "." + args[0], p.getLocation());
                saveConfig();
                msg(p, "Home salva!");
            }

            case "home" -> {
                if (args.length != 1) {
                    msg(p, "Use /home <nome>");
                    return true;
                }

                Location loc = getConfig().getLocation(
                        "players." + id(p) + ".homes." + args[0]
                );

                if (loc == null) {
                    msg(p, "Home não encontrada.");
                    return true;
                }

                p.teleport(loc);
                msg(p, "Teleportado!");
            }

            case "delhome" -> {
                if (args.length != 1) {
                    msg(p, "Use /delhome <nome>");
                    return true;
                }

                String homePath = "players." + id(p) + ".homes." + args[0];
                if (!getConfig().contains(homePath)) {
                    msg(p, "Home não encontrada.");
                    return true;
                }
                getConfig().set(homePath, null);
                saveConfig();
                msg(p, "Home apagada.");
            }

            case "setwarp" -> {
                if (!p.hasPermission("csdprbsmc.admin")) {
                    return true;
                }

                if (args.length != 1) {
                    msg(p, "Use /setwarp <nome>");
                    return true;
                }

                if (!args[0].matches("[a-zA-Z0-9_-]{1,24}")) {
                    msg(p, "Nome inválido. Use até 24 letras, números, _ ou -.");
                    return true;
                }
                getConfig().set("warps." + args[0], p.getLocation());
                saveConfig();
                msg(p, "Warp criada.");
            }

            case "warp" -> {
                if (args.length != 1) {
                    msg(p, "Use /warp <nome>");
                    return true;
                }

                Location loc = getConfig().getLocation("warps." + args[0]);

                if (loc == null) {
                    msg(p, "Warp não encontrada.");
                    return true;
                }

                p.teleport(loc);
                msg(p, "Teleportado!");
            }

            case "delwarp" -> {
                if (!p.hasPermission("csdprbsmc.admin")) {
                    return true;
                }

                if (args.length != 1) {
                    msg(p, "Use /delwarp <nome>");
                    return true;
                }

                if (!getConfig().contains("warps." + args[0])) {
                    msg(p, "Warp não encontrada.");
                    return true;
                }
                getConfig().set("warps." + args[0], null);
                saveConfig();
                msg(p, "Warp apagada.");
            }

            case "pay" -> {
                if (args.length != 2) {
                    msg(p, "Use /pay <jogador> <valor>");
                    return true;
                }

                Player target = Bukkit.getPlayerExact(args[0]);

                if (target == null || target.equals(p)) {
                    msg(p, "Jogador inválido.");
                    return true;
                }

                try {
                    double amount = Double.parseDouble(args[1]);

                    if (!Double.isFinite(amount) ||
                            amount <= 0 ||
                            money(p) < amount) {
                        msg(p, "Valor inválido ou saldo insuficiente.");
                        return true;
                    }

                    money(p, money(p) - amount);
                    addMoney(target, amount);

                    msg(p, "Você enviou $" + amount);
                    msg(target, "Você recebeu $" + amount);
                } catch (NumberFormatException ex) {
                    msg(p, "Valor inválido.");
                }
            }

            case "shop" -> openShop(p);

            case "procurados" -> openBountyMenu(p);

            case "contratos" -> openContractMenu(p);

            case "tesouro" -> msg(p, "O sistema de tesouros foi removido.");

            case "missions" -> openMissions(p);

            case "topmoney" -> showTop(p, "money");

            case "topkills" -> showTop(p, "kills");

            case "givegemas" -> {
                if (p == null || !p.isOp()) {
                    sender.sendMessage("§cSomente operadores podem usar este comando no chat.");
                    return true;
                }
                if (args.length != 2) {
                    sender.sendMessage("§eUse: /givegemas <jogador> <quantidade>");
                    return true;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
                if (!target.hasPlayedBefore() && !target.isOnline()) {
                    sender.sendMessage("§cEsse jogador ainda não entrou no servidor.");
                    return true;
                }
                try {
                    double amount = Double.parseDouble(args[1].replace(",", "."));
                    if (!Double.isFinite(amount) || amount <= 0 || amount > 1_000_000_000_000.0) {
                        sender.sendMessage("§cQuantidade inválida. Informe um valor maior que zero.");
                        return true;
                    }
                    String targetId = target.getUniqueId().toString();
                    double current = getConfig().getDouble("players." + targetId + ".gems", 0.0);
                    getConfig().set("players." + targetId + ".gems", current + amount);
                    getConfig().set("players." + targetId + ".name", target.getName() == null ? args[0] : target.getName());
                    saveConfig();
                    Player onlineTarget = target.getPlayer();
                    if (onlineTarget != null) {
                        msg(onlineTarget, "§bVocê recebeu +" + amount + " gemas de um administrador.");
                        refreshPlayerTags();
                        refreshSidebarAll();
                    }
                    sender.sendMessage("§aVocê deu " + amount + " gemas para " + (target.getName() == null ? args[0] : target.getName()) + ".");
                } catch (NumberFormatException ex) {
                    sender.sendMessage("§cQuantidade inválida.");
                }
            }

            case "setmoney" -> {
                if (!sender.hasPermission("csdprbsmc.admin")) {
                    sender.sendMessage("Você não tem permissão.");
                    return true;
                }

                if (args.length != 2) {
                    sender.sendMessage("Use /setmoney <jogador> <valor>");
                    return true;
                }

                OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);

                try {
                    double amount = Double.parseDouble(args[1]);

                    if (!Double.isFinite(amount) || amount < 0) {
                        sender.sendMessage("Valor inválido.");
                        return true;
                    }

                    getConfig().set(
                            "players." + target.getUniqueId() + ".money",
                            amount
                    );

                    getConfig().set(
                            "players." + target.getUniqueId() + ".name",
                            args[0]
                    );

                    saveConfig();
                    sender.sendMessage("Saldo atualizado.");
                } catch (NumberFormatException ex) {
                    sender.sendMessage("Valor inválido.");
                }
            }

            case "shopadmin" -> {
                if (!sender.hasPermission("csdprbsmc.admin")) { sender.sendMessage("Você não tem permissão."); return true; }
                if (args.length != 3) { sender.sendMessage("Use /shopadmin preco <MATERIAL> <valor> ou /shopadmin limite <MATERIAL> <true|false>"); return true; }
                Material material = Material.matchMaterial(args[1]); if (material == null || !material.isItem()) { sender.sendMessage("Material inválido."); return true; }
                if (args[0].equalsIgnoreCase("preco")) {
                    try { double value = Double.parseDouble(args[2].replace(",", ".")); if (!Double.isFinite(value) || value <= 0) throw new NumberFormatException(); getConfig().set("shop.prices." + material.name(), value); saveConfig(); sender.sendMessage("Preço atualizado para " + material.name() + ": $" + value); }
                    catch (NumberFormatException ex) { sender.sendMessage("Preço inválido."); }
                } else if (args[0].equalsIgnoreCase("limite")) {
                    if (!args[2].equalsIgnoreCase("true") && !args[2].equalsIgnoreCase("false")) { sender.sendMessage("Use true ou false."); return true; }
                    getConfig().set("shop.limited." + material.name(), Boolean.parseBoolean(args[2])); saveConfig(); sender.sendMessage("Limite atualizado para " + material.name() + ".");
                } else sender.sendMessage("Use preco ou limite.");
            }
            case "bank" -> handleBankCommand(p, args);
            case "trade" -> handleTradeCommand(p, args);
            case "auction" -> handleAuctionCommand(p, args);
            case "tagadmin" -> {
                if (!sender.hasPermission("csdprbsmc.admin")) { sender.sendMessage("Você não tem permissão."); return true; }
                if (args.length < 2) { sender.sendMessage("Use /tagadmin <jogador> <tag...> ou /tagadmin <jogador> reset"); return true; }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]); String tagPath = "players." + target.getUniqueId() + ".customTag";
                if (args[1].equalsIgnoreCase("reset")) getConfig().set(tagPath, null);
                else { String raw = String.join(" ", Arrays.copyOfRange(args, 1, args.length)); if (raw.length() > 32 || raw.contains("\n") || raw.contains("\r")) { sender.sendMessage("Tag inválida: máximo 32 caracteres."); return true; } getConfig().set(tagPath, raw.replace('§', '&')); }
                getConfig().set("players." + target.getUniqueId() + ".name", args[0]); saveConfig(); Player online = target.getPlayer(); if (online != null) updatePlayerTag(online); sender.sendMessage("Tag atualizada para " + args[0] + ".");
            }
            case "clan" -> clanCommand(p, args);
        }

        return true;
    }

    private record Mission(String id, String name, Material icon, int target, double reward, String description) {}

    private List<Mission> missions() {
        return List.of(
                new Mission("stone", "Minerador veterano", Material.STONE, 512, 1200, "Quebre 512 blocos de pedra"),
                new Mission("zombies", "Exterminador", Material.IRON_SWORD, 100, 2500, "Derrote 100 zumbis"),
                new Mission("wheat", "Mestre agricultor", Material.WHEAT, 256, 1000, "Colha 256 trigos maduros"),
                new Mission("diamonds", "Caçador de diamantes", Material.DIAMOND, 64, 5000, "Minere 64 minérios de diamante"),
                new Mission("debris", "Relíquia do Nether", Material.ANCIENT_DEBRIS, 16, 10000, "Minere 16 detritos ancestrais"),
                new Mission("obsidian", "Arquiteto do portal", Material.OBSIDIAN, 256, 3500, "Quebre 256 blocos de obsidiana"),
                new Mission("skeletons", "Quebra-ossos", Material.BOW, 100, 3000, "Derrote 100 esqueletos"),
                new Mission("creepers", "Perigo explosivo", Material.GUNPOWDER, 50, 4000, "Derrote 50 creepers"),
                new Mission("endermen", "Olhar do vazio", Material.ENDER_PEARL, 30, 6000, "Derrote 30 endermen"),
                new Mission("wither", "Desafio das trevas", Material.NETHER_STAR, 1, 15000, "Derrote 1 Wither"),
                new Mission("fish", "Pescador lendário", Material.FISHING_ROD, 128, 2500, "Pesque 128 peixes"),
                new Mission("dragon", "Lenda do End", Material.DRAGON_EGG, 1, 25000, "Derrote o Dragão do End")
        );
    }

    private String missionPath(Player p, String missionId) { return "players." + id(p) + ".missions." + missionId; }

    private void addMissionProgress(Player p, String missionId, int amount) {
        String path = missionPath(p, missionId);
        if (getConfig().getBoolean(path + ".claimed")) return;
        Mission m = missions().stream().filter(x -> x.id().equals(missionId)).findFirst().orElse(null);
        if (m == null) return;
        getConfig().set(path + ".progress", Math.min(m.target(), getConfig().getInt(path + ".progress") + amount));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void exclusivePickaxeBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (areaBreakGuard.contains(uuid)) return;
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!tool.hasItemMeta() || !"3x3".equals(tool.getItemMeta().getPersistentDataContainer()
                .get(customToolKey, PersistentDataType.STRING))) return;
        org.bukkit.block.Block center = event.getBlock();
        org.bukkit.block.BlockFace facing = player.getFacing();
        org.bukkit.block.BlockFace side = (facing == org.bukkit.block.BlockFace.EAST
                || facing == org.bukkit.block.BlockFace.WEST)
                ? org.bukkit.block.BlockFace.SOUTH : org.bukkit.block.BlockFace.EAST;
        areaBreakGuard.add(uuid);
        try {
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) continue;
                org.bukkit.block.Block target = center.getRelative(side, a)
                        .getRelative(org.bukkit.block.BlockFace.UP, b);
                if (target.getType().isAir() || target.getType().getHardness() < 0
                        || target.getState() instanceof org.bukkit.block.Container) continue;
                player.breakBlock(target);
            }
        } finally { areaBreakGuard.remove(uuid); }
    }

    @EventHandler
    public void missionBlockBreak(BlockBreakEvent event) {
        if (activeTreasure != null && event.getBlock().getLocation().equals(activeTreasure)) {
            event.setCancelled(true); msg(event.getPlayer(), "Esse baú faz parte de um evento. Abra-o para coletar o tesouro."); return;
        }
        Player p = event.getPlayer();
        Material type = event.getBlock().getType();
        if (type == Material.STONE) { addMissionProgress(p, "stone", 1); addContractProgress(p, "stone", 1); addChallengeProgress(p, "stone", 1); progressGemMissions(p, "stone", 1); }
        if ((type == Material.DIAMOND_ORE || type == Material.DEEPSLATE_DIAMOND_ORE)) { addMissionProgress(p, "diamonds", 1); addChallengeProgress(p, "diamonds", 1); progressGemMissions(p, "diamonds", 1); }
        if (type == Material.ANCIENT_DEBRIS) { addMissionProgress(p, "debris", 1); addChallengeProgress(p, "debris", 1); progressGemMissions(p, "debris", 1); }
        if (type == Material.OBSIDIAN) { addMissionProgress(p, "obsidian", 1); progressGemMissions(p, "obsidian", 1); }
        if (type == Material.WHEAT && event.getBlock().getBlockData() instanceof org.bukkit.block.data.Ageable age
                && age.getAge() >= age.getMaximumAge()) { addMissionProgress(p, "wheat", 1); progressGemMissions(p, "wheat", 1); }
    }

    @EventHandler
    public void missionMobKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;
        switch (event.getEntityType()) {
            case ZOMBIE -> { addMissionProgress(killer, "zombies", 1); addContractProgress(killer, "zombies", 1); addChallengeProgress(killer, "zombies", 1); progressGemMissions(killer, "zombies", 1); }
            case SKELETON -> { addMissionProgress(killer, "skeletons", 1); progressGemMissions(killer, "skeletons", 1); }
            case CREEPER -> { addMissionProgress(killer, "creepers", 1); progressGemMissions(killer, "creepers", 1); }
            case ENDERMAN -> { addMissionProgress(killer, "endermen", 1); addChallengeProgress(killer, "endermen", 1); progressGemMissions(killer, "endermen", 1); }
            case WITHER -> { addMissionProgress(killer, "wither", 1); addChallengeProgress(killer, "wither", 1); }
            case ENDER_DRAGON -> addMissionProgress(killer, "dragon", 1);
            default -> { }
        }
    }

    @EventHandler
    public void missionFishing(PlayerFishEvent event) {
        if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH) {
            addMissionProgress(event.getPlayer(), "fish", 1);
            addContractProgress(event.getPlayer(), "fish", 1);
            addChallengeProgress(event.getPlayer(), "fish", 1);
        }
    }

    private void openMissions(Player p) {
        openGemMissionMenu(p, false);
    }

    private record Challenge(String id, String name, Material icon, int target, double reward, String description) {}

    private List<Challenge> weeklyChallenges() {
        return List.of(new Challenge("stone", "Mineiro da semana", Material.STONE, 300, 1800, "Quebre 300 blocos de pedra"),
                new Challenge("zombies", "Caçador da semana", Material.IRON_SWORD, 50, 2200, "Derrote 50 zumbis"),
                new Challenge("diamonds", "Fortuna semanal", Material.DIAMOND, 16, 3000, "Minere 16 minérios de diamante"),
                new Challenge("fish", "Pescaria semanal", Material.FISHING_ROD, 20, 1200, "Pesque 20 peixes"));
    }

    private List<Challenge> specificChallenges() {
        return List.of(new Challenge("debris", "Caçador de relíquias", Material.ANCIENT_DEBRIS, 8, 4500, "Minere 8 detritos ancestrais"),
                new Challenge("endermen", "Olhos do vazio", Material.ENDER_PEARL, 15, 3500, "Derrote 15 endermen"),
                new Challenge("wither", "Quebra-maldições", Material.NETHER_STAR, 1, 8000, "Derrote 1 Wither"));
    }

    private String weeklyKey() { return LocalDate.now().with(DayOfWeek.MONDAY).toString(); }
    private String weeklyPath(Player p, String mission) { return "players." + id(p) + ".weekly." + weeklyKey() + "." + mission; }
    private String specificPath(Player p, String mission) { return "players." + id(p) + ".specific." + mission; }

    private void addChallengeProgress(Player p, String id, int amount) {
        String weekly = weeklyPath(p, id);
        Challenge weeklyChallenge = weeklyChallenges().stream().filter(c -> c.id().equals(id)).findFirst().orElse(null);
        if (weeklyChallenge != null && !getConfig().getBoolean(weekly + ".claimed"))
            getConfig().set(weekly + ".progress", Math.min(weeklyChallenge.target(), getConfig().getInt(weekly + ".progress") + amount));
        String specific = specificPath(p, id);
        Challenge specialChallenge = specificChallenges().stream().filter(c -> c.id().equals(id)).findFirst().orElse(null);
        if (specialChallenge != null && !getConfig().getBoolean(specific + ".claimed"))
            getConfig().set(specific + ".progress", Math.min(specialChallenge.target(), getConfig().getInt(specific + ".progress") + amount));
    }

    private void openChallengeMenu(Player p, boolean weekly) {
        List<Challenge> challenges = weekly ? weeklyChallenges() : specificChallenges();
        String title = weekly ? WEEKLY_MONEY_MISSIONS : SPECIFIC_MISSIONS;
        Inventory inv = createMenuInventory( 36, title);
        int[] slots = weekly ? new int[]{10, 12, 14, 16} : new int[]{11, 13, 15};
        for (int i = 0; i < challenges.size(); i++) {
            Challenge c = challenges.get(i); String path = weekly ? weeklyPath(p, c.id()) : specificPath(p, c.id());
            int progress = getConfig().getInt(path + ".progress"); boolean claimed = getConfig().getBoolean(path + ".claimed");
            ItemStack item = button(c.icon(), (claimed ? "§a§lRESGATADA: " : "§e§lDESAFIO: ") + c.id());
            ItemMeta meta = item.getItemMeta(); meta.setLore(List.of("§7" + c.description(), "§7Progresso: §f" + progress + "/" + c.target(), "§7Recompensa: §a$" + c.reward(), claimed ? "§aRecompensa recebida" : progress >= c.target() ? "§eClique para resgatar" : "§cEm andamento")); item.setItemMeta(meta);
            inv.setItem(slots[i], item);
        }
        if (weekly) inv.setItem(4, button(Material.CLOCK, "§7Reinicia toda segunda-feira"));
        else inv.setItem(4, button(Material.NETHER_STAR, "§7Desafios especiais permanentes"));
        inv.setItem(31, button(Material.BARRIER, BACK_BUTTON)); openMenuInventory(p, inv);
    }

    private void claimChallenge(Player p, String missionId, boolean weekly) {
        List<Challenge> list = weekly ? weeklyChallenges() : specificChallenges();
        Challenge c = list.stream().filter(x -> x.id().equals(missionId)).findFirst().orElse(null);
        if (c == null) return;
        String path = weekly ? weeklyPath(p, missionId) : specificPath(p, missionId);
        if (getConfig().getBoolean(path + ".claimed") || getConfig().getInt(path + ".progress") < c.target()) {
            msg(p, "Esse desafio ainda não pode ser resgatado."); openChallengeMenu(p, weekly); return;
        }
        getConfig().set(path + ".claimed", true); addMoney(p, c.reward()); saveConfig();
        msg(p, "Desafio concluído! Você recebeu §a$" + c.reward()); openChallengeMenu(p, weekly);
    }

    private void teleportBack(Player p) {
        if (inCombat(p)) { msg(p, "§cVocê não pode usar BACK durante o combate!"); return; }
        String path = "death-back." + id(p);
        long timestamp = getConfig().getLong(path + ".time", 0);
        if (timestamp == 0 || timestamp < System.currentTimeMillis() - 30L * 60 * 1000) {
            getConfig().set(path, null); saveConfig(); msg(p, "Seu BACK expirou ou não existe um local de morte salvo."); openMenu(p); return;
        }
        if (Bukkit.getWorld(getConfig().getString(path + ".world", "")) == null) {
            msg(p, "O mundo onde você morreu não está disponível."); return;
        }
        p.closeInventory();
        if (backUsedOnce.contains(p.getUniqueId())) {
            if (pendingBackTasks.containsKey(p.getUniqueId())) { msg(p, "§cVocê já está aguardando o BACK."); return; }
            msg(p, "§eBACK será realizado em 5 segundos.");
            final int[] remaining = {5};
            org.bukkit.scheduler.BukkitTask task = Bukkit.getScheduler().runTaskTimer(this, () -> {
                if (!p.isOnline() || inCombat(p)) {
                    org.bukkit.scheduler.BukkitTask current = pendingBackTasks.remove(p.getUniqueId());
                    if (current != null) current.cancel();
                    if (p.isOnline()) msg(p, "§cBACK cancelado.");
                    return;
                }
                if (remaining[0] == 0) {
                    org.bukkit.scheduler.BukkitTask current = pendingBackTasks.remove(p.getUniqueId());
                    if (current != null) current.cancel();
                    performBackTeleport(p, path);
                    return;
                }
                p.sendActionBar(LegacyComponentSerializer.legacySection().deserialize("§eBACK em §f" + remaining[0] + "s"));
                remaining[0]--;
            }, 0L, 20L);
            pendingBackTasks.put(p.getUniqueId(), task);
        } else {
            performBackTeleport(p, path);
        }
    }

    private void performBackTeleport(Player p, String path) {
        if (inCombat(p)) { msg(p, "§cVocê não pode usar BACK durante o combate!"); return; }
        World world = Bukkit.getWorld(getConfig().getString(path + ".world", ""));
        if (world == null) { msg(p, "O mundo onde você morreu não está disponível."); return; }
        Location destination = new Location(world, getConfig().getDouble(path + ".x"), getConfig().getDouble(path + ".y"),
                getConfig().getDouble(path + ".z"), (float) getConfig().getDouble(path + ".yaw"),
                (float) getConfig().getDouble(path + ".pitch"));
        p.teleportAsync(destination).thenAccept(success -> Bukkit.getScheduler().runTask(this, () -> {
            if (success) {
                backUsedOnce.add(p.getUniqueId());
                getConfig().set("players." + id(p) + ".backUsedOnce", true);
                getConfig().set(path, null); saveConfig();
                msg(p, "§aVocê voltou ao local da sua morte!");
            } else msg(p, "§cNão foi possível voltar ao local da sua morte.");
        }));
    }

    private void claimMission(Player p, String missionId) {
        Mission m = missions().stream().filter(x -> x.id().equals(missionId)).findFirst().orElse(null);
        if (m == null) return;
        String path = missionPath(p, missionId);
        if (getConfig().getBoolean(path + ".claimed")) { msg(p, "Você já resgatou essa missão."); openMissions(p); return; }
        if (getConfig().getInt(path + ".progress") < m.target()) { msg(p, "Missão ainda não concluída."); openMissions(p); return; }
        getConfig().set(path + ".claimed", true);
        addMoney(p, m.reward());
        saveConfig();
        msg(p, "Missão concluída! Você recebeu §a$" + m.reward());
        openMissions(p);
    }

    private void openRankingsMenu(Player p) {
        Inventory inv = createMenuInventory( 54, RANKINGS_MENU);
        inv.setItem(4, button(Material.IRON_SWORD, "§c§lTOP 10 KILLS"));
        inv.setItem(22, button(Material.GOLD_INGOT, "§e§lTOP 10 MONEY"));
        ConfigurationSection section = getConfig().getConfigurationSection("players");
        if (section != null) {
            List<Map.Entry<String, Double>> kills = new ArrayList<>();
            List<Map.Entry<String, Double>> moneyEntries = new ArrayList<>();
            for (String uuid : section.getKeys(false)) {
                String playerName = getConfig().getString("players." + uuid + ".name", "Desconhecido");
                kills.add(Map.entry(playerName, getConfig().getDouble("players." + uuid + ".kills")));
                moneyEntries.add(Map.entry(playerName, moneyById(uuid)));
            }
            kills.sort(Map.Entry.<String, Double>comparingByValue().reversed());
            moneyEntries.sort(Map.Entry.<String, Double>comparingByValue().reversed());
            for (int i = 0; i < Math.min(10, kills.size()); i++) {
                Map.Entry<String, Double> entry = kills.get(i);
                inv.setItem(9 + i, button(Material.PAPER, "§6#" + (i + 1) + " §f" + entry.getKey() + " §7- §c" + entry.getValue().intValue() + " kills"));
            }
            for (int i = 0; i < Math.min(10, moneyEntries.size()); i++) {
                Map.Entry<String, Double> entry = moneyEntries.get(i);
                inv.setItem(28 + i, button(Material.PAPER, "§6#" + (i + 1) + " §f" + entry.getKey() + " §7- §a$" + entry.getValue()));
            }
        }
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private double moneyById(String playerId) {
        return getConfig().getDouble("players." + playerId + ".money", 100);
    }

    private void showTop(Player p, String type) {
        ConfigurationSection section =
                getConfig().getConfigurationSection("players");

        if (section == null) {
            msg(p, "Ainda não há dados para o ranking.");
            return;
        }

        Map<String, Double> entries = new HashMap<>();

        for (String uuid : section.getKeys(false)) {
            String name = getConfig().getString(
                    "players." + uuid + ".name",
                    "Desconhecido"
            );

            double value = getConfig().getDouble(
                    "players." + uuid + "." + type
            );

            entries.put(name, value);
        }

        List<Map.Entry<String, Double>> sorted =
                new ArrayList<>(entries.entrySet());

        sorted.sort(Map.Entry.<String, Double>comparingByValue().reversed());

        msg(p, "§e§lTOP 10 " + type.toUpperCase());

        for (int i = 0; i < Math.min(10, sorted.size()); i++) {
            Map.Entry<String, Double> entry = sorted.get(i);

            msg(p, "§6#" + (i + 1) + " §f" +
                    entry.getKey() + " : " + entry.getValue());
        }
    }

    private record DailyContract(String id, String title, Material icon, int target, double reward, String description) {}

    private List<DailyContract> dailyContracts() {
        return List.of(new DailyContract("stone", "Minerador diário", Material.STONE, 64, 250, "Quebre 64 blocos de pedra"),
                new DailyContract("zombies", "Caçador diário", Material.IRON_SWORD, 10, 350, "Derrote 10 zumbis"),
                new DailyContract("fish", "Pescador diário", Material.FISHING_ROD, 5, 200, "Pesque 5 peixes"));
    }

    private void ensureDailyContracts(Player p) {
        String base = "players." + id(p) + ".daily-contracts";
        String today = LocalDate.now().toString();
        if (!today.equals(getConfig().getString(base + ".date"))) {
            getConfig().set(base + ".date", today);
            for (DailyContract contract : dailyContracts()) { getConfig().set(base + "." + contract.id() + ".progress", 0); getConfig().set(base + "." + contract.id() + ".claimed", false); }
            saveConfig();
        }
    }

    private void addContractProgress(Player p, String contractId, int amount) {
        ensureDailyContracts(p);
        String path = "players." + id(p) + ".daily-contracts." + contractId;
        if (getConfig().getBoolean(path + ".claimed")) return;
        DailyContract contract = dailyContracts().stream().filter(c -> c.id().equals(contractId)).findFirst().orElse(null);
        if (contract == null) return;
        getConfig().set(path + ".progress", Math.min(contract.target(), getConfig().getInt(path + ".progress") + amount));
    }

    private void openContractMenu(Player p) {
        ensureDailyContracts(p);
        Inventory inv = createMenuInventory( 27, CONTRACT_MENU);
        int[] slots = {10, 13, 16};
        List<DailyContract> contracts = dailyContracts();
        for (int i = 0; i < contracts.size(); i++) {
            DailyContract c = contracts.get(i); String path = "players." + id(p) + ".daily-contracts." + c.id();
            int progress = getConfig().getInt(path + ".progress"); boolean claimed = getConfig().getBoolean(path + ".claimed");
            ItemStack item = button(c.icon(), (claimed ? "§a§lCONCLUÍDO: " : "§e§lCONTRATO: ") + c.id());
            ItemMeta meta = item.getItemMeta(); meta.setLore(List.of("§7" + c.description(), "§7Progresso: §f" + progress + "/" + c.target(), "§7Recompensa: §a$" + c.reward(), claimed ? "§aJá resgatado" : progress >= c.target() ? "§eClique para receber" : "§cEm andamento")); item.setItemMeta(meta);
            inv.setItem(slots[i], item);
        }
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON)); openMenuInventory(p, inv);
    }

    private void claimContract(Player p, String contractId) {
        ensureDailyContracts(p);
        DailyContract c = dailyContracts().stream().filter(x -> x.id().equals(contractId)).findFirst().orElse(null);
        if (c == null) return;
        String path = "players." + id(p) + ".daily-contracts." + contractId;
        if (getConfig().getBoolean(path + ".claimed") || getConfig().getInt(path + ".progress") < c.target()) { msg(p, "Esse contrato ainda não pode ser resgatado."); openContractMenu(p); return; }
        getConfig().set(path + ".claimed", true); addMoney(p, c.reward()); saveConfig(); msg(p, "Contrato concluído! Você recebeu $" + c.reward() + "."); openContractMenu(p);
    }

    private void openBountyMenu(Player p) {
        Inventory inv = createMenuInventory( 54, BOUNTY_MENU);
        ConfigurationSection section = getConfig().getConfigurationSection("bounties");
        List<String> targets = section == null ? new ArrayList<>() : new ArrayList<>(section.getKeys(false));
        targets.sort(Comparator.comparingDouble((String uuid) -> getConfig().getDouble("bounties." + uuid + ".reward")).reversed());
        int slot = 0;
        for (String uuid : targets) {
            if (slot >= 45) break;
            try {
                ItemStack head = offlineHead(UUID.fromString(uuid), "§c" + getConfig().getString("bounties." + uuid + ".name", "Desconhecido"));
                ItemMeta meta = head.getItemMeta(); meta.setLore(List.of("§7Recompensa: §a$" + getConfig().getDouble("bounties." + uuid + ".reward"))); head.setItemMeta(meta); inv.setItem(slot++, head);
            } catch (Exception ignored) { }
        }
        inv.setItem(49, button(Material.GOLD_INGOT, "§e§lCRIAR RECOMPENSA"));
        inv.setItem(53, button(Material.BARRIER, BACK_BUTTON));
        if (slot == 0) msg(p, "Ainda não existem jogadores procurados.");
        openMenuInventory(p, inv);
    }

    private void openBountyTargetMenu(Player p) {
        Inventory inv = createMenuInventory( 54, BOUNTY_TARGET_MENU);
        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers().stream().filter(x -> !x.equals(p)).sorted(Comparator.comparing(Player::getName)).toList()) {
            if (slot >= 45) break;
            inv.setItem(slot++, playerHead(target, "§eALVO: " + target.getName()));
        }
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON)); openMenuInventory(p, inv);
    }

    private void openBountyAmountMenu(Player p) {
        Inventory inv = createMenuInventory( 27, BOUNTY_AMOUNT_MENU);
        double[] amounts = {100, 250, 500, 1000, 2500, 5000};
        int[] slots = {10, 11, 12, 13, 14, 15};
        for (int i = 0; i < amounts.length; i++) inv.setItem(slots[i], button(Material.GOLD_INGOT, "§eVALOR: " + (long) amounts[i]));
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void setBounty(Player p, Player target, double amount) {
        if (target == null || target.equals(p) || !target.isOnline()) { msg(p, "Alvo inválido."); return; }
        if (!Double.isFinite(amount) || amount < 100 || amount > money(p)) { msg(p, "Você precisa ter pelo menos $100 e saldo suficiente."); return; }
        money(p, money(p) - amount);
        String targetId = target.getUniqueId().toString(), path = "bounties." + targetId;
        getConfig().set(path + ".name", target.getName());
        getConfig().set(path + ".reward", getConfig().getDouble(path + ".reward") + amount);
        saveConfig();
        msg(p, "Recompensa adicionada! Agora há $" + getConfig().getDouble(path + ".reward") + " pela cabeça de " + target.getName() + ".");
        msg(target, "§cVocê agora está PROCURADO! Recompensa atual: $" + getConfig().getDouble(path + ".reward") + ".");
    }



    private void checkForWorldReset() {
        boolean changed = false;
        for (World world : Bukkit.getWorlds()) {
            String path = "world-identities." + world.getName();
            String currentId = world.getUID().toString();
            String previousId = getConfig().getString(path);
            if (previousId != null && !previousId.equals(currentId)) changed = true;
            getConfig().set(path, currentId);
        }
        saveConfig();
        if (changed) {
            getLogger().warning("Mudança no identificador de um mundo detectada. Limpando dados antigos dos jogadores e referências de NPCs do mapa anterior.");
            getConfig().set("managed-npcs", null);
            resetPlayerData(Bukkit.getConsoleSender());
        }
    }

    private boolean isAdminCompass(ItemStack item) {
        return item != null && item.getType() == Material.COMPASS && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(adminCompassKey, PersistentDataType.BYTE);
    }

    private void giveAdminCompass(Player p) {
        if (!p.isOp() && !p.hasPermission("csdprbsmc.admin")) return;
        for (ItemStack item : p.getInventory().getContents()) if (isAdminCompass(item)) return;
        ItemStack item = new ItemStack(Material.COMPASS);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§c§lPAINEL ADMINISTRATIVO");
        meta.setLore(List.of("§7Ferramentas da administração"));
        meta.addEnchant(org.bukkit.enchantments.Enchantment.UNBREAKING, 1, true);
        meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ENCHANTS);
        meta.getPersistentDataContainer().set(adminCompassKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        p.getInventory().addItem(item);
    }

    private void resetPlayerData(CommandSender sender) {
        for (String key : List.of("players", "warps", "clans", "clan-invites", "clan-applications", "auction", "bounties", "contracts", "missions", "death-back", "reputations")) getConfig().set(key, null);
        killStreaks.clear();
        backUsedOnce.clear();
        for (org.bukkit.scheduler.BukkitTask task : pendingBackTasks.values()) task.cancel();
        pendingBackTasks.clear();
        Set<UUID> onlineIds = new HashSet<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            UUID uuid = online.getUniqueId(); onlineIds.add(uuid);
            online.getInventory().clear();
            online.getInventory().setArmorContents(new ItemStack[4]);
            online.getInventory().setItemInOffHand(null);
            online.getEnderChest().clear();
            for (org.bukkit.Statistic statistic : org.bukkit.Statistic.values()) {
                try { online.setStatistic(statistic, 0); } catch (IllegalArgumentException ignored) { }
            }
            java.util.Iterator<org.bukkit.advancement.Advancement> advancementsIterator = Bukkit.advancementIterator();
            while (advancementsIterator.hasNext()) {
                org.bukkit.advancement.AdvancementProgress progress = online.getAdvancementProgress(advancementsIterator.next());
                for (String criterion : new ArrayList<>(progress.getAwardedCriteria())) progress.revokeCriteria(criterion);
            }
            online.setLevel(0);
            online.setExp(0.0f);
            online.setTotalExperience(0);
            String base = "players." + uuid;
            getConfig().set(base + ".name", online.getName());
            getConfig().set(base + ".money", 100.0);
            getConfig().set(base + ".kills", 0);
            getConfig().set(base + ".gems", 0.0);
            getConfig().set(base + ".bank", 0.0);
            getConfig().set(base + ".playedHours", 0.0);
            online.saveData();
        }
        for (World world : Bukkit.getWorlds()) {
            Path playerData = world.getWorldFolder().toPath().resolve("playerdata");
            if (!Files.isDirectory(playerData)) continue;
            try (var files = Files.list(playerData)) {
                files.filter(file -> file.getFileName().toString().endsWith(".dat")).forEach(file -> {
                    String filename = file.getFileName().toString();
                    try {
                        UUID uuid = UUID.fromString(filename.substring(0, filename.length() - 4));
                        if (!onlineIds.contains(uuid)) Files.deleteIfExists(file);
                    } catch (Exception ex) { getLogger().warning("Não foi possível limpar playerdata " + filename + ": " + ex.getMessage()); }
                });
            } catch (Exception ex) { getLogger().warning("Falha ao limpar playerdata de " + world.getName() + ": " + ex.getMessage()); }
            Path advancements = world.getWorldFolder().toPath().resolve("advancements");
            if (Files.isDirectory(advancements)) {
                try (var files = Files.list(advancements)) {
                    files.filter(file -> file.getFileName().toString().endsWith(".json")).forEach(file -> {
                        String filename = file.getFileName().toString();
                        try {
                            UUID uuid = UUID.fromString(filename.substring(0, filename.length() - 5));
                            if (!onlineIds.contains(uuid)) Files.deleteIfExists(file);
                        } catch (Exception ex) { getLogger().warning("Não foi possível limpar avanços " + filename + ": " + ex.getMessage()); }
                    });
                } catch (Exception ex) { getLogger().warning("Falha ao limpar avanços de " + world.getName() + ": " + ex.getMessage()); }
            }
            Path stats = world.getWorldFolder().toPath().resolve("stats");
            if (Files.isDirectory(stats)) {
                try (var files = Files.list(stats)) {
                    files.filter(file -> file.getFileName().toString().endsWith(".json")).forEach(file -> {
                        String filename = file.getFileName().toString();
                        try {
                            UUID uuid = UUID.fromString(filename.substring(0, filename.length() - 5));
                            if (!onlineIds.contains(uuid)) Files.deleteIfExists(file);
                        } catch (Exception ex) { getLogger().warning("Não foi possível limpar estatísticas " + filename + ": " + ex.getMessage()); }
                    });
                } catch (Exception ex) { getLogger().warning("Falha ao limpar estatísticas de " + world.getName() + ": " + ex.getMessage()); }
            }
        }
        for (String npc : List.of("topkills", "topmoney", "lojista")) removeManagedNpc(npc);
        getConfig().set("managed-npcs", null);
        saveConfig();
        for (Player online : Bukkit.getOnlinePlayers()) { giveCompass(online); updatePlayerTag(online); online.updateInventory(); }
        refreshPlayerTags(); refreshSidebarAll(); refreshNpcHolograms();
        sender.sendMessage("§aReset completo: dados do plugin, inventários e Ender Chests (inclusive offline) foram limpos. Configurações preservadas.");
    }

    private void handleNpcCommand(Player p, String[] args) {
        if (args.length == 3 && args[1].equalsIgnoreCase("spawn")) {
            String type = args[2].toLowerCase(Locale.ROOT);
            if (!Set.of("topkills", "topmoney", "lojista").contains(type)) {
                msg(p, "Use /ess npc spawn <topkills|topmoney|lojista>");
                return;
            }
            removeManagedNpc(type);
            Location base = p.getLocation().clone();
            base.setX(Math.floor(base.getX()) + 0.5);
            base.setZ(Math.floor(base.getZ()) + 0.5);
            if (type.equals("lojista")) {
                org.bukkit.entity.Villager villager = (org.bukkit.entity.Villager) p.getWorld().spawnEntity(base, org.bukkit.entity.EntityType.VILLAGER);
                villager.setRotation(p.getLocation().getYaw(), 0);
                villager.setAI(false);
                villager.setInvulnerable(true);
                villager.setSilent(true);
                villager.setProfession(org.bukkit.entity.Villager.Profession.TOOLSMITH);
                villager.setVillagerLevel(5);
                villager.setVillagerType(org.bukkit.entity.Villager.Type.TAIGA);
                villager.setCustomName("§6§l✦ LOJA DO SERVIDOR ✦");
                villager.setCustomNameVisible(true);
                villager.getPersistentDataContainer().set(npcTypeKey, PersistentDataType.STRING, type);
                getConfig().set("managed-npcs." + type + ".entity", villager.getUniqueId().toString());
            } else {
                List<String> ids = new ArrayList<>();
                List<String> lines = rankingLines(type);
                for (int i = 0; i < lines.size(); i++) {
                    org.bukkit.entity.ArmorStand stand = (org.bukkit.entity.ArmorStand) p.getWorld().spawnEntity(base.clone().add(0, 2.4 - i * 0.27, 0), org.bukkit.entity.EntityType.ARMOR_STAND);
                    stand.setInvisible(true);
                    stand.setMarker(true);
                    stand.setGravity(false);
                    stand.setInvulnerable(true);
                    stand.setCustomNameVisible(true);
                    stand.setCustomName(lines.get(i));
                    stand.getPersistentDataContainer().set(npcTypeKey, PersistentDataType.STRING, type);
                    ids.add(stand.getUniqueId().toString());
                }
                getConfig().set("managed-npcs." + type + ".entities", ids);
            }
            getConfig().set("managed-npcs." + type + ".world", p.getWorld().getName());
            getConfig().set("managed-npcs." + type + ".x", base.getX());
            getConfig().set("managed-npcs." + type + ".y", base.getY());
            getConfig().set("managed-npcs." + type + ".z", base.getZ());
            saveConfig();
            msg(p, "NPC " + type + " criado na sua posição.");
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("remove")) {
            removeManagedNpc(args[2].toLowerCase(Locale.ROOT));
            msg(p, "NPC removido, se existia.");
            return;
        }
        if (args.length == 2 && args[1].equalsIgnoreCase("list")) {
            for (String type : List.of("topkills", "topmoney", "lojista")) msg(p, type + ": " + (getConfig().contains("managed-npcs." + type) ? "configurado" : "não criado"));
            return;
        }
        msg(p, "/ess npc spawn <topkills|topmoney|lojista> | remove <tipo> | list");
    }

    private List<String> rankingLines(String type) {
        List<Map.Entry<String, Double>> rows = new ArrayList<>();
        ConfigurationSection section = getConfig().getConfigurationSection("players");
        if (section != null) {
            for (String uuid : section.getKeys(false)) {
                String name = getConfig().getString("players." + uuid + ".name", "Desconhecido");
                double value = getConfig().getDouble("players." + uuid + "." + (type.equals("topkills") ? "kills" : "money"));
                if (value > 0) rows.add(Map.entry(name, value));
            }
        }
        rows.sort(Map.Entry.<String, Double>comparingByValue().reversed());
        List<String> lines = new ArrayList<>();
        lines.add(type.equals("topkills") ? "§c§lTOP 10 KILLS" : "§6§lTOP 10 MONEY");
        for (int i = 0; i < 10; i++) {
            if (i < rows.size()) {
                Map.Entry<String, Double> row = rows.get(i);
                lines.add("§e#" + (i + 1) + " §f" + row.getKey() + " §7- " + (type.equals("topkills") ? "§c" + row.getValue().intValue() + " ⚔" : "§a$" + String.format(Locale.US, "%.0f", row.getValue())));
            } else lines.add("§7#" + (i + 1) + " §8Vazio");
        }
        return lines;
    }

    private void removeManagedNpc(String type) {
        if (!Set.of("topkills", "topmoney", "lojista").contains(type)) return;
        String path = "managed-npcs." + type;
        String one = getConfig().getString(path + ".entity");
        if (one != null) try {
            org.bukkit.entity.Entity entity = Bukkit.getEntity(UUID.fromString(one));
            if (entity != null) entity.remove();
        } catch (IllegalArgumentException ignored) {}
        for (String raw : getConfig().getStringList(path + ".entities")) try {
            org.bukkit.entity.Entity entity = Bukkit.getEntity(UUID.fromString(raw));
            if (entity != null) entity.remove();
        } catch (IllegalArgumentException ignored) {}
        getConfig().set(path, null);
        saveConfig();
    }

    private void refreshNpcHolograms() {
        for (String type : List.of("topkills", "topmoney")) {
            List<String> ids = getConfig().getStringList("managed-npcs." + type + ".entities");
            List<String> lines = rankingLines(type);
            for (int i = 0; i < Math.min(ids.size(), lines.size()); i++) try {
                org.bukkit.entity.Entity entity = Bukkit.getEntity(UUID.fromString(ids.get(i)));
                if (entity instanceof org.bukkit.entity.ArmorStand stand) stand.setCustomName(lines.get(i));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    @EventHandler
    public void lojistaInteract(PlayerInteractEntityEvent event) {
        if (npcTypeKey == null) return;
        String type = event.getRightClicked().getPersistentDataContainer().get(npcTypeKey, PersistentDataType.STRING);
        if ("lojista".equals(type)) {
            event.setCancelled(true);
            if (inCombat(event.getPlayer())) {
                msg(event.getPlayer(), "Você não pode abrir a loja durante combate.");
                return;
            }
            openShop(event.getPlayer());
        }
    }

    @EventHandler
    public void adminCompassDrop(PlayerDropItemEvent event) {
        if (isAdminCompass(event.getItemDrop().getItemStack())) event.setCancelled(true);
    }

    @EventHandler
    public void adminCompassInteract(PlayerInteractEvent event) {
        if (!isAdminCompass(event.getItem())) return;
        event.setCancelled(true);
        Player p = event.getPlayer();
        if (!p.isOp() && !p.hasPermission("csdprbsmc.admin")) return;
        Inventory inv = createMenuInventory( 27, "§4§lPAINEL ADMIN");
        inv.setItem(10, button(Material.IRON_AXE, "§cBANIR JOGADOR"));
        inv.setItem(12, button(Material.PLAYER_HEAD, "§eJOGADORES ONLINE: " + Bukkit.getOnlinePlayers().size()));
        inv.setItem(14, button(Material.FIREWORK_ROCKET, "§6CONFIGURAR EVENTOS"));
        inv.setItem(16, button(Material.BARRIER, "§cRESETAR DADOS"));
        inv.setItem(20, button(Material.NAME_TAG, "§eCONFIGURAR TAGS"));
        inv.setItem(22, button(Material.GOLD_INGOT, "§6ZERAR KILLS / DINHEIRO"));
        inv.setItem(24, button(Material.BARRIER, "§cDESBANIR JOGADORES"));
        inv.setItem(25, button(Material.CHEST, "§eGERENCIAR INVENTÁRIOS"));
        inv.setItem(26, button(Material.REDSTONE, "§aOTIMIZADOR / TPS"));
        openMenuInventory(p, inv);
    }

    private boolean isAdminPanelTitle(String title) {
        return title.equals("PAINEL ADMIN") || title.equals("ZERAR DADOS DE JOGADOR")
                || title.equals("ZERAR KILLS / DINHEIRO") || title.equals("BANIR JOGADOR")
                || title.equals("CONFIRMAR RESET") || title.equals("ADMIN EVENTOS")
                || title.equals("MODELOS DE EVENTO") || title.equals("JOGADORES BANIDOS")
                || title.equals("GERENCIAR INVENTÁRIOS") || title.equals("AÇÕES DE INVENTÁRIO")
                || title.equals("OTIMIZADOR DO SERVIDOR");
    }

    @EventHandler
    public void adminPanelClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        String title = plain(event.getView().getTitle());
        if (!isAdminPanelTitle(title)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        handleAdminPanelAction(p, title, event.getCurrentItem(), event.getSlot());
    }

    private void handleAdminPanelAction(Player p, String title, ItemStack item, int slot) {
        if (!isAdminPanelTitle(title)) return;
        if (!p.isOp() && !p.hasPermission("csdprbsmc.admin")) {
            msg(p, "Você não tem permissão.");
            p.closeInventory();
            return;
        }
        if (title.equals("PAINEL ADMIN")) {
            
            if (slot == 10) openAdminBanMenu(p);
            if (slot == 12) msg(p, "Jogadores online: " + Bukkit.getOnlinePlayers().size());
            if (slot == 14) openAdminEventsMenu(p);
            if (slot == 16) openAdminResetConfirm(p);
            if (slot == 20) openTagAdminTargetMenu(p);
            if (slot == 22) openAdminStatTargetMenu(p);
            if (slot == 24) openAdminUnbanMenu(p, 0);
            if (slot == 25) openAdminInventoryTargetMenu(p);
            if (slot == 26) openAdminOptimizerMenu(p);
        } else if (title.equals("OTIMIZADOR DO SERVIDOR")) {
            
            if (slot == 22) { p.closeInventory(); return; }
            if (slot == 11) {
                double[] tps = Bukkit.getServer().getTPS();
                int loadedChunks = 0;
                for (World world : Bukkit.getWorlds()) loadedChunks += world.getLoadedChunks().length;
                msg(p, "§aTPS (1m/5m/15m): §f" + String.format(Locale.US, "%.2f / %.2f / %.2f", tps[0], tps[1], tps[2]));
                msg(p, "§aChunks carregados: §f" + loadedChunks);
            } else if (slot == 15) {
                msg(p, "§aNenhuma limpeza automática de entidades está ativa.");
            }
        } else if (title.equals("GERENCIAR INVENTÁRIOS")) {
            
            if (slot == 49) { p.closeInventory(); return; }
            UUID targetId = adminInventoryTargetSlots.getOrDefault(p.getUniqueId(), Map.of()).get(slot);
            Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
            if (target == null || target.equals(p)) { msg(p, "Jogador indisponível."); openAdminInventoryTargetMenu(p); return; }
            adminInventoryTargets.put(p.getUniqueId(), targetId);
            openAdminInventoryActionMenu(p, target);
        } else if (title.equals("AÇÕES DE INVENTÁRIO")) {
            
            if (slot == 22) { openAdminInventoryTargetMenu(p); return; }
            UUID targetId = adminInventoryTargets.get(p.getUniqueId());
            Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
            if (target == null) { msg(p, "Jogador não está mais online."); openAdminInventoryTargetMenu(p); return; }
            if (slot == 11) {
                target.getInventory().clear();
                target.getInventory().setArmorContents(new ItemStack[4]);
                target.getInventory().setItemInOffHand(null);
                giveCompass(target);
                if (target.isOp() || target.hasPermission("csdprbsmc.admin")) giveAdminCompass(target);
                target.updateInventory();
                msg(p, "Inventário, armadura e mão secundária de " + target.getName() + " foram limpos.");
                msg(target, "§cSeu inventário foi limpo pela administração.");
            } else if (slot == 15) {
                target.getEnderChest().clear();
                msg(p, "Ender Chest de " + target.getName() + " foi limpo.");
                msg(target, "§cSeu Ender Chest foi limpo pela administração.");
            } else return;
            p.closeInventory();
        } else if (title.equals("JOGADORES BANIDOS")) {
            
            if (slot == 49) { p.closeInventory(); return; }
            if (slot == 48) { openAdminUnbanMenu(p, Math.max(0, adminUnbanPages.getOrDefault(p.getUniqueId(), 0) - 1)); return; }
            if (slot == 50) { openAdminUnbanMenu(p, adminUnbanPages.getOrDefault(p.getUniqueId(), 0) + 1); return; }
            String bannedName = adminUnbanTargets.getOrDefault(p.getUniqueId(), Map.of()).get(slot);
            if (bannedName == null) return;
            Bukkit.getBanList(BanList.Type.NAME).pardon(bannedName);
            msg(p, "§a" + bannedName + " foi desbanido.");
            openAdminUnbanMenu(p, adminUnbanPages.getOrDefault(p.getUniqueId(), 0));
        } else if (title.equals("ZERAR DADOS DE JOGADOR")) {
            
            if (slot == 49) { p.closeInventory(); return; }
            UUID targetId = adminStatMenuTargets.getOrDefault(p.getUniqueId(), Map.of()).get(slot);
            Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
            if (target == null) { msg(p, "Jogador não está mais online."); openAdminStatTargetMenu(p); return; }
            adminStatTargets.put(p.getUniqueId(), targetId);
            openAdminStatChoiceMenu(p, target);
        } else if (title.equals("ZERAR KILLS / DINHEIRO")) {
            
            UUID targetId = adminStatTargets.get(p.getUniqueId());
            Player target = targetId == null ? null : Bukkit.getPlayer(targetId);
            if (slot == 22) { openAdminStatTargetMenu(p); return; }
            if (target == null) { msg(p, "Jogador não está mais online."); openAdminStatTargetMenu(p); return; }
            String base = "players." + targetId;
            if (slot == 11) {
                getConfig().set(base + ".kills", 0);
                getConfig().set(base + ".killStreak", 0);
                killStreaks.put(targetId, 0);
                msg(p, "Kills de " + target.getName() + " foram zeradas.");
                msg(target, "§eSua quantidade de kills foi zerada pela administração.");
            } else if (slot == 15) {
                getConfig().set(base + ".money", 0.0);
                msg(p, "Dinheiro de " + target.getName() + " foi zerado.");
                msg(target, "§eSeu dinheiro foi zerado pela administração.");
            } else return;
            saveConfig();
            refreshPlayerTags();
            refreshNpcHolograms();
            openAdminStatTargetMenu(p);
        } else if (title.equals("BANIR JOGADOR")) {
            
            if (slot == 49) { p.closeInventory(); return; }
            ItemStack clicked = item;
            if (clicked == null || !clicked.hasItemMeta() || !clicked.getItemMeta().hasDisplayName()) return;
            String targetName = plain(clicked.getItemMeta().getDisplayName());
            Player target = Bukkit.getPlayerExact(targetName);
            if (target == null || target.equals(p)) { msg(p, "Jogador indisponível ou alvo inválido."); openAdminBanMenu(p); return; }
            Bukkit.getBanList(BanList.Type.NAME).addBan(target.getName(), "Banido pela administração", null, p.getName());
            target.kickPlayer("§cVocê foi banido do servidor.");
            msg(p, target.getName() + " foi banido.");
            p.closeInventory();
        } else if (title.equals("CONFIRMAR RESET")) {
            
            if (slot == 11) { resetPlayerData(p); p.closeInventory(); }
            else if (slot == 15) { p.closeInventory(); msg(p, "Reset cancelado."); }
        } else if (title.equals("MODELOS DE EVENTO")) {
            
            String[] presets = {"RAID", "PVP", "CAÇA AO TESOURO", "TORNEIO"};
            if (slot >= 10 && slot <= 13) {
                String selected = presets[slot - 10];
                getConfig().set("admin-event.name", selected);
                getConfig().set("admin-event.mode", selected);
                getConfig().set("admin-event.active", false);
                saveConfig();
                msg(p, "§aModelo §f" + selected + " §aselecionado. Use INICIAR EVENTO para anunciar.");
                openAdminEventsMenu(p);
            } else if (slot == 22) openAdminEventsMenu(p);
        } else if (title.equals("ADMIN EVENTOS")) {
            
            if (slot == 22) { p.closeInventory(); return; }
            if (slot == 10) {
                openTextPrompt(p, "event", "Criar evento", "Nome do evento (até 32 caracteres)", 32);
            } else if (slot == 12) {
                Inventory presets = createMenuInventory( 27, "MODELOS DE EVENTO");
                presets.setItem(10, button(Material.TNT, "§c§lRAID"));
                presets.setItem(11, button(Material.IRON_SWORD, "§6§lPVP"));
                presets.setItem(12, button(Material.CHEST, "§e§lCAÇA AO TESOURO"));
                presets.setItem(13, button(Material.GOLD_INGOT, "§b§lTORNEIO"));
                presets.setItem(22, button(Material.BARRIER, BACK_BUTTON));
                openMenuInventory(p, presets);
            } else if (slot == 14) {
                String activeName = getConfig().getString("admin-event.name", "Evento personalizado");
                startAdminEventCountdown(activeName);
                p.closeInventory();
            } else if (slot == 15) {
                String active = getConfig().getString("admin-event.name", "evento");
                getConfig().set("admin-event.active", false);
                saveConfig();
                Bukkit.broadcastMessage("§eO evento " + active + " foi encerrado pela administração.");
                p.closeInventory();
            } else if (slot == 17) {
                if (!getConfig().getBoolean("admin-event.active", false)) {
                    msg(p, "§cNão há evento ativo para anunciar.");
                } else {
                    String active = getConfig().getString("admin-event.name", "evento");
                    Bukkit.broadcastMessage("§6§l[EVENTO] §eO evento " + active + " está acontecendo! Fique atento às instruções da administração.");
                }
                p.closeInventory();
            }
        }
    }

    private void openAdminResetConfirm(Player p) {
        Inventory inv = createMenuInventory( 27, "CONFIRMAR RESET");
        inv.setItem(11, button(Material.LIME_WOOL, "§a§lCONFIRMAR RESET"));
        inv.setItem(13, button(Material.BARRIER, "§cApaga dados de jogadores"));
        inv.setItem(15, button(Material.RED_WOOL, "§c§lCANCELAR"));
        openMenuInventory(p, inv);
    }

    private void openAdminStatTargetMenu(Player p) {
        if (!p.isOp() && !p.hasPermission("csdprbsmc.admin")) return;
        Inventory inv = createMenuInventory( 54, "ZERAR DADOS DE JOGADOR");
        Map<Integer, UUID> targets = new HashMap<>();
        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers().stream().sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER)).toList()) {
            if (slot >= 45) break;
            inv.setItem(slot, playerHead(target, "§e" + target.getName()));
            targets.put(slot, target.getUniqueId());
            slot++;
        }
        adminStatMenuTargets.put(p.getUniqueId(), targets);
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openAdminStatChoiceMenu(Player p, Player target) {
        Inventory inv = createMenuInventory( 27, "ZERAR KILLS / DINHEIRO");
        inv.setItem(4, playerHead(target, "§e" + target.getName()));
        inv.setItem(11, button(Material.IRON_SWORD, "§cZERAR KILLS"));
        inv.setItem(15, button(Material.GOLD_INGOT, "§6ZERAR DINHEIRO"));
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openAdminUnbanMenu(Player p, int requestedPage) {
        List<org.bukkit.BanEntry> entries = new ArrayList<>(Bukkit.getBanList(BanList.Type.NAME).getBanEntries());
        entries.sort(Comparator.comparing(org.bukkit.BanEntry::getTarget, String.CASE_INSENSITIVE_ORDER));
        int maxPage = Math.max(0, (entries.size() - 1) / 45);
        int page = Math.max(0, Math.min(requestedPage, maxPage));
        Inventory inv = createMenuInventory( 54, "JOGADORES BANIDOS");
        Map<Integer, String> targets = new HashMap<>();
        int start = page * 45;
        for (int i = start; i < Math.min(entries.size(), start + 45); i++) {
            org.bukkit.BanEntry entry = entries.get(i);
            int slot = i - start;
            String target = entry.getTarget();
            ItemStack head = button(Material.PLAYER_HEAD, "§c" + target);
            ItemMeta meta = head.getItemMeta();
            meta.setLore(List.of("§7Motivo: §f" + (entry.getReason() == null ? "Não informado" : entry.getReason()),
                    "§eClique para desbanir"));
            head.setItemMeta(meta);
            inv.setItem(slot, head);
            targets.put(slot, target);
        }
        adminUnbanTargets.put(p.getUniqueId(), targets);
        adminUnbanPages.put(p.getUniqueId(), page);
        inv.setItem(48, button(Material.ARROW, "§ePágina anterior"));
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        inv.setItem(50, button(Material.ARROW, "§ePróxima página"));
        openMenuInventory(p, inv);
    }

    private void openAdminInventoryTargetMenu(Player p) {
        Inventory inv = createMenuInventory( 54, "GERENCIAR INVENTÁRIOS");
        List<? extends Player> targets = Bukkit.getOnlinePlayers().stream().filter(t -> !t.equals(p))
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER)).toList();
        Map<Integer, UUID> slots = new HashMap<>();
        for (int i = 0; i < Math.min(45, targets.size()); i++) {
            Player target = targets.get(i);
            inv.setItem(i, playerHead(target, "§e" + target.getName()));
            slots.put(i, target.getUniqueId());
        }
        adminInventoryTargetSlots.put(p.getUniqueId(), slots);
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openAdminInventoryActionMenu(Player p, Player target) {
        Inventory inv = createMenuInventory( 27, "AÇÕES DE INVENTÁRIO");
        inv.setItem(4, playerHead(target, "§e" + target.getName()));
        inv.setItem(11, button(Material.CHEST, "§cLIMPAR INVENTÁRIO COMPLETO"));
        inv.setItem(15, button(Material.ENDER_CHEST, "§5LIMPAR ENDER CHEST"));
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openAdminOptimizerMenu(Player p) {
        Inventory inv = createMenuInventory( 27, "OTIMIZADOR DO SERVIDOR");
        inv.setItem(11, button(Material.COMPARATOR, "§aVER TPS E CHUNKS"));
        inv.setItem(15, button(Material.FEATHER, "§aOTIMIZAÇÃO DE DESEMPENHO"));
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openAdminBanMenu(Player p) {
        Inventory inv = createMenuInventory( 54, "BANIR JOGADOR");
        int slot = 0;
        for (Player target : Bukkit.getOnlinePlayers().stream().filter(t -> !t.equals(p)).sorted(Comparator.comparing(Player::getName)).toList()) {
            if (slot >= 45) break;
            inv.setItem(slot++, playerHead(target, "§c" + target.getName()));
        }
        inv.setItem(49, button(Material.BARRIER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void openAdminEventsMenu(Player p) {
        Inventory inv = createMenuInventory( 27, "ADMIN EVENTOS");
        inv.setItem(10, button(Material.WRITABLE_BOOK, "§a§lCRIAR EVENTO PERSONALIZADO"));
        inv.setItem(12, button(Material.FIREWORK_ROCKET, "§e§lESCOLHER MODELO PRONTO"));
        inv.setItem(14, button(Material.LIME_DYE, "§a§lINICIAR EVENTO"));
        inv.setItem(15, button(Material.BARRIER, "§c§lENCERRAR EVENTO"));
        inv.setItem(17, button(Material.PAPER, "§b§lANUNCIAR EVENTO ATIVO"));
        inv.setItem(22, button(Material.PAPER, BACK_BUTTON));
        openMenuInventory(p, inv);
    }

    private void startAdminEventCountdown(String eventName) {
        if (getConfig().getBoolean("admin-event.active", false)) {
            Bukkit.broadcastMessage("§c§l[EVENTO] §fJá existe um evento ativo.");
            return;
        }
        Bukkit.broadcastMessage("§6§l✦ CSDPRBS MC ✦ §e§lATENÇÃO! §fUm evento vai começar: §e§l" + eventName);
        for (int seconds = 10; seconds >= 1; seconds--) {
            final int count = seconds;
            Bukkit.getScheduler().runTaskLater(this, () -> Bukkit.broadcastMessage(
                    "§6§l[EVENTO] §e§l" + eventName + " §fcomeça em §c§l" + count + " §fsegundos!"),
                    (10L - seconds) * 20L);
        }
        Bukkit.getScheduler().runTaskLater(this, () -> {
            getConfig().set("admin-event.active", true);
            getConfig().set("admin-event.started-at", System.currentTimeMillis());
            saveConfig();
            Bukkit.broadcastMessage("§c§l✦ EVENTO INICIADO: " + eventName + " ✦");
        }, 200L);
    }

    private void openTreasureMenu(Player p) {
        Inventory inv = createMenuInventory( 27, TREASURE_MENU);
        inv.setItem(13, button(activeTreasure == null ? Material.BARRIER : Material.CHEST, activeTreasure == null ? "§cNenhum tesouro ativo" : "§a§lTESOURO ESCONDIDO ATIVO"));
        inv.setItem(15, button(Material.PAPER, "§e§lATUALIZAR"));
        inv.setItem(22, button(Material.BARRIER, BACK_BUTTON)); openMenuInventory(p, inv);
    }

    private void spawnTreasure() {
        if (activeTreasure != null) return;
        List<World> worlds = Bukkit.getWorlds(); if (worlds.isEmpty()) return;
        World world = worlds.get(0); Chunk[] chunks = world.getLoadedChunks(); if (chunks.length == 0) return;
        Chunk chunk = chunks[ThreadLocalRandom.current().nextInt(chunks.length)];
        int x = (chunk.getX() << 4) + ThreadLocalRandom.current().nextInt(16);
        int z = (chunk.getZ() << 4) + ThreadLocalRandom.current().nextInt(16);
        int y = Math.min(world.getMaxHeight() - 1, world.getHighestBlockYAt(x, z) + 1);
        org.bukkit.block.Block block = world.getBlockAt(x, y, z);
        if (!block.getType().isAir()) return;
        for (org.bukkit.block.Block neighbor : List.of(block.getRelative(1, 0, 0), block.getRelative(-1, 0, 0), block.getRelative(0, 0, 1), block.getRelative(0, 0, -1))) {
            if (neighbor.getType() == Material.CHEST || neighbor.getType() == Material.TRAPPED_CHEST) return;
        }
        block.setType(Material.CHEST); activeTreasure = block.getLocation();
        org.bukkit.block.Chest chest = (org.bukkit.block.Chest) block.getState();
        chest.getBlockInventory().addItem(new ItemStack(Material.DIAMOND, 1 + ThreadLocalRandom.current().nextInt(3)),
                new ItemStack(Material.GOLD_INGOT, 8 + ThreadLocalRandom.current().nextInt(17)),
                new ItemStack(Material.EMERALD, 2 + ThreadLocalRandom.current().nextInt(5)));
        chest.update(); Bukkit.broadcastMessage("§6§l[CSDPRBS] §eUm tesouro misterioso apareceu em algum lugar do mundo! Encontre-o antes que desapareça.");
        Location treasure = activeTreasure;
        Bukkit.getScheduler().runTaskLater(this, () -> { if (activeTreasure != null && activeTreasure.equals(treasure)) { treasure.getBlock().setType(Material.AIR); activeTreasure = null; Bukkit.broadcastMessage("§7O tesouro misterioso desapareceu."); } }, 20L * 60 * 10);
    }

    @EventHandler
    public void treasureOpen(org.bukkit.event.inventory.InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player) || activeTreasure == null) return;
        if (!(event.getInventory().getHolder() instanceof org.bukkit.block.Chest chest) || !chest.getLocation().equals(activeTreasure)) return;
        event.setCancelled(true);
        for (ItemStack loot : event.getInventory().getContents()) if (loot != null && !loot.getType().isAir()) {
            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(loot.clone());
            leftovers.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
        }
        double reward = 250 + ThreadLocalRandom.current().nextInt(751); addMoney(player, reward);
        activeTreasure.getBlock().setType(Material.AIR); activeTreasure = null;
        msg(player, "§aVocê encontrou o tesouro e recebeu $" + reward + " mais os itens do baú!");
        Bukkit.broadcastMessage("§6" + player.getName() + " encontrou o tesouro misterioso!");
    }

    private void clanCommand(Player p, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("ajuda")) {
            msg(p, "/clan criar <nome>");
            msg(p, "/clan convidar <jogador>");
            msg(p, "/clan aceitar");
            msg(p, "/clan sair");
            msg(p, "/clan info");
            msg(p, "/clan expulsar <jogador>");
            msg(p, "/clan transferir <jogador>");
            msg(p, "/clan dissolver");
            return;
        }

        String ownClan = hasValidClan(p) ? getConfig().getString("players." + id(p) + ".clan") : null;

        switch (args[0].toLowerCase()) {
            case "criar" -> {
                if (args.length != 2 || ownClan != null) {
                    msg(p, "Você já tem clan ou usou o comando errado.");
                    return;
                }

                String clan = args[1].toLowerCase(Locale.ROOT);
                if (!clan.matches("[a-z0-9_]{3,16}")) {
                    msg(p, "Nome inválido. Use 3 a 16 letras, números ou _.");
                    return;
                }

                if (getConfig().contains("clans." + clan)) {
                    msg(p, "Esse clan já existe.");
                    return;
                }

                getConfig().set("clans." + clan + ".leader", id(p));
                getConfig().set(
                        "clans." + clan + ".members",
                        List.of(id(p))
                );
                getConfig().set("players." + id(p) + ".clan", clan);
                saveConfig(); refreshPlayerTags();

                msg(p, "Clan criado!");
            }

            case "convidar" -> {
                if (args.length != 2 || ownClan == null) {
                    msg(p, "Você precisa estar em um clan.");
                    return;
                }

                String leaderId = getConfig().getString(
                        "clans." + ownClan + ".leader"
                );

                if (!id(p).equals(leaderId)) {
                    msg(p, "Somente o líder pode convidar.");
                    return;
                }

                Player target = Bukkit.getPlayerExact(args[1]);

                if (target == null || target.equals(p) ||
                        getConfig().getString(
                                "players." + id(target) + ".clan"
                        ) != null) {
                    msg(p, "Jogador inválido ou já possui clan.");
                    return;
                }

                List<String> members = getConfig().getStringList(
                        "clans." + ownClan + ".members"
                );

                if (members.size() >= 8) {
                    msg(p, "O clan já tem 8 membros.");
                    return;
                }

                getConfig().set("clan-invites." + id(target), ownClan);
                saveConfig(); refreshPlayerTags();

                msg(target, "Convite de clan recebido! Abra a bússola > CLANS > ACEITAR CONVITE.");
                msg(p, "Convite enviado.");
            }

            case "aceitar" -> {
                String clan = getConfig().getString("clan-invites." + id(p));
                if (clan == null) {
                    msg(p, "Você não tem convites.");
                    return;
                }

                if (!getConfig().contains("clans." + clan)) {
                    getConfig().set("clan-invites." + id(p), null);
                    saveConfig(); refreshPlayerTags();
                    msg(p, "Esse clan não está mais disponível.");
                    return;
                }

                if (getConfig().getString(
                        "players." + id(p) + ".clan"
                ) != null) {
                    msg(p, "Você já está em um clan.");
                    return;
                }

                List<String> members = getConfig().getStringList(
                        "clans." + clan + ".members"
                );

                if (members.size() >= 8) {
                    msg(p, "O clan está cheio.");
                    return;
                }

                getConfig().set("clan-invites." + id(p), null);
                members.add(id(p));

                getConfig().set("clans." + clan + ".members", members);
                getConfig().set("players." + id(p) + ".clan", clan);
                saveConfig(); refreshPlayerTags();

                msg(p, "Você entrou no clan " + clan);
            }

            case "transferir" -> {
                if (args.length != 2 || ownClan == null) { msg(p, "Use /clan transferir <jogador>"); return; }
                if (!id(p).equals(getConfig().getString("clans." + ownClan + ".leader"))) { msg(p, "Somente o líder pode transferir."); return; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null || !ownClan.equals(getConfig().getString("players." + id(target) + ".clan"))) { msg(p, "O jogador precisa estar no seu clan e online."); return; }
                getConfig().set("clans." + ownClan + ".leader", id(target));
                saveConfig(); refreshPlayerTags(); msg(p, "Liderança transferida para " + target.getName() + "."); msg(target, "Você agora é líder do clan.");
            }

            case "dissolver" -> {
                if (ownClan == null || !id(p).equals(getConfig().getString("clans." + ownClan + ".leader"))) { msg(p, "Somente o líder pode dissolver o clan."); return; }
                for (String member : getConfig().getStringList("clans." + ownClan + ".members")) getConfig().set("players." + member + ".clan", null);
                getConfig().set("clans." + ownClan, null); saveConfig(); refreshPlayerTags(); msg(p, "Clan dissolvido.");
            }

            case "sair" -> {
                if (ownClan == null) {
                    msg(p, "Você não está em um clan.");
                    return;
                }

                String leader = getConfig().getString(
                        "clans." + ownClan + ".leader"
                );

                List<String> members = getConfig().getStringList("clans." + ownClan + ".members");
                members.remove(id(p));
                if (id(p).equals(leader)) {
                    if (members.isEmpty()) {
                        getConfig().set("clans." + ownClan, null);
                    } else {
                        Collections.shuffle(members);
                        String nextLeader = members.get(0);
                        getConfig().set("clans." + ownClan + ".leader", nextLeader);
                        try {
                            Player next = Bukkit.getPlayer(UUID.fromString(nextLeader));
                            if (next != null) msg(next, "§eVocê foi escolhido como novo líder do clan " + ownClan + ".");
                        } catch (IllegalArgumentException ignored) { }
                    }
                }
                getConfig().set("clans." + ownClan + ".members", members);
                getConfig().set("players." + id(p) + ".clan", null);
                saveConfig(); refreshPlayerTags();
                msg(p, "Você saiu do clan.");
            }

            case "info" -> {
                if (ownClan == null) {
                    msg(p, "Você não está em um clan.");
                    return;
                }

                List<String> members = getConfig().getStringList(
                        "clans." + ownClan + ".members"
                );

                msg(p, "Clan: §e" + ownClan +
                        " §f| Membros: " + members.size() + "/8");
            }

            case "expulsar" -> {
                if (args.length != 2 || ownClan == null) {
                    return;
                }

                String leader = getConfig().getString(
                        "clans." + ownClan + ".leader"
                );

                if (!id(p).equals(leader)) {
                    msg(p, "Somente o líder pode expulsar.");
                    return;
                }

                Player target = Bukkit.getPlayerExact(args[1]);

                if (target == null ||
                        !ownClan.equals(getConfig().getString(
                                "players." + id(target) + ".clan"
                        ))) {
                    msg(p, "Jogador não encontrado no seu clan.");
                    return;
                }

                if (target.equals(p)) {
                    msg(p, "Você não pode expulsar a si mesmo.");
                    return;
                }

                List<String> members = getConfig().getStringList(
                        "clans." + ownClan + ".members"
                );

                members.remove(id(target));

                getConfig().set("clans." + ownClan + ".members", members);
                getConfig().set("players." + id(target) + ".clan", null);
                saveConfig(); refreshPlayerTags();

                msg(p, "Jogador expulso.");
                msg(target, "Você foi removido do clan.");
            }

            default -> msg(p, "Comando inválido. Use /clan ajuda.");
        }
    }
}

